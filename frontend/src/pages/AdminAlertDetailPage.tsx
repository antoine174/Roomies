import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getAdminAlert, rejectAdminAlert } from '../api/scamAlertApi'
import AdminBanAction from '../components/AdminBanAction'
import Navbar from '../components/Navbar'
import { useAuth } from '../context/AuthContext'
import type {
  AccountBanResponse,
  AccountRole,
  AlertRejectionReason,
  ScamAlertDetail,
} from '../types/scamAlert'
import './AdminAlertDetailPage.css'

const REJECTION_REASONS: { value: AlertRejectionReason; label: string }[] = [
  { value: 'FALSE_POSITIVE', label: 'False positive' },
  { value: 'INSUFFICIENT_EVIDENCE', label: 'Insufficient evidence' },
  { value: 'NO_VIOLATION', label: 'No violation' },
]

function formatLabel(value: string): string {
  return value.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, char => char.toUpperCase())
}

function formatDate(value: string | null): string {
  if (!value) return '—'
  const parsed = new Date(value)
  return Number.isNaN(parsed.getTime()) ? value : parsed.toLocaleString()
}

function getResolutionActionLabel(action: string | null): string | null {
  if (action === 'SEEKER_MARKED_SPAM') return 'Seeker banned as spam'
  if (action === 'LISTER_MARKED_SCAMMER') return 'Lister banned as scammer'
  return null
}

function errorMessage(error: unknown): string {
  if (!(error instanceof Error)) return 'Something went wrong. Please try again.'
  const status = 'status' in error && typeof error.status === 'number' ? error.status : undefined
  if (status === 401) return 'Your session has expired. Sign in again.'
  if (status === 403) return 'Your account cannot access admin alerts.'
  if (status === 404) return 'This alert or its target could not be found.'
  if (status === 409) return 'This alert has already been resolved. Refresh to see its resolution history.'
  try {
    const parsed: unknown = JSON.parse(error.message)
    if (typeof parsed === 'object' && parsed !== null) {
      const body = parsed as { error?: unknown; message?: unknown }
      if (typeof body.message === 'string') return body.message
      if (typeof body.error === 'string') return body.error
    }
  } catch {
    return error.message
  }
  return error.message
}

function TargetPreview({ alert }: { alert: ScamAlertDetail }) {
  const target = alert.targetSnapshot
  return (
    <section className="surface-card alert-detail-section">
      <div className="alert-detail-section-heading">
        <div>
          <span className="eyebrow">FLAGGED CONTENT</span>
          <h2>{formatLabel(alert.targetType)} #{alert.targetId}</h2>
        </div>
        <span className="mono-caption">
          OWNER ROLE · {alert.targetOwnerRole ? formatLabel(alert.targetOwnerRole) : 'Unavailable'}
        </span>
      </div>

      {target.displayName ? (
        <h3 className="alert-target-title">{target.displayName}</h3>
      ) : (
        <div className="alert-target-deleted" role="status">
          This target is no longer available.
        </div>
      )}

      {alert.targetType === 'LISTING' && target.displayName && (
        <div className="alert-target-facts">
          {target.price !== null && (
            <div><span className="mono-caption">PRICE</span><strong>{target.price.toLocaleString()} EGP / mo</strong></div>
          )}
          {target.listingType && (
            <div><span className="mono-caption">TYPE</span><strong>{formatLabel(target.listingType)}</strong></div>
          )}
          {target.listingStatus && (
            <div><span className="mono-caption">LISTING STATUS</span><strong>{formatLabel(target.listingStatus)}</strong></div>
          )}
          {target.addressDetails && (
            <div><span className="mono-caption">ADDRESS</span><strong>{target.addressDetails}</strong></div>
          )}
          {target.description && (
            <div className="alert-target-terms">
              <span className="mono-caption">RENTAL TERMS</span>
              <p>{target.description}</p>
            </div>
          )}
        </div>
      )}

      {alert.targetType === 'ACCOUNT' && target.displayName && (
        <div className="alert-profile-summary">
          <span className="mono-caption">PROFILE SUMMARY</span>
          <p>{target.displayName} · {target.ownerRole ? formatLabel(target.ownerRole) : 'Role unavailable'}</p>
        </div>
      )}

      {alert.targetType === 'COMMENT' && target.description && (
        <blockquote className="alert-comment-preview">{target.description}</blockquote>
      )}

      <div className="alert-target-owner">
        <span className="mono-caption">TARGET OWNER</span>
        <strong>{target.ownerDisplayName ?? `User #${alert.targetOwnerId}`}</strong>
        <span className="mono-caption">
          {alert.priorAlertCount} prior alert{alert.priorAlertCount === 1 ? '' : 's'}
        </span>
      </div>
    </section>
  )
}

