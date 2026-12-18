import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import Navbar from '../components/Navbar'
import BookingPanel, { type BookingTargetListing } from '../components/BookingPanel'
import ListingCard from '../components/ListingCard'
import ListingDetailsPanel from '../components/ListingDetailsPanel'
import { useAuth } from '../context/AuthContext'
import { getListingDetails, getListings } from '../api/listingApi'
import { deleteFavorite, getFavoriteIds, saveFavorite } from '../api/favoriteApi'
import type { ListingCardDto, ListingDetailsDto, PageResponse } from '../types/listing'
import type { ListingRatingSummaryDto } from '../types/rating'

const PAGE_SIZE = 12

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
    getListings(page, PAGE_SIZE)
      .then(data => {
        if (!active) return
        setPageData(data)
        setError('')
      })
      .catch(err => {
        if (!active) return
        setError(err instanceof Error ? err.message : 'Failed to load listings')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [page])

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
            {canUpload && (
              <Link to="/upload" className="btn-editorial-primary">
                + Upload Listing
              </Link>
            )}
          </div>
        </section>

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
            <span className="eyebrow">EMPTY DIRECTORY</span>
            <h2>No listings available yet</h2>
            <p>{canUpload ? 'Be the first to publish a listing.' : 'Check back soon for new listings.'}</p>
            {canUpload && (
              <Link to="/upload" className="btn-editorial-primary">
                Upload Listing
              </Link>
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
              {listings.map(item => (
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
                          user?.role === 'SEEKER'
                            ? 'btn-editorial-primary btn-sm listing-book-btn'
                            : 'btn-editorial-ghost btn-sm listing-book-btn'
                        }
                        onClick={() => openQuickBooking(item)}
                      >
                        {user?.role === 'SEEKER'
                          ? item.available
                            ? 'Request to Book'
                            : 'Check Status / Book'
                          : 'Manage Requests'}
                      </button>
                    </div>
                  }
                />
              ))}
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
