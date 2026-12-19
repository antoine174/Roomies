import { useRef, useState, type ChangeEvent, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { Clock } from 'lucide-react'
import Navbar from '../components/Navbar'
import { useAuth } from '../context/AuthContext'
import { createListing, isListerNotVerifiedError, uploadListingMedia } from '../api/listingApi'
import type { GenderRestriction, ListingType } from '../types/listing'

const MAX_IMAGE_BYTES = 10 * 1024 * 1024
const MAX_VIDEO_BYTES = 100 * 1024 * 1024

interface UploadRow {
  file: File
  name: string
  status: 'waiting' | 'uploading' | 'done' | 'error'
  progress: number
  error?: string
}

const AREAS: ReadonlyArray<{ id: number; name: string; governate: string }> = [
  { id: 1, name: 'Camp Caesar', governate: 'Alexandria' },
  { id: 2, name: 'Smouha', governate: 'Alexandria' },
  { id: 3, name: 'Sidi Gaber', governate: 'Alexandria' },
  { id: 4, name: 'Miami', governate: 'Alexandria' },
  { id: 5, name: 'Nasr City', governate: 'Cairo' },
  { id: 6, name: 'Maadi', governate: 'Cairo' },
  { id: 7, name: 'Heliopolis', governate: 'Cairo' },
]

function getTodayIso(): string {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatFileSize(bytes: number): string {
  if (bytes < 1024 * 1024) {
    return `${Math.max(1, Math.round(bytes / 1024))} KB`
  }
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

function validateSelectedFile(file: File): string | null {
  const isImage = file.type.startsWith('image/')
  const isVideo = file.type.startsWith('video/')
  if (!isImage && !isVideo) {
    return `"${file.name}" is not supported. Only images and videos are allowed.`
  }
  if (isImage && file.size > MAX_IMAGE_BYTES) {
    return `"${file.name}" exceeds the 10 MB image limit.`
  }
  if (isVideo && file.size > MAX_VIDEO_BYTES) {
    return `"${file.name}" exceeds the 100 MB video limit.`
  }
  return null
}

function formatUploadError(err: unknown, fallback: string): string {
  const status =
    typeof err === 'object' && err !== null && 'status' in err
      ? Number((err as { status: unknown }).status)
      : null

  if (err instanceof Error) {
    const trimmed = err.message.trim()
    if (trimmed.startsWith('{')) {
      try {
        const parsed = JSON.parse(trimmed) as { message?: unknown }
        if (typeof parsed.message === 'string' && parsed.message.trim().length > 0) {
          return parsed.message.trim()
        }
      } catch {
        // fall through to status-based message
      }
    } else if (trimmed.length > 0) {
      return trimmed
    }
  }

  if (status === 400) {
    return 'Some listing details are invalid. Please check capacity, available spots, price, and dates.'
  }
  if (status === 401) {
    return 'Please sign in again to publish a listing.'
  }
  if (status === 403) {
    return 'You do not have permission to perform this action.'
  }
  if (status === 404) {
    return 'Listing could not be found.'
  }
  return fallback
}

export default function UploadListingPage() {
  const { user, setUser } = useAuth()
  const isPendingLister = user?.role === 'LISTER' && !user.isVerified
  const [verificationBlockedMessage, setVerificationBlockedMessage] = useState('')
  const fileInputRef = useRef<HTMLInputElement | null>(null)

  const [title, setTitle] = useState('')
  const [areaId, setAreaId] = useState<string>('1')
  const [price, setPrice] = useState('')
  const [capacity, setCapacity] = useState('')
  const [availableSpots, setAvailableSpots] = useState('')
  const [beds, setBeds] = useState('')
  const [availableFrom, setAvailableFrom] = useState('')
  const [longitude, setLongitude] = useState('29.9187')
  const [latitude, setLatitude] = useState('31.2001')
  const [addressDetails, setAddressDetails] = useState('')
  const [rentalTerms, setRentalTerms] = useState('')
  const [type, setType] = useState<ListingType>('SHARED_ROOM')
  const [genderRestriction, setGenderRestriction] = useState<GenderRestriction>('ANY')

  const [files, setFiles] = useState<File[]>([])
  const [uploadRows, setUploadRows] = useState<UploadRow[]>([])
  const [submitting, setSubmitting] = useState(false)
  const [retryingMedia, setRetryingMedia] = useState(false)
  const [partialListingId, setPartialListingId] = useState<number | null>(null)
  const [createResult, setCreateResult] = useState<{
    type: 'success' | 'error'
    message: string
  } | null>(null)

  const todayIso = getTodayIso()

  function validateForm(): string | null {
    if (!title.trim()) {
      return 'Title is required.'
    }

    const priceNum = Number(price)
    if (price.trim() === '' || !Number.isFinite(priceNum) || priceNum < 0) {
      return 'Monthly price must be 0 or greater.'
    }

    const capacityNum = Number(capacity)
    if (
      capacity.trim() === '' ||
      !Number.isInteger(capacityNum) ||
      capacityNum < 1
    ) {
      return 'Capacity must be a whole number of at least 1.'
    }

    const spotsNum = Number(availableSpots)
    if (
      availableSpots.trim() === '' ||
      !Number.isInteger(spotsNum) ||
      spotsNum < 0
    ) {
      return 'Available spots must be a whole number of 0 or greater.'
    }

    if (spotsNum > capacityNum) {
      return `Available spots (${spotsNum}) cannot exceed capacity (${capacityNum}).`
    }

    if (beds.trim() !== '') {
      const bedsNum = Number(beds)
      if (!Number.isInteger(bedsNum) || bedsNum < 0) {
        return 'Beds must be a whole number of 0 or greater.'
      }
    }

    if (availableFrom && availableFrom < todayIso) {
      return 'Available from date cannot be in the past.'
    }

    const latNum = Number(latitude)
    if (latitude.trim() === '' || !Number.isFinite(latNum) || latNum < -90 || latNum > 90) {
      return 'Latitude must be between -90 and 90.'
    }

    const lngNum = Number(longitude)
    if (longitude.trim() === '' || !Number.isFinite(lngNum) || lngNum < -180 || lngNum > 180) {
      return 'Longitude must be between -180 and 180.'
    }

    for (const file of files) {
      const fileError = validateSelectedFile(file)
      if (fileError) {
        return fileError
      }
    }

    return null
  }

  function handleFileChange(e: ChangeEvent<HTMLInputElement>) {
    const picked = Array.from(e.target.files ?? [])
    if (picked.length === 0) return

    for (const file of picked) {
      const fileError = validateSelectedFile(file)
      if (fileError) {
        setCreateResult({ type: 'error', message: fileError })
        e.target.value = ''
        return
      }
    }

    setCreateResult(null)
    setFiles(prev => [...prev, ...picked])
    e.target.value = ''
  }

  function handleRemoveFile(indexToRemove: number) {
    setFiles(prev => prev.filter((_, idx) => idx !== indexToRemove))
  }

  async function uploadFilesForListing(listingId: number, targetFiles: File[]) {
    const initialRows: UploadRow[] = targetFiles.map(file => ({
      file,
      name: file.name,
      status: 'waiting',
      progress: 0,
    }))
    setUploadRows(initialRows)

    let failedCount = 0

    for (let i = 0; i < targetFiles.length; i++) {
      setUploadRows(prev =>
        prev.map((row, idx) => (idx === i ? { ...row, status: 'uploading', error: undefined } : row))
      )
      try {
        await uploadListingMedia(listingId, targetFiles[i], progress => {
          setUploadRows(prev =>
            prev.map((row, idx) => (idx === i ? { ...row, progress } : row))
          )
        })
        setUploadRows(prev =>
          prev.map((row, idx) =>
            idx === i ? { ...row, status: 'done', progress: 100 } : row
          )
        )
      } catch (err) {
        failedCount++
        const message = formatUploadError(err, 'Upload failed.')
        setUploadRows(prev =>
          prev.map((row, idx) =>
            idx === i ? { ...row, status: 'error', error: message } : row
          )
        )
      }
    }

    return failedCount
  }

  function resetFormFields() {
    setTitle('')
    setPrice('')
    setCapacity('')
    setAvailableSpots('')
    setBeds('')
    setAvailableFrom('')
    setAddressDetails('')
    setRentalTerms('')
    setFiles([])
    setPartialListingId(null)
    if (fileInputRef.current) {
      fileInputRef.current.value = ''
    }
  }

  async function handleCreateSubmit(e: FormEvent) {
    e.preventDefault()

    const validationError = validateForm()
    if (validationError) {
      setCreateResult({ type: 'error', message: validationError })
      return
    }

    setSubmitting(true)
    setCreateResult(null)
    setPartialListingId(null)
    setUploadRows([])

    try {
      const created = await createListing({
        title: title.trim(),
        longitude: Number(longitude),
        latitude: Number(latitude),
        rentalTerms: rentalTerms.trim() || null,
        addressDetails: addressDetails.trim() || null,
        areaId: areaId ? Number(areaId) : null,
        price: Number(price),
        capacity: Number(capacity),
        beds: beds ? Number(beds) : null,
        availableSpots: Number(availableSpots),
        availableFrom: availableFrom || null,
        type,
        genderRestriction,
      })

      if (files.length === 0) {
        setCreateResult({
          type: 'success',
          message: `Listing #${created.id} ("${created.title}") created with status ${created.status}.`,
        })
        resetFormFields()
        return
      }

      const failedCount = await uploadFilesForListing(created.id, files)
      if (failedCount === 0) {
        const uploadedCount = files.length
        setCreateResult({
          type: 'success',
          message: `Listing #${created.id} ("${created.title}") created with status ${created.status} and ${uploadedCount} file${uploadedCount === 1 ? '' : 's'} uploaded.`,
        })
        resetFormFields()
      } else {
        setPartialListingId(created.id)
        setCreateResult({
          type: 'error',
          message: `Listing #${created.id} was created, but ${failedCount} file${failedCount === 1 ? '' : 's'} failed to upload. You can retry the failed uploads below.`,
        })
      }
    } catch (err) {
      if (isListerNotVerifiedError(err)) {
        const msg = formatUploadError(
          err,
          'Identity verification and admin approval are required before publishing listings.'
        )
        setVerificationBlockedMessage(msg)
        if (user) {
          setUser({ ...user, isVerified: false })
        }
        return
      }
      setCreateResult({
        type: 'error',
        message: formatUploadError(err, 'Failed to create listing. Please try again.'),
      })
    } finally {
      setSubmitting(false)
    }
  }

  async function handleRetryFailedUploads() {
    if (partialListingId === null) return
    const failedFiles = uploadRows.filter(row => row.status === 'error').map(row => row.file)
    if (failedFiles.length === 0) return

    setRetryingMedia(true)
    setCreateResult(null)
    try {
      const failedCount = await uploadFilesForListing(partialListingId, failedFiles)
      if (failedCount === 0) {
        setCreateResult({
          type: 'success',
          message: `All remaining files uploaded for listing #${partialListingId}.`,
        })
        resetFormFields()
      } else {
        setCreateResult({
          type: 'error',
          message: `${failedCount} file${failedCount === 1 ? '' : 's'} still failed to upload for listing #${partialListingId}.`,
        })
      }
    } finally {
      setRetryingMedia(false)
    }
  }

  if (isPendingLister || verificationBlockedMessage) {
    return (
      <div className="page-shell">
        <Navbar />
        <main className="page-container narrow-container">
          <section className="surface-card verification-gate-card" role="status">
            <div className="verification-gate-top">
              <span className="eyebrow">ACCOUNT STATUS</span>
              <span className="status-pill is-pending">
                <Clock size={12} aria-hidden="true" />
                Pending Verification
              </span>
            </div>
            <h1 className="page-title verification-gate-title">Verification Required</h1>
            <p className="page-subtitle verification-gate-copy">
              {verificationBlockedMessage ||
                'Identity verification and admin approval are required before publishing listings.'}
            </p>
            <div className="verification-gate-actions">
              <Link to="/verify-identity" className="btn-editorial-primary">
                Verify Identity
              </Link>
              <Link to="/" className="btn-editorial-ghost">
                ← Back to Listings
              </Link>
            </div>
          </section>
        </main>
      </div>
    )
  }

  const busy = submitting || retryingMedia
  const hasFailedUploads =
    partialListingId !== null && uploadRows.some(row => row.status === 'error')

  return (
    <div className="page-shell">
      <Navbar />

      <main className="page-container narrow-container">
        <section className="page-header-card">
          <div className="page-header-row">
            <div>
              <span className="eyebrow">PUBLISH // UPLOAD LISTING</span>
              <h1 className="page-title">Upload a New Listing</h1>
              <p className="page-subtitle">
                Enter your listing details and attach photos or videos to publish in one step.
              </p>
            </div>
            <Link to="/" className="btn-editorial-ghost btn-sm">
              ← Back to Listings
            </Link>
          </div>
        </section>

        {createResult && (
          <div
            className={`editorial-alert ${
              createResult.type === 'success' ? 'is-success' : 'is-error'
            }`}
            role={createResult.type === 'error' ? 'alert' : 'status'}
          >
            {createResult.message}
          </div>
        )}

        <form className="surface-card" noValidate onSubmit={handleCreateSubmit}>
          <div className="section-head">
            <div>
              <span className="eyebrow">LISTING FORM</span>
              <h2 className="section-title">Listing Details &amp; Media</h2>
            </div>
          </div>

          <div className="form-grid">
            <div className="field-block span-2">
              <label htmlFor="title">Title *</label>
              <input
                id="title"
                type="text"
                required
                maxLength={255}
                placeholder="e.g. Sunlit Room in Smouha"
                value={title}
                onChange={e => setTitle(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="areaId">Area</label>
              <select
                id="areaId"
                value={areaId}
                onChange={e => setAreaId(e.target.value)}
              >
                {AREAS.map(a => (
                  <option key={a.id} value={a.id}>
                    {a.name} ({a.governate})
                  </option>
                ))}
              </select>
            </div>

            <div className="field-block">
              <label htmlFor="price">Monthly Price (EGP) *</label>
              <input
                id="price"
                type="number"
                required
                min="0"
                step="any"
                placeholder="3500"
                value={price}
                onChange={e => setPrice(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="type">Listing Type *</label>
              <select
                id="type"
                value={type}
                onChange={e => setType(e.target.value as ListingType)}
              >
                <option value="SHARED_ROOM">SHARED_ROOM</option>
                <option value="PRIVATE_ROOM">PRIVATE_ROOM</option>
                <option value="APARTMENT">APARTMENT</option>
              </select>
            </div>

            <div className="field-block">
              <label htmlFor="gender">Gender Restriction *</label>
              <select
                id="gender"
                value={genderRestriction}
                onChange={e => setGenderRestriction(e.target.value as GenderRestriction)}
              >
                <option value="ANY">ANY</option>
                <option value="MALE">MALE</option>
                <option value="FEMALE">FEMALE</option>
              </select>
            </div>

            <div className="field-block">
              <label htmlFor="capacity">Capacity *</label>
              <input
                id="capacity"
                type="number"
                required
                min="1"
                placeholder="3"
                value={capacity}
                onChange={e => setCapacity(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="availableSpots">Available Spots *</label>
              <input
                id="availableSpots"
                type="number"
                required
                min="0"
                placeholder="1"
                value={availableSpots}
                onChange={e => setAvailableSpots(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="beds">Beds</label>
              <input
                id="beds"
                type="number"
                min="0"
                placeholder="2"
                value={beds}
                onChange={e => setBeds(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="availableFrom">Available From</label>
              <input
                id="availableFrom"
                type="date"
                min={todayIso}
                value={availableFrom}
                onChange={e => setAvailableFrom(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="latitude">Latitude *</label>
              <input
                id="latitude"
                type="number"
                step="any"
                required
                value={latitude}
                onChange={e => setLatitude(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="longitude">Longitude *</label>
              <input
                id="longitude"
                type="number"
                step="any"
                required
                value={longitude}
                onChange={e => setLongitude(e.target.value)}
              />
            </div>

            <div className="field-block span-2">
              <label htmlFor="addressDetails">Address Details</label>
              <input
                id="addressDetails"
                type="text"
                maxLength={255}
                placeholder="Building 4, floor 2"
                value={addressDetails}
                onChange={e => setAddressDetails(e.target.value)}
              />
            </div>

            <div className="field-block span-2">
              <label htmlFor="rentalTerms">Rental Terms</label>
              <textarea
                id="rentalTerms"
                rows={3}
                placeholder="Minimum stay, deposit, utilities, house rules..."
                value={rentalTerms}
                onChange={e => setRentalTerms(e.target.value)}
              />
            </div>

            <div className="field-block span-2">
              <label htmlFor="mediaFiles">Photos / Videos</label>
              <input
                ref={fileInputRef}
                id="mediaFiles"
                type="file"
                multiple
                accept="image/*,video/*"
                disabled={busy}
                onChange={handleFileChange}
              />
              <span className="section-sub">
                Optional. You can select multiple files (images up to 10 MB, videos up to 100 MB).
                The first image becomes the cover photo.
              </span>
            </div>
          </div>

          {files.length > 0 && uploadRows.length === 0 && (
            <div className="upload-list">
              {files.map((file, idx) => (
                <div className="upload-row" key={`${file.name}-${file.size}-${idx}`}>
                  <div className="upload-row-meta">
                    <span>
                      <strong>{file.name}</strong>{' '}
                      <span className="mono-caption">
                        ({formatFileSize(file.size)}{idx === 0 && file.type.startsWith('image/') ? ' · COVER' : ''})
                      </span>
                    </span>
                    <button
                      type="button"
                      className="btn-editorial-ghost btn-sm"
                      disabled={busy}
                      onClick={() => handleRemoveFile(idx)}
                    >
                      Remove
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}

          {uploadRows.length > 0 && (
            <div className="upload-list">
              {uploadRows.map((row, idx) => (
                <div className="upload-row" key={`${row.name}-${idx}`}>
                  <div className="upload-row-meta">
                    <strong>{row.name}</strong>
                    <span className="mono-caption">
                      {row.status.toUpperCase()} · {row.progress}%
                    </span>
                  </div>
                  <div className="progress-track">
                    <div className="progress-fill" style={{ width: `${row.progress}%` }} />
                  </div>
                  {row.error && <span className="upload-err">{row.error}</span>}
                </div>
              ))}
            </div>
          )}

          <div className="form-actions">
            <button type="submit" className="btn-editorial-primary" disabled={busy}>
              {submitting
                ? files.length > 0
                  ? 'Creating & Uploading…'
                  : 'Creating Listing…'
                : files.length > 0
                  ? `Create Listing (${files.length} File${files.length === 1 ? '' : 's'})`
                  : 'Create Listing'}
            </button>

            {hasFailedUploads && (
              <button
                type="button"
                className="btn-editorial-ghost"
                disabled={busy}
                onClick={() => void handleRetryFailedUploads()}
              >
                {retryingMedia ? 'Retrying Uploads…' : 'Retry Failed Uploads'}
              </button>
            )}
          </div>
        </form>
      </main>
    </div>
  )
}