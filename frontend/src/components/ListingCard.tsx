import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import type { ListingCardDto } from '../types/listing'
import ListingRatingBadge from './ListingRatingBadge'
import ReportAction from './ReportAction'
import { formatGender, formatType } from '../utils/listingFormat'

interface ListingCardProps {
  item: ListingCardDto
  isFavorited: boolean
  favoriteBusy?: boolean
  onSelect: (id: number) => void
  onToggleFavorite: (id: number) => void
  footer?: ReactNode
}

export default function ListingCard({
  item,
  isFavorited,
  favoriteBusy = false,
  onSelect,
  onToggleFavorite,
  footer,
}: ListingCardProps) {
  const favoriteLabel = isFavorited ? 'Remove from favorites' : 'Save to favorites'

  return (
    <article
      className="listing-card"
      onClick={() => onSelect(item.id)}
      tabIndex={0}
      onKeyDown={e => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault()
          onSelect(item.id)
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
          <div className="listing-visual-actions">
            <span className={`cat-pill ${item.available ? 'cat-sage' : 'cat-terracotta'}`}>
              {item.available ? `${item.availableSpots} / ${item.capacity} spots` : 'Full'}
            </span>
            <button
              type="button"
              className={`fav-icon-btn ${isFavorited ? 'is-favorited' : ''}`}
              aria-label={favoriteLabel}
              aria-pressed={isFavorited}
              title={favoriteLabel}
              disabled={favoriteBusy}
              onClick={e => {
                e.stopPropagation()
                onToggleFavorite(item.id)
              }}
              onKeyDown={e => {
                e.stopPropagation()
              }}
            >
              <svg viewBox="0 0 24 24" aria-hidden="true" className="fav-heart-svg">
                <path d="M12 20.5s-7.5-4.7-9.6-9.1C.8 8 2.4 4.5 6 4.5c2 0 3.7 1.1 4.6 2.6.5.8 2.3.8 2.8 0 .9-1.5 2.6-2.6 4.6-2.6 3.6 0 5.2 3.5 3.6 6.9-2.1 4.4-9.6 9.1-9.6 9.1z" />
              </svg>
            </button>
          </div>
        </div>
      </div>

      <div className="listing-card-body">
        <div className="listing-loc-line">
          <span className="eyebrow">
            {[item.areaName, item.governateName].filter(Boolean).join(' · ') || 'Location'}
          </span>
          <span className="mono-caption">{formatType(item.type)}</span>
        </div>

        <h2 className="listing-card-title">{item.title}</h2>

        <div className="listing-card-meta">
          <ListingRatingBadge
            averageRating={item.averageRating}
            ratingCount={item.ratingCount}
            size="sm"
          />
          {item.beds !== null && <span className="mono-caption">{item.beds} beds</span>}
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

        {footer}

        <div
          className="listing-card-social-actions"
          onClick={event => event.stopPropagation()}
          onKeyDown={event => event.stopPropagation()}
        >
          <Link to={`/profile/${item.listerId}`} className="listing-profile-link">
            Lister profile →
          </Link>
          <ReportAction
            targetType="LISTING"
            targetId={item.id}
            targetOwnerId={item.listerId}
            targetLabel={item.title}
          />
        </div>
      </div>
    </article>
  )
}
