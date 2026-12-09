export interface PlaceSuggestion {
  id: string
  label: string
  sublabel: string
  lat: number
  lng: number
}

interface NominatimItem {
  place_id: number
  display_name: string
  lat: string
  lon: string
  name?: string
}

/**
 * Forward geocodes a place name via OpenStreetMap Nominatim.
 * Caller should debounce input (400-500 ms) to respect Nominatim rate limits.
 */
export async function searchPlaces(
  query: string,
  externalSignal?: AbortSignal
): Promise<PlaceSuggestion[]> {
  const trimmed = query.trim()
  if (trimmed.length < 2) return []

  const controller = new AbortController()
  const timer = window.setTimeout(() => controller.abort(), 6000)
  const onAbort = () => controller.abort()
  externalSignal?.addEventListener('abort', onAbort)

  try {
    const params = new URLSearchParams({
      q: trimmed,
      format: 'jsonv2',
      limit: '5',
      countrycodes: 'eg',
    })
    const res = await fetch(`https://nominatim.openstreetmap.org/search?${params.toString()}`, {
      headers: { Accept: 'application/json' },
      signal: controller.signal,
    })
    if (!res.ok) {
      throw new Error(`Geocoding unavailable (${res.status})`)
    }
    const raw = (await res.json()) as NominatimItem[]
    return raw.map(item => {
      const parts = item.display_name.split(',').map(p => p.trim())
      const label = item.name?.trim() || parts[0] || item.display_name
      const sublabel = parts.slice(1, 3).join(', ')
      return {
        id: String(item.place_id),
        label,
        sublabel,
        lat: Number(item.lat),
        lng: Number(item.lon),
      }
    })
  } finally {
    window.clearTimeout(timer)
    externalSignal?.removeEventListener('abort', onAbort)
  }
}

export type AmenityCategory =
  | 'hospital'
  | 'restaurant'
  | 'school'
  | 'pharmacy'
  | 'supermarket'

export interface AmenityPoi {
  id: string
  category: AmenityCategory
  name: string
  lat: number
  lng: number
}

const OVERPASS_TAG_CLAUSES: Record<AmenityCategory, string[]> = {
  hospital: ['["amenity"="hospital"]'],
  restaurant: ['["amenity"="restaurant"]'],
  school: ['["amenity"="school"]', '["amenity"="university"]', '["amenity"="college"]'],
  pharmacy: ['["amenity"="pharmacy"]'],
  supermarket: ['["shop"="supermarket"]'],
}

const NOMINATIM_POI_QUERIES: Record<
  AmenityCategory,
  { q: string; match: (category?: string, type?: string) => boolean }
> = {
  hospital: {
    q: 'hospital',
    match: (cat, type) =>
      (cat === 'amenity' || cat === 'healthcare') &&
      (type === 'hospital' || type === 'clinic' || type === 'doctors'),
  },
  restaurant: {
    q: 'restaurant',
    match: (cat, type) =>
      cat === 'amenity' && (type === 'restaurant' || type === 'fast_food' || type === 'cafe'),
  },
  school: {
    q: 'school',
    match: (cat, type) =>
      cat === 'amenity' && (type === 'school' || type === 'university' || type === 'college'),
  },
  pharmacy: {
    q: 'pharmacy',
    match: (cat, type) => cat === 'amenity' && type === 'pharmacy',
  },
  supermarket: {
    q: 'supermarket',
    match: (cat, type) => cat === 'shop' && (type === 'supermarket' || type === 'convenience'),
  },
}

// In-memory client cache to prevent redundant POI requests when toggling chips
const amenityCache = new Map<string, AmenityPoi[]>()
let overpassCooldownUntil = 0

function amenityCacheKey(
  lat: number,
  lng: number,
  radiusMeters: number,
  category: AmenityCategory
): string {
  return `${lat.toFixed(3)}:${lng.toFixed(3)}:${radiusMeters}:${category}`
}

