import { useCallback, useEffect, useState } from 'react'
import {
  CheckCircle2,
  Clock,
  ImageOff,
  Maximize2,
  RefreshCw,
  ShieldCheck,
  X,
  XCircle,
} from 'lucide-react'
import Navbar from '../components/Navbar'
import {
  approveListerVerification,
  getPendingVerifications,
  getVerificationDetail,
  rejectListerVerification,
} from '../api/adminVerificationApi'
import type {
  AdminVerificationDetailDto,
  AdminVerificationSummaryDto,
} from '../types/adminVerification'
import { GESTURE_LABELS } from '../types/verification'

interface LightboxImage {
  src: string
  label: string
  subtitle?: string
}

function formatDate(value: string | null): string {
  if (!value) return 'Recently submitted'
  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return value
  return parsed.toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  })
}

function extractErrorMessage(err: unknown, fallback: string): string {
  if (err instanceof Error && err.message.trim().length > 0) {
    return err.message
  }
  return fallback
}

export default function AdminVerificationPage() {
  const [queue, setQueue] = useState<AdminVerificationSummaryDto[]>([])
  const [loadingQueue, setLoadingQueue] = useState(true)
  const [queueError, setQueueError] = useState<string | null>(null)
  const [reloadNonce, setReloadNonce] = useState(0)

  const [selectedUserId, setSelectedUserId] = useState<number | null>(null)
  const [detail, setDetail] = useState<AdminVerificationDetailDto | null>(null)
  const [loadingDetail, setLoadingDetail] = useState(false)
  const [detailError, setDetailError] = useState<string | null>(null)
  const [detailNonce, setDetailNonce] = useState(0)
  const [failedImages, setFailedImages] = useState<Record<string, boolean>>({})

  const [actionBusy, setActionBusy] = useState<'approve' | 'reject' | null>(null)
  const [notice, setNotice] = useState<{ type: 'success' | 'error'; message: string } | null>(null)

  const [showRejectConfirm, setShowRejectConfirm] = useState(false)
  const [rejectReason, setRejectReason] = useState('')
  const [lightbox, setLightbox] = useState<LightboxImage | null>(null)

  useEffect(() => {
    let active = true
    getPendingVerifications()
      .then(items => {
        if (!active) return
        setQueue(items)
        setQueueError(null)
        setSelectedUserId(prev => {
          if (prev !== null && items.some(item => item.userId === prev)) {
            return prev
          }
          return items.length > 0 ? items[0].userId : null
        })
      })
      .catch(err => {
        if (!active) return
        setQueueError(extractErrorMessage(err, 'Failed to load pending verifications.'))
      })
      .finally(() => {
        if (active) setLoadingQueue(false)
      })
    return () => {
      active = false
    }
  }, [reloadNonce])

  useEffect(() => {
    if (selectedUserId === null) {
      return
    }
    let active = true
    getVerificationDetail(selectedUserId)
      .then(data => {
        if (!active) return
        setDetail(data)
        setDetailError(null)
        setFailedImages({})
      })
      .catch(err => {
        if (!active) return
        setDetail(null)
        setDetailError(extractErrorMessage(err, 'Failed to load verification documents.'))
      })
      .finally(() => {
        if (active) setLoadingDetail(false)
      })
    return () => {
      active = false
    }
  }, [selectedUserId, detailNonce])

  useEffect(() => {
    if (!lightbox) return
    function onKeyDown(e: KeyboardEvent) {
      if (e.key === 'Escape') {
        setLightbox(null)
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [lightbox])

  const handleRefreshQueue = useCallback(() => {
    setLoadingQueue(true)
    setQueueError(null)
    setNotice(null)
    setReloadNonce(n => n + 1)
    if (selectedUserId !== null) {
      setLoadingDetail(true)
      setDetailNonce(n => n + 1)
    }
  }, [selectedUserId])

  const handleRefreshDetail = useCallback(() => {
    if (selectedUserId === null) return
    setLoadingDetail(true)
    setDetailError(null)
    setFailedImages({})
    setDetailNonce(n => n + 1)
  }, [selectedUserId])

  function selectItem(userId: number) {
    if (userId === selectedUserId) return
    setSelectedUserId(userId)
    setDetail(null)
    setDetailError(null)
    setLoadingDetail(true)
    setFailedImages({})
    setShowRejectConfirm(false)
    setRejectReason('')
    setNotice(null)
  }

  function advanceAfterReview(reviewedUserId: number) {
    const remaining = queue.filter(item => item.userId !== reviewedUserId)
    setQueue(remaining)
    setShowRejectConfirm(false)
    setRejectReason('')
    setFailedImages({})
    setLightbox(null)
    if (remaining.length > 0) {
      const nextId = remaining[0].userId
      setSelectedUserId(nextId)
      setDetail(null)
      setDetailError(null)
      setLoadingDetail(true)
    } else {
      setSelectedUserId(null)
      setDetail(null)
      setDetailError(null)
      setLoadingDetail(false)
    }
  }

  async function handleApprove() {
    if (!detail) return
    setActionBusy('approve')
    setNotice(null)
    try {
      const approved = await approveListerVerification(detail.userId)
      setNotice({
        type: 'success',
        message: `${approved.username} has been verified and can now publish listings.`,
      })
      advanceAfterReview(detail.userId)
    } catch (err) {
      setNotice({
        type: 'error',
        message: extractErrorMessage(err, 'Could not approve lister verification.'),
      })
    } finally {
      setActionBusy(null)
    }
  }

  async function handleReject() {
    if (!detail) return
    setActionBusy('reject')
    setNotice(null)
    try {
      const rejected = await rejectListerVerification(detail.userId, rejectReason)
      setNotice({
        type: 'success',
        message: `${rejected.username}'s documents were rejected and cleared for re-upload.`,
      })
      advanceAfterReview(detail.userId)
    } catch (err) {
      setNotice({
        type: 'error',
        message: extractErrorMessage(err, 'Could not reject lister verification.'),
      })
    } finally {
      setActionBusy(null)
    }
  }

  function markImageFailed(key: string) {
    setFailedImages(prev => ({ ...prev, [key]: true }))
  }

  function renderDocumentCard(
    key: string,
    title: string,
    subtitle: string,
    imageUrl: string | null
  ) {
    const failed = Boolean(imageUrl && failedImages[key])

    return (
      <figure className="admin-verify-doc-card" key={key}>
        <figcaption className="admin-verify-doc-meta">
          <span className="admin-verify-doc-title">{title}</span>
          <span className="mono-caption">{subtitle}</span>
        </figcaption>

        {!imageUrl ? (
          <div className="admin-verify-doc-fallback">
            <ImageOff size={22} aria-hidden="true" />
            <span>No image on file.</span>
          </div>
        ) : failed ? (
          <div className="admin-verify-doc-fallback">
            <ImageOff size={22} aria-hidden="true" />
            <span>Preview failed to load or link expired.</span>
            <button
              type="button"
              className="btn-editorial-ghost btn-sm"
              onClick={handleRefreshDetail}
            >
              <RefreshCw size={13} aria-hidden="true" />
              Reload Preview
            </button>
          </div>
        ) : (
          <button
            type="button"
            className="admin-verify-doc-frame"
            onClick={() => setLightbox({ src: imageUrl, label: title, subtitle })}
            aria-label={`Expand ${title}`}
          >
            <img
              src={imageUrl}
              alt={title}
              className="admin-verify-doc-img"
              onError={() => markImageFailed(key)}
            />
            <span className="admin-verify-zoom-badge" aria-hidden="true">
              <Maximize2 size={13} />
              Inspect
            </span>
          </button>
        )}
      </figure>
    )
  }

  const activeSummary = queue.find(item => item.userId === selectedUserId) ?? null
  const activeDetail =
    selectedUserId !== null && detail?.userId === selectedUserId ? detail : null

  return (
    <div className="page-shell">
      <Navbar />

      <main className="page-container">
        <section className="page-header-card">
          <div className="page-header-row">
            <div>
              <span className="eyebrow">ADMIN // IDENTITY REVIEW</span>
              <h1 className="page-title">Lister Verifications</h1>
              <p className="page-subtitle">
                Inspect private government ID and selfie gesture submissions before approving
                listers to publish.
              </p>
            </div>
            <div className="admin-verify-header-actions">
              <span className="status-pill is-pending">
                <Clock size={12} aria-hidden="true" />
                {queue.length} Pending
              </span>
              <button
                type="button"
                className="btn-editorial-ghost btn-sm"
                disabled={loadingQueue}
                onClick={handleRefreshQueue}
              >
                <RefreshCw size={14} aria-hidden="true" />
                Refresh
              </button>
            </div>
          </div>
        </section>

        {queueError && (
          <div className="editorial-alert is-error" role="alert">
            {queueError}
          </div>
        )}

        {notice && (
          <div
            className={`editorial-alert ${notice.type === 'success' ? 'is-success' : 'is-error'}`}
            role={notice.type === 'error' ? 'alert' : 'status'}
          >
            {notice.message}
          </div>
        )}

        {loadingQueue ? (
          <div className="loading-box" aria-live="polite">
            <div className="editorial-spinner" />
            <span className="mono-caption">LOADING VERIFICATION QUEUE…</span>
          </div>
        ) : queue.length === 0 ? (
          <section className="empty-box admin-verify-empty">
            <ShieldCheck size={28} aria-hidden="true" className="admin-verify-empty-icon" />
            <span className="eyebrow">ALL CAUGHT UP</span>
            <h2>No pending verifications</h2>
            <p>
              Listers who submit their government ID and required selfie gestures will appear here
              for review.
            </p>
          </section>
        ) : (
          <div className="admin-verify-layout">
            <aside className="surface-card admin-verify-queue" aria-label="Pending verification queue">
              <div className="admin-verify-queue-head">
                <span className="mono-caption">QUEUE · OLDEST FIRST</span>
                <span className="mono-caption">{queue.length} TOTAL</span>
              </div>

              <ul className="admin-verify-queue-list">
                {queue.map(item => {
                  const isSelected = item.userId === selectedUserId
                  return (
                    <li key={item.userId}>
                      <button
                        type="button"
                        className={`admin-verify-queue-item ${isSelected ? 'is-selected' : ''}`}
                        aria-pressed={isSelected}
                        onClick={() => selectItem(item.userId)}
                      >
                        <div className="admin-verify-queue-top">
                          <span className="admin-verify-queue-name">{item.username}</span>
                          <span className="mono-caption">#{item.userId}</span>
                        </div>
                        <span className="admin-verify-queue-email">{item.email}</span>
                        <div className="admin-verify-queue-foot">
                          <span className="mono-caption">{formatDate(item.submittedAt)}</span>
                          <span className="mono-caption">
                            {item.uploadedGestures.length}/{item.requiredGestures.length} gestures
                          </span>
                        </div>
                      </button>
                    </li>
                  )
                })}
              </ul>
            </aside>

            <section className="surface-card admin-verify-detail" aria-live="polite">
              {selectedUserId === null ? (
                <div className="admin-verify-detail-empty">
                  <span className="mono-caption">SELECT A SUBMISSION TO INSPECT</span>
                </div>
              ) : loadingDetail ? (
                <div className="loading-box">
                  <div className="editorial-spinner" />
                  <span className="mono-caption">GENERATING SIGNED PREVIEWS…</span>
                </div>
              ) : detailError ? (
                <div className="admin-verify-detail-error">
                  <div className="editorial-alert is-error" role="alert">
                    {detailError}
                  </div>
                  <button
                    type="button"
                    className="btn-editorial-ghost btn-sm"
                    onClick={handleRefreshDetail}
                  >
                    <RefreshCw size={14} aria-hidden="true" />
                    Try Again
                  </button>
                </div>
              ) : activeDetail ? (
                <>
                  <header className="admin-verify-detail-head">
                    <div>
                      <span className="eyebrow">LISTER #{activeDetail.userId}</span>
                      <h2 className="admin-verify-detail-title">{activeDetail.username}</h2>
                      <p className="admin-verify-detail-email">{activeDetail.email}</p>
                    </div>
                    <div className="admin-verify-header-actions">
                      <span className="status-pill is-pending">
                        <Clock size={12} aria-hidden="true" />
                        {activeDetail.verificationStatus.replaceAll('_', ' ')}
                      </span>
                      <button
                        type="button"
                        className="btn-editorial-ghost btn-sm"
                        onClick={handleRefreshDetail}
                      >
                        <RefreshCw size={13} aria-hidden="true" />
                        Refresh Links
                      </button>
                    </div>
                  </header>

                  <div className="admin-verify-docs-grid">
                    {renderDocumentCard(
                      'gov-id',
                      'Government ID',
                      activeSummary?.submittedAt
                        ? `Submitted ${formatDate(activeSummary.submittedAt)}`
                        : 'Private authenticated document',
                      activeDetail.govIdUrl
                    )}
                    {activeDetail.gestures.map(gesture =>
                      renderDocumentCard(
                        gesture.gestureType,
                        GESTURE_LABELS[gesture.gestureType]?.title ?? gesture.gestureType,
                        gesture.uploadedAt
                          ? `Uploaded ${formatDate(gesture.uploadedAt)}`
                          : 'Selfie verification',
                        gesture.imageUrl
                      )
                    )}
                  </div>

                  <div className="admin-verify-actions">
                    <div className="admin-verify-action-row">
                      <button
                        type="button"
                        className="btn-editorial-primary"
                        disabled={actionBusy !== null}
                        onClick={() => void handleApprove()}
                      >
                        <CheckCircle2 size={16} aria-hidden="true" />
                        {actionBusy === 'approve' ? 'Approving…' : 'Approve Lister'}
                      </button>

                      {!showRejectConfirm && (
                        <button
                          type="button"
                          className="btn-editorial-ghost admin-verify-reject-trigger"
                          disabled={actionBusy !== null}
                          onClick={() => setShowRejectConfirm(true)}
                        >
                          <XCircle size={16} aria-hidden="true" />
                          Reject &amp; Request Re-upload
                        </button>
                      )}
                    </div>

                    {showRejectConfirm && (
                      <div className="admin-verify-reject-panel">
                        <label htmlFor="reject-reason" className="mono-caption">
                          REJECTION REASON (OPTIONAL)
                        </label>
                        <textarea
                          id="reject-reason"
                          className="admin-verify-textarea"
                          rows={3}
                          placeholder="e.g., Government ID text is blurry or gesture does not match."
                          value={rejectReason}
                          disabled={actionBusy !== null}
                          onChange={e => setRejectReason(e.target.value)}
                        />
                        <p className="admin-verify-reject-hint">
                          Rejecting clears the uploaded ID and selfie gestures so the lister can
                          submit clearer photos.
                        </p>
                        <div className="admin-verify-action-row">
                          <button
                            type="button"
                            className="btn-editorial-ghost btn-sm admin-verify-danger-btn"
                            disabled={actionBusy !== null}
                            onClick={() => void handleReject()}
                          >
                            <XCircle size={14} aria-hidden="true" />
                            {actionBusy === 'reject' ? 'Rejecting…' : 'Confirm Rejection'}
                          </button>
                          <button
                            type="button"
                            className="btn-editorial-ghost btn-sm"
                            disabled={actionBusy !== null}
                            onClick={() => {
                              setShowRejectConfirm(false)
                              setRejectReason('')
                            }}
                          >
                            Cancel
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                </>
              ) : null}
            </section>
          </div>
        )}
      </main>

      {lightbox && (
        <div
          className="admin-verify-lightbox"
          role="dialog"
          aria-modal="true"
          aria-label={lightbox.label}
          onClick={() => setLightbox(null)}
        >
          <div className="admin-verify-lightbox-card" onClick={e => e.stopPropagation()}>
            <div className="admin-verify-lightbox-head">
              <div>
                <h3 className="admin-verify-doc-title">{lightbox.label}</h3>
                {lightbox.subtitle && <span className="mono-caption">{lightbox.subtitle}</span>}
              </div>
              <button
                type="button"
                className="btn-editorial-ghost btn-sm"
                onClick={() => setLightbox(null)}
                aria-label="Close image preview"
              >
                <X size={15} aria-hidden="true" />
                Close
              </button>
            </div>
            <div className="admin-verify-lightbox-body">
              <img src={lightbox.src} alt={lightbox.label} className="admin-verify-lightbox-img" />
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