export default function AdminAlertDetailPage() {
  const { id: idParam } = useParams()
  const alertId = Number(idParam)
  const { user: signedInUser } = useAuth()
  const [alert, setAlert] = useState<ScamAlertDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadedId, setLoadedId] = useState<number | null>(null)
  const [error, setError] = useState('')
  const [reason, setReason] = useState<AlertRejectionReason | ''>('')
  const [comment, setComment] = useState('')
  const [rejecting, setRejecting] = useState(false)
  const [rejectDialogOpen, setRejectDialogOpen] = useState(false)
  const [validationError, setValidationError] = useState('')
  const [rejectError, setRejectError] = useState('')
  const [success, setSuccess] = useState('')
  const [banRefreshError, setBanRefreshError] = useState('')
  const rejectDialogRef = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const dialog = rejectDialogRef.current
    if (!dialog) return
    if (rejectDialogOpen && !dialog.open) dialog.showModal()
    if (!rejectDialogOpen && dialog.open) dialog.close()
  }, [rejectDialogOpen])

  useEffect(() => {
    let active = true
    if (!Number.isSafeInteger(alertId) || alertId <= 0) return
    getAdminAlert(alertId)
      .then(data => {
        if (!active) return
        setAlert(data)
        setError('')
      })
      .catch(cause => {
        if (!active) return
        setError(errorMessage(cause))
      })
      .finally(() => {
        if (active) {
          setLoadedId(alertId)
          setLoading(false)
        }
      })
    return () => {
      active = false
    }
  }, [alertId])

  async function submitRejection(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!alert) return
    if (!reason) {
      setValidationError('Select a rejection reason to continue.')
      return
    }
    setRejecting(true)
    setValidationError('')
    setRejectError('')
    setSuccess('')
    try {
      const response = await rejectAdminAlert(alert.id, {
        reason,
        ...(comment.trim() ? { comment: comment.trim() } : {}),
      })
      setRejectDialogOpen(false)
      setSuccess('Alert rejected. The decision has been recorded in the moderation audit log.')
      try {
        setAlert(await getAdminAlert(alert.id))
      } catch {
        const reviewNote = `${reason}${comment.trim() ? `: ${comment.trim()}` : ''}`
        setAlert(current => current ? {
          ...current,
          status: response.status,
          reviewNote,
          resolvedAt: response.resolvedAt,
          updatedAt: response.resolvedAt,
          linkedReports: current.linkedReports.map(report => ({ ...report, status: 'DISMISSED' })),
        } : current)
        setRejectError('The alert was rejected, but its latest details could not be loaded.')
      }
    } catch (cause) {
      setRejectError(errorMessage(cause))
      if (cause instanceof Error && 'status' in cause && cause.status === 409) {
        try {
          setAlert(await getAdminAlert(alert.id))
        } catch {
          setRejectError('This alert has already been resolved. Reload the page to view its resolution history.')
        }
      }
    } finally {
      setRejecting(false)
    }
  }

  function handleBanSuccess(response: AccountBanResponse, reason: string) {
    if (!alert) return
    const updatedAt = response.bannedAt
    const resolutionAction = response.accountStatus === 'BANNED_SPAM'
      ? 'SEEKER_MARKED_SPAM'
      : 'LISTER_MARKED_SCAMMER'
    const banSummary = response.accountStatus === 'BANNED_SPAM'
      ? 'Seeker banned as spam'
      : 'Lister banned as scammer'
    setSuccess(`${banSummary} — ${response.hiddenListingsCount} active listing${
      response.hiddenListingsCount === 1 ? '' : 's'
    } hidden`)
    setBanRefreshError('')
    setAlert(current => current ? {
      ...current,
      status: 'ACTION_TAKEN',
      reviewedBy: signedInUser?.id ?? current.reviewedBy,
      reviewNote: reason,
      resolvedAt: updatedAt,
      updatedAt,
      resolutionAction,
      hiddenListingsCount: response.hiddenListingsCount,
      linkedReports: current.linkedReports.map(report => ({ ...report, status: 'RESOLVED' })),
    } : current)
    void getAdminAlert(alert.id)
      .then(setAlert)
      .catch(() => {
        setBanRefreshError('The ban succeeded, but the latest alert details could not be refreshed.')
      })
  }

  const canReject = alert?.status === 'OPEN' || alert?.status === 'UNDER_REVIEW'
  const ownerRole = alert?.targetOwnerRole ?? alert?.targetSnapshot.ownerRole
  const banTargetRole: Extract<AccountRole, 'SEEKER' | 'LISTER'> | null =
    ownerRole === 'SEEKER' || ownerRole === 'LISTER' ? ownerRole : null
  const canBan = canReject && banTargetRole !== null && Boolean(alert?.targetOwnerId)
  const invalidId = !Number.isSafeInteger(alertId) || alertId <= 0
  const waitingForAlert = loading || loadedId !== alertId

  return (
    <div className="page-shell">
      <Navbar />
      <main className="page-container alert-detail-page">
        <div className="alert-detail-back">
          <Link to="/admin/alerts" className="btn-editorial-ghost btn-sm">← Back to alerts</Link>
        </div>

        {invalidId ? (
          <div className="editorial-alert is-error" role="alert">
            <span>Invalid alert ID.</span>
            <Link to="/admin/alerts" className="btn-editorial-ghost btn-sm">Return to queue</Link>
          </div>
        ) : waitingForAlert ? (
          <div className="loading-box" role="status">
            <div className="editorial-spinner" />
            <span className="mono-caption">LOADING ALERT DETAILS…</span>
          </div>
        ) : error ? (
          <div className="editorial-alert is-error" role="alert">
            <span>{error}</span>
            <Link to="/admin/alerts" className="btn-editorial-ghost btn-sm">Return to queue</Link>
          </div>
        ) : alert ? (
          <>
            <section className="page-header-card alert-detail-header">
              <div className="page-header-row">
                <div>
                  <span className="eyebrow">ADMIN // ALERT REVIEW · #{alert.id}</span>
                  <h1 className="page-title">{formatLabel(alert.targetType)} report cluster</h1>
                  <p className="page-subtitle">
                    Triggered by {formatLabel(alert.triggerReason)} · {alert.reportCount} linked report
                    {alert.reportCount === 1 ? '' : 's'} from {alert.reporterCount} unique reporter
                    {alert.reporterCount === 1 ? '' : 's'}.
                  </p>
                </div>
                <div className="alert-detail-pills">
                  <span className={`alerts-severity alerts-severity--${alert.severity.toLowerCase()}`}>
                    {formatLabel(alert.severity)}
                  </span>
                  <span className={`alerts-status alerts-status--${alert.status.toLowerCase()}`}>
                    {alert.status === 'ACTION_TAKEN'
                      ? getResolutionActionLabel(alert.resolutionAction) ?? formatLabel(alert.status)
                      : formatLabel(alert.status)}
                  </span>
                </div>
              </div>
              <div className="alert-detail-timestamps">
                <span>Created {formatDate(alert.createdAt)}</span>
                <span>Updated {formatDate(alert.updatedAt)}</span>
              </div>
            </section>

            {success && <div className="editorial-alert is-success" role="status">{success}</div>}
            {rejectError && !rejectDialogOpen && (
              <div className="editorial-alert is-error" role="alert">{rejectError}</div>
            )}
            {banRefreshError && (
              <div className="editorial-alert is-error" role="alert">{banRefreshError}</div>
            )}

            {alert.status === 'REJECTED' || alert.status === 'ACTION_TAKEN' ? (
              <section className="surface-card alert-resolution-history">
                <div>
                  <span className="eyebrow">RESOLUTION HISTORY</span>
                  <h2>{getResolutionActionLabel(alert.resolutionAction) ?? formatLabel(alert.status)}</h2>
                </div>
                <dl>
                  <div><dt>Reviewed by admin</dt><dd>{alert.reviewedBy ?? 'Unavailable'}</dd></div>
                  <div><dt>Resolved at</dt><dd>{formatDate(alert.resolvedAt)}</dd></div>
                  <div><dt>Decision note</dt><dd>{alert.reviewNote || 'No note recorded.'}</dd></div>
                  {getResolutionActionLabel(alert.resolutionAction) && (
                    <div>
                      <dt>Moderation action</dt>
                      <dd>{getResolutionActionLabel(alert.resolutionAction)}</dd>
                    </div>
                  )}
                  {alert.hiddenListingsCount !== null && (
                    <div>
                      <dt>Active listings hidden</dt>
                      <dd>{alert.hiddenListingsCount}</dd>
                    </div>
                  )}
                </dl>
              </section>
            ) : null}

            <TargetPreview alert={alert} />

            <section className="surface-card alert-detail-section">
              <div className="alert-detail-section-heading">
                <div>
                  <span className="eyebrow">CONTRIBUTING REPORTS</span>
                  <h2>{alert.linkedReports.length} linked report{alert.linkedReports.length === 1 ? '' : 's'}</h2>
                </div>
                <span className="mono-caption">{alert.reporterCount} UNIQUE REPORTER{alert.reporterCount === 1 ? '' : 'S'}</span>
              </div>
              {alert.linkedReports.length === 0 ? (
                <p className="alert-reports-empty">No linked reports are available for this alert.</p>
              ) : (
                <div className="alert-report-list">
                  {alert.linkedReports.map(report => (
                    <article className="alert-report-item" key={report.reportId}>
                      <div className="alert-report-heading">
                        <div>
                          <strong>{report.reporterUsername || `User #${report.reporterId}`}</strong>
                          <span className="mono-caption">REPORT #{report.reportId}</span>
                        </div>
                        <span className="mono-caption">{formatDate(report.createdAt)}</span>
                      </div>
                      <div className="alert-report-reason">
                        <span>{formatLabel(report.reasonCategory)}</span>
                        <span className="alerts-status">{formatLabel(report.status)}</span>
                      </div>
                      {report.details && <p className="alert-report-details">{report.details}</p>}
                    </article>
                  ))}
                </div>
              )}
            </section>

            {canReject && (
              <section className="surface-card alert-reject-section">
                <div>
                  <span className="eyebrow">NON-PUNITIVE RESOLUTION</span>
                  <h2>Reject this alert</h2>
                  <p>Rejecting dismisses its linked reports and records the decision in the audit log.</p>
                </div>
                <button
                  type="button"
                  className="btn-editorial-primary btn-sm"
                  onClick={() => {
                    setRejectError('')
                    setValidationError('')
                    setRejectDialogOpen(true)
                  }}
                >
                  Reject Alert
                </button>
                <dialog
                  ref={rejectDialogRef}
                  className="alert-reject-dialog"
                  aria-labelledby="alert-reject-dialog-title"
                  onKeyDown={event => {
                    if (event.key === 'Escape' && !rejecting) {
                      event.preventDefault()
                      setRejectDialogOpen(false)
                      rejectDialogRef.current?.close()
                    }
                  }}
                  onClose={() => setRejectDialogOpen(false)}
                  onCancel={event => {
                    if (rejecting) {
                      event.preventDefault()
                    } else {
                      setRejectDialogOpen(false)
                      rejectDialogRef.current?.close()
                    }
                  }}
                >
                  <div className="alert-reject-dialog-content">
                    <div className="alert-reject-dialog-heading">
                      <span className="eyebrow">CONFIRM MODERATION DECISION</span>
                      <h2 id="alert-reject-dialog-title">Reject alert #{alert.id}?</h2>
                      <p>
                        This will dismiss all linked reports and permanently record your decision.
                      </p>
                    </div>
                    <form
                      className="alert-reject-form"
                      noValidate
                      onSubmit={event => void submitRejection(event)}
                    >
                      <label>
                        <span>Rejection reason <b aria-hidden="true">*</b></span>
                        <select
                          value={reason}
                          required
                          aria-invalid={Boolean(validationError)}
                          aria-describedby={validationError ? 'alert-reject-validation' : undefined}
                          onChange={event => {
                            setReason(event.target.value as AlertRejectionReason | '')
                            setValidationError('')
                          }}
                        >
                          <option value="">Select a reason</option>
                          {REJECTION_REASONS.map(option => (
                            <option key={option.value} value={option.value}>{option.label}</option>
                          ))}
                        </select>
                        {validationError && (
                          <span id="alert-reject-validation" className="alert-form-error" role="alert">
                            {validationError}
                          </span>
                        )}
                      </label>
                      <label>
                        <span>Reviewer notes <small>Optional</small></span>
                        <textarea
                          value={comment}
                          maxLength={2000}
                          rows={4}
                          onChange={event => setComment(event.target.value)}
                          placeholder="Add context for the moderation record"
                        />
                        <span className="alert-comment-counter">{comment.length} / 2000</span>
                      </label>
                      {rejectError && (
                        <div className="editorial-alert is-error" role="alert">{rejectError}</div>
                      )}
                      <div className="alert-reject-dialog-actions">
                        <button
                          type="button"
                          className="btn-editorial-ghost btn-sm"
                          disabled={rejecting}
                          onClick={() => setRejectDialogOpen(false)}
                        >
                          Cancel
                        </button>
                        <button type="submit" className="btn-editorial-primary btn-sm" disabled={rejecting}>
                          {rejecting ? 'Recording decision…' : 'Confirm rejection'}
                        </button>
                      </div>
                    </form>
                  </div>
                </dialog>
              </section>
            )}
            {canBan && banTargetRole && alert && (
              <AdminBanAction
                userId={alert.targetOwnerId}
                targetName={alert.targetSnapshot.ownerDisplayName ?? `User #${alert.targetOwnerId}`}
                targetRole={banTargetRole}
                alertId={alert.id}
                onSuccess={handleBanSuccess}
              />
            )}
          </>
        ) : null}
      </main>
    </div>
  )
}
