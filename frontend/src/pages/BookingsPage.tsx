import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import { useAuth } from '../context/AuthContext'
import {
  acceptBookingRequest,
  formatBookingError,
  formatBookingTimestamp,
  getBookingStatusMeta,
  getListerBookingRequests,
  getListingBookingRequests,
  getMyBookingRequests,
  getTomorrowIsoDate,
  rejectBookingRequest,
  updateBookingRequest,
  validateBookingInputs,
} from '../api/bookingApi'
import type { BookingRequestDto, BookingStatus } from '../types/booking'

type StatusFilter = 'ALL' | BookingStatus

interface PageFeedback {
  type: 'success' | 'error'
  message: string
}

function getInitials(name: string): string {
  const cleaned = name.replace(/[._-]+/g, ' ').trim()
  return (
    cleaned
      .split(/\s+/)
      .map(w => w[0])
      .join('')
      .toUpperCase()
      .slice(0, 2) || 'RM'
  )
}

export default function BookingsPage() {
  const { user } = useAuth()
  const canUseListerDashboard = user?.role !== 'SEEKER'
  const [listerDashboard, setListerDashboard] = useState(false)
  const isSeeker = user?.role === 'SEEKER' || !listerDashboard

  const [requests, setRequests] = useState<BookingRequestDto[]>([])
  const [knownListings, setKnownListings] = useState<Array<{ listId: number; title: string }>>([])
  const [selectedListingId, setSelectedListingId] = useState<number | null>(null)
  const [lookupListId, setLookupListId] = useState('')
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('ALL')

  const [loading, setLoading] = useState(true)
  const [feedback, setFeedback] = useState<PageFeedback | null>(null)

  // Seeker inline editing
  const [editingId, setEditingId] = useState<number | null>(null)
  const [editPeopleCount, setEditPeopleCount] = useState('1')
  const [editEndDate, setEditEndDate] = useState('')
  const [editRenewable, setEditRenewable] = useState(false)
  const [savingEdit, setSavingEdit] = useState(false)

  // Lister accept/reject busy state
  const [processingId, setProcessingId] = useState<number | null>(null)

  function syncKnownListings(items: BookingRequestDto[]) {
    const map = new Map<number, string>()
    for (const item of items) {
      if (!map.has(item.listId)) {
        map.set(item.listId, item.listingTitle)
      }
    }
    setKnownListings(Array.from(map.entries()).map(([listId, title]) => ({ listId, title })))
  }

  useEffect(() => {
    let active = true
    const req = isSeeker ? getMyBookingRequests() : getListerBookingRequests()

    req
      .then(data => {
        if (!active) return
        setRequests(data)
        if (!isSeeker) {
          const map = new Map<number, string>()
          for (const item of data) {
            if (!map.has(item.listId)) map.set(item.listId, item.listingTitle)
          }
          setKnownListings(Array.from(map.entries()).map(([listId, title]) => ({ listId, title })))
        }
        setFeedback(null)
      })
      .catch(err => {
        if (!active) return
        setFeedback({ type: 'error', message: formatBookingError(err, 'load') })
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [isSeeker])

  async function reloadRequests(nextListingId: number | null = selectedListingId) {
    setLoading(true)
    setFeedback(null)
    try {
      if (isSeeker) {
        const data = await getMyBookingRequests()
        setRequests(data)
      } else if (nextListingId === null) {
        const data = await getListerBookingRequests()
        setRequests(data)
        syncKnownListings(data)
      } else {
        const data = await getListingBookingRequests(nextListingId)
        setRequests(data)
      }
    } catch (err) {
      setFeedback({
        type: 'error',
        message: formatBookingError(err, nextListingId !== null ? 'listing' : 'load'),
      })
    } finally {
      setLoading(false)
    }
  }

  function handleSelectListingFilter(nextListId: number | null) {
    setSelectedListingId(nextListId)
    void reloadRequests(nextListId)
  }

  async function handleInspectListingId(e: FormEvent) {
    e.preventDefault()
    const parsed = Number(lookupListId.trim())
    if (!Number.isInteger(parsed) || parsed <= 0) {
      setFeedback({ type: 'error', message: 'Enter a valid positive listing ID.' })
      return
    }
    setLoading(true)
    setFeedback(null)
    try {
      const data = await getListingBookingRequests(parsed)
      setSelectedListingId(parsed)
      setRequests(data)
      if (data.length === 0) {
        setFeedback({
          type: 'success',
          message: `Residence #${parsed} currently has 0 booking requests.`,
        })
      }
    } catch (err) {
      setFeedback({ type: 'error', message: formatBookingError(err, 'listing') })
    } finally {
      setLoading(false)
    }
  }

  function openEditDrawer(req: BookingRequestDto) {
    setEditingId(req.requestId)
    setEditPeopleCount(String(req.peopleCount))
    setEditEndDate(req.endDate)
    setEditRenewable(req.renewable)
    setFeedback(null)
  }

  async function handleSaveEdit(e: FormEvent, req: BookingRequestDto) {
    e.preventDefault()
    const validationErr = validateBookingInputs(editPeopleCount, editEndDate)
    if (validationErr) {
      setFeedback({ type: 'error', message: validationErr })
      return
    }

    setSavingEdit(true)
    setFeedback(null)
    try {
      const updated = await updateBookingRequest(req.requestId, {
        listId: req.listId,
        peopleCount: Number(editPeopleCount),
        endDate: editEndDate,
        renewable: editRenewable,
      })
      setRequests(prev => prev.map(r => (r.requestId === updated.requestId ? updated : r)))
      setEditingId(null)
      setFeedback({
        type: 'success',
        message: `Updated booking request #${updated.requestId} for "${updated.listingTitle}".`,
      })
    } catch (err) {
      setFeedback({ type: 'error', message: formatBookingError(err, 'update') })
      const status = (err as { status?: number })?.status
      if (status === 409) {
        setEditingId(null)
        void reloadRequests(null)
      }
    } finally {
      setSavingEdit(false)
    }
  }

  async function handleDecision(req: BookingRequestDto, action: 'accept' | 'reject') {
    setProcessingId(req.requestId)
    setFeedback(null)
    try {
      const updated =
        action === 'accept'
          ? await acceptBookingRequest(req.requestId)
          : await rejectBookingRequest(req.requestId)

      setRequests(prev => prev.map(r => (r.requestId === updated.requestId ? updated : r)))
      setFeedback({
        type: 'success',
        message:
          action === 'accept'
            ? `Accepted @${req.seekerUsername}'s request for "${req.listingTitle}" (${req.peopleCount} spot${
                req.peopleCount === 1 ? '' : 's'
              } deducted).`
            : `Declined @${req.seekerUsername}'s request for "${req.listingTitle}". Room capacity is unchanged.`,
      })
    } catch (err) {
      setFeedback({ type: 'error', message: formatBookingError(err, action) })
      const status = (err as { status?: number })?.status
      if (status === 409) {
        void reloadRequests(selectedListingId)
      }
    } finally {
      setProcessingId(null)
    }
  }

  const pendingCount = requests.filter(r => r.status === 'PENDING').length
  const acceptedCount = requests.filter(r => r.status === 'ACCEPTED').length
  const rejectedCount = requests.filter(r => r.status === 'REJECTED').length

  const filteredRequests =
    statusFilter === 'ALL' ? requests : requests.filter(r => r.status === statusFilter)

  const tomorrow = getTomorrowIsoDate()

  return (
    <div className="page-shell">
      <Navbar />

      <main className="page-container">
        <section className="page-header-card">
          <div className="page-header-row">
            <div>
              <span className="eyebrow">
                {isSeeker
                  ? 'SEEKER WORKSPACE // MY BOOKINGS'
                  : 'LISTER WORKSPACE // INCOMING REQUESTS'}
              </span>
              <h1 className="page-title">
                {isSeeker ? 'My Booking Requests' : 'Incoming Booking Requests'}
              </h1>
              <p className="page-subtitle">
                {isSeeker
                  ? 'Track responses from listers, edit pending requests, or jump straight to a residence.'
                  : 'Review booking requests across your properties, accept to reserve spots, or decline.'}
              </p>
            </div>

            <div className="booking-head-actions">
              {canUseListerDashboard && isSeeker && (
                <button
                  type="button"
                  className="btn-editorial-primary btn-sm"
                  onClick={() => {
                    setSelectedListingId(null)
                    setStatusFilter('ALL')
                    setListerDashboard(true)
                  }}
                >
                  See My Listings
                </button>
              )}
              {canUseListerDashboard && !isSeeker && (
                <button
                  type="button"
                  className="btn-editorial-primary btn-sm"
                  onClick={() => {
                    setSelectedListingId(null)
                    setStatusFilter('ALL')
                    setListerDashboard(false)
                  }}
                >
                  Back to My Bookings
                </button>
              )}
              <button
                type="button"
                className="btn-editorial-ghost btn-sm"
                onClick={() => void reloadRequests(selectedListingId)}
                disabled={loading}
              >
                {loading ? 'Refreshing…' : 'Refresh'}
              </button>
              <Link to="/" className="btn-editorial-primary btn-sm">
                Browse Listings
              </Link>
            </div>
          </div>

          <div className="category-tabs" role="tablist" aria-label="Filter by status">
            {(
              [
                ['ALL', `All (${requests.length})`],
                ['PENDING', `Pending (${pendingCount})`],
                ['ACCEPTED', `Accepted (${acceptedCount})`],
                ['REJECTED', `Declined (${rejectedCount})`],
              ] as const
            ).map(([key, label]) => (
              <button
                key={key}
                type="button"
                role="tab"
                aria-selected={statusFilter === key}
                className={`filter-tab ${statusFilter === key ? 'is-active' : ''}`}
                onClick={() => setStatusFilter(key)}
              >
                {label}
              </button>
            ))}
          </div>
        </section>

        {/* Summary Metrics */}
        <section className="metrics-strip" aria-label="Booking summary">
          <div className="metric-card">
            <span className="mono-caption">TOTAL</span>
            <strong>{requests.length}</strong>
          </div>
          <div className="metric-card is-pending">
            <span className="mono-caption">PENDING REVIEW</span>
            <strong>{pendingCount}</strong>
          </div>
          <div className="metric-card is-accepted">
            <span className="mono-caption">ACCEPTED</span>
            <strong>{acceptedCount}</strong>
          </div>
          <div className="metric-card is-rejected">
            <span className="mono-caption">DECLINED</span>
            <strong>{rejectedCount}</strong>
          </div>
        </section>

        {/* Lister Per-Residence Filter Bar (GET /bookings/lister + GET /bookings/listing/{listId}) */}
        {!isSeeker && (
          <section className="surface-card lister-filter-card">
            <div className="lister-filter-head">
              <div>
                <span className="eyebrow">FILTER BY RESIDENCE</span>
                <p className="mono-caption">
                  Switch between all your properties or inspect a specific listing ID
                </p>
              </div>
              <form className="lookup-form" onSubmit={handleInspectListingId}>
                <input
                  type="number"
                  min={1}
                  placeholder="Listing ID #"
                  aria-label="Inspect Listing ID"
                  value={lookupListId}
                  onChange={e => setLookupListId(e.target.value)}
                />
                <button type="submit" className="btn-editorial-ghost btn-sm" disabled={loading}>
                  Load Listing
                </button>
              </form>
            </div>

            <div className="residence-pills">
              <button
                type="button"
                className={`filter-tab ${selectedListingId === null ? 'is-active' : ''}`}
                onClick={() => handleSelectListingFilter(null)}
              >
                All My Residences
              </button>
              {knownListings.map(item => (
                <button
                  key={item.listId}
                  type="button"
                  className={`filter-tab ${selectedListingId === item.listId ? 'is-active' : ''}`}
                  onClick={() => handleSelectListingFilter(item.listId)}
                >
                  #{item.listId} · {item.title}
                </button>
              ))}
            </div>
          </section>
        )}

        {feedback && (
          <div
            className={`editorial-alert ${
              feedback.type === 'success' ? 'is-success' : 'is-error'
            }`}
            role="alert"
          >
            {feedback.message}
          </div>
        )}

        {loading ? (
          <div className="loading-box" aria-live="polite">
            <div className="editorial-spinner" />
            <span className="mono-caption">LOADING BOOKING REQUESTS…</span>
          </div>
        ) : filteredRequests.length === 0 ? (
          <div className="empty-box">
            <span className="eyebrow">
              {statusFilter === 'ALL' ? 'NO REQUESTS YET' : `NO ${statusFilter} REQUESTS`}
            </span>
            <h2>
              {isSeeker
                ? statusFilter === 'ALL'
                  ? "You haven't requested any rooms yet"
                  : `No ${statusFilter.toLowerCase()} booking requests`
                : statusFilter === 'ALL'
                  ? 'No incoming requests yet'
                  : `No ${statusFilter.toLowerCase()} incoming requests`}
            </h2>
            <p>
              {isSeeker
                ? 'Open any residence in the directory to send a booking request.'
                : 'Requests from seekers for your residences will appear here.'}
            </p>
            <Link to="/" className="btn-editorial-primary">
              Browse Residences
            </Link>
          </div>
        ) : (
          <div className="bookings-list">
            {filteredRequests.map(req => {
              const meta = getBookingStatusMeta(req.status)
              const isPendingActive = req.status === 'PENDING' && req.active
              const isEditingThis = editingId === req.requestId
              const isBusy = processingId === req.requestId

              return (
                <article key={req.requestId} className="booking-card">
                  <div className="booking-card-top">
                    <div className="booking-card-identity">
                      {!isSeeker && (
                        <div className="resident-monogram is-sm" aria-hidden="true">
                          {getInitials(req.seekerUsername)}
                        </div>
                      )}
                      <div>
                        <div className="booking-card-badges">
                          <span className={`status-pill ${meta.pillClass}`}>{meta.label}</span>
                          <span className="mono-caption">REQUEST #{req.requestId}</span>
                          <span className="mono-caption">
                            {req.active ? 'ACTIVE RECORD' : 'CLOSED'}
                          </span>
                        </div>
                        <h2 className="booking-card-title">
                          {isSeeker ? req.listingTitle : `@${req.seekerUsername}`}
                        </h2>
                        <p className="booking-card-sub">
                          {isSeeker
                            ? meta.seekerHint
                            : `For residence #${req.listId} · ${req.listingTitle}`}
                        </p>
                      </div>
                    </div>

                    <div className="booking-card-actions">
                      <Link
                        to={`/?listing=${req.listId}`}
                        className="btn-editorial-ghost btn-sm"
                      >
                        {isSeeker && req.status === 'ACCEPTED'
                          ? 'Rate & Comment →'
                          : 'View Residence →'}
                      </Link>
                      {isSeeker && isPendingActive && (
                        <button
                          type="button"
                          className="btn-editorial-primary btn-sm"
                          onClick={() =>
                            isEditingThis ? setEditingId(null) : openEditDrawer(req)
                          }
                        >
                          {isEditingThis ? 'Cancel Edit' : 'Edit Request'}
                        </button>
                      )}
                      {!isSeeker && isPendingActive && (
                        <>
                          <button
                            type="button"
                            className="btn-accept"
                            disabled={isBusy}
                            onClick={() => void handleDecision(req, 'accept')}
                          >
                            {isBusy ? 'Processing…' : 'Accept Request'}
                          </button>
                          <button
                            type="button"
                            className="btn-reject"
                            disabled={isBusy}
                            onClick={() => void handleDecision(req, 'reject')}
                          >
                            Decline
                          </button>
                        </>
                      )}
                    </div>
                  </div>

                  <div className="booking-specs-grid">
                    <div>
                      <span className="mono-caption">RESIDENCE</span>
                      <strong>
                        #{req.listId} · {req.listingTitle}
                      </strong>
                    </div>
                    <div>
                      <span className="mono-caption">SPOTS REQUESTED</span>
                      <strong>
                        {req.peopleCount} {req.peopleCount === 1 ? 'person' : 'people'}
                      </strong>
                    </div>
                    <div>
                      <span className="mono-caption">LEASE END DATE</span>
                      <strong>{req.endDate}</strong>
                    </div>
                    <div>
                      <span className="mono-caption">LEASE TYPE</span>
                      <strong>{req.renewable ? 'Renewable' : 'Fixed Term'}</strong>
                    </div>
                    <div>
                      <span className="mono-caption">SUBMITTED</span>
                      <strong>{formatBookingTimestamp(req.requestedAt)}</strong>
                    </div>
                  </div>

                  {isSeeker && isEditingThis && (
                    <form
                      className="inline-edit-drawer"
                      onSubmit={e => void handleSaveEdit(e, req)}
                    >
                      <div className="form-grid">
                        <div className="field-block">
                          <label htmlFor={`page-edit-people-${req.requestId}`}>
                            People Count *
                          </label>
                          <input
                            id={`page-edit-people-${req.requestId}`}
                            type="number"
                            min={1}
                            required
                            value={editPeopleCount}
                            onChange={e => setEditPeopleCount(e.target.value)}
                          />
                        </div>
                        <div className="field-block">
                          <label htmlFor={`page-edit-end-${req.requestId}`}>
                            Lease End Date *
                          </label>
                          <input
                            id={`page-edit-end-${req.requestId}`}
                            type="date"
                            min={tomorrow}
                            required
                            value={editEndDate}
                            onChange={e => setEditEndDate(e.target.value)}
                          />
                        </div>
                        <label className="renewable-toggle span-2">
                          <input
                            type="checkbox"
                            checked={editRenewable}
                            onChange={e => setEditRenewable(e.target.checked)}
                          />
                          <div>
                            <strong>Renewable Lease Option</strong>
                            <span className="mono-caption">
                              Request option to renew when lease ends
                            </span>
                          </div>
                        </label>
                      </div>
                      <div className="form-actions">
                        <button
                          type="submit"
                          className="btn-editorial-primary btn-sm"
                          disabled={savingEdit}
                        >
                          {savingEdit ? 'Saving…' : 'Save Changes'}
                        </button>
                        <button
                          type="button"
                          className="btn-editorial-ghost btn-sm"
                          onClick={() => setEditingId(null)}
                        >
                          Cancel
                        </button>
                      </div>
                    </form>
                  )}
                </article>
              )
            })}
          </div>
        )}
      </main>
    </div>
  )
}