export function getCachedAmenities(
  lat: number,
  lng: number,
  categories: AmenityCategory[],
  radiusMeters = 1000
): AmenityPoi[] {
  const result: AmenityPoi[] = []
  for (const cat of categories) {
    const hit = amenityCache.get(amenityCacheKey(lat, lng, radiusMeters, cat))
    if (hit) result.push(...hit)
  }
  return result
}

async function fetchFromOverpass(
  lat: number,
  lng: number,
  categories: AmenityCategory[],
  radiusMeters: number,
  externalSignal?: AbortSignal
): Promise<Map<AmenityCategory, AmenityPoi[]>> {
  const controller = new AbortController()
  const timer = window.setTimeout(() => controller.abort(), 6000)
  const onAbort = () => controller.abort()
  externalSignal?.addEventListener('abort', onAbort)

  const clauses = categories
    .flatMap(cat =>
      OVERPASS_TAG_CLAUSES[cat].map(
        filter =>
          `node${filter}(around:${radiusMeters},${lat},${lng});way${filter}(around:${radiusMeters},${lat},${lng});`
      )
    )
    .join('\n')

  const query = `[out:json][timeout:6];(\n${clauses}\n);out center 60;`

  try {
    const res = await fetch('https://overpass-api.de/api/interpreter', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: new URLSearchParams({ data: query }).toString(),
      signal: controller.signal,
    })
    if (!res.ok) {
      throw new Error(`Overpass unavailable (${res.status})`)
    }

    const data = (await res.json()) as {
      elements?: Array<{
        id: number
        type: string
        lat?: number
        lon?: number
        center?: { lat: number; lon: number }
        tags?: Record<string, string>
      }>
    }

    const grouped = new Map<AmenityCategory, AmenityPoi[]>()
    for (const cat of categories) {
      grouped.set(cat, [])
    }

    for (const el of data.elements ?? []) {
      const pLat = el.lat ?? el.center?.lat
      const pLng = el.lon ?? el.center?.lon
      if (pLat === undefined || pLng === undefined) continue

      const category = classifyOsmTags(el.tags)
      if (!category || !grouped.has(category)) continue

      grouped.get(category)!.push({
        id: `${el.type}-${el.id}`,
        category,
        name: el.tags?.name || el.tags?.['name:en'] || formatCategoryFallback(category),
        lat: pLat,
        lng: pLng,
      })
    }
    return grouped
  } finally {
    window.clearTimeout(timer)
    externalSignal?.removeEventListener('abort', onAbort)
  }
}

async function fetchCategoryFromNominatim(
  lat: number,
  lng: number,
  category: AmenityCategory,
  radiusMeters: number,
  externalSignal?: AbortSignal
): Promise<AmenityPoi[]> {
  const latDelta = radiusMeters / 111045
  const lngDelta = radiusMeters / (111045 * Math.max(0.1, Math.cos((lat * Math.PI) / 180)))
  const viewbox = [
    (lng - lngDelta).toFixed(6),
    (lat + latDelta).toFixed(6),
    (lng + lngDelta).toFixed(6),
    (lat - latDelta).toFixed(6),
  ].join(',')

  const spec = NOMINATIM_POI_QUERIES[category]
  const params = new URLSearchParams({
    q: spec.q,
    format: 'jsonv2',
    bounded: '1',
    viewbox,
    limit: '15',
  })

  const controller = new AbortController()
  const timer = window.setTimeout(() => controller.abort(), 7000)
  const onAbort = () => controller.abort()
  externalSignal?.addEventListener('abort', onAbort)

  try {
    const res = await fetch(`https://nominatim.openstreetmap.org/search?${params.toString()}`, {
      headers: { Accept: 'application/json' },
      signal: controller.signal,
    })
    if (!res.ok) throw new Error(`Nominatim POI lookup failed (${res.status})`)

    const raw = (await res.json()) as Array<{
      place_id: number
      lat: string
      lon: string
      name?: string
      display_name: string
      category?: string
      type?: string
    }>

    const pois: AmenityPoi[] = []
    for (const item of raw) {
      const pLat = Number(item.lat)
      const pLng = Number(item.lon)
      if (Number.isNaN(pLat) || Number.isNaN(pLng)) continue
      if (haversineMeters([lat, lng], [pLat, pLng]) > radiusMeters * 1.15) continue
      if (item.category && !spec.match(item.category, item.type)) continue

      const label =
        item.name?.trim() ||
        item.display_name.split(',')[0]?.trim() ||
        formatCategoryFallback(category)

      pois.push({
        id: `nom-${item.place_id}`,
        category,
        name: label,
        lat: pLat,
        lng: pLng,
      })
    }
    return pois
  } finally {
    window.clearTimeout(timer)
    externalSignal?.removeEventListener('abort', onAbort)
  }
}

