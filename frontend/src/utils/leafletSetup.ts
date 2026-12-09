import L from 'leaflet'
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png'
import markerIcon from 'leaflet/dist/images/marker-icon.png'
import markerShadow from 'leaflet/dist/images/marker-shadow.png'
import type { AmenityCategory } from '../api/geoApi'

let initialized = false

/**
 * Fixes broken default Leaflet marker icons when bundled with Vite.
 */
export function ensureLeafletIcons(): void {
  if (initialized) return
  initialized = true
  delete (L.Icon.Default.prototype as { _getIconUrl?: unknown })._getIconUrl
  L.Icon.Default.mergeOptions({
    iconRetinaUrl: markerIcon2x,
    iconUrl: markerIcon,
    shadowUrl: markerShadow,
  })
}

const pricePillCache = new Map<string, L.DivIcon>()

export function createPricePillIcon(
  price: number,
  isHovered: boolean,
  isSelected: boolean,
  available: boolean
): L.DivIcon {
  const cacheKey = `${price}:${isHovered}:${isSelected}:${available}`
  const cached = pricePillCache.get(cacheKey)
  if (cached) return cached

  const label = `${Number(price).toLocaleString()} EGP`
  const stateClass = isSelected
    ? 'is-selected'
    : isHovered
      ? 'is-hovered'
      : !available
        ? 'is-full'
        : ''

  const icon = L.divIcon({
    className: 'rommies-price-pin-wrapper',
    html: `<span class="rommies-price-pin ${stateClass}">${label}</span>`,
    iconSize: [0, 0],
    iconAnchor: [42, 16],
    popupAnchor: [0, -18],
  })
  pricePillCache.set(cacheKey, icon)
  return icon
}

export function createClusterCustomIcon(cluster: { getChildCount: () => number }): L.DivIcon {
  const count = cluster.getChildCount()
  const sizeClass = count >= 20 ? 'is-lg' : count >= 8 ? 'is-md' : 'is-sm'
  return L.divIcon({
    className: 'rommies-cluster-wrapper',
    html: `<span class="rommies-cluster-badge ${sizeClass}">${count}</span>`,
    iconSize: [36, 36],
  })
}

export function createAnchorPinIcon(label: string): L.DivIcon {
  const safe = label.replace(/[<>&"']/g, '')
  return L.divIcon({
    className: 'rommies-anchor-wrapper',
    html: `<span class="rommies-anchor-pin" title="${safe}"><span class="rommies-anchor-dot"></span></span>`,
    iconSize: [22, 22],
    iconAnchor: [11, 11],
  })
}

const POI_BADGE_MAP: Record<AmenityCategory, { short: string; cls: string }> = {
  hospital: { short: 'H', cls: 'poi-hospital' },
  restaurant: { short: 'R', cls: 'poi-restaurant' },
  school: { short: 'S', cls: 'poi-school' },
  pharmacy: { short: '+', cls: 'poi-pharmacy' },
  supermarket: { short: 'M', cls: 'poi-supermarket' },
}

export function createPoiIcon(category: AmenityCategory): L.DivIcon {
  const { short, cls } = POI_BADGE_MAP[category]
  return L.divIcon({
    className: 'rommies-poi-wrapper',
    html: `<span class="rommies-poi-pin ${cls}">${short}</span>`,
    iconSize: [24, 24],
    iconAnchor: [12, 12],
  })
}
