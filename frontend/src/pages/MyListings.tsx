import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import { useAuth } from '../context/AuthContext'
import { getMyListings } from '../api/listingApi'
import type { ListingStatus, MyListing, PageResponse } from '../types/listing'
import './MyListings.css'

type Tab = 'ALL' | ListingStatus

const TABS: Tab[] = ['ALL', 'APPROVED', 'PENDING', 'DECLINED']
const PAGE_SIZE = 12

const formatLabel = (value: string) =>
  value.charAt(0) + value.slice(1).toLowerCase().replace('_', ' ')

export default function MyListingsPage() {
  const { user } = useAuth()

  const [tab, setTab] = useState<Tab>('ALL')
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<MyListing> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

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

  const listings = data?.content ?? []
  const totalPages = Math.max(data?.totalPages ?? 0, 1)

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
            <Link to="/upload-listing" className="btn-editorial-primary btn-sm">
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

        {loading ? (
          <section className="surface-card ml-state">Loading…</section>
        ) : listings.length === 0 && !error ? (
          <section className="surface-card ml-state">
            No listings here yet. <Link to="/upload-listing">Upload one</Link>
          </section>
        ) : (
          <div className="ml-grid">
            {listings.map(l => (
              <Link key={l.id} to={`/listings/${l.id}`} className="surface-card ml-card">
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
              </Link>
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
      </main>
    </div>
  )
}