function sleep(ms: number, signal?: AbortSignal): Promise<void> {
  return new Promise((resolve, reject) => {
    if (signal?.aborted) {
      reject(new DOMException('Aborted', 'AbortError'))
      return
    }
    const id = window.setTimeout(() => {
      signal?.removeEventListener('abort', onAbort)
      resolve()
    }, ms)
    const onAbort = () => {
      window.clearTimeout(id)
      reject(new DOMException('Aborted', 'AbortError'))
    }
    signal?.addEventListener('abort', onAbort, { once: true })
  })
}

/**
 * Fetches OSM points of interest within radiusMeters (default 1000 m),
 * serving cached categories immediately, trying Overpass API, and falling back
 * to Nominatim bounded search if Overpass is overloaded or timed out.
 */
export async function fetchNearbyAmenities(
  lat: number,
  lng: number,
  categories: AmenityCategory[],
  radiusMeters = 1000,
  externalSignal?: AbortSignal
): Promise<AmenityPoi[]> {
  if (categories.length === 0) return []

  const cachedPois: AmenityPoi[] = []
  const missingCategories: AmenityCategory[] = []

  for (const cat of categories) {
    const key = amenityCacheKey(lat, lng, radiusMeters, cat)
    const hit = amenityCache.get(key)
    if (hit !== undefined) {
      cachedPois.push(...hit)
    } else {
      missingCategories.push(cat)
    }
  }

  if (missingCategories.length === 0) {
    return cachedPois
  }

  // Try Overpass first unless it recently timed out/failed (2-minute circuit breaker)
  if (Date.now() >= overpassCooldownUntil) {
    try {
      const grouped = await fetchFromOverpass(
        lat,
        lng,
        missingCategories,
        radiusMeters,
        externalSignal
      )
      const freshPois: AmenityPoi[] = []
      for (const [cat, pois] of grouped.entries()) {
        amenityCache.set(amenityCacheKey(lat, lng, radiusMeters, cat), pois)
        freshPois.push(...pois)
      }
      return [...cachedPois, ...freshPois]
    } catch (err) {
      if (externalSignal?.aborted) throw err
      overpassCooldownUntil = Date.now() + 120_000
    }
  }

  // Fallback: Nominatim bounded search spaced gently to respect public rate limits
  const fallbackPois: AmenityPoi[] = []
  let fetchedAny = false

  for (let i = 0; i < missingCategories.length; i++) {
    if (externalSignal?.aborted) {
      throw new DOMException('Aborted', 'AbortError')
    }
    if (i > 0) {
      await sleep(350, externalSignal)
    }
    const cat = missingCategories[i]
    try {
      const pois = await fetchCategoryFromNominatim(lat, lng, cat, radiusMeters, externalSignal)
      amenityCache.set(amenityCacheKey(lat, lng, radiusMeters, cat), pois)
      fallbackPois.push(...pois)
      fetchedAny = true
    } catch (err) {
      if (externalSignal?.aborted) throw err
    }
  }

  if (!fetchedAny && cachedPois.length === 0) {
    throw new Error('Nearby amenities service timed out — try again shortly.')
  }

  return [...cachedPois, ...fallbackPois]
}

