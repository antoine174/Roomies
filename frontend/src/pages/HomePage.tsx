import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Navbar from '../components/Navbar'
import BookingPanel, { type BookingTargetListing } from '../components/BookingPanel'
import ListingCard from '../components/ListingCard'
import ListingDetailsPanel from '../components/ListingDetailsPanel'
import MoveInDatePicker from '../components/MoveInDatePicker'
import { useAuth } from '../context/AuthContext'
import { getListingDetails, getListings } from '../api/listingApi'
import { deleteFavorite, getFavoriteIds, saveFavorite } from '../api/favoriteApi'
import type { ListingRatingSummaryDto } from '../types/rating'
import type {
  GenderRestriction,
  ListingCardDto,
  ListingDetailsDto,
  ListingSearchFilters,
  ListingType,
  PageResponse,
} from '../types/listing'

const PAGE_SIZE = 12

const AREAS: ReadonlyArray<{ id: number; name: string; governate: string }> = [
  { id: 1, name: 'Camp Caesar', governate: 'Alexandria' },
  { id: 2, name: 'Smouha', governate: 'Alexandria' },
  { id: 3, name: 'Sidi Gaber', governate: 'Alexandria' },
  { id: 4, name: 'Miami', governate: 'Alexandria' },
  { id: 5, name: 'Nasr City', governate: 'Cairo' },
  { id: 6, name: 'Maadi', governate: 'Cairo' },
  { id: 7, name: 'Heliopolis', governate: 'Cairo' },
]

function formatListingsError(err: unknown): string {
  const status =
    typeof err === 'object' && err !== null && 'status' in err
      ? Number((err as { status: unknown }).status)
      : null

  if (status === 400) {
    return 'Invalid filter values. Please check your search criteria.'
  }
  if (err instanceof Error) {
    const trimmed = err.message.trim()
    if (trimmed && !trimmed.startsWith('{')) {
      return trimmed
    }
  }
  return 'Failed to load listings. Please try again.'
}

