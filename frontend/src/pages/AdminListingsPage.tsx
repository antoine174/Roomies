import { useEffect, useState } from 'react'
import Navbar from '../components/Navbar'
import { getAdminListings } from '../api/adminApi'
import type { AdminListingDto, ListingStatus, PageResponse } from '../types/listing'

const PAGE_SIZE = 12

const FILTERS: { label: string; value: ListingStatus | null }[] = [
  { label: 'All', value: null },
  { label: 'Pending', value: 'PENDING' },
  { label: 'Approved', value: 'APPROVED' },
  { label: 'Declined', value: 'DECLINED' },
]

function statusClass(status: ListingStatus): string {
  if (status === 'APPROVED') return 'cat-pill cat-sage'
  if (status === 'DECLINED') return 'cat-pill cat-terracotta'
  return 'cat-pill'
}

export default function AdminListingsPage() {
  const [status, setStatus] = useState<ListingStatus | null>(null)
  const [page, setPage] = useState(0)
  const [pageData, setPageData] = useState<PageResponse<AdminListingDto> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    getAdminListings(status, page, PAGE_SIZE)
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
  }, [status, page])

  function changeFilter(next: ListingStatus | null) {
    if (next === status) return
    setLoading(true)
    setPage(0)
    setStatus(next)
  }

  function changePage(next: number) {
    setLoading(true)
    setPage(next)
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
              <span className="eyebrow">ADMIN // MODERATION</span>
              <h1 className="page-title">All Listings</h1>
              <p className="page-subtitle">
                Review every listing on the platform, whatever its status.
              </p>
            </div>
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 16 }}>
            {FILTERS.map(f => (
              <button
                key={f.label}
                type="button"
                className={
                  f.value === status
                    ? 'btn-editorial-primary btn-sm'
                    : 'btn-editorial-ghost btn-sm'
                }
                onClick={() => changeFilter(f.value)}
              >
                {f.label}
              </button>
            ))}
          </div>
        </section>

        {error && (
          <div className="editorial-alert is-error" role="alert">
            {error}
          </div>
        )}

        {loading ? (
          <div className="loading-box" aria-live="polite">
            <div className="editorial-spinner" />
            <span className="mono-caption">LOADING LISTINGS…</span>
          </div>
        ) : listings.length === 0 ? (
          <div className="empty-box">
            <span className="eyebrow">NOTHING HERE</span>
            <h2>No listings found</h2>
            <p>There are no listings with this status.</p>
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
                <article key={item.id} className="listing-card">
                  <div className="listing-card-body">
                    <div className="listing-loc-line">
                      <span className="eyebrow">
                        {[item.areaName, item.governateName].filter(Boolean).join(' · ') ||
                          'Location'}
                      </span>
                      <span className="mono-caption">#{item.id}</span>
                    </div>

                    <h2 className="listing-card-title">{item.title}</h2>

                    <div className="listing-card-meta">
                      <span className="mono-caption">LISTER ID {item.listerId}</span>
                    </div>

                    <div className="listing-card-foot">
                      <div className="listing-price">
                        <strong>{Number(item.price).toLocaleString()} EGP</strong>
                        <span className="mono-caption">/ MO</span>
                      </div>
                      <span className={statusClass(item.status)}>{item.status}</span>
                    </div>
                  </div>
                </article>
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
      </main>
    </div>
  )
}