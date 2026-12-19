import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import BookingPanel from '../components/BookingPanel'
import ListingDetailsPanel from '../components/ListingDetailsPanel'
import { useAuth } from '../context/AuthContext'
import { getMyListingDetails, getMyListings } from '../api/listingApi'
import type { ListingDetailsDto, ListingStatus, MyListing, PageResponse } from '../types/listing'
import './MyListings.css'

type Tab = 'ALL' | ListingStatus

const TABS: Tab[] = ['ALL', 'APPROVED', 'PENDING', 'DECLINED']
const PAGE_SIZE = 12

const formatLabel = (value: string) =>
  value.charAt(0) + value.slice(1).toLowerCase().replace('_', ' ')

export default function MyListingsPage() {
  const { user } = useAuth()
  const detailsPanelRef = useRef<HTMLElement | null>(null)

  const [tab, setTab] = useState<Tab>('ALL')
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<MyListing> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [selectedStatus, setSelectedStatus] = useState<ListingStatus | null>(null)
  const [details, setDetails] = useState<ListingDetailsDto | null>(null)
  const [loadingDetails, setLoadingDetails] = useState(false)
  const [detailsError, setDetailsError] = useState('')

  useEffect(() => {
    if (!user) return // wait until auth is ready

    let cancelled = false
    setLoading(true)
    setError(null)

    getMyListings(page, PAGE_SIZE, tab === 'ALL' ? undefined : tab)
      .then(res => {
        if (!cancelled) setData(res)
      })
      .catch((err: Error & { status?: number }) => {
        if (!cancelled) {
          setError(`Couldn't load your listings (${err.status ?? 'network error'})`)
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [user, tab, page])

  async function openDetails(item: MyListing) {
    setSelectedStatus(item.status)
    setLoadingDetails(true)
    setDetailsError('')
    try {
      const dto = await getMyListingDetails(item.id)
      setDetails(dto)
      requestAnimationFrame(() => {
        detailsPanelRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
      })
    } catch {
      setDetails(null)
      setSelectedStatus(null)
      setDetailsError("Couldn't load listing details.")
    } finally {
      setLoadingDetails(false)
    }
  }

  function closeDetails() {
    setDetails(null)
    setSelectedStatus(null)
    setDetailsError('')
  }

  function handleSpotsUpdated(listingId: number, nextAvailableSpots: number) {
    setDetails(prev =>
      prev && prev.id === listingId
        ? { ...prev, availableSpots: nextAvailableSpots, available: nextAvailableSpots > 0 }
        : prev
    )
    setData(prev =>
      prev
        ? {
            ...prev,
            content: prev.content.map(card =>
              card.id === listingId
                ? { ...card, availableSpots: nextAvailableSpots }
                : card
            ),
          }
        : prev
    )
  }

  const listings = data?.content ?? []
  const totalPages = Math.max(data?.totalPages ?? 0, 1)
  const isApprovedDetails = selectedStatus === 'APPROVED'

  return (
    <div className="page-shell">
      <Navbar />

      <main className="page-container">
        <section className="page-header-card">
          <div className="page-header-row">
            <div>
              <span className="eyebrow">LISTER DASHBOARD // MY LISTINGS</span>
              <h1 className="page-title">My Listings</h1>
              <p className="page-subtitle">
                Manage the places you&apos;ve listed and track their review status.
              </p>
            </div>
            <Link to="/upload" className="btn-editorial-primary btn-sm">
              + Upload Listing
            </Link>
          </div>

          <div className="ml-tabs">
            {TABS.map(t => (
              <button
                key={t}
                type="button"
                className={`ml-tab ${t === tab ? 'is-active' : ''}`}
                onClick={() => {
                  setTab(t)
                  setPage(0)
                }}
              >
                {formatLabel(t)}
              </button>
            ))}
          </div>
        </section>

        {error && (
          <div className="editorial-alert is-error" role="status">
            {error}
          </div>
        )}

        {detailsError && (
          <div className="editorial-alert is-error" role="alert">
            {detailsError}
          </div>
        )}

        {loading ? (
          <section className="surface-card ml-state">Loading…</section>
        ) : listings.length === 0 && !error ? (
          <section className="surface-card ml-state">
            No listings here yet. <Link to="/upload">Upload one</Link>
          </section>
        ) : (
          <div className="ml-grid">
            {listings.map(l => (
              <article
                key={l.id}
                role="button"
                tabIndex={0}
                className="surface-card ml-card"
                style={{ cursor: 'pointer' }}
                onClick={() => void openDetails(l)}
                onKeyDown={e => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault()
                    void openDetails(l)
                  }
                }}
              >
                <div className="ml-card-media">
                  {l.coverUrl ? (
                    <img src={l.coverUrl} alt={l.title} loading="lazy" />
                  ) : (
                    <div className="ml-card-empty mono-caption">NO PHOTO</div>
                  )}
                  <span className={`ml-badge is-${l.status.toLowerCase()}`}>{l.status}</span>
                </div>

                <div className="ml-card-body">
                  <h3 className="section-title">{l.title}</h3>
                  <p className="mono-caption">
                    {l.areaName ?? 'Unknown area'} · {formatLabel(l.type)}
                  </p>
                  <p>
                    <strong>{l.price} EGP</strong> · {l.availableSpots}/{l.capacity} spots
                  </p>
                  {l.countFlags > 0 && (
                    <p className="ml-flags">
                      ⚑ {l.countFlags} report{l.countFlags > 1 ? 's' : ''}
                    </p>
                  )}
                </div>
              </article>
            ))}
          </div>
        )}

        {totalPages > 1 && (
          <div className="ml-pager">
            <button
              type="button"
              className="btn-editorial-ghost btn-sm"
              disabled={page === 0 || loading}
              onClick={() => setPage(p => p - 1)}
            >
              ← Prev
            </button>
            <span className="mono-caption">
              {page + 1} / {totalPages}
            </span>
            <button
              type="button"
              className="btn-editorial-ghost btn-sm"
              disabled={page + 1 >= totalPages || loading}
              onClick={() => setPage(p => p + 1)}
            >
              Next →
            </button>
          </div>
        )}

        <ListingDetailsPanel
          panelRef={detailsPanelRef}
          loading={loadingDetails}
          details={details}
          showFavoriteAction={false}
          showCommunitySections={isApprovedDetails}
          onClose={closeDetails}
        >
          {details &&
            (isApprovedDetails ? (
              <BookingPanel
                key={details.id}
                listing={details}
                onSpotsUpdated={nextSpots => handleSpotsUpdated(details.id, nextSpots)}
              />
            ) : (
              <div className="editorial-alert" role="status">
                This listing is currently <strong>{selectedStatus}</strong>. Bookings, ratings,
                and comments become available once an admin approves it.
              </div>
            ))}
        </ListingDetailsPanel>
      </main>
    </div>
  )
}