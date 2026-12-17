import { useEffect, useState } from 'react'
import Navbar from '../components/Navbar'
import {
  approveListing,
  declineListing,
  getAdminListingDetails,
  getAdminListings,
} from '../api/adminApi'
import type {
  AdminListingDto,
  GenderRestriction,
  ListingDetailsDto,
  ListingStatus,
  ListingType,
  PageResponse,
} from '../types/listing'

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

function formatType(type: ListingType): string {
  switch (type) {
    case 'SHARED_ROOM':
      return 'Shared Room'
    case 'PRIVATE_ROOM':
      return 'Private Room'
    case 'APARTMENT':
      return 'Apartment'
  }
}

function formatGender(g: GenderRestriction): string {
  switch (g) {
    case 'FEMALE':
      return 'Female Only'
    case 'MALE':
      return 'Male Only'
    case 'ANY':
      return 'Any Gender'
  }
}

export default function AdminListingsPage() {
  const [status, setStatus] = useState<ListingStatus | null>(null)
  const [page, setPage] = useState(0)
  const [reloadKey, setReloadKey] = useState(0)
  const [pageData, setPageData] = useState<PageResponse<AdminListingDto> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [selected, setSelected] = useState<AdminListingDto | null>(null)
  const [details, setDetails] = useState<ListingDetailsDto | null>(null)
  const [loadingDetails, setLoadingDetails] = useState(false)
  const [acting, setActing] = useState(false)
  const [actionError, setActionError] = useState('')

  useEffect(() => {
    let active = true
    let clamped = false
    getAdminListings(status, page, PAGE_SIZE)
      .then(data => {
        if (!active) return
        if (data.content.length === 0 && page > 0) {
          clamped = true
          setPage(Math.max(0, data.totalPages - 1))
          return
        }
        setPageData(data)
        setError('')
      })
      .catch(err => {
        if (!active) return
        setError(err instanceof Error ? err.message : 'Failed to load listings')
      })
      .finally(() => {
          if (active && !clamped) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [status, page, reloadKey])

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

  async function openListing(item: AdminListingDto) {
    setSelected(item)
    setDetails(null)
    setActionError('')
    setLoadingDetails(true)
    try {
      setDetails(await getAdminListingDetails(item.id))
    } catch {
      setActionError("Can't open this listing.")
    } finally {
      setLoadingDetails(false)
    }
  }

  function closePanel() {
    setSelected(null)
    setDetails(null)
    setActionError('')
  }

  async function decide(kind: 'approve' | 'decline') {
    if (!selected) return
    if (kind === 'decline') {
      const message =
        selected.status === 'APPROVED'
          ? 'Take down this listing? It will no longer be visible to seekers.'
          : 'Decline this listing?'
      if (!window.confirm(message)) return
    }
    setActing(true)
    setActionError('')
    try {
      if (kind === 'approve') await approveListing(selected.id)
      else await declineListing(selected.id)
      closePanel()
      setLoading(true)
      setReloadKey(k => k + 1)
    } catch (err) {
      const code = (err as { status?: number }).status
      setActionError(
        code === 409
          ? 'This listing has already been reviewed.'
          : code === 404
            ? 'Listing not found.'
            : 'Action failed. Please try again.'
      )
    } finally {
      setActing(false)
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

        {/* Details + moderation panel */}
        {selected && (
          <section className="details-panel" aria-live="polite">
            <div className="details-panel-head">
              <div>
                <span className="eyebrow">
                  #{selected.id} · LISTER ID {selected.listerId}
                </span>
                <h2 className="details-title">{selected.title}</h2>
                {details?.addressDetails && (
                  <p className="details-address">{details.addressDetails}</p>
                )}
              </div>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <span className={statusClass(selected.status)}>{selected.status}</span>
                <button type="button" className="btn-editorial-ghost btn-sm" onClick={closePanel}>
                  Close ×
                </button>
              </div>
            </div>

            {actionError && (
              <div className="editorial-alert is-error" role="alert">
                {actionError}
              </div>
            )}

            {loadingDetails && <div className="mono-caption">LOADING LISTING DETAILS…</div>}

            {details && (
              <>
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
                    <span className="mono-caption">LOCATION</span>
                    <strong>
                      {[details.areaName, details.governateName].filter(Boolean).join(' · ') || '—'}
                    </strong>
                  </div>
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
              </>
            )}

            {selected.status === 'PENDING' ? (
              <div style={{ display: 'flex', gap: 8, marginTop: 16 }}>
                <button
                  type="button"
                  className="btn-editorial-primary btn-sm"
                  disabled={acting || loadingDetails}
                  onClick={() => void decide('approve')}
                >
                  {acting ? 'Working…' : 'Approve'}
                </button>
                <button
                  type="button"
                  className="btn-editorial-ghost btn-sm"
                  disabled={acting || loadingDetails}
                  onClick={() => void decide('decline')}
                >
                  Decline
                </button>
              </div>
            ) : selected.status === 'APPROVED' ? (
              <div style={{ display: 'flex', gap: 8, marginTop: 16 }}>
                <button
                  type="button"
                  className="btn-editorial-ghost btn-sm"
                  disabled={acting || loadingDetails}
                  onClick={() => void decide('decline')}
                >
                  {acting ? 'Working…' : 'Take down listing'}
                </button>
              </div>
            ) : (
              <div style={{ display: 'flex', gap: 8, marginTop: 16 }}>
                <button
                  type="button"
                  className="btn-editorial-primary btn-sm"
                  disabled={acting || loadingDetails}
                  onClick={() => void decide('approve')}
                >
                  {acting ? 'Working…' : 'Re-approve'}
                </button>
              </div>
            )}
          </section>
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
                <article
                  key={item.id}
                  className="listing-card"
                  onClick={() => void openListing(item)}
                  tabIndex={0}
                  onKeyDown={e => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault()
                      void openListing(item)
                    }
                  }}
                >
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