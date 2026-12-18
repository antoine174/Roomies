import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import ListingCard from '../components/ListingCard'
import ListingDetailsPanel from '../components/ListingDetailsPanel'
import { deleteFavorite, getFavoriteDetails, getFavorites } from '../api/favoriteApi'
import type { ListingCardDto, ListingDetailsDto, PageResponse } from '../types/listing'
import type { ListingRatingSummaryDto } from '../types/rating'

const PAGE_SIZE = 12

export default function FavoritesPage() {
  const [page, setPage] = useState(0)
  const [reloadTick, setReloadTick] = useState(0)
  const [pageData, setPageData] = useState<PageResponse<ListingCardDto> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [busyId, setBusyId] = useState<number | null>(null)

  const [details, setDetails] = useState<ListingDetailsDto | null>(null)
  const [loadingDetails, setLoadingDetails] = useState(false)
  const [detailsError, setDetailsError] = useState('')

  useEffect(() => {
    let active = true
    getFavorites(page, PAGE_SIZE)
      .then(data => {
        if (!active) return
        setPageData(data)
        setError('')
      })
      .catch(err => {
        if (!active) return
        setError(err instanceof Error ? err.message : 'Failed to load favorite listings')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [page, reloadTick])

  function changePage(nextPage: number) {
    setLoading(true)
    setPage(nextPage)
  }

  async function openDetails(id: number) {
    setLoadingDetails(true)
    setDetailsError('')
    try {
      const dto = await getFavoriteDetails(id)
      setDetails(dto)
    } catch {
      setDetails(null)
      setDetailsError("Can't open a post")
    } finally {
      setLoadingDetails(false)
    }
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

  async function handleRemoveFavorite(id: number) {
    setBusyId(id)
    setError('')
    try {
      await deleteFavorite(id)
      if (details?.id === id) {
        setDetails(null)
      }
      const currentCount = pageData?.content.length ?? 0
      if (currentCount <= 1 && page > 0) {
        changePage(page - 1)
      } else {
        setReloadTick(t => t + 1)
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to remove favorite')
    } finally {
      setBusyId(null)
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
              <span className="eyebrow">SAVED RESIDENCES // FAVORITES</span>
              <h1 className="page-title">Your Favorites</h1>
              <p className="page-subtitle">
                Review listings you have saved. Select any card to view full details, or remove it
                from your favorites.
              </p>
            </div>
            <Link to="/" className="btn-editorial-ghost">
              Browse Listings
            </Link>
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
            <span className="mono-caption">LOADING FAVORITES…</span>
          </div>
        ) : listings.length === 0 ? (
          <div className="empty-box">
            <span className="eyebrow">NO SAVED LISTINGS</span>
            <h2>Your favorites list is empty</h2>
            <p>Save listings from the home directory to revisit and compare them here.</p>
            <Link to="/" className="btn-editorial-primary">
              Browse Listings
            </Link>
          </div>
        ) : (
          <>
            <div className="listings-meta-bar">
              <span className="mono-caption">
                {totalElements} FAVORITE{totalElements === 1 ? '' : 'S'} · PAGE {page + 1} OF{' '}
                {Math.max(totalPages, 1)}
              </span>
            </div>

            <div className="listings-grid">
              {listings.map(item => (
                <ListingCard
                  key={item.id}
                  item={item}
                  isFavorited={true}
                  favoriteBusy={busyId === item.id}
                  onSelect={id => void openDetails(id)}
                  onToggleFavorite={id => void handleRemoveFavorite(id)}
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
          loading={loadingDetails}
          details={details}
          isFavorited={true}
          favoriteBusy={details !== null && busyId === details.id}
          onToggleFavorite={id => void handleRemoveFavorite(id)}
          onRatingUpdated={handleRatingUpdated}
          onClose={() => setDetails(null)}
        />
      </main>
    </div>
  )
}
