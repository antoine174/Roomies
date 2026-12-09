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
