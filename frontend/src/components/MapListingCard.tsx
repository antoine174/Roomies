import { Heart, MapPin } from 'lucide-react'
import { Link } from 'react-router-dom'
import type { MapListingDto } from '../types/listing'
import ListingRatingBadge from './ListingRatingBadge'
import ReportAction from './ReportAction'

interface MapListingCardProps {
  listing: MapListingDto
  isHovered: boolean
  isSelected: boolean
  isFavorite: boolean
  cardRef?: (el: HTMLElement | null) => void
  onHover: (id: number | null) => void
  onSelect: (listing: MapListingDto) => void
  onViewDetails: (id: number) => void
  onToggleFavorite: (id: number) => void
}

export default function MapListingCard({
  listing,
  isHovered,
  isSelected,
  isFavorite,
  cardRef,
  onHover,
  onSelect,
  onViewDetails,
  onToggleFavorite,
}: MapListingCardProps) {
  const locationText =
    [listing.areaName, listing.governateName].filter(Boolean).join(' · ') ||
    listing.addressDetails ||
    'Egypt'

  return (
    <article
      ref={cardRef}
      className={`map-list-card ${isSelected ? 'is-selected' : ''} ${isHovered ? 'is-hovered' : ''}`}
      onMouseEnter={() => onHover(listing.id)}
      onMouseLeave={() => onHover(null)}
      onClick={() => onSelect(listing)}
    >
      <div className="map-list-thumb">
        {listing.coverUrl ? (
          <img
            src={listing.coverUrl}
            alt={listing.title}
            className="map-list-img"
            onError={e => {
              ;(e.target as HTMLImageElement).style.display = 'none'
            }}
          />
        ) : (
          <div className="map-list-placeholder" aria-hidden="true">
            <MapPin size={18} />
          </div>
        )}
        <button
          type="button"
          className={`map-fav-btn ${isFavorite ? 'is-active' : ''}`}
          aria-label={isFavorite ? 'Remove favorite' : 'Save favorite'}
          onClick={e => {
            e.stopPropagation()
            onToggleFavorite(listing.id)
          }}
        >
          <Heart size={14} fill={isFavorite ? 'currentColor' : 'none'} />
        </button>
      </div>

      <div className="map-list-body">
        <div className="map-list-top">
          <span className="eyebrow">{locationText}</span>
          <span className={`cat-pill ${listing.available ? 'cat-sage' : 'cat-terracotta'}`}>
            {listing.available ? `${listing.availableSpots} spots` : 'Full'}
          </span>
        </div>

        <h3 className="map-list-title">{listing.title}</h3>
        <ListingRatingBadge
          averageRating={listing.averageRating}
          ratingCount={listing.ratingCount}
          size="sm"
        />

        <div className="map-list-foot">
          <div className="listing-price">
            <strong>{Number(listing.price).toLocaleString()} EGP</strong>
            <span className="mono-caption">/ mo</span>
          </div>
          {listing.distanceKm !== null && (
            <span className="mono-caption">{listing.distanceKm} km</span>
          )}
          <button
            type="button"
            className="btn-editorial-ghost btn-sm"
            onClick={e => {
              e.stopPropagation()
              onViewDetails(listing.id)
            }}
          >
            Details
          </button>
        </div>
        <div className="map-list-report-actions" onClick={event => event.stopPropagation()}>
          <Link to={`/profile/${listing.listerId}`} className="listing-profile-link">
            Lister profile
          </Link>
          <ReportAction
            targetType="LISTING"
            targetId={listing.id}
            targetOwnerId={listing.listerId}
            targetLabel={listing.title}
          />
        </div>
      </div>
    </article>
  )
}
