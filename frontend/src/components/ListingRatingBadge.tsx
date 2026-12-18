import { Star } from 'lucide-react'

interface ListingRatingBadgeProps {
  averageRating: number | null
  ratingCount: number
  showEmpty?: boolean
  size?: 'sm' | 'md'
}

export default function ListingRatingBadge({
  averageRating,
  ratingCount,
  showEmpty = false,
  size = 'sm',
}: ListingRatingBadgeProps) {
  if (!ratingCount || averageRating === null) {
    if (!showEmpty) return null
    return (
      <span className={`listing-rating-badge is-empty is-${size}`}>
        <Star size={size === 'sm' ? 12 : 14} aria-hidden="true" />
        <span>No ratings</span>
      </span>
    )
  }

  return (
    <span
      className={`listing-rating-badge is-${size}`}
      aria-label={`Rated ${averageRating.toFixed(1)} out of 5 from ${ratingCount} ${ratingCount === 1 ? 'rating' : 'ratings'}`}
    >
      <Star size={size === 'sm' ? 12 : 14} fill="currentColor" aria-hidden="true" />
      <strong>{averageRating.toFixed(1)}</strong>
      <span className="listing-rating-count">({ratingCount})</span>
    </span>
  )
}
