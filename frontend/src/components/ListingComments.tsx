import { useEffect, useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { Star } from 'lucide-react'
import { addListingComment, getListingComments } from '../api/commentApi'
import { getMyListingRating } from '../api/ratingApi'
import { useAuth } from '../context/AuthContext'
import type { CommentDto } from '../types/comment'
import type { UserRatingUpdate } from './ListingRatingSection'
import ReportAction from './ReportAction'

interface ListingCommentsProps {
  listingId: number
  latestUserRating?: UserRatingUpdate | null
}

function extractCommentError(err: unknown, fallback: string): string {
  const status = (err as { status?: number })?.status
  if (status === 403) {
    return 'Only seekers who have rented this listing can leave a comment.'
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

export default function ListingComments({
  listingId,
  latestUserRating = null,
}: ListingCommentsProps) {
  const { user } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [loadedComments, setLoadedComments] = useState<{
    listingId: number
    comments: CommentDto[]
    error: string
  } | null>(null)
  const [eligibility, setEligibility] = useState<{
    listingId: number
    userId: number | null
    canComment: boolean
  } | null>(null)
  const [feedback, setFeedback] = useState('')
  const [content, setContent] = useState('')
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    let active = true
    getListingComments(listingId)
      .then(data => {
        if (active) setLoadedComments({ listingId, comments: data, error: '' })
      })
      .catch(() => {
        if (active) {
          setLoadedComments({
            listingId,
            comments: [],
            error: 'Comments could not be loaded.',
          })
        }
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
            canComment: data.canRate,
          })
        }
      })
      .catch(() => {
        if (active) {
          setEligibility({
            listingId,
            userId: user.id,
            canComment: false,
          })
        }
      })

    return () => {
      active = false
    }
  }, [listingId, user])

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const trimmed = content.trim()
    if (!trimmed) {
      setFeedback('Write a comment before submitting.')
      return
    }
    if (!user) {
      navigate('/login', {
        state: { from: `${location.pathname}${location.search}${location.hash}` },
      })
      return
    }

    setSubmitting(true)
    setFeedback('')
    try {
      const comment = await addListingComment(listingId, { content: trimmed })
      setLoadedComments(previous =>
        previous?.listingId === listingId
          ? { ...previous, comments: [...previous.comments, comment] }
          : previous
      )
      setContent('')
    } catch (err) {
      setFeedback(
        extractCommentError(err, 'Your comment could not be posted. Please try again.')
      )
    } finally {
      setSubmitting(false)
    }
  }

  const loading = loadedComments?.listingId !== listingId
  const rawComments = loadedComments?.listingId === listingId ? loadedComments.comments : []
  const comments =
    latestUserRating && latestUserRating.listingId === listingId
      ? rawComments.map(comment =>
          comment.userId === latestUserRating.userId
            ? { ...comment, rating: latestUserRating.score }
            : comment
        )
      : rawComments
  const error =
    feedback || (loadedComments?.listingId === listingId ? loadedComments.error : '')
  const currentUserId = user?.id ?? null
  const eligibilityReady =
    !user || (eligibility?.listingId === listingId && eligibility.userId === currentUserId)
  const canComment = Boolean(user && eligibilityReady && eligibility?.canComment)

  return (
    <section className="listing-comments" aria-labelledby={`comments-title-${listingId}`}>
      <div className="listing-comments-heading">
        <div>
          <span className="eyebrow">RENTER COMMENTS</span>
          <h3 id={`comments-title-${listingId}`}>Comments</h3>
        </div>
        <span className="mono-caption">{comments.length}</span>
      </div>

      {error && (
        <p className="listing-comments-error" role="alert">
          {error}
        </p>
      )}

      {loading ? (
        <p className="mono-caption" aria-live="polite">LOADING COMMENTS…</p>
      ) : comments.length === 0 ? (
        <p className="listing-comments-empty">
          No comments from previous renters yet.
        </p>
      ) : (
        <div className="listing-comment-list">
          {comments.map(comment => {
            const timestamp = new Date(comment.createdAt)
            return (
              <article className="listing-comment" key={comment.id}>
                <div className="listing-comment-main">
                  <div className="listing-comment-meta">
                    <Link
                      to={`/profile/${comment.userId}`}
                      className="listing-comment-author"
                    >
                      {comment.username}
                    </Link>
                    {comment.rating != null && (
                      <span
                        className="listing-comment-rating"
                        aria-label={`Rated ${comment.rating} out of 5`}
                      >
                        <Star size={12} fill="currentColor" aria-hidden="true" />
                        <span>{comment.rating}/5</span>
                      </span>
                    )}
                    {Number.isNaN(timestamp.getTime()) ? null : (
                      <time className="mono-caption" dateTime={comment.createdAt}>
                        {timestamp.toLocaleString()}
                      </time>
                    )}
                  </div>
                  <p>{comment.content}</p>
                </div>
                <ReportAction
                  targetType="COMMENT"
                  targetId={comment.id}
                  targetOwnerId={comment.userId}
                  targetLabel={`comment by ${comment.username}`}
                />
              </article>
            )
          })}
        </div>
      )}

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
          Sign in to comment
        </button>
      ) : !eligibilityReady ? (
        <p className="mono-caption" aria-live="polite">CHECKING BOOKING ELIGIBILITY…</p>
      ) : canComment ? (
        <form className="listing-comment-form" onSubmit={handleSubmit}>
          <label htmlFor={`comment-content-${listingId}`}>Add a comment</label>
          <textarea
            id={`comment-content-${listingId}`}
            value={content}
            maxLength={2000}
            rows={3}
            onChange={event => setContent(event.target.value)}
            placeholder="Share your experience staying here to help future seekers."
            disabled={submitting}
          />
          <div className="listing-comment-form-actions">
            <span className="mono-caption">{content.length}/2000</span>
            <button type="submit" className="btn-editorial-ghost btn-sm" disabled={submitting}>
              {submitting ? 'Posting…' : 'Post comment'}
            </button>
          </div>
        </form>
      ) : (
        <p className="listing-comments-note">
          Only seekers with an accepted booking for this property can leave a comment.
        </p>
      )}
    </section>
  )
}
