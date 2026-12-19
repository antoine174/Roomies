import { useCallback, useEffect, useRef, useState } from 'react'
import {
  Car,
  Footprints,
  GraduationCap,
  Hospital,
  List,
  Map as MapIcon,
  Pill,
  ShoppingCart,
  Utensils,
  X,
} from 'lucide-react'
import Navbar from '../components/Navbar'
import MapSearchBar from '../components/MapSearchBar'
import MapListingCard from '../components/MapListingCard'
import ListingMap, { type MapAnchor, type MapBounds } from '../components/ListingMap'
import ListingComments from '../components/ListingComments'
import ListingRatingBadge from '../components/ListingRatingBadge'
import ListingRatingSection, { type UserRatingUpdate } from '../components/ListingRatingSection'
import ReportAction from '../components/ReportAction'
import type { ListingRatingSummaryDto } from '../types/rating'
import { Link } from 'react-router-dom'
import { getListingDetails, getListingsInBounds, getNearbyListings } from '../api/listingApi'
import {
  fetchCommuteRoute,
  fetchNearbyAmenities,
  getCachedAmenities,
  type AmenityCategory,
  type AmenityPoi,
  type CommuteMode,
  type CommuteRoute,
  type PlaceSuggestion,
} from '../api/geoApi'
import type { ListingDetailsDto, ListingMapFilters, MapListingDto } from '../types/listing'

const AMENITY_CHIPS: ReadonlyArray<{
  id: AmenityCategory
  label: string
  Icon: typeof Hospital
}> = [
  { id: 'hospital', label: 'Hospitals', Icon: Hospital },
  { id: 'restaurant', label: 'Restaurants', Icon: Utensils },
  { id: 'school', label: 'Schools', Icon: GraduationCap },
  { id: 'pharmacy', label: 'Pharmacies', Icon: Pill },
  { id: 'supermarket', label: 'Supermarkets', Icon: ShoppingCart },
]

const DEFAULT_CENTER: [number, number] = [31.2057, 29.9245]
const DEFAULT_BOUNDS: MapBounds = {
  minLat: 31.14,
  maxLat: 31.28,
  minLng: 29.85,
  maxLng: 30.02,
}
const FAVORITES_KEY = 'rommies:favorites'
const BOUNDS_EPSILON = 0.001

function hasBoundsChanged(prev: MapBounds, next: MapBounds): boolean {
  return (
    Math.abs(prev.minLat - next.minLat) > BOUNDS_EPSILON ||
    Math.abs(prev.maxLat - next.maxLat) > BOUNDS_EPSILON ||
    Math.abs(prev.minLng - next.minLng) > BOUNDS_EPSILON ||
    Math.abs(prev.maxLng - next.maxLng) > BOUNDS_EPSILON
  )
}

function loadFavorites(): Set<number> {
  try {
    const raw = localStorage.getItem(FAVORITES_KEY)
    return raw ? new Set(JSON.parse(raw) as number[]) : new Set()
  } catch {
    return new Set()
  }
}

