import { useEffect, useRef, useState, type FormEvent } from 'react'
import { banAdminUser } from '../api/scamAlertApi'
import type {
  AccountBanResponse,
  BanDesignation,
} from '../types/scamAlert'
import './AdminBanAction.css'

type BanTargetRole = 'SEEKER' | 'LISTER'

interface AdminBanActionProps {
  userId: number
  targetName: string
  targetRole: BanTargetRole
  alertId: number
  onSuccess: (response: AccountBanResponse, reason: string) => void
}

function getErrorMessage(error: unknown): string {
  if (!(error instanceof Error)) return 'The ban could not be completed. Please try again.'
  const status = 'status' in error && typeof error.status === 'number' ? error.status : undefined
  if (status === 401) return 'Your session has expired. Sign in again.'
  if (status === 403) return 'Your account cannot perform this action.'
  if (status === 404) return 'The target account or alert could not be found.'
  if (status === 409) return 'This account or alert has already been resolved.'
  try {
    const body: unknown = JSON.parse(error.message)
    if (typeof body === 'object' && body !== null && 'message' in body) {
      const message = body.message
      if (typeof message === 'string') return message
    }
  } catch {
    return error.message
  }
  return error.message
}

export default function AdminBanAction({
  userId,
  targetName,
  targetRole,
  alertId,
  onSuccess,
}: AdminBanActionProps) {
  const [dialogOpen, setDialogOpen] = useState(false)
  const [reason, setReason] = useState('')
  const [confirmation, setConfirmation] = useState('')
  const [validationError, setValidationError] = useState('')
  const [requestError, setRequestError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const dialogRef = useRef<HTMLDialogElement>(null)

  const designation: BanDesignation = targetRole === 'SEEKER' ? 'SPAM' : 'SCAMMER'
  const actionLabel = targetRole === 'SEEKER'
    ? 'Mark as Spam & Ban'
    : 'Designate as Scammer & Ban'
  const confirmed = confirmation.trim() === 'BAN'

  useEffect(() => {
    const dialog = dialogRef.current
    if (!dialog) return
    if (dialogOpen && !dialog.open) dialog.showModal()
    if (!dialogOpen && dialog.open) dialog.close()
  }, [dialogOpen])

  function closeDialog() {
    if (submitting) return
    setDialogOpen(false)
    setValidationError('')
    setRequestError('')
  }

  async function submitBan(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const normalizedReason = reason.trim()
    if (!normalizedReason) {
      setValidationError('A ban reason is required.')
      return
    }
    if (!confirmed) {
      setValidationError('Type BAN exactly to confirm this action.')
      return
    }

    setSubmitting(true)
    setValidationError('')
    setRequestError('')
    try {
      const response = await banAdminUser(userId, {
        designation,
        reason: normalizedReason,
        alertId,
      })
      setDialogOpen(false)
      onSuccess(response, normalizedReason)
      setReason('')
      setConfirmation('')
    } catch (error) {
      setRequestError(getErrorMessage(error))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="surface-card admin-ban-action">
      <div className="admin-ban-action-copy">
        <span className="eyebrow">PUNITIVE ENFORCEMENT</span>
        <h2>{actionLabel}</h2>
        <p>
          This will immediately revoke {targetName}&apos;s sessions and hide all of their
          active listings from the public.
        </p>
      </div>
      <button
        type="button"
        className="btn-editorial-ghost btn-sm admin-ban-trigger"
        onClick={() => {
          setRequestError('')
          setValidationError('')
          setDialogOpen(true)
        }}
      >
        {actionLabel}
      </button>

      <dialog
        ref={dialogRef}
        className="admin-ban-dialog"
        aria-labelledby="admin-ban-dialog-title"
        aria-describedby="admin-ban-dialog-consequences"
        onCancel={event => {
          if (submitting) {
            event.preventDefault()
          } else {
            closeDialog()
          }
        }}
        onClose={() => setDialogOpen(false)}
      >
        <div className="admin-ban-dialog-content">
          <div className="admin-ban-dialog-heading">
            <span className="eyebrow">CONFIRM ACCOUNT ENFORCEMENT</span>
            <h2 id="admin-ban-dialog-title">{actionLabel}?</h2>
            <p id="admin-ban-dialog-consequences">
              This action immediately bans <strong>{targetName}</strong> and logs them out.
              All active listings will be hidden from public search and detail pages, and
              this alert will be marked as action taken.
            </p>
          </div>

          <form className="admin-ban-form" noValidate onSubmit={event => void submitBan(event)}>
            <label htmlFor="admin-ban-reason">
              <span>Ban reason <b aria-hidden="true">*</b></span>
              <textarea
                id="admin-ban-reason"
                value={reason}
                maxLength={2000}
                rows={4}
                required
                aria-invalid={Boolean(validationError && !reason.trim())}
                aria-describedby={validationError && !reason.trim() ? 'admin-ban-validation' : undefined}
                onChange={event => {
                  setReason(event.target.value)
                  setValidationError('')
                }}
                placeholder="Document the evidence and reason for this ban"
              />
              <span className="admin-ban-character-count">{reason.length} / 2000</span>
            </label>

            <label htmlFor="admin-ban-confirmation">
              <span>Type <strong>BAN</strong> to confirm <b aria-hidden="true">*</b></span>
              <input
                id="admin-ban-confirmation"
                value={confirmation}
                required
                autoComplete="off"
                aria-invalid={Boolean(validationError && reason.trim() && !confirmed)}
                aria-describedby={validationError && reason.trim() && !confirmed
                  ? 'admin-ban-validation'
                  : undefined}
                onChange={event => {
                  setConfirmation(event.target.value)
                  setValidationError('')
                }}
              />
            </label>

            {validationError && (
              <p id="admin-ban-validation" className="admin-ban-validation" role="alert">
                {validationError}
              </p>
            )}
            {requestError && (
              <p className="admin-ban-request-error" role="alert">{requestError}</p>
            )}

            <div className="admin-ban-dialog-actions">
              <button
                type="button"
                className="btn-editorial-ghost btn-sm"
                disabled={submitting}
                onClick={closeDialog}
              >
                Cancel
              </button>
              <button
                type="submit"
                className="btn-editorial-ghost btn-sm admin-ban-confirm"
                disabled={submitting || !reason.trim() || !confirmed}
              >
                {submitting ? 'Applying ban…' : actionLabel}
              </button>
            </div>
          </form>
        </div>
      </dialog>
    </section>
  )
}
