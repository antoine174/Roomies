import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { Star } from 'lucide-react'
import { getListingRatingSummary, getMyListingRating, rateListing } from '../api/ratingApi'
import { useAuth } from '../context/AuthContext'
import type { ListingRatingSummaryDto } from '../types/rating'
import ListingRatingBadge from './ListingRatingBadge'

export interface UserRatingUpdate {
  listingId: number
  userId: number
  score: number
}

interface ListingRatingSectionProps {
  listingId: number
  initialAverageRating?: number | null
  initialRatingCount?: number
  onRatingUpdated?: (summary: ListingRatingSummaryDto) => void
  onUserRatingChange?: (update: UserRatingUpdate) => void
}

function extractRatingError(err: unknown, fallback: string): string {
  const status = (err as { status?: number })?.status
  if (status === 403) {
    return 'Only seekers who have rented this listing can rate it.'
  }
  if (err instanceof Error && err.message) {
    try {
      const parsed = JSON.parse(err.message) as { message?: string }
      if (parsed.message) return parsed.message
    } catch {
      // plain text error body
    }
  }
  return fallback
}

const STAR_VALUES = [1, 2, 3, 4, 5] as const

export default function ListingRatingSection({
  listingId,
  initialAverageRating = null,
  initialRatingCount = 0,
  onRatingUpdated,
  onUserRatingChange,
}: ListingRatingSectionProps) {
  const { user } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [loadedSummary, setLoadedSummary] = useState<ListingRatingSummaryDto | null>(null)
  const [eligibility, setEligibility] = useState<{
    listingId: number
    userId: number | null
    canRate: boolean
    userRating: number | null
  } | null>(null)
  const [hoveredStar, setHoveredStar] = useState<number | null>(null)
  const [ratingBusy, setRatingBusy] = useState(false)
  const [ratingNotice, setRatingNotice] = useState<{
    listingId: number
    type: 'success' | 'error'
    text: string
  } | null>(null)

  useEffect(() => {
    let active = true
    getListingRatingSummary(listingId)
      .then(data => {
        if (active) setLoadedSummary(data)
      })
      .catch(() => {
        /* keep initial summary from listing details */
      })

    return () => {
      active = false
    }
  }, [listingId])

  useEffect(() => {
    if (!user) return
    let active = true
    getMyListingRating(listingId)
      .then(data => {
        if (active) {
          setEligibility({
            listingId,
            userId: user.id,
            canRate: data.canRate,
            userRating: data.userRating,
          })
        }
      })
      .catch(() => {
        if (active) {
          setEligibility({
            listingId,
            userId: user.id,
            canRate: false,
            userRating: null,
          })
        }
      })
    return () => {
      active = false
    }
  }, [listingId, user])

  const summary: ListingRatingSummaryDto =
    loadedSummary?.listingId === listingId
      ? loadedSummary
      : {
          listingId,
          averageRating: initialAverageRating,
          ratingCount: initialRatingCount,
        }
  const activeRatingNotice =
    ratingNotice?.listingId === listingId ? ratingNotice : null
  const currentUserId = user?.id ?? null
  const eligibilityReady =
    !user || (eligibility?.listingId === listingId && eligibility.userId === currentUserId)
  const canRate = Boolean(user && eligibilityReady && eligibility?.canRate)
  const userRating =
    user && eligibilityReady ? (eligibility?.userRating ?? null) : null
  const displayScore = hoveredStar ?? userRating ?? 0

  async function handleSelectRating(score: number) {
    if (!user) {
      navigate('/login', {
        state: { from: `${location.pathname}${location.search}${location.hash}` },
      })
      return
    }
    setRatingBusy(true)
    setRatingNotice(null)
    try {
      const updated = await rateListing(listingId, { score })
      const nextSummary: ListingRatingSummaryDto = {
        listingId: updated.listingId,
        averageRating: updated.averageRating,
        ratingCount: updated.ratingCount,
      }
      setLoadedSummary(nextSummary)
      setEligibility({
        listingId,
        userId: user.id,
        canRate: true,
        userRating: updated.userRating,
      })
      setRatingNotice({
        listingId,
        type: 'success',
        text: `Saved your rating: ${updated.userRating} / 5.`,
      })
      onRatingUpdated?.(nextSummary)
      onUserRatingChange?.({
        listingId: updated.listingId,
        userId: user.id,
        score: updated.userRating,
      })
    } catch (err) {
      setRatingNotice({
        listingId,
        type: 'error',
        text: extractRatingError(err, 'Your rating could not be saved. Please try again.'),
      })
    } finally {
      setRatingBusy(false)
    }
  }

  return (
    <section className="listing-rating-section" aria-labelledby={`ratings-title-${listingId}`}>
      <div className="listing-rating-heading">
        <div>
          <span className="eyebrow">RENTER RATING</span>
          <h3 id={`ratings-title-${listingId}`}>Rating</h3>
        </div>
        <ListingRatingBadge
          averageRating={summary.averageRating}
          ratingCount={summary.ratingCount}
          showEmpty
          size="md"
        />
      </div>

      {!user ? (
        <button
          type="button"
          className="btn-editorial-ghost btn-sm"
          onClick={() =>
            navigate('/login', {
              state: { from: `${location.pathname}${location.search}${location.hash}` },
            })
          }
        >
          Sign in to rate this listing
        </button>
      ) : !eligibilityReady ? (
        <p className="mono-caption" aria-live="polite">CHECKING BOOKING ELIGIBILITY…</p>
      ) : canRate ? (
        <div className="listing-rating-widget">
          <div className="listing-rating-widget-head">
            <span className="listing-rating-label">
              {userRating ? 'Your rating' : 'Rate this property'}
            </span>
            {userRating && (
              <span className="mono-caption">
                {userRating} / 5 · Click a star to update
              </span>
            )}
          </div>
          <div
            className="listing-star-picker"
            role="radiogroup"
            aria-label="Rate this listing out of 5 stars"
            onMouseLeave={() => setHoveredStar(null)}
          >
            {STAR_VALUES.map(value => {
              const active = value <= displayScore
              return (
                <button
                  key={value}
                  type="button"
                  role="radio"
                  aria-checked={userRating === value}
                  aria-label={`${value} out of 5 ${value === 1 ? 'star' : 'stars'}`}
                  className={`listing-star-btn ${active ? 'is-filled' : ''}`}
                  disabled={ratingBusy}
                  onMouseEnter={() => setHoveredStar(value)}
                  onFocus={() => setHoveredStar(value)}
                  onBlur={() => setHoveredStar(null)}
                  onClick={() => void handleSelectRating(value)}
                >
                  <Star
                    size={22}
                    fill={active ? 'currentColor' : 'none'}
                    aria-hidden="true"
                  />
                </button>
              )
            })}
            <span className="listing-star-value mono-caption">
              {displayScore > 0 ? `${displayScore} / 5` : 'Select 1–5'}
            </span>
          </div>
          {activeRatingNotice && (
            <p
              className={
                activeRatingNotice.type === 'success'
                  ? 'listing-rating-success'
                  : 'listing-rating-error'
              }
              role={activeRatingNotice.type === 'error' ? 'alert' : 'status'}
            >
              {activeRatingNotice.text}
            </p>
          )}
        </div>
      ) : (
        <p className="listing-rating-note">
          Only seekers with an accepted booking for this property can rate it.
        </p>
      )}
    </section>
  )
}
