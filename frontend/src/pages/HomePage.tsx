import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import ListingCard from '../components/ListingCard'
import ListingDetailsPanel from '../components/ListingDetailsPanel'
import { useAuth } from '../context/AuthContext'
import { getListingDetails, getListings } from '../api/listingApi'
import { deleteFavorite, getFavoriteIds, saveFavorite } from '../api/favoriteApi'
import type { ListingCardDto, ListingDetailsDto, PageResponse } from '../types/listing'

const PAGE_SIZE = 12

export default function HomePage() {
  const { user } = useAuth()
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
    } catch {
      setDetails(null)
      setDetailsError("Can't open a post")
    } finally {
      setLoadingDetails(false)
    }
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
          isFavorited={details !== null && favoriteIds.has(details.id)}
          favoriteBusy={details !== null && busyFavoriteId === details.id}
          onToggleFavorite={id => void toggleFavorite(id)}
          onClose={() => setDetails(null)}
        />
      </main>
    </div>
  )
}
