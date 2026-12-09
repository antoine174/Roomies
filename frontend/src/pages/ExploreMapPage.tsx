import { useCallback, useEffect, useRef, useState } from 'react'
import Navbar from '../components/Navbar'
import ListingMap, { type MapBounds } from '../components/ListingMap'
import { getListingsInBounds } from '../api/listingApi'
import type { MapListingDto } from '../types/listing'

// Default viewport centered on Alexandria (matches seeded Camp Caesar / Smouha listings)
const DEFAULT_CENTER: [number, number] = [31.2057, 29.9245]
const DEFAULT_BOUNDS: MapBounds = {
  minLat: 31.14,
  maxLat: 31.28,
  minLng: 29.85,
  maxLng: 30.02,
}

export default function ExploreMapPage() {
  const [listings, setListings] = useState<MapListingDto[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [hoveredId, setHoveredId] = useState<number | null>(null)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const abortRef = useRef<AbortController | null>(null)

  const loadBounds = useCallback((bounds: MapBounds) => {
    abortRef.current?.abort()
    const controller = new AbortController()
    abortRef.current = controller
    setLoading(true)

    getListingsInBounds(bounds, undefined, controller.signal)
      .then(data => {
        setListings(data)
        setError('')
      })
      .catch(err => {
        if ((err as Error).name === 'AbortError') return
        setError(err instanceof Error ? err.message : 'Unable to load map listings')
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
  }, [])

  useEffect(() => {
    loadBounds(DEFAULT_BOUNDS)
    return () => abortRef.current?.abort()
  }, [loadBounds])

  return (
    <div className="page-shell">
      <Navbar />
      <main className="map-page-shell">
        {error && (
          <div className="map-error-banner editorial-alert is-error" role="alert">
            {error}
          </div>
        )}
        <ListingMap
          listings={listings}
          center={DEFAULT_CENTER}
          hoveredListingId={hoveredId}
          selectedListingId={selectedId}
          loading={loading}
          onHoverListing={setHoveredId}
          onSelectListing={item => setSelectedId(item.id)}
          onBoundsChange={bounds => loadBounds(bounds)}
        />
      </main>
    </div>
  )
}
