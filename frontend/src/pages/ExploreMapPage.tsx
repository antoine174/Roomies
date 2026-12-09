import { useCallback, useEffect, useRef, useState } from 'react'
import Navbar from '../components/Navbar'
import MapSearchBar from '../components/MapSearchBar'
import ListingMap, { type MapAnchor, type MapBounds } from '../components/ListingMap'
import { getListingsInBounds, getNearbyListings } from '../api/listingApi'
import type { PlaceSuggestion } from '../api/geoApi'
import type { ListingMapFilters, MapListingDto } from '../types/listing'

const DEFAULT_CENTER: [number, number] = [31.2057, 29.9245]
const DEFAULT_BOUNDS: MapBounds = {
  minLat: 31.14,
  maxLat: 31.28,
  minLng: 29.85,
  maxLng: 30.02,
}

export default function ExploreMapPage() {
  const [listings, setListings] = useState<MapListingDto[]>([])
  const [filters, setFilters] = useState<ListingMapFilters>({})
  const [loading, setLoading] = useState(true)
  const [locating, setLocating] = useState(false)
  const [notice, setNotice] = useState('')
  const [hoveredId, setHoveredId] = useState<number | null>(null)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [anchor, setAnchor] = useState<MapAnchor | null>(null)
  const [flyTarget, setFlyTarget] = useState<{ lat: number; lng: number; seq: number } | null>(null)
  const [locateSeq, setLocateSeq] = useState(0)

  const latestBoundsRef = useRef<MapBounds>(DEFAULT_BOUNDS)
  const abortRef = useRef<AbortController | null>(null)

  const runNearby = useCallback((lat: number, lng: number, activeFilters: ListingMapFilters) => {
    abortRef.current?.abort()
    const controller = new AbortController()
    abortRef.current = controller
    setLoading(true)

    getNearbyListings(lat, lng, 5, activeFilters, controller.signal)
      .then(data => {
        setListings(data)
        setNotice('')
      })
      .catch(err => {
        if ((err as Error).name === 'AbortError') return
        setNotice(err instanceof Error ? err.message : 'Unable to fetch nearby listings')
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
  }, [])

  const runBounds = useCallback((bounds: MapBounds, activeFilters: ListingMapFilters) => {
    latestBoundsRef.current = bounds
    abortRef.current?.abort()
    const controller = new AbortController()
    abortRef.current = controller
    setLoading(true)

    getListingsInBounds(bounds, activeFilters, controller.signal)
      .then(data => {
        setListings(data)
        setNotice('')
      })
      .catch(err => {
        if ((err as Error).name === 'AbortError') return
        setNotice(err instanceof Error ? err.message : 'Unable to load map listings')
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
  }, [])

  useEffect(() => {
    if (anchor) {
      runNearby(anchor.lat, anchor.lng, filters)
    } else {
      runBounds(latestBoundsRef.current, filters)
    }
    return () => abortRef.current?.abort()
  }, [anchor, filters, runBounds, runNearby])

  function handleSelectPlace(place: PlaceSuggestion) {
    setNotice('')
    setAnchor({ lat: place.lat, lng: place.lng, label: place.label })
    setFlyTarget(prev => ({ lat: place.lat, lng: place.lng, seq: (prev?.seq ?? 0) + 1 }))
  }

  function handleLocateMe() {
    setNotice('')
    setLocating(true)
    setLocateSeq(n => n + 1)
  }

  return (
    <div className="page-shell">
      <Navbar />
      <main className="map-page-shell">
        <MapSearchBar
          filters={filters}
          locating={locating}
          activeAnchorLabel={anchor?.label ?? null}
          onFiltersChange={setFilters}
          onSelectPlace={handleSelectPlace}
          onClearAnchor={() => setAnchor(null)}
          onLocateMe={handleLocateMe}
        />

        {notice && (
          <div className="map-error-banner editorial-alert is-error" role="alert">
            {notice}
          </div>
        )}

        <ListingMap
          listings={listings}
          center={DEFAULT_CENTER}
          flyTarget={flyTarget}
          locateSeq={locateSeq}
          anchor={anchor}
          hoveredListingId={hoveredId}
          selectedListingId={selectedId}
          loading={loading}
          onHoverListing={setHoveredId}
          onSelectListing={item => setSelectedId(item.id)}
          onBoundsChange={bounds => {
            if (!anchor) runBounds(bounds, filters)
          }}
          onLocationFound={([lat, lng]) => {
            setLocating(false)
            setAnchor({ lat, lng, label: 'Your location' })
          }}
          onLocationError={msg => {
            setLocating(false)
            setNotice(`Location unavailable: ${msg}`)
          }}
        />
      </main>
    </div>
  )
}
