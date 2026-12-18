import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getMyListings } from '../api/listingApi'
import type { ListingStatus, MyListing, PageResponse } from '../types/listing'
import './MyListings.css'

type Tab = 'ALL' | ListingStatus

const TABS: Tab[] = ['ALL', 'APPROVED', 'PENDING', 'DECLINED']
const PAGE_SIZE = 12

const formatLabel = (value: string) =>
  value.charAt(0) + value.slice(1).toLowerCase().replace('_', ' ')

export default function MyListings() {
  const [tab, setTab] = useState<Tab>('ALL')
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<MyListing> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    setError(null)

    getMyListings(page, PAGE_SIZE, tab === 'ALL' ? undefined : tab)
      .then((res) => {
        if (!cancelled) setData(res)
      })
      .catch((err: Error & { status?: number }) => {
        if (!cancelled) setError(`Couldn't load your listings (${err.status ?? 'network'})`)
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    // Ignore stale responses when the tab or page changes quickly
    return () => {
      cancelled = true
    }
  }, [tab, page])

  const listings = data?.content ?? []
  const totalPages = Math.max(data?.totalPages ?? 0, 1)

  return (
    <main className="my-listings">
        <section className="ml-panel">
            <p className="eyebrow">LISTER DASHBOARD // MY LISTINGS</p>
            <h1>My Listings</h1>
            <p className="subtitle">
            Manage the places you've listed and track their review status.
            </p>
            <div className="tabs">{/* the same TABS.map buttons */}</div>
        </section>

        {error && <p className="ml-error">{error}</p>}

      <div className="tabs">
        {TABS.map((t) => (
          <button
            key={t}
            type="button"
            className={t === tab ? 'active' : ''}
            onClick={() => {
              setTab(t)
              setPage(0)
            }}
          >
            {formatLabel(t)}
          </button>
        ))}
      </div>

      {error && <p className="error">{error}</p>}

      {loading ? (
        <p className="state">Loading…</p>
      ) : listings.length === 0 && !error ? (
        <p className="state">
          No listings here yet. <Link to="/upload-listing">Upload one</Link>
        </p>
      ) : (
        <div className="grid">
          {listings.map((l) => (
            <Link key={l.id} to={`/listings/${l.id}`} className="card">
              <div className="card__media">
                {l.coverUrl ? (
                  <img src={l.coverUrl} alt={l.title} loading="lazy" />
                ) : (
                  <div className="card__placeholder">No photo</div>
                )}
                <span className={`badge ${l.status.toLowerCase()}`}>
                  {l.status}
                </span>
              </div>

              <div className="card__body">
                <h3>{l.title}</h3>
                <p className="muted">
                  {l.areaName ?? 'Unknown area'} · {formatLabel(l.type)}
                </p>
                <p>
                  <strong>{l.price} EGP</strong> · {l.availableSpots}/
                  {l.capacity} spots
                </p>
                {l.countFlags > 0 && (
                  <p className="flags">
                    ⚑ {l.countFlags} report{l.countFlags > 1 ? 's' : ''}
                  </p>
                )}
              </div>
            </Link>
          ))}
        </div>
      )}

      <div className="pager">
        <button
          type="button"
          disabled={page === 0 || loading}
          onClick={() => setPage((p) => p - 1)}
        >
          Prev
        </button>
        <span>
          {page + 1} / {totalPages}
        </span>
        <button
          type="button"
          disabled={page + 1 >= totalPages || loading}
          onClick={() => setPage((p) => p + 1)}
        >
          Next
        </button>
      </div>
    </main>
  )
}