function classifyOsmTags(tags?: Record<string, string>): AmenityCategory | null {
  if (!tags) return null
  if (tags.shop === 'supermarket') return 'supermarket'
  if (tags.amenity === 'hospital') return 'hospital'
  if (tags.amenity === 'restaurant') return 'restaurant'
  if (tags.amenity === 'pharmacy') return 'pharmacy'
  if (tags.amenity === 'school' || tags.amenity === 'university' || tags.amenity === 'college') {
    return 'school'
  }
  return null
}

function formatCategoryFallback(cat: AmenityCategory): string {
  switch (cat) {
    case 'hospital':
      return 'Hospital'
    case 'restaurant':
      return 'Restaurant'
    case 'school':
      return 'School / University'
    case 'pharmacy':
      return 'Pharmacy'
    case 'supermarket':
      return 'Supermarket'
  }
}

export type CommuteMode = 'walking' | 'driving'

export interface CommuteRoute {
  mode: CommuteMode
  distanceMeters: number
  durationMinutes: number
  coordinates: [number, number][]
  estimatedFallback: boolean
}

function haversineMeters(a: [number, number], b: [number, number]): number {
  const toRad = (deg: number) => (deg * Math.PI) / 180
  const dLat = toRad(b[0] - a[0])
  const dLng = toRad(b[1] - a[1])
  const h =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(a[0])) * Math.cos(toRad(b[0])) * Math.sin(dLng / 2) ** 2
  return 6371000 * 2 * Math.asin(Math.min(1, Math.sqrt(h)))
}

/**
 * Fetches OSRM walking/driving route geometry and travel duration.
 * Falls back gracefully to a straight-line estimate if the public routing server times out.
 */
export async function fetchCommuteRoute(
  from: [number, number],
  to: [number, number],
  mode: CommuteMode,
  externalSignal?: AbortSignal
): Promise<CommuteRoute> {
  const controller = new AbortController()
  const timer = window.setTimeout(() => controller.abort(), 6000)
  const onAbort = () => controller.abort()
  externalSignal?.addEventListener('abort', onAbort)

  const coords = `${from[1]},${from[0]};${to[1]},${to[0]}`
  const baseUrl =
    mode === 'walking'
      ? `https://routing.openstreetmap.de/routed-foot/route/v1/driving/${coords}`
      : `https://router.project-osrm.org/route/v1/driving/${coords}`

  try {
    const res = await fetch(`${baseUrl}?geometries=geojson&overview=full`, {
      signal: controller.signal,
    })
    if (!res.ok) throw new Error('Routing failed')
    const json = (await res.json()) as {
      routes?: Array<{
        distance: number
        duration: number
        geometry?: { coordinates: [number, number][] }
      }>
    }
    const route = json.routes?.[0]
    if (!route?.geometry?.coordinates?.length) throw new Error('No route found')

    return {
      mode,
      distanceMeters: Math.round(route.distance),
      durationMinutes: Math.max(1, Math.round(route.duration / 60)),
      // OSRM GeoJSON returns [lng, lat]; Leaflet Polyline expects [lat, lng]
      coordinates: route.geometry.coordinates.map(([lng, lat]) => [lat, lng]),
      estimatedFallback: false,
    }
  } catch (err) {
    if (externalSignal?.aborted) throw err
    const meters = Math.round(haversineMeters(from, to))
    const speedMetersPerMin = mode === 'walking' ? 80 : 450
    return {
      mode,
      distanceMeters: meters,
      durationMinutes: Math.max(1, Math.round(meters / speedMetersPerMin)),
      coordinates: [from, to],
      estimatedFallback: true,
    }
  } finally {
    window.clearTimeout(timer)
    externalSignal?.removeEventListener('abort', onAbort)
  }
}
