import { useEffect, useId, useRef, useState, type FormEvent, type MouseEvent } from 'react'
import { submitReport } from '../api/reportApi'
import type {
  ReportFeedbackKind,
  ReportReasonCategory,
  ReportTargetType,
} from '../types/report'

const MAX_DETAILS_LENGTH = 2000

const REASONS: { value: ReportReasonCategory; label: string }[] = [
  { value: 'SCAM_SUSPECTED', label: 'Suspected scam' },
  { value: 'SPAM', label: 'Spam' },
  { value: 'HARASSMENT', label: 'Harassment' },
  { value: 'MISLEADING_CONTENT', label: 'Misleading content' },
  { value: 'OTHER', label: 'Other' },
]

const TARGET_LABELS: Record<ReportTargetType, string> = {
  LISTING: 'listing',
  ACCOUNT: 'account',
  COMMENT: 'comment',
}

interface ReportModalProps {
  isOpen: boolean
  targetType: ReportTargetType
  targetId: number
  targetLabel?: string
  onClose: () => void
  onFeedback?: (kind: ReportFeedbackKind) => void
}

interface ValidationErrors {
  reasonCategory?: string
  details?: string
}

function getSubmissionError(error: unknown): string {
  const status = (error as { status?: number } | null)?.status
  if (status === 401 || status === 403) {
    return 'Sign in to submit a report.'
  }
  if (status === 409) {
    return "You've already reported this item. We can't accept another active report for the same target."
  }
  if (status === 429) {
    return "You've reached the report submission limit. Please try again later."
  }
  return "We couldn't submit your report. Please try again."
}