export default function ExploreMapPage() {
  const [listings, setListings] = useState<MapListingDto[]>([])
  const [filters, setFilters] = useState<ListingMapFilters>({})
  const [loading, setLoading] = useState(true)
  const [locating, setLocating] = useState(false)
  const [notice, setNotice] = useState('')
  const [hoveredId, setHoveredId] = useState<number | null>(null)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [mobileView, setMobileView] = useState<'map' | 'list'>('map')
  const [favoriteIds, setFavoriteIds] = useState<Set<number>>(loadFavorites)
  const [anchor, setAnchor] = useState<MapAnchor | null>(null)
  const [flyTarget, setFlyTarget] = useState<{ lat: number; lng: number; seq: number } | null>(null)
  const [locateSeq, setLocateSeq] = useState(0)
  const [mapCenter, setMapCenter] = useState<[number, number]>(DEFAULT_CENTER)
  const [activeAmenities, setActiveAmenities] = useState<AmenityCategory[]>([])
  const [amenities, setAmenities] = useState<AmenityPoi[]>([])
  const [loadingAmenities, setLoadingAmenities] = useState(false)
  const [commuteMode, setCommuteMode] = useState<CommuteMode>('walking')
  const [commuteRoute, setCommuteRoute] = useState<CommuteRoute | null>(null)

  const [details, setDetails] = useState<ListingDetailsDto | null>(null)
  const [loadingDetails, setLoadingDetails] = useState(false)

  const latestBoundsRef = useRef<MapBounds>(DEFAULT_BOUNDS)
  const cardRefs = useRef<Record<number, HTMLElement | null>>({})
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

  const [latestUserRating, setLatestUserRating] = useState<UserRatingUpdate | null>(null)

  function handleRatingUpdated(summary: ListingRatingSummaryDto) {
    setDetails(prev =>
      prev && prev.id === summary.listingId
        ? {
            ...prev,
            averageRating: summary.averageRating,
            ratingCount: summary.ratingCount,
          }
        : prev
    )
    setListings(prev =>
      prev.map(item =>
        item.id === summary.listingId
          ? {
              ...item,
              averageRating: summary.averageRating,
              ratingCount: summary.ratingCount,
            }
          : item
      )
    )
  }

  const selectedListing = listings.find(l => l.id === selectedId) ?? null

  useEffect(() => {
    if (activeAmenities.length === 0) {
      setAmenities([])
      setLoadingAmenities(false)
      return
    }
    const targetLat = selectedListing ? Number(selectedListing.latitude) : mapCenter[0]
    const targetLng = selectedListing ? Number(selectedListing.longitude) : mapCenter[1]

    // Show any already-cached categories immediately while debouncing uncached clicks
    const cached = getCachedAmenities(targetLat, targetLng, activeAmenities, 1000)
    if (cached.length > 0) {
      setAmenities(cached)
    }

    const controller = new AbortController()
    const timer = window.setTimeout(() => {
      setLoadingAmenities(true)
      fetchNearbyAmenities(targetLat, targetLng, activeAmenities, 1000, controller.signal)
        .then(pois => {
          setAmenities(pois)
          setNotice('')
        })
        .catch(err => {
          if ((err as Error).name === 'AbortError') return
          setAmenities(cached)
          setNotice('Nearby amenities service timed out — try again shortly.')
        })
        .finally(() => {
          if (!controller.signal.aborted) setLoadingAmenities(false)
        })
    }, 350)

    return () => {
      window.clearTimeout(timer)
      controller.abort()
    }
  }, [activeAmenities, mapCenter, selectedListing])

  useEffect(() => {
    if (!selectedListing || !anchor) {
      setCommuteRoute(null)
      return
    }
    const from: [number, number] = [Number(selectedListing.latitude), Number(selectedListing.longitude)]
    const to: [number, number] = [anchor.lat, anchor.lng]
    const controller = new AbortController()

    fetchCommuteRoute(from, to, commuteMode, controller.signal)
      .then(route => setCommuteRoute(route))
      .catch(() => {
        // Aborted cleanly on unmount or selection change
      })

    return () => controller.abort()
  }, [selectedListing, anchor, commuteMode])

  function toggleAmenity(cat: AmenityCategory) {
    setActiveAmenities(prev =>
      prev.includes(cat) ? prev.filter(c => c !== cat) : [...prev, cat]
    )
  }

  // TODO(SCRUM-64): Hydrate initial favorites from GET /api/favorites and replace
  // localStorage persistence below with optimistic POST/DELETE /api/favorites/{id}
  // once the SCRUM-64 Favorites API branch is merged.
  const handleToggleFavorite = useCallback((id: number) => {
    setFavoriteIds(prev => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      try {
        localStorage.setItem(FAVORITES_KEY, JSON.stringify([...next]))
      } catch {
        // Ignore storage quota errors
      }
      return next
    })
  }, [])

  const handlePinClick = useCallback((listing: MapListingDto) => {
    setSelectedId(listing.id)
    cardRefs.current[listing.id]?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
  }, [])

  const handleCardSelect = useCallback((listing: MapListingDto) => {
    setSelectedId(listing.id)
  }, [])

  const handleViewDetails = useCallback(async (id: number) => {
    setLoadingDetails(true)
    try {
      setDetails(await getListingDetails(id))
    } catch {
      setNotice('Unable to load listing details')
    } finally {
      setLoadingDetails(false)
    }
  }, [])

  const handleBoundsChange = useCallback(
    (bounds: MapBounds, nextCenter: [number, number]) => {
      setMapCenter(nextCenter)
      if (!anchor && hasBoundsChanged(latestBoundsRef.current, bounds)) {
        runBounds(bounds, filters)
      }
    },
    [anchor, filters, runBounds]
  )

  const handleLocationFound = useCallback(([lat, lng]: [number, number]) => {
    setLocating(false)
    setAnchor({ lat, lng, label: 'Your location' })
  }, [])

  const handleLocationError = useCallback((msg: string) => {
    setLocating(false)
    setNotice(`Location unavailable: ${msg}`)
  }, [])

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

        <div className="map-amenity-bar" aria-label="Nearby amenities filter">
          {AMENITY_CHIPS.map(({ id, label, Icon }) => {
            const active = activeAmenities.includes(id)
            return (
              <button
                key={id}
                type="button"
                className={`amenity-chip ${active ? 'is-active' : ''}`}
                onClick={() => toggleAmenity(id)}
              >
                <Icon size={13} />
                <span>{label}</span>
              </button>
            )
          })}
          {loadingAmenities && <span className="mono-caption">Loading POIs…</span>}
        </div>

        <div className={`map-split-layout show-${mobileView}`}>
          <section className="map-list-pane" aria-label="Listings in view">
            <div className="map-list-header">
              <span className="mono-caption">
                {loading ? 'SEARCHING…' : `${listings.length} RESIDENCE${listings.length === 1 ? '' : 'S'}`}
              </span>
              {anchor && <span className="cat-pill cat-sage">Near {anchor.label}</span>}
            </div>

            {!loading && listings.length === 0 ? (
              <div className="empty-box map-empty-box">
                <span className="eyebrow">NO MATCHES</span>
                <h3>No rooms in this area</h3>
                <p className="mono-caption">Pan the map or adjust filters.</p>
              </div>
            ) : (
              <div className="map-cards-stack">
                {listings.map(item => (
                  <MapListingCard
                    key={item.id}
                    listing={item}
                    isHovered={hoveredId === item.id}
                    isSelected={selectedId === item.id}
                    isFavorite={favoriteIds.has(item.id)}
                    cardRef={el => {
                      cardRefs.current[item.id] = el
                    }}
                    onHover={setHoveredId}
                    onSelect={handleCardSelect}
                    onViewDetails={handleViewDetails}
                    onToggleFavorite={handleToggleFavorite}
                  />
                ))}
              </div>
            )}
          </section>

          <section className="map-view-pane" aria-label="Interactive map">
            {notice && (
              <div className="map-error-banner editorial-alert is-error" role="alert">
                <span>{notice}</span>
                <button
                  type="button"
                  className="map-banner-close"
                  aria-label="Dismiss notice"
                  onClick={() => setNotice('')}
                >
                  <X size={14} />
                </button>
              </div>
            )}

            <ListingMap
              listings={listings}
              center={DEFAULT_CENTER}
              flyTarget={flyTarget}
              locateSeq={locateSeq}
              anchor={anchor}
              amenities={amenities}
              commuteRoute={commuteRoute}
              hoveredListingId={hoveredId}
              selectedListingId={selectedId}
              favoriteIds={favoriteIds}
              loading={loading}
              onHoverListing={setHoveredId}
              onSelectListing={handlePinClick}
              onViewDetails={handleViewDetails}
              onToggleFavorite={handleToggleFavorite}
              onBoundsChange={handleBoundsChange}
              onLocationFound={handleLocationFound}
              onLocationError={handleLocationError}
            />

            {commuteRoute && anchor && selectedListing && (
              <div className="map-commute-pill">
                <div className="commute-mode-group">
                  <button
                    type="button"
                    className={`commute-mode-btn ${commuteMode === 'walking' ? 'is-active' : ''}`}
                    onClick={() => setCommuteMode('walking')}
                  >
                    <Footprints size={13} /> Walk
                  </button>
                  <button
                    type="button"
                    className={`commute-mode-btn ${commuteMode === 'driving' ? 'is-active' : ''}`}
                    onClick={() => setCommuteMode('driving')}
                  >
                    <Car size={13} /> Drive
                  </button>
                </div>
                <div className="commute-summary">
                  <strong>{commuteRoute.durationMinutes} min</strong>
                  <span className="mono-caption">
                    {(commuteRoute.distanceMeters / 1000).toFixed(1)} km to {anchor.label}
                    {commuteRoute.estimatedFallback ? ' (est.)' : ''}
                  </span>
                </div>
              </div>
            )}
          </section>
        </div>

        <button
          type="button"
          className="btn-editorial-primary map-mobile-toggle"
          onClick={() => setMobileView(v => (v === 'map' ? 'list' : 'map'))}
        >
          {mobileView === 'map' ? (
            <>
              <List size={15} /> Show List ({listings.length})
            </>
          ) : (
            <>
              <MapIcon size={15} /> Show Map
            </>
          )}
        </button>

        {(loadingDetails || details) && (
          <div className="map-details-backdrop" onClick={() => setDetails(null)}>
            <section
              className="details-panel map-details-modal"
              onClick={e => e.stopPropagation()}
              aria-live="polite"
            >
              {loadingDetails ? (
                <div className="mono-caption">LOADING DETAILS…</div>
              ) : (
                details && (
                  <>
                    <div className="details-panel-head">
                      <div>
                        <span className="eyebrow">
                          {[details.areaName, details.governateName].filter(Boolean).join(' · ') || 'LISTING'}
                        </span>
                        <h2 className="details-title">{details.title}</h2>
                        <div className="details-sub-meta">
                          {details.addressDetails && (
                            <p className="details-address">{details.addressDetails}</p>
                          )}
                          <ListingRatingBadge
                            averageRating={details.averageRating}
                            ratingCount={details.ratingCount}
                            showEmpty
                            size="sm"
                          />
                        </div>
                        <div className="details-profile-actions">
                          <Link to={`/profile/${details.listerId}`} className="listing-profile-link">
                            Lister profile
                          </Link>
                          <ReportAction
                            targetType="LISTING"
                            targetId={details.id}
                            targetOwnerId={details.listerId}
                            targetLabel={details.title}
                          />
                        </div>
                      </div>
                      <button
                        type="button"
                        className="btn-editorial-ghost btn-sm"
                        aria-label="Close details"
                        onClick={() => setDetails(null)}
                      >
                        <X size={14} />
                      </button>
                    </div>

                    {details.imageUrls.length > 0 && (
                      <div className="details-gallery">
                        {details.imageUrls.map(url => (
                          <img key={url} src={url} alt={details.title} className="details-gallery-img" />
                        ))}
                      </div>
                    )}

                    <div className="details-specs-grid">
                      <div>
                        <span className="mono-caption">PRICE</span>
                        <strong>{Number(details.price).toLocaleString()} EGP / mo</strong>
                      </div>
                      <div>
                        <span className="mono-caption">SPOTS</span>
                        <strong>
                          {details.availableSpots} / {details.capacity}
                        </strong>
                      </div>
                      <div>
                        <span className="mono-caption">GENDER</span>
                        <strong>{details.genderRestriction}</strong>
                      </div>
                      <div>
                        <span className="mono-caption">TYPE</span>
                        <strong>{details.type.replace('_', ' ')}</strong>
                      </div>
                    </div>

                    {details.rentalTerms && (
                      <div className="details-terms">
                        <span className="mono-caption">RENTAL TERMS</span>
                        <p>{details.rentalTerms}</p>
                      </div>
                    )}
                    <ListingRatingSection
                      listingId={details.id}
                      initialAverageRating={details.averageRating}
                      initialRatingCount={details.ratingCount}
                      onRatingUpdated={handleRatingUpdated}
                      onUserRatingChange={setLatestUserRating}
                    />
                    <ListingComments
                      listingId={details.id}
                      latestUserRating={latestUserRating}
                    />
                  </>
                )
              )}
            </section>
          </div>
        )}
      </main>
    </div>
  )
}
