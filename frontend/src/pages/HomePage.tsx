import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import { useAuth } from '../context/AuthContext'
import { getListingDetails, getListings } from '../api/listingApi'
import type {
  GenderRestriction,
  ListingCardDto,
  ListingDetailsDto,
  ListingType,
  PageResponse,
} from '../types/listing'

const PAGE_SIZE = 12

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

export default function HomePage() {
  const { user } = useAuth()
  const canUpload = user?.role === 'LISTER'
  const [page, setPage] = useState(0)
  const [pageData, setPageData] = useState<PageResponse<ListingCardDto> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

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
                <article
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
                      <span
                        className="mono-tag listing-index-tag"
                        style={{ marginLeft: 'auto', color: item.available ? 'var(--sage)' : 'var(--accent)' }}
                      >
                        {item.available
                          ? `${item.availableSpots} / ${item.capacity} available`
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

        {/* Listing Details Panel (GET /listings/{id}) */}
        {(loadingDetails || details) && (
          <section className="details-panel" aria-live="polite">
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
                      onClick={() => setDetails(null)}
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
                      <span className="mono-caption">AVAILABLE / CAPACITY</span>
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
                </>
              )
            )}
          </section>
        )}
      </main>
    </div>
  )
}
