import { useState, useEffect, type FormEvent } from 'react'
import {
  type ListingCardDto,
  type ListingDetailsDto,
  type ListingType,
  type GenderRestriction,
  getListings,
  getListingDetails,
  createListing,
  uploadListingMediaFile,
} from '../api'

interface ListingsStudioProps {
  mode: 'browse' | 'publish'
  onSwitchMode: (mode: 'browse' | 'publish') => void
}

interface MediaUploadRow {
  name: string
  status: 'waiting' | 'uploading' | 'done' | 'error'
  progress: number
  url?: string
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

function formatType(type: ListingType): string {
  switch (type) {
    case 'SHARED_ROOM':
      return 'Shared Room'
    case 'PRIVATE_ROOM':
      return 'Private Room'
    case 'APARTMENT':
      return 'Full Apartment'
  }
}

function formatGender(g: GenderRestriction): string {
  switch (g) {
    case 'FEMALE':
      return 'Female Only'
    case 'MALE':
      return 'Male Only'
    case 'ANY':
      return 'Open / Co-Ed'
  }
}

export default function ListingsStudio({ mode, onSwitchMode }: ListingsStudioProps) {
  // Browse state
  const [listings, setListings] = useState<ListingCardDto[]>([])
  const [loadingList, setLoadingList] = useState(true)
  const [listError, setListError] = useState('')
  const [typeFilter, setTypeFilter] = useState<ListingType | 'ALL'>('ALL')
  const [genderFilter, setGenderFilter] = useState<GenderRestriction | 'ALL'>('ALL')
  const [onlyAvailable, setOnlyAvailable] = useState(false)

  // Detail modal / drawer state
  const [selectedDetails, setSelectedDetails] = useState<ListingDetailsDto | null>(null)
  const [loadingDetails, setLoadingDetails] = useState(false)

  // Publish state
  const [title, setTitle] = useState('Sunlit Room near Engineering Faculty')
  const [areaId, setAreaId] = useState<number>(1)
  const [price, setPrice] = useState('3500')
  const [capacity, setCapacity] = useState('3')
  const [availableSpots, setAvailableSpots] = useState('1')
  const [beds, setBeds] = useState('2')
  const [availableFrom, setAvailableFrom] = useState('2026-12-15')
  const [longitude, setLongitude] = useState('29.9187')
  const [latitude, setLatitude] = useState('31.2001')
  const [addressDetails, setAddressDetails] = useState('Building 14, 3rd Floor, Camp Caesar')
  const [rentalTerms, setRentalTerms] = useState(
    'Minimum stay 6 months. Utilities shared. Quiet study hours after 10 PM.'
  )
  const [type, setType] = useState<ListingType>('SHARED_ROOM')
  const [genderRestriction, setGenderRestriction] = useState<GenderRestriction>('ANY')

  const [createdListingId, setCreatedListingId] = useState<number | null>(null)
  const [files, setFiles] = useState<File[]>([])
  const [uploadRows, setUploadRows] = useState<MediaUploadRow[]>([])
  const [publishing, setPublishing] = useState(false)
  const [uploadingMedia, setUploadingMedia] = useState(false)
  const [publishFeedback, setPublishFeedback] = useState<{
    type: 'success' | 'error'
    message: string
  } | null>(null)

  useEffect(() => {
    if (mode !== 'browse') return
    let active = true
    getListings(0, 24)
      .then(pageData => {
        if (active) {
          setListings(pageData.content || [])
          setListError('')
        }
      })
      .catch(err => {
        if (active) {
          setListError(err instanceof Error ? err.message : 'Failed to load listings')
        }
      })
      .finally(() => {
        if (active) setLoadingList(false)
      })
    return () => {
      active = false
    }
  }, [mode])

  async function handleInspectListing(id: number) {
    setLoadingDetails(true)
    try {
      const details = await getListingDetails(id)
      setSelectedDetails(details)
    } catch {
      const card = listings.find(l => l.id === id)
      if (card) {
        setSelectedDetails({
          ...card,
          longitude: 29.9187,
          latitude: 31.2001,
          addressDetails: card.areaName
            ? `${card.areaName}, ${card.governateName || ''}`
            : 'Verified Residence',
          rentalTerms: 'Standard household terms apply.',
          imageUrls: card.coverUrl ? [card.coverUrl] : [],
        })
      }
    } finally {
      setLoadingDetails(false)
    }
  }

  async function handleCreateSubmit(e: FormEvent) {
    e.preventDefault()
    setPublishing(true)
    setPublishFeedback(null)
    try {
      const created = await createListing({
        title: title.trim(),
        longitude: Number(longitude),
        latitude: Number(latitude),
        rentalTerms: rentalTerms.trim() || null,
        addressDetails: addressDetails.trim() || null,
        areaId,
        price: Number(price),
        capacity: Number(capacity),
        beds: beds ? Number(beds) : null,
        availableSpots: Number(availableSpots),
        availableFrom: availableFrom || null,
        type,
        genderRestriction,
      })

      setCreatedListingId(created.id)
      setPublishFeedback({
        type: 'success',
        message: `Listing #${created.id} ("${created.title}") created with status ${created.status}. You can now attach photos or videos below, or view it in the Directory.`,
      })
    } catch (err) {
      setPublishFeedback({
        type: 'error',
        message: err instanceof Error ? err.message : 'Could not publish listing',
      })
    } finally {
      setPublishing(false)
    }
  }

  async function handleMediaUpload() {
    if (!createdListingId) {
      setPublishFeedback({
        type: 'error',
        message: 'Create a listing in Step 01 first (or enter a Listing ID).',
      })
      return
    }
    if (files.length === 0) {
      setPublishFeedback({
        type: 'error',
        message: 'Select at least one image or video file to upload.',
      })
      return
    }

    setUploadingMedia(true)
    setPublishFeedback(null)
    const initialRows: MediaUploadRow[] = files.map(f => ({
      name: f.name,
      status: 'waiting',
      progress: 0,
    }))
    setUploadRows(initialRows)

    for (let i = 0; i < files.length; i++) {
      setUploadRows(prev =>
        prev.map((row, idx) => (idx === i ? { ...row, status: 'uploading' } : row))
      )
      try {
        const res = await uploadListingMediaFile(createdListingId, files[i], pct => {
          setUploadRows(prev =>
            prev.map((row, idx) => (idx === i ? { ...row, progress: pct } : row))
          )
        })
        setUploadRows(prev =>
          prev.map((row, idx) =>
            idx === i
              ? { ...row, status: 'done', progress: 100, url: res.secure_url }
              : row
          )
        )
      } catch (err) {
        setUploadRows(prev =>
          prev.map((row, idx) =>
            idx === i
              ? {
                  ...row,
                  status: 'error',
                  error: err instanceof Error ? err.message : 'Upload failed',
                }
              : row
          )
        )
      }
    }

    setUploadingMedia(false)
  }

  const filteredListings = listings.filter(item => {
    if (typeFilter !== 'ALL' && item.type !== typeFilter) return false
    if (genderFilter !== 'ALL' && item.genderRestriction !== genderFilter) return false
    if (onlyAvailable && item.availableSpots <= 0) return false
    return true
  })

  if (mode === 'publish') {
    return (
      <div className="habits-workspace">
        <div className="matrix-header">
          <div className="matrix-title-group">
            <span className="eyebrow">RESIDENCE REGISTRY // NEW SUBMISSION</span>
            <h2 className="matrix-title">Publish a Co-Living Residence</h2>
            <p className="matrix-subtitle">
              Register an apartment, private room, or shared space in the Rommies directory
              and upload verified photos directly to Cloudinary.
            </p>
          </div>
        </div>

        {publishFeedback && (
          <div
            className={`dock-feedback ${
              publishFeedback.type === 'success' ? 'is-success' : 'is-error'
            }`}
            role="status"
          >
            {publishFeedback.message}
          </div>
        )}

        <form className="publish-card" onSubmit={handleCreateSubmit}>
          <div className="ledger-head">
            <div className="ledger-head-left">
              <span className="ledger-index">01</span>
              <div>
                <h3 className="ledger-title">Architectural &amp; Lease Specifications</h3>
                <p className="ledger-desc">
                  Define the neighborhood, monthly rent, capacity, and household rules.
                </p>
              </div>
            </div>
            <span className="ledger-counter">STEP 1 OF 2</span>
          </div>

          <div className="publish-form-grid">
            <div className="field-block span-2">
              <label htmlFor="list-title">Residence Headline</label>
              <input
                id="list-title"
                type="text"
                value={title}
                onChange={e => setTitle(e.target.value)}
                required
              />
            </div>

            <div className="field-block">
              <label htmlFor="list-area">Neighborhood / Area</label>
              <select
                id="list-area"
                className="editorial-select"
                value={areaId}
                onChange={e => setAreaId(Number(e.target.value))}
              >
                {AREAS.map(a => (
                  <option key={a.id} value={a.id}>
                    {a.name} ({a.governate})
                  </option>
                ))}
              </select>
            </div>

            <div className="field-block">
              <label htmlFor="list-price">Monthly Rent (EGP)</label>
              <input
                id="list-price"
                type="number"
                min="0"
                step="50"
                value={price}
                onChange={e => setPrice(e.target.value)}
                required
              />
            </div>

            <div className="field-block">
              <label htmlFor="list-type">Space Typology</label>
              <select
                id="list-type"
                className="editorial-select"
                value={type}
                onChange={e => setType(e.target.value as ListingType)}
              >
                <option value="SHARED_ROOM">Shared Room</option>
                <option value="PRIVATE_ROOM">Private Room</option>
                <option value="APARTMENT">Full Apartment</option>
              </select>
            </div>

            <div className="field-block">
              <label htmlFor="list-gender">Household Policy</label>
              <select
                id="list-gender"
                className="editorial-select"
                value={genderRestriction}
                onChange={e => setGenderRestriction(e.target.value as GenderRestriction)}
              >
                <option value="ANY">Open / Co-Ed</option>
                <option value="FEMALE">Female Residents Only</option>
                <option value="MALE">Male Residents Only</option>
              </select>
            </div>

            <div className="field-block">
              <label htmlFor="list-cap">Total Capacity</label>
              <input
                id="list-cap"
                type="number"
                min="1"
                value={capacity}
                onChange={e => setCapacity(e.target.value)}
                required
              />
            </div>

            <div className="field-block">
              <label htmlFor="list-spots">Available Spots</label>
              <input
                id="list-spots"
                type="number"
                min="0"
                max={capacity}
                value={availableSpots}
                onChange={e => setAvailableSpots(e.target.value)}
                required
              />
            </div>

            <div className="field-block">
              <label htmlFor="list-beds">Beds Count</label>
              <input
                id="list-beds"
                type="number"
                min="0"
                value={beds}
                onChange={e => setBeds(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="list-date">Available From</label>
              <input
                id="list-date"
                type="date"
                value={availableFrom}
                onChange={e => setAvailableFrom(e.target.value)}
              />
            </div>

            <div className="field-block">
              <label htmlFor="list-lat">Latitude</label>
              <input
                id="list-lat"
                type="number"
                step="any"
                value={latitude}
                onChange={e => setLatitude(e.target.value)}
                required
              />
            </div>

            <div className="field-block">
              <label htmlFor="list-lng">Longitude</label>
              <input
                id="list-lng"
                type="number"
                step="any"
                value={longitude}
                onChange={e => setLongitude(e.target.value)}
                required
              />
            </div>

            <div className="field-block span-2">
              <label htmlFor="list-addr">Street &amp; Building Details</label>
              <input
                id="list-addr"
                type="text"
                value={addressDetails}
                onChange={e => setAddressDetails(e.target.value)}
              />
            </div>

            <div className="field-block span-2">
              <label htmlFor="list-terms">Lease &amp; House Rules</label>
              <textarea
                id="list-terms"
                rows={2}
                value={rentalTerms}
                onChange={e => setRentalTerms(e.target.value)}
              />
            </div>
          </div>

          <div className="publish-actions">
            <button type="submit" className="btn-editorial-primary" disabled={publishing}>
              {publishing ? 'Registering Residence…' : '01 · Create Listing Record'}
            </button>
            {createdListingId && (
              <span className="mono-tag">
                ACTIVE LISTING ID: #{createdListingId}
              </span>
            )}
          </div>
        </form>

        <section className="publish-card">
          <div className="ledger-head">
            <div className="ledger-head-left">
              <span className="ledger-index">02</span>
              <div>
                <h3 className="ledger-title">Cloudinary Media Portfolio</h3>
                <p className="ledger-desc">
                  Upload photos (up to 10MB) or video walkthroughs (up to 100MB). The first
                  image becomes the cover photo.
                </p>
              </div>
            </div>
            <span className="ledger-counter">STEP 2 OF 2</span>
          </div>

          <div className="publish-form-grid">
            <div className="field-block">
              <label htmlFor="media-list-id">Target Listing ID</label>
              <input
                id="media-list-id"
                type="number"
                placeholder="Auto-filled after Step 01 (or enter 1, 2, 3)"
                value={createdListingId ?? ''}
                onChange={e =>
                  setCreatedListingId(e.target.value ? Number(e.target.value) : null)
                }
              />
            </div>

            <div className="field-block">
              <label htmlFor="media-files">Select Images or Videos</label>
              <input
                id="media-files"
                type="file"
                multiple
                accept="image/*,video/*"
                onChange={e => setFiles(Array.from(e.target.files ?? []))}
              />
            </div>
          </div>

          {uploadRows.length > 0 && (
            <div className="upload-progress-list">
              {uploadRows.map((row, idx) => (
                <div className="upload-progress-item" key={idx}>
                  <div className="upload-progress-meta">
                    <strong>{row.name}</strong>
                    <span className="mono-caption">
                      {row.status.toUpperCase()} · {row.progress}%
                    </span>
                  </div>
                  <div className="proportion-bar">
                    <div
                      className="proportion-personal"
                      style={{ width: `${row.progress}%` }}
                    />
                  </div>
                  {row.error && <span className="upload-err">{row.error}</span>}
                </div>
              ))}
            </div>
          )}

          <div className="publish-actions">
            <button
              type="button"
              className="btn-editorial-primary"
              onClick={handleMediaUpload}
              disabled={uploadingMedia}
            >
              {uploadingMedia
                ? 'Uploading to Cloudinary…'
                : `02 · Upload ${files.length} Media File${files.length === 1 ? '' : 's'}`}
            </button>

            <button
              type="button"
              className="btn-editorial-ghost"
              onClick={() => onSwitchMode('browse')}
            >
              View in Listings Directory →
            </button>
          </div>
        </section>
      </div>
    )
  }

  return (
    <div className="habits-workspace">
      <div className="matrix-header">
        <div className="matrix-title-group">
          <div className="matrix-header-top">
            <span className="eyebrow">RESIDENTIAL DIRECTORY // CO-LIVING SPACES</span>
            <button
              type="button"
              className="btn-editorial-primary btn-sm"
              onClick={() => onSwitchMode('publish')}
            >
              + Publish Residence
            </button>
          </div>
          <h2 className="matrix-title">Verified Co-Living Residences</h2>
          <p className="matrix-subtitle">
            Explore shared rooms, private quarters, and full apartments across Alexandria and
            Cairo. Click any listing to inspect full lease terms and coordinates.
          </p>
        </div>

        <div className="matrix-toolbar">
          <div className="filter-tabs" role="tablist" aria-label="Filter by space type">
            <button
              type="button"
              className={`filter-tab ${typeFilter === 'ALL' ? 'is-active' : ''}`}
              onClick={() => setTypeFilter('ALL')}
            >
              All Spaces <span>{listings.length}</span>
            </button>
            <button
              type="button"
              className={`filter-tab ${typeFilter === 'SHARED_ROOM' ? 'is-active' : ''}`}
              onClick={() => setTypeFilter('SHARED_ROOM')}
            >
              Shared Rooms
            </button>
            <button
              type="button"
              className={`filter-tab ${typeFilter === 'PRIVATE_ROOM' ? 'is-active' : ''}`}
              onClick={() => setTypeFilter('PRIVATE_ROOM')}
            >
              Private Rooms
            </button>
            <button
              type="button"
              className={`filter-tab ${typeFilter === 'APARTMENT' ? 'is-active' : ''}`}
              onClick={() => setTypeFilter('APARTMENT')}
            >
              Apartments
            </button>
          </div>

          <div className="toolbar-controls">
            <select
              className="editorial-select select-pill"
              value={genderFilter}
              onChange={e => setGenderFilter(e.target.value as GenderRestriction | 'ALL')}
              aria-label="Filter by gender policy"
            >
              <option value="ALL">All Policies</option>
              <option value="ANY">Open / Co-Ed</option>
              <option value="FEMALE">Female Only</option>
              <option value="MALE">Male Only</option>
            </select>

            <button
              type="button"
              className={`filter-tab ${onlyAvailable ? 'is-active' : ''}`}
              onClick={() => setOnlyAvailable(prev => !prev)}
            >
              Open Spots Only
            </button>
          </div>
        </div>
      </div>

      {listError && <div className="editorial-alert is-error">{listError}</div>}

      {loadingList ? (
        <div className="ledger-loading">
          <div className="editorial-spinner" />
          <span className="mono-caption">LOADING RESIDENCE DIRECTORY…</span>
        </div>
      ) : filteredListings.length === 0 ? (
        <div className="empty-ledger">
          <span className="eyebrow">NO MATCHING RESIDENCES</span>
          <h3>No spaces match your filter</h3>
          <p>Reset your space filters or publish a new residence to the directory.</p>
          <button
            type="button"
            className="btn-editorial-ghost"
            onClick={() => {
              setTypeFilter('ALL')
              setGenderFilter('ALL')
              setOnlyAvailable(false)
            }}
          >
            Reset Directory Filters
          </button>
        </div>
      ) : (
        <div className="listings-grid">
          {filteredListings.map((item, idx) => (
            <article
              key={item.id}
              className="listing-arch-card"
              onClick={() => void handleInspectListing(item.id)}
            >
              <div className="listing-visual">
                {item.coverUrl ? (
                  <img
                    src={item.coverUrl}
                    alt={item.title}
                    className="listing-cover-img"
                    onError={e => {
                      ;(e.target as HTMLImageElement).style.display = 'none'
                    }}
                  />
                ) : null}
                <div className="listing-visual-overlay">
                  <span className="mono-tag listing-index-tag">
                    NO. {String(item.id ?? idx + 1).padStart(2, '0')}
                  </span>
                  <span
                    className={`cat-pill ${
                      item.availableSpots > 0 ? 'cat-religious' : 'cat-personal'
                    }`}
                  >
                    {item.availableSpots > 0
                      ? `${item.availableSpots} of ${item.capacity} spots open`
                      : 'Fully Occupied'}
                  </span>
                </div>
              </div>

              <div className="listing-arch-body">
                <div className="listing-loc-line">
                  <span className="eyebrow">
                    {[item.areaName, item.governateName].filter(Boolean).join(' · ') ||
                      'ALEXANDRIA / CAIRO'}
                  </span>
                  <span className="mono-caption">{formatType(item.type)}</span>
                </div>

                <h3 className="listing-arch-title">{item.title}</h3>

                <div className="listing-arch-foot">
                  <div className="listing-price-block">
                    <span className="listing-price-num">
                      {Number(item.price).toLocaleString()} EGP
                    </span>
                    <span className="mono-caption">/ MONTH</span>
                  </div>

                  <span className="role-stamp">{formatGender(item.genderRestriction)}</span>
                </div>
              </div>
            </article>
          ))}
        </div>
      )}

      {/* Selected Listing Details Drawer / Card */}
      {(selectedDetails || loadingDetails) && (
        <section className="listing-detail-drawer" aria-live="polite">
          {loadingDetails ? (
            <div className="mono-caption">LOADING RESIDENCE DOSSIER…</div>
          ) : (
            selectedDetails && (
              <>
                <div className="ledger-head">
                  <div className="ledger-head-left">
                    <span className="ledger-index">#{selectedDetails.id}</span>
                    <div>
                      <span className="eyebrow">
                        {[selectedDetails.areaName, selectedDetails.governateName]
                          .filter(Boolean)
                          .join(' · ')}
                      </span>
                      <h3 className="ledger-title">{selectedDetails.title}</h3>
                      <p className="ledger-desc">{selectedDetails.addressDetails}</p>
                    </div>
                  </div>
                  <button
                    type="button"
                    className="btn-editorial-ghost btn-sm"
                    onClick={() => setSelectedDetails(null)}
                  >
                    Close Dossier ×
                  </button>
                </div>

                <div className="detail-specs-strip">
                  <div>
                    <span className="mono-caption">MONTHLY RENT</span>
                    <strong>{Number(selectedDetails.price).toLocaleString()} EGP</strong>
                  </div>
                  <div>
                    <span className="mono-caption">TYPOLOGY</span>
                    <strong>{formatType(selectedDetails.type)}</strong>
                  </div>
                  <div>
                    <span className="mono-caption">AVAILABILITY</span>
                    <strong>
                      {selectedDetails.availableSpots} / {selectedDetails.capacity} Spots
                    </strong>
                  </div>
                  <div>
                    <span className="mono-caption">COORDINATES</span>
                    <strong>
                      {selectedDetails.latitude}°, {selectedDetails.longitude}°
                    </strong>
                  </div>
                </div>

                {selectedDetails.rentalTerms && (
                  <p className="detail-terms">
                    <strong>Lease &amp; House Rules:</strong> {selectedDetails.rentalTerms}
                  </p>
                )}
              </>
            )
          )}
        </section>
      )}
    </div>
  )
}