export default function ReportModal({
  isOpen,
  targetType,
  targetId,
  targetLabel,
  onClose,
  onFeedback,
}: ReportModalProps) {
  const dialogRef = useRef<HTMLDialogElement>(null)
  const firstReasonRef = useRef<HTMLInputElement>(null)
  const isDialogOpenRef = useRef(false)
  const submissionIdRef = useRef(0)
  const id = useId()
  const [reasonCategory, setReasonCategory] = useState<ReportReasonCategory | ''>('')
  const [details, setDetails] = useState('')
  const [errors, setErrors] = useState<ValidationErrors>({})
  const [submissionError, setSubmissionError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [isSubmitted, setIsSubmitted] = useState(false)

  useEffect(() => {
    if (!isOpen) return

    const dialog = dialogRef.current
    if (!dialog) return

    isDialogOpenRef.current = true
    if (!dialog.open) dialog.showModal()
    firstReasonRef.current?.focus()

    return () => {
      isDialogOpenRef.current = false
      submissionIdRef.current += 1
      if (dialog.open) dialog.close()
    }
  }, [isOpen])

  function resetAndClose() {
    isDialogOpenRef.current = false
    submissionIdRef.current += 1
    setReasonCategory('')
    setDetails('')
    setErrors({})
    setSubmissionError('')
    setIsSubmitting(false)
    setIsSubmitted(false)
    onClose()
  }

  function handleCancel(event: React.SyntheticEvent<HTMLDialogElement>) {
    event.preventDefault()
    resetAndClose()
  }

  function handleDialogClick(event: MouseEvent<HTMLDialogElement>) {
    event.stopPropagation()
    if (event.target === dialogRef.current) {
      resetAndClose()
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const nextErrors: ValidationErrors = {}
    if (!reasonCategory) {
      nextErrors.reasonCategory = 'Select a reason for this report.'
    }
    if (reasonCategory === 'OTHER' && !details.trim()) {
      nextErrors.details = 'Add details when selecting Other.'
    }
    if (details.length > MAX_DETAILS_LENGTH) {
      nextErrors.details = `Details must be ${MAX_DETAILS_LENGTH} characters or fewer.`
    }

    setErrors(nextErrors)
    setSubmissionError('')
    if (Object.keys(nextErrors).length > 0) {
      if (nextErrors.reasonCategory) {
        firstReasonRef.current?.focus()
      } else {
        document.getElementById(`${id}-details`)?.focus()
      }
      return
    }
    if (!reasonCategory) return

    const submissionId = ++submissionIdRef.current
    setIsSubmitting(true)
    try {
      await submitReport({
        targetType,
        targetId,
        reasonCategory,
        details: details.trim() || undefined,
      })
      onFeedback?.('success')
      if (isDialogOpenRef.current && submissionIdRef.current === submissionId) {
        setIsSubmitted(true)
      }
    } catch (error) {
      const status = (error as { status?: number } | null)?.status
      onFeedback?.(
        status === 409
          ? 'duplicate'
          : status === 429
            ? 'rate-limit'
            : 'error'
      )
      if (isDialogOpenRef.current && submissionIdRef.current === submissionId) {
        setSubmissionError(getSubmissionError(error))
      }
    } finally {
      if (isDialogOpenRef.current && submissionIdRef.current === submissionId) {
        setIsSubmitting(false)
      }
    }
  }

  if (!isOpen) return null

  const targetKind = TARGET_LABELS[targetType]
  const displayTarget = targetLabel?.trim() || `${targetKind} #${targetId}`
  const titleId = `${id}-title`
  const descriptionId = `${id}-description`
  const reasonErrorId = `${id}-reason-error`
  const detailsId = `${id}-details`
  const detailsHintId = `${id}-details-hint`
  const detailsErrorId = `${id}-details-error`

  return (
    <dialog
      ref={dialogRef}
      className="report-dialog"
      aria-modal="true"
      aria-labelledby={titleId}
      aria-describedby={descriptionId}
      onCancel={handleCancel}
      onClick={handleDialogClick}
      onKeyDown={event => event.stopPropagation()}
    >
      <section className="report-dialog-panel">
        <header className="report-dialog-header">
          <div>
            <span className="eyebrow">SAFETY &amp; MODERATION</span>
            <h2 id={titleId} className="report-dialog-title">
              {isSubmitted ? 'Report received' : `Report ${targetKind}`}
            </h2>
          </div>
          <button
            type="button"
            className="report-dialog-close"
            onClick={resetAndClose}
            aria-label="Close report dialog"
          >
            ×
          </button>
        </header>

        <p id={descriptionId} className="report-dialog-description">
          {isSubmitted
            ? 'Thank you for helping keep Rommies safe. Your report has been submitted.'
            : `Tell us why you’re reporting ${displayTarget}. Your report is private.`}
        </p>

        {isSubmitted ? (
          <div className="report-success" role="status" aria-live="polite">
            <span className="report-success-mark" aria-hidden="true">✓</span>
            <div>
              <strong>Thank you for your report.</strong>
              <p>We’ve received it and appreciate you helping keep the community safe.</p>
            </div>
            <button type="button" className="btn-editorial-primary" onClick={resetAndClose}>
              Done
            </button>
          </div>
        ) : (
          <form className="report-form" noValidate onSubmit={handleSubmit}>
            <fieldset
              className="report-reasons"
              aria-describedby={errors.reasonCategory ? reasonErrorId : undefined}
              aria-invalid={Boolean(errors.reasonCategory)}
            >
              <legend className="report-field-label">Why are you reporting this?</legend>
              <div className="report-reason-list">
                {REASONS.map(({ value, label }, index) => (
                  <label className="report-reason-option" key={value}>
                    <input
                      ref={index === 0 ? firstReasonRef : undefined}
                      type="radio"
                      name={`${id}-reason`}
                      value={value}
                      checked={reasonCategory === value}
                      required
                      disabled={isSubmitting}
                      onChange={() => {
                        setReasonCategory(value)
                        setErrors(current => ({ ...current, reasonCategory: undefined }))
                      }}
                    />
                    <span>{label}</span>
                  </label>
                ))}
              </div>
              {errors.reasonCategory && (
                <span className="report-field-error" id={reasonErrorId} role="alert">
                  {errors.reasonCategory}
                </span>
              )}
            </fieldset>

            {reasonCategory && (
              <div className="report-details-field">
                <label className="report-field-label" htmlFor={detailsId}>
                  Additional details
                  {reasonCategory === 'OTHER' ? ' (required)' : ' (optional)'}
                </label>
                <textarea
                  id={detailsId}
                  className="report-details-input"
                  value={details}
                  maxLength={MAX_DETAILS_LENGTH}
                  required={reasonCategory === 'OTHER'}
                  disabled={isSubmitting}
                  aria-invalid={Boolean(errors.details)}
                  aria-describedby={`${detailsHintId}${errors.details ? ` ${detailsErrorId}` : ''}`}
                  onChange={event => {
                    setDetails(event.target.value)
                    if (event.target.value.trim()) {
                      setErrors(current => ({ ...current, details: undefined }))
                    }
                  }}
                  placeholder="Share any context that could help us review your report."
                  rows={4}
                />
                <div className="report-details-meta">
                  <span id={detailsHintId}>
                    {reasonCategory === 'OTHER'
                      ? 'Please provide a few details.'
                      : 'Avoid sharing sensitive personal information.'}
                  </span>
                  <span aria-live="polite">
                    {details.length}/{MAX_DETAILS_LENGTH}
                  </span>
                </div>
                {errors.details && (
                  <span className="report-field-error" id={detailsErrorId} role="alert">
                    {errors.details}
                  </span>
                )}
              </div>
            )}

            {submissionError && (
              <p className="report-submit-error" role="alert">
                {submissionError}
              </p>
            )}

            <footer className="report-dialog-actions">
              <button
                type="button"
                className="btn-editorial-ghost"
                onClick={resetAndClose}
                disabled={isSubmitting}
              >
                Cancel
              </button>
              <button type="submit" className="btn-editorial-primary" disabled={isSubmitting}>
                {isSubmitting ? 'Submitting…' : 'Submit report'}
              </button>
            </footer>
          </form>
        )}
      </section>
    </dialog>
  )
}
