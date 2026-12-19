import { useState, type ReactNode, type RefObject } from 'react'
import type { ListingDetailsDto } from '../types/listing'
import type { ListingRatingSummaryDto } from '../types/rating'
import { Link } from 'react-router-dom'
import ListingComments from './ListingComments'
import ListingRatingBadge from './ListingRatingBadge'
import ListingRatingSection, { type UserRatingUpdate } from './ListingRatingSection'
import ReportAction from './ReportAction'
import { formatGender, formatType } from '../utils/listingFormat'

interface ListingDetailsPanelProps {
  loading: boolean
  details: ListingDetailsDto | null
  isFavorited?: boolean
  favoriteBusy?: boolean
  onToggleFavorite?: (id: number) => void
  onRatingUpdated?: (summary: ListingRatingSummaryDto) => void
  onClose: () => void
  panelRef?: RefObject<HTMLElement | null>
  showFavoriteAction?: boolean
  showCommunitySections?: boolean
  children?: ReactNode
}

export default function ListingDetailsPanel({
  loading,
  details,
  isFavorited = false,
  favoriteBusy = false,
  onToggleFavorite,
  onRatingUpdated,
  onClose,
  panelRef,
  showFavoriteAction = true,
  showCommunitySections = true,
  children,
}: ListingDetailsPanelProps) {
  const [latestUserRating, setLatestUserRating] = useState<UserRatingUpdate | null>(null)

  if (!loading && !details) {
    return null
  }

  return (
    <section ref={panelRef} className="details-panel" aria-live="polite">
      {loading ? (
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
                <div className="details-sub-meta">
                  {details.addressDetails && (
                    <p className="details-address">{details.addressDetails}</p>
                  )}
                  <ListingRatingBadge
                    averageRating={details.averageRating}
                    ratingCount={details.ratingCount}
                    showEmpty
                    size="sm"
                  />
                </div>
              </div>

              <div className="details-head-actions">
                <Link
                  to={`/profile/${details.listerId}`}
                  className="btn-editorial-ghost btn-sm"
                >
                  Lister profile
                </Link>
                <ReportAction
                  targetType="LISTING"
                  targetId={details.id}
                  targetOwnerId={details.listerId}
                  targetLabel={details.title}
                />
                {showFavoriteAction && onToggleFavorite && (
                  <button
                    type="button"
                    className={`btn-editorial-ghost btn-sm fav-detail-btn ${
                      isFavorited ? 'is-favorited' : ''
                    }`}
                    disabled={favoriteBusy}
                    onClick={() => onToggleFavorite(details.id)}
                  >
                    {isFavorited ? 'Saved in Favorites' : 'Save to Favorites'}
                  </button>
                )}
                <button type="button" className="btn-editorial-ghost btn-sm" onClick={onClose}>
                  Close ×
                </button>
              </div>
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

            {children}
            {showCommunitySections && (
              <>
                <ListingRatingSection
                  listingId={details.id}
                  initialAverageRating={details.averageRating}
                  initialRatingCount={details.ratingCount}
                  onRatingUpdated={onRatingUpdated}
                  onUserRatingChange={setLatestUserRating}
                />
                <ListingComments
                  listingId={details.id}
                  latestUserRating={latestUserRating}
                />
              </>
            )}
          </>
        )
      )}
    </section>
  )
}