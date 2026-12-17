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

const PAGE_SIZE = 12

export default function HomePage() {
  const { user } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const requestedListingParam = searchParams.get('listing')
  const detailsPanelRef = useRef<HTMLElement | null>(null)
  const canUpload = user?.role !== 'SEEKER'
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
                  className="listing-card"
                  onClick={() => void openDetails(item.id)}
                  tabIndex={0}
                  onKeyDown={e => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault()
                      void openDetails(item.id)
                    }
                  }}
                >
                  <div className="listing-visual">
                    {item.coverUrl && (
                      <img
                        src={item.coverUrl}
                        alt={item.title}
                        className="listing-cover-img"
                        onError={e => {
                          ;(e.target as HTMLImageElement).style.display = 'none'
                        }}
                      />
                    )}
                    <div className="listing-visual-overlay">
                      <span className="mono-tag listing-index-tag">#{item.id}</span>
                      <span
                        className={`cat-pill ${item.available ? 'cat-sage' : 'cat-terracotta'}`}
                      >
                        {item.available
                          ? `${item.availableSpots} / ${item.capacity} spots`
                          : 'Full'}
                      </span>
                    </div>
                  </div>

                  <div className="listing-card-body">
                    <div className="listing-loc-line">
                      <span className="eyebrow">
                        {[item.areaName, item.governateName].filter(Boolean).join(' · ') ||
                          'Location'}
                      </span>
                      <span className="mono-caption">{formatType(item.type)}</span>
                    </div>

                    <h2 className="listing-card-title">{item.title}</h2>

                    <div className="listing-card-meta">
                      {item.beds !== null && (
                        <span className="mono-caption">{item.beds} beds</span>
                      )}
                      {item.availableFrom && (
                        <span className="mono-caption">From {item.availableFrom}</span>
                      )}
                    </div>

                    <div className="listing-card-foot">
                      <div className="listing-price">
                        <strong>{Number(item.price).toLocaleString()} EGP</strong>
                        <span className="mono-caption">/ MO</span>
                      </div>
                      <span className="role-stamp">{formatGender(item.genderRestriction)}</span>
                    </div>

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
                  </div>
                </article>
                  item={item}
                  isFavorited={favoriteIds.has(item.id)}
                  favoriteBusy={busyFavoriteId === item.id}
                  onSelect={id => void openDetails(id)}
                  onToggleFavorite={id => void toggleFavorite(id)}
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

        {/* Listing Details Panel (GET /listings/{id}) */}
        {(loadingDetails || details) && (
          <section ref={detailsPanelRef} className="details-panel" aria-live="polite">
            {loadingDetails ? (
              <div className="mono-caption">LOADING LISTING DETAILS…</div>
            ) : (
              details && (
                <>
                  <div className="details-panel-head">
                    <div>
                      <span className="eyebrow">
                        {[details.areaName, details.governateName].filter(Boolean).join(' · ') ||
                          'LISTING DETAILS'}
                      </span>
                      <h2 className="details-title">{details.title}</h2>
                      {details.addressDetails && (
                        <p className="details-address">{details.addressDetails}</p>
                      )}
                    </div>
                    <button
                      type="button"
                      className="btn-editorial-ghost btn-sm"
                      onClick={closeDetails}
                    >
                      Close ×
                    </button>
                  </div>

                  {details.imageUrls.length > 0 && (
                    <div className="details-gallery">
                      {details.imageUrls.map((url, idx) => (
                        <img
                          key={url}
                          src={url}
                          alt={`${details.title} photo ${idx + 1}`}
                          className="details-gallery-img"
                        />
                      ))}
                    </div>
                  )}

                  <div className="details-specs-grid">
                    <div>
                      <span className="mono-caption">PRICE</span>
                      <strong>{Number(details.price).toLocaleString()} EGP / mo</strong>
                    </div>
                    <div>
                      <span className="mono-caption">TYPE</span>
                      <strong>{formatType(details.type)}</strong>
                    </div>
                    <div>
                      <span className="mono-caption">GENDER POLICY</span>
                      <strong>{formatGender(details.genderRestriction)}</strong>
                    </div>
                    <div>
                      <span className="mono-caption">SPOTS / CAPACITY</span>
                      <strong>
                        {details.availableSpots} / {details.capacity}
                      </strong>
                    </div>
                    {details.beds !== null && (
                      <div>
                        <span className="mono-caption">BEDS</span>
                        <strong>{details.beds}</strong>
                      </div>
                    )}
                    {details.availableFrom && (
                      <div>
                        <span className="mono-caption">AVAILABLE FROM</span>
                        <strong>{details.availableFrom}</strong>
                      </div>
                    )}
                    <div>
                      <span className="mono-caption">COORDINATES</span>
                      <strong>
                        {details.latitude}, {details.longitude}
                      </strong>
                    </div>
                  </div>

                  {details.rentalTerms && (
                    <div className="details-terms">
                      <span className="mono-caption">RENTAL TERMS</span>
                      <p>{details.rentalTerms}</p>
                    </div>
                  )}

                  <BookingPanel
                    key={details.id}
                    listing={details}
                    onSpotsUpdated={nextSpots => handleSpotsUpdated(details.id, nextSpots)}
                  />
                </>
              )
            )}
          </section>
        )}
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
        <ListingDetailsPanel
          loading={loadingDetails}
          details={details}
          isFavorited={details !== null && favoriteIds.has(details.id)}
          favoriteBusy={details !== null && busyFavoriteId === details.id}
          onToggleFavorite={id => void toggleFavorite(id)}
          onClose={() => setDetails(null)}
        />
      </main>
    </div>
  )
}
