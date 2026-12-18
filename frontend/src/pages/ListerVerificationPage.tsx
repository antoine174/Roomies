import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { CheckCircle2, Clock, FileCheck2, ShieldCheck, Trash2, UploadCloud } from 'lucide-react'
import Navbar from '../components/Navbar'
import { useAuth } from '../context/AuthContext'
import {
  getVerificationStatus,
  uploadGestureImage,
  uploadGovId,
  validateVerificationImage,
} from '../api/verificationApi'
import {
  GESTURE_LABELS,
  type VerificationGestureType,
  type VerificationStatusDto,
} from '../types/verification'

type SlotKey = 'GOV_ID' | VerificationGestureType

interface SlotState {
  file: File | null
  previewUrl: string | null
  progress: number
  uploading: boolean
  error: string | null
  uploadedSuccess: boolean
}

const INITIAL_SLOT: SlotState = {
  file: null,
  previewUrl: null,
  progress: 0,
  uploading: false,
  error: null,
  uploadedSuccess: false,
}

export default function ListerVerificationPage() {
  const { user, setUser } = useAuth()
  const [status, setStatus] = useState<VerificationStatusDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [globalNotice, setGlobalNotice] = useState<{
    type: 'success' | 'error'
    message: string
  } | null>(null)

  const [slots, setSlots] = useState<Record<SlotKey, SlotState>>({
    GOV_ID: { ...INITIAL_SLOT },
    PEACE_SIGN: { ...INITIAL_SLOT },
    THUMBS_UP: { ...INITIAL_SLOT },
  })
  const inputRefs = useRef<Partial<Record<SlotKey, HTMLInputElement | null>>>({})
  const previewsRef = useRef<Partial<Record<SlotKey, string>>>({})

  useEffect(() => {
    let active = true
    const previews = previewsRef.current
    getVerificationStatus()
      .then(data => {
        if (!active) return
        setStatus(data)
      })
      .catch(err => {
        if (!active) return
        setLoadError(err instanceof Error ? err.message : 'Could not load verification status.')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
      Object.values(previews).forEach(url => {
        if (url) URL.revokeObjectURL(url)
      })
    }
  }, [])

  useEffect(() => {
    if (status?.isVerified && user && !user.isVerified) {
      setUser({ ...user, isVerified: true })
    }
  }, [status?.isVerified, user, setUser])

  function updateSlot(key: SlotKey, patch: Partial<SlotState>) {
    setSlots(prev => ({
      ...prev,
      [key]: { ...prev[key], ...patch },
    }))
  }

  function clearPreview(key: SlotKey) {
    const existing = previewsRef.current[key]
    if (existing) {
      URL.revokeObjectURL(existing)
      delete previewsRef.current[key]
    }
  }

  function handleSelectFile(key: SlotKey, file: File | null) {
    setGlobalNotice(null)
    if (!file) return

    const validationError = validateVerificationImage(file)
    if (validationError) {
      clearPreview(key)
      updateSlot(key, {
        file: null,
        previewUrl: null,
        progress: 0,
        error: validationError,
        uploadedSuccess: false,
      })
      return
    }

    clearPreview(key)
    const previewUrl = URL.createObjectURL(file)
    previewsRef.current[key] = previewUrl
    updateSlot(key, {
      file,
      previewUrl,
      progress: 0,
      error: null,
      uploadedSuccess: false,
    })
  }

  function handleRemoveFile(key: SlotKey) {
    clearPreview(key)
    if (inputRefs.current[key]) {
      inputRefs.current[key]!.value = ''
    }
    updateSlot(key, { ...INITIAL_SLOT })
  }

  async function handleUpload(key: SlotKey) {
    const slot = slots[key]
    if (!slot.file) {
      updateSlot(key, { error: 'Select an image first.' })
      return
    }

    setGlobalNotice(null)
    updateSlot(key, { uploading: true, progress: 0, error: null, uploadedSuccess: false })

    try {
      const onProgress = (percent: number) => updateSlot(key, { progress: percent })
      const updated =
        key === 'GOV_ID'
          ? await uploadGovId(slot.file, onProgress)
          : await uploadGestureImage(key, slot.file, onProgress)

      setStatus(updated)
      clearPreview(key)
      if (inputRefs.current[key]) {
        inputRefs.current[key]!.value = ''
      }
      updateSlot(key, {
        file: null,
        previewUrl: null,
        progress: 100,
        uploading: false,
        error: null,
        uploadedSuccess: true,
      })
      setGlobalNotice({
        type: 'success',
        message:
          updated.verificationStatus === 'PENDING_REVIEW'
            ? 'All documents uploaded — Submitted and pending admin review.'
            : 'Document uploaded privately.',
      })
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Upload failed.'
      updateSlot(key, { uploading: false, error: msg })
      setGlobalNotice({ type: 'error', message: msg })
    }
  }

  const requiredGestures: VerificationGestureType[] =
    status?.requiredGestures ?? ['PEACE_SIGN', 'THUMBS_UP']

  const isUploaded = (key: SlotKey) =>
    key === 'GOV_ID'
      ? Boolean(status?.hasGovId)
      : Boolean(status?.uploadedGestures.includes(key))

  function renderStatusBadge() {
    if (!status) return null
    if (status.verificationStatus === 'VERIFIED') {
      return (
        <span className="status-pill is-accepted">
          <ShieldCheck size={12} aria-hidden="true" />
          Verified
        </span>
      )
    }
    if (status.verificationStatus === 'PENDING_REVIEW') {
      return (
        <span className="status-pill is-pending">
          <Clock size={12} aria-hidden="true" />
          Submitted — Pending Admin Review
        </span>
      )
    }
    return (
      <span className="status-pill is-pending">
        <Clock size={12} aria-hidden="true" />
        Action Required
      </span>
    )
  }

  function renderUploadCard(key: SlotKey, title: string, instruction: string) {
    const slot = slots[key]
    const alreadySubmitted = isUploaded(key)
    const inputId = `verify-input-${key.toLowerCase()}`

    return (
      <article className="surface-card verify-doc-card" key={key}>
        <div className="verify-doc-head">
          <div>
            <h2 className="verify-doc-title">{title}</h2>
            <p className="verify-doc-sub">{instruction}</p>
          </div>
          {alreadySubmitted ? (
            <span className="status-pill is-accepted">
              <CheckCircle2 size={12} aria-hidden="true" />
              Uploaded
            </span>
          ) : (
            <span className="mono-caption">REQUIRED</span>
          )}
        </div>

        {slot.previewUrl && (
          <div className="verify-preview-frame">
            <img src={slot.previewUrl} alt={`${title} preview`} className="verify-preview-img" />
          </div>
        )}

        <div className="verify-doc-controls">
          <input
            id={inputId}
            ref={el => {
              inputRefs.current[key] = el
            }}
            type="file"
            accept="image/jpeg,image/png,image/webp"
            className="verify-file-input"
            disabled={slot.uploading}
            onChange={e => handleSelectFile(key, e.target.files?.[0] ?? null)}
          />
          <label htmlFor={inputId} className="btn-editorial-ghost btn-sm">
            <UploadCloud size={14} aria-hidden="true" />
            {slot.file ? 'Change Image' : alreadySubmitted ? 'Replace Document' : 'Choose Image'}
          </label>

          {slot.file && (
            <>
              <button
                type="button"
                className="btn-editorial-primary btn-sm"
                disabled={slot.uploading}
                onClick={() => void handleUpload(key)}
              >
                {slot.uploading ? `Uploading ${slot.progress}%…` : 'Upload'}
              </button>
              <button
                type="button"
                className="btn-editorial-ghost btn-sm"
                disabled={slot.uploading}
                onClick={() => handleRemoveFile(key)}
                aria-label={`Remove selected ${title}`}
              >
                <Trash2 size={14} aria-hidden="true" />
                Remove
              </button>
            </>
          )}
        </div>

        {slot.file && (
          <div className="mono-caption verify-file-meta">
            {slot.file.name} · {(slot.file.size / (1024 * 1024)).toFixed(2)} MB
          </div>
        )}

        {slot.uploading && (
          <div className="upload-row">
            <div className="upload-row-meta">
              <span>Uploading securely…</span>
              <span className="mono-caption">{slot.progress}%</span>
            </div>
            <div className="progress-track">
              <div className="progress-fill" style={{ width: `${slot.progress}%` }} />
            </div>
          </div>
        )}

        {slot.uploadedSuccess && !slot.uploading && (
          <div className="verify-inline-success">
            <FileCheck2 size={14} aria-hidden="true" />
            <span>Saved privately.</span>
          </div>
        )}

        {slot.error && <p className="upload-err" role="alert">{slot.error}</p>}
      </article>
    )
  }

  return (
    <div className="page-shell">
      <Navbar />

      <main className="page-container narrow-container">
        <section className="page-header-card">
          <div className="page-header-row">
            <div>
              <span className="eyebrow">LISTER IDENTITY</span>
              <h1 className="page-title">Verify Identity</h1>
              <p className="page-subtitle">
                Upload one government ID and {requiredGestures.length} selfie gestures (JPEG, PNG,
                or WebP, max 5 MB each). Files are stored privately.
              </p>
            </div>
            <div className="verify-header-actions">
              {renderStatusBadge()}
              <Link to="/upload" className="btn-editorial-ghost btn-sm">
                ← Back
              </Link>
            </div>
          </div>
        </section>

        {loadError && (
          <div className="editorial-alert is-error" role="alert">
            {loadError}
          </div>
        )}

        {globalNotice && (
          <div
            className={`editorial-alert ${
              globalNotice.type === 'success' ? 'is-success' : 'is-error'
            }`}
            role="status"
          >
            {globalNotice.message}
          </div>
        )}

        {loading ? (
          <section className="surface-card verify-state-card">
            <span className="mono-caption">Loading verification status…</span>
          </section>
        ) : status?.verificationStatus === 'VERIFIED' ? (
          <section className="surface-card verify-state-card">
            <div className="verify-state-head">
              <ShieldCheck size={20} aria-hidden="true" />
              <h2 className="section-title">Your account is verified</h2>
            </div>
            <p className="page-subtitle">You can now publish listings on Rommies.</p>
            <div className="verification-gate-actions">
              <Link to="/upload" className="btn-editorial-primary">
                Upload a Listing
              </Link>
            </div>
          </section>
        ) : (
          <>
            {status?.verificationStatus === 'PENDING_REVIEW' && (
              <div className="editorial-alert is-warning" role="status">
                <strong>Submitted — Pending Admin Review.</strong> All required documents are on
                file. You can still replace any image below if needed.
              </div>
            )}

            <section className="verify-grid">
              {renderUploadCard(
                'GOV_ID',
                'Government ID',
                'National ID, passport, or driver’s license photo.'
              )}
              {requiredGestures.map(gesture =>
                renderUploadCard(
                  gesture,
                  GESTURE_LABELS[gesture].title,
                  GESTURE_LABELS[gesture].instruction
                )
              )}
            </section>
          </>
        )}
      </main>
    </div>
  )
}