export default function HomePage() {
  const { user } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const requestedListingParam = searchParams.get('listing')
  const detailsPanelRef = useRef<HTMLElement | null>(null)
  const canUpload = user?.role === 'LISTER'
  const [page, setPage] = useState(0)
  const [pageData, setPageData] = useState<PageResponse<ListingCardDto> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showFilters, setShowFilters] = useState(false)
  const [filterError, setFilterError] = useState('')
  const [minPriceInput, setMinPriceInput] = useState('')
  const [maxPriceInput, setMaxPriceInput] = useState('')
  const [areaIdInput, setAreaIdInput] = useState('')
  const [typeInput, setTypeInput] = useState('')
  const [minBedsInput, setMinBedsInput] = useState('')
  const [moveInDateInput, setMoveInDateInput] = useState('')
  const [genderInput, setGenderInput] = useState('')
  const [appliedFilters, setAppliedFilters] = useState<ListingSearchFilters>({})

  const [favoriteIds, setFavoriteIds] = useState<Set<number>>(() => new Set())
  const [busyFavoriteId, setBusyFavoriteId] = useState<number | null>(null)

  const [details, setDetails] = useState<ListingDetailsDto | null>(null)
  const [loadingDetails, setLoadingDetails] = useState(false)
  const [detailsError, setDetailsError] = useState('')
  const [bookingTarget, setBookingTarget] = useState<BookingTargetListing | null>(null)

  useEffect(() => {
    if (!bookingTarget) return
    function onKeyDown(e: KeyboardEvent) {
      if (e.key === 'Escape') {
        setBookingTarget(null)
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [bookingTarget])

  useEffect(() => {
    if (!requestedListingParam) return
    const id = Number(requestedListingParam)
    if (!Number.isInteger(id) || id <= 0) return

    let active = true
    getListingDetails(id)
      .then(dto => {
        if (!active) return
        setDetails(dto)
        setDetailsError('')
        requestAnimationFrame(() => {
          detailsPanelRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
        })
      })
      .catch(() => {
        if (!active) return
        setDetails(null)
        setDetailsError("Can't open a post")
      })

    return () => {
      active = false
    }
  }, [requestedListingParam])

  useEffect(() => {
    let active = true
    setLoading(true)
    getListings(page, PAGE_SIZE, appliedFilters)
      .then(data => {
        if (!active) return
        setPageData(data)
        setError('')
      })
      .catch(err => {
        if (!active) return
        setError(formatListingsError(err))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [page, appliedFilters])

  useEffect(() => {
    let active = true
    getFavoriteIds()
      .then(ids => {
        if (active) setFavoriteIds(new Set(ids))
      })
      .catch(() => {
        /* best-effort favorite state */
      })
    return () => {
      active = false
    }
  }, [])

  function handleApplyFilters(e: FormEvent) {
    e.preventDefault()
    const nextFilters: ListingSearchFilters = {}

    if (minPriceInput.trim() !== '') {
      const value = Number(minPriceInput)
      if (!Number.isFinite(value) || value < 0) {
        setFilterError('Minimum budget must be 0 or greater.')
        return
      }
      nextFilters.minPrice = value
    }

    if (maxPriceInput.trim() !== '') {
      const value = Number(maxPriceInput)
      if (!Number.isFinite(value) || value < 0) {
        setFilterError('Maximum budget must be 0 or greater.')
        return
      }
      nextFilters.maxPrice = value
    }

    if (
      nextFilters.minPrice !== undefined &&
      nextFilters.maxPrice !== undefined &&
      nextFilters.minPrice > nextFilters.maxPrice
    ) {
      setFilterError('Minimum budget cannot be greater than maximum budget.')
      return
    }

    if (areaIdInput !== '') {
      nextFilters.areaId = Number(areaIdInput)
    }

    if (typeInput !== '') {
      nextFilters.type = typeInput as ListingType
    }

    if (minBedsInput.trim() !== '') {
      const value = Number(minBedsInput)
      if (!Number.isFinite(value) || value < 0) {
        setFilterError('Minimum beds must be 0 or greater.')
        return
      }
      nextFilters.minBeds = value
    }

    if (moveInDateInput !== '') {
      nextFilters.moveInDate = moveInDateInput
    }

    if (genderInput !== '') {
      nextFilters.genderRestriction = genderInput as GenderRestriction
    }

    setFilterError('')
    setError('')
    setPage(0)
    setAppliedFilters(nextFilters)
    setShowFilters(false)
  }

  function handleClearFilters() {
    setMinPriceInput('')
    setMaxPriceInput('')
    setAreaIdInput('')
    setTypeInput('')
    setMinBedsInput('')
    setMoveInDateInput('')
    setGenderInput('')
    setFilterError('')
    setError('')
    setPage(0)
    setAppliedFilters({})
  }

  function changePage(nextPage: number) {
    setLoading(true)
    setPage(nextPage)
  }

  async function openDetails(id: number) {
    setLoadingDetails(true)
    setDetailsError('')
    try {
      const dto = await getListingDetails(id)
      setDetails(dto)
      requestAnimationFrame(() => {
        detailsPanelRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
      })
    } catch {
      setDetails(null)
      setDetailsError("Can't open a post")
    } finally {
      setLoadingDetails(false)
    }
  }

  function closeDetails() {
    setDetails(null)
    if (searchParams.has('listing')) {
      setSearchParams({}, { replace: true })
    }
  }

  function handleSpotsUpdated(listingId: number, nextAvailableSpots: number) {
    setBookingTarget(prev =>
      prev && prev.id === listingId
        ? { ...prev, availableSpots: nextAvailableSpots }
        : prev
    )
    setDetails(prev =>
      prev && prev.id === listingId
        ? { ...prev, availableSpots: nextAvailableSpots, available: nextAvailableSpots > 0 }
        : prev
    )
    setPageData(prev =>
      prev
        ? {
            ...prev,
            content: prev.content.map(card =>
              card.id === listingId
                ? { ...card, availableSpots: nextAvailableSpots, available: nextAvailableSpots > 0 }
                : card
            ),
          }
        : prev
    )
  }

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
    setPageData(prev =>
      prev
        ? {
            ...prev,
            content: prev.content.map(card =>
              card.id === summary.listingId
                ? {
                    ...card,
                    averageRating: summary.averageRating,
                    ratingCount: summary.ratingCount,
                  }
                : card
            ),
          }
        : prev
    )
  }

  function openQuickBooking(item: ListingCardDto) {
    setDetailsError('')
    setBookingTarget({
      id: item.id,
      title: item.title,
      availableSpots: item.availableSpots,
      capacity: item.capacity,
      price: item.price,
      areaName: item.areaName,
      governateName: item.governateName,
    })
  }

  async function toggleFavorite(id: number) {
    setBusyFavoriteId(id)
    setError('')
    const wasFavorited = favoriteIds.has(id)
    try {
      if (wasFavorited) {
        await deleteFavorite(id)
      } else {
        await saveFavorite(id)
      }
      setFavoriteIds(prev => {
        const next = new Set(prev)
        if (wasFavorited) {
          next.delete(id)
        } else {
          next.add(id)
        }
        return next
      })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update favorites')
    } finally {
      setBusyFavoriteId(null)
    }
  }

  const listings = pageData?.content ?? []
  const totalPages = pageData?.totalPages ?? 1
  const totalElements = pageData?.totalElements ?? listings.length
  const activeFilterCount = Object.keys(appliedFilters).length
  const hasActiveFilters = activeFilterCount > 0

  return (
    <div className="page-shell">
      <Navbar />

      <main className="page-container">
        <section className="page-header-card">
          <div className="page-header-row">
            <div>
              <span className="eyebrow">HOME DIRECTORY // LISTINGS</span>
              <h1 className="page-title">Available Residences</h1>
              <p className="page-subtitle">
                Browse shared rooms, private rooms, and apartments. Select any card to view full
                listing details.
              </p>
            </div>
            <div style={{ display: 'flex', gap: '10px', alignItems: 'center', flexWrap: 'wrap' }}>
              <button
                type="button"
                className="btn-editorial-ghost"
                onClick={() => setShowFilters(prev => !prev)}
              >
                {showFilters
                  ? 'Hide Filters'
                  : hasActiveFilters
                    ? `Filters (${activeFilterCount})`
                    : 'Filters'}
              </button>
              {canUpload && (
                <Link to="/upload" className="btn-editorial-primary">
                  + Upload Listing
                </Link>
              )}
            </div>
          </div>
        </section>

        {showFilters && (
          <form className="surface-card" onSubmit={handleApplyFilters}>
            {filterError && (
              <div className="editorial-alert is-error" role="alert" style={{ marginBottom: '14px' }}>
                {filterError}
              </div>
            )}

            <div className="form-grid">
              <div className="field-block">
                <label htmlFor="filter-min-price">Min Budget (EGP)</label>
                <input
                  id="filter-min-price"
                  type="number"
                  min="0"
                  step="any"
                  placeholder="e.g. 1500"
                  value={minPriceInput}
                  onChange={e => {
                    setMinPriceInput(e.target.value)
                    setFilterError('')
                  }}
                />
              </div>

              <div className="field-block">
                <label htmlFor="filter-max-price">Max Budget (EGP)</label>
                <input
                  id="filter-max-price"
                  type="number"
                  min="0"
                  step="any"
                  placeholder="e.g. 5000"
                  value={maxPriceInput}
                  onChange={e => {
                    setMaxPriceInput(e.target.value)
                    setFilterError('')
                  }}
                />
              </div>

              <div className="field-block">
                <label htmlFor="filter-area">Area</label>
                <select
                  id="filter-area"
                  value={areaIdInput}
                  onChange={e => setAreaIdInput(e.target.value)}
                >
                  <option value="">All Areas</option>
                  {AREAS.map(area => (
                    <option key={area.id} value={area.id}>
                      {area.name} ({area.governate})
                    </option>
                  ))}
                </select>
              </div>

              <div className="field-block">
                <label htmlFor="filter-type">Listing Type</label>
                <select
                  id="filter-type"
                  value={typeInput}
                  onChange={e => setTypeInput(e.target.value)}
                >
                  <option value="">All Types</option>
                  <option value="SHARED_ROOM">SHARED_ROOM</option>
                  <option value="PRIVATE_ROOM">PRIVATE_ROOM</option>
                  <option value="APARTMENT">APARTMENT</option>
                </select>
              </div>

              <div className="field-block">
                <label htmlFor="filter-beds">Min Beds</label>
                <input
                  id="filter-beds"
                  type="number"
                  min="0"
                  placeholder="e.g. 1"
                  value={minBedsInput}
                  onChange={e => {
                    setMinBedsInput(e.target.value)
                    setFilterError('')
                  }}
                />
              </div>

              <div className="field-block">
                <label htmlFor="filter-move-in-date">Available By (Move-in Date)</label>
                <MoveInDatePicker
                  id="filter-move-in-date"
                  value={moveInDateInput}
                  onChange={setMoveInDateInput}
                  helperText="Shows listings available on or before this date."
                />
              </div>

              <div className="field-block">
                <label htmlFor="filter-gender">Gender Restriction</label>
                <select
                  id="filter-gender"
                  value={genderInput}
                  onChange={e => setGenderInput(e.target.value)}
                >
                  <option value="">All</option>
                  <option value="ANY">ANY</option>
                  <option value="MALE">MALE</option>
                  <option value="FEMALE">FEMALE</option>
                </select>
              </div>
            </div>

            <div className="form-actions">
              <button type="submit" className="btn-editorial-primary btn-sm">
                Apply Filters
              </button>
              <button
                type="button"
                className="btn-editorial-ghost btn-sm"
                onClick={handleClearFilters}
              >
                Clear
              </button>
            </div>
          </form>
        )}

        {error && (
          <div className="editorial-alert is-error" role="alert">
            {error}
          </div>
        )}

        {detailsError && (
          <div className="editorial-alert is-error" role="alert">
            {detailsError}
          </div>
        )}

        {loading ? (
          <div className="loading-box" aria-live="polite">
            <div className="editorial-spinner" />
            <span className="mono-caption">LOADING LISTINGS…</span>
          </div>
        ) : listings.length === 0 ? (
          <div className="empty-box">
            <span className="eyebrow">{hasActiveFilters ? 'NO MATCHES' : 'EMPTY DIRECTORY'}</span>
            <h2>{hasActiveFilters ? 'No listings match your filters' : 'No listings available yet'}</h2>
            <p>
              {hasActiveFilters
                ? 'Try adjusting or clearing your search filters.'
                : canUpload
                  ? 'Be the first to publish a listing.'
                  : 'Check back soon for new listings.'}
            </p>
            {hasActiveFilters ? (
              <button
                type="button"
                className="btn-editorial-primary"
                onClick={handleClearFilters}
              >
                Clear Filters
              </button>
            ) : (
              canUpload && (
                <Link to="/upload" className="btn-editorial-primary">
                  Upload Listing
                </Link>
              )
            )}
          </div>
        ) : (
          <>
            <div className="listings-meta-bar">
              <span className="mono-caption">
                {totalElements} LISTING{totalElements === 1 ? '' : 'S'} · PAGE {page + 1} OF{' '}
                {Math.max(totalPages, 1)}
              </span>
            </div>

            <div className="listings-grid">
              {listings.map(item => {
                const isOwnListing = user?.id === item.listerId

                return (
                  <ListingCard
                    key={item.id}
                    item={item}
                    isFavorited={favoriteIds.has(item.id)}
                    favoriteBusy={busyFavoriteId === item.id}
                    onSelect={id => void openDetails(id)}
                    onToggleFavorite={id => void toggleFavorite(id)}
                    footer={
                      <div
                        className="listing-card-cta-row"
                        onClick={e => e.stopPropagation()}
                        onKeyDown={e => e.stopPropagation()}
                      >
                        <button
                          type="button"
                          className={
                            isOwnListing
                              ? 'btn-editorial-ghost btn-sm listing-book-btn'
                              : 'btn-editorial-primary btn-sm listing-book-btn'
                          }
                          onClick={() => openQuickBooking(item)}
                        >
                          {isOwnListing
                            ? 'Manage Requests'
                            : item.available
                              ? 'Request to Book'
                              : 'Check Status / Book'}
                        </button>
                      </div>
                    }
                  />
                )
              })}
            </div>

            {totalPages > 1 && (
              <div className="pagination-bar">
                <button
                  type="button"
                  className="btn-editorial-ghost btn-sm"
                  disabled={page === 0}
                  onClick={() => changePage(page - 1)}
                >
                  ← Previous
                </button>
                <span className="mono-caption">
                  Page {page + 1} of {totalPages}
                </span>
                <button
                  type="button"
                  className="btn-editorial-ghost btn-sm"
                  disabled={page + 1 >= totalPages}
                  onClick={() => changePage(page + 1)}
                >
                  Next →
                </button>
              </div>
            )}
          </>
        )}

        <ListingDetailsPanel
          panelRef={detailsPanelRef}
          loading={loadingDetails}
          details={details}
          isFavorited={details !== null && favoriteIds.has(details.id)}
          favoriteBusy={details !== null && busyFavoriteId === details.id}
          onToggleFavorite={id => void toggleFavorite(id)}
          onRatingUpdated={handleRatingUpdated}
          onClose={closeDetails}
        >
          {details && (
            <BookingPanel
              key={details.id}
              listing={details}
              onSpotsUpdated={nextSpots => handleSpotsUpdated(details.id, nextSpots)}
            />
          )}
        </ListingDetailsPanel>

        {/* Quick Booking Modal (works directly from any card without needing /listings/{id}) */}
        {bookingTarget && (
          <div
            className="booking-modal-backdrop"
            role="dialog"
            aria-modal="true"
            aria-label={`Booking for ${bookingTarget.title}`}
            onClick={() => setBookingTarget(null)}
          >
            <div className="booking-modal-dialog" onClick={e => e.stopPropagation()}>
              <BookingPanel
                key={bookingTarget.id}
                listing={bookingTarget}
                onSpotsUpdated={nextSpots =>
                  handleSpotsUpdated(bookingTarget.id, nextSpots)
                }
                onClose={() => setBookingTarget(null)}
              />
            </div>
          </div>
        )}
      </main>
    </div>
  )
}