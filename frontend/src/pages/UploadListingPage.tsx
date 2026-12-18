import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { Clock } from 'lucide-react'
import Navbar from '../components/Navbar'
import { useAuth } from '../context/AuthContext'
import { createListing, isListerNotVerifiedError, uploadListingMedia } from '../api/listingApi'
import type { GenderRestriction, ListingType } from '../types/listing'

interface UploadRow {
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

export default function UploadListingPage() {
  const { user, setUser } = useAuth()
  const isPendingLister = user?.role === 'LISTER' && !user.isVerified
  const [verificationBlockedMessage, setVerificationBlockedMessage] = useState('')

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

  const [createdListingId, setCreatedListingId] = useState<string>('')
  const [creating, setCreating] = useState(false)
  const [createResult, setCreateResult] = useState<{
    type: 'success' | 'error'
    message: string
  } | null>(null)

  const [files, setFiles] = useState<File[]>([])
  const [uploadRows, setUploadRows] = useState<UploadRow[]>([])
  const [uploading, setUploading] = useState(false)

  async function handleCreateSubmit(e: FormEvent) {
    e.preventDefault()
    setCreating(true)
    setCreateResult(null)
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

      setCreatedListingId(String(created.id))
      setCreateResult({
        type: 'success',
        message: `Listing #${created.id} ("${created.title}") created with status ${created.status}.`,
      })
    } catch (err) {
      if (isListerNotVerifiedError(err)) {
        const msg =
          err instanceof Error
            ? err.message
            : 'Identity verification and admin approval are required before publishing listings.'
        setVerificationBlockedMessage(msg)
        if (user) {
          setUser({ ...user, isVerified: false })
        }
        return
      }
      setCreateResult({
        type: 'error',
        message: err instanceof Error ? err.message : 'Failed to create listing',
      })
    } finally {
      setCreating(false)
    }
  }

  async function handleMediaUpload() {
    const id = Number(createdListingId)
    if (!id) {
      setCreateResult({
        type: 'error',
        message: 'Create a listing in Step 1 or enter a valid Listing ID first.',
      })
      return
    }
    if (files.length === 0) {
      setCreateResult({
        type: 'error',
        message: 'Choose at least one image or video file to upload.',
      })
      return
    }

    setUploading(true)
    setCreateResult(null)
    setUploadRows(files.map(f => ({ name: f.name, status: 'waiting', progress: 0 })))

    for (let i = 0; i < files.length; i++) {
      setUploadRows(prev =>
        prev.map((row, idx) => (idx === i ? { ...row, status: 'uploading' } : row))
      )
      try {
        await uploadListingMedia(id, files[i], progress => {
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
        const status =
          typeof err === 'object' && err !== null && 'status' in err
            ? Number((err as { status: unknown }).status)
            : null
        const message =
          status === 404
            ? 'There is no such ID'
            : err instanceof Error
              ? err.message
              : 'Upload failed'
        setCreateResult({ type: 'error', message })
        setUploadRows(prev =>
          prev.map((row, idx) =>
            idx === i
              ? {
                  ...row,
                  status: 'error',
                  error: message,
                }
              : row
          )
        )
      }
    }
    setUploading(false)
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
              <button
                type="button"
                className="btn-editorial-primary"
                disabled
                title="Identity verification upload will be available soon."
              >
                Verify Identity — Coming Soon
              </button>
              <Link to="/" className="btn-editorial-ghost">
                ← Back to Listings
              </Link>
            </div>
          </section>
        </main>
      </div>
    )
  }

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
                Create a listing record (`POST /listings`) and attach photos or videos via
                signed Cloudinary uploads.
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
            role="status"
          >
            {createResult.message}
          </div>
        )}

        <form className="surface-card" onSubmit={handleCreateSubmit}>
          <div className="section-head">
            <div>
              <span className="eyebrow">STEP 01</span>
              <h2 className="section-title">Listing Details</h2>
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
          </div>

          <div className="form-actions">
            <button type="submit" className="btn-editorial-primary" disabled={creating}>
              {creating ? 'Creating Listing…' : 'Create Listing'}
            </button>
          </div>
        </form>

        <section className="surface-card">
          <div className="section-head">
            <div>
              <span className="eyebrow">STEP 02</span>
              <h2 className="section-title">Upload Photos / Videos</h2>
              <p className="section-sub">
                Images up to 10MB, videos up to 100MB. The first uploaded image becomes the cover.
              </p>
            </div>
          </div>

          <div className="form-grid">
            <div className="field-block">
              <label htmlFor="listingId">Listing ID</label>
              <input
                id="listingId"
                type="number"
                placeholder="Auto-filled from Step 01"
                value={createdListingId}
                onChange={e => setCreatedListingId(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="mediaFiles">Select Media Files</label>
              <input
                id="mediaFiles"
                type="file"
                multiple
                accept="image/*,video/*"
                onChange={e => setFiles(Array.from(e.target.files ?? []))}
              />
            </div>
          </div>

          {uploadRows.length > 0 && (
            <div className="upload-list">
              {uploadRows.map((row, idx) => (
                <div className="upload-row" key={idx}>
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
            <button
              type="button"
              className="btn-editorial-primary"
              disabled={uploading}
              onClick={handleMediaUpload}
            >
              {uploading
                ? 'Uploading Media…'
                : `Upload ${files.length} File${files.length === 1 ? '' : 's'}`}
            </button>
          </div>
        </section>
      </main>
    </div>
  )
}
