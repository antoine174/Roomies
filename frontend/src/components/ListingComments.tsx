import { useEffect, useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { addListingComment, getListingComments } from '../api/commentApi'
import { useAuth } from '../context/AuthContext'
import type { CommentDto } from '../types/comment'
import ReportAction from './ReportAction'

interface ListingCommentsProps {
  listingId: number
}

export default function ListingComments({ listingId }: ListingCommentsProps) {
  const { user } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [loadedComments, setLoadedComments] = useState<{
    listingId: number
    comments: CommentDto[]
    error: string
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
    } catch {
      setFeedback('Your comment could not be posted. Please try again.')
    } finally {
      setSubmitting(false)
    }
  }

  const loading = loadedComments?.listingId !== listingId
  const comments = loadedComments?.listingId === listingId ? loadedComments.comments : []
  const error =
    feedback || (loadedComments?.listingId === listingId ? loadedComments.error : '')

  return (
    <section className="listing-comments" aria-labelledby={`comments-title-${listingId}`}>
      <div className="listing-comments-heading">
        <div>
          <span className="eyebrow">COMMUNITY</span>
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
        <p className="listing-comments-empty">No comments yet.</p>
      ) : (
        <div className="listing-comment-list">
          {comments.map(comment => {
            const timestamp = new Date(comment.createdAt)
            return (
              <article className="listing-comment" key={comment.id}>
                <div className="listing-comment-main">
                  <Link
                    to={`/profile/${comment.userId}`}
                    className="listing-comment-author"
                  >
                    {comment.username}
                  </Link>
                  {Number.isNaN(timestamp.getTime()) ? null : (
                    <time className="mono-caption" dateTime={comment.createdAt}>
                      {timestamp.toLocaleString()}
                    </time>
                  )}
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

      {user ? (
        <form className="listing-comment-form" onSubmit={handleSubmit}>
          <label htmlFor={`comment-content-${listingId}`}>Add a comment</label>
          <textarea
            id={`comment-content-${listingId}`}
            value={content}
            maxLength={2000}
            rows={3}
            onChange={event => setContent(event.target.value)}
            placeholder="Share a helpful question or detail."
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
      )}
    </section>
  )
}
