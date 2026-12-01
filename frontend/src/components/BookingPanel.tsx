import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import {
  acceptBookingRequest,
  createBookingRequest,
  formatBookingError,
  formatBookingTimestamp,
  getBookingStatusMeta,
  getDefaultEndDateIso,
  getListingBookingRequests,
  getMyBookingStatusForListing,
  getTomorrowIsoDate,
  rejectBookingRequest,
  updateBookingRequest,
  validateBookingInputs,
} from '../api/bookingApi'
import type { BookingRequestDto } from '../types/booking'

export interface BookingTargetListing {
  id: number
  title: string
  availableSpots: number
  capacity?: number
  price?: number
  areaName?: string | null
  governateName?: string | null
}

interface BookingPanelProps {
  listing: BookingTargetListing
  onSpotsUpdated: (nextAvailableSpots: number) => void
  onClose?: () => void
}

interface PanelFeedback {
  type: 'success' | 'error'
  message: string
}

export default function BookingPanel({
  listing,
  onSpotsUpdated,
  onClose,
}: BookingPanelProps) {
  const { user } = useAuth()
  const canUseListerDashboard = user?.role !== 'SEEKER'
  const [viewMode, setViewMode] = useState<'seeker' | 'lister'>('seeker')
  const isSeeker = viewMode === 'seeker'

  // Seeker state
  const [myRequest, setMyRequest] = useState<BookingRequestDto | null>(null)
  const [loadingSeeker, setLoadingSeeker] = useState(isSeeker)
  const [peopleCount, setPeopleCount] = useState('1')
  const [endDate, setEndDate] = useState(getDefaultEndDateIso)
  const [renewable, setRenewable] = useState(false)
  const [isEditing, setIsEditing] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  // Lister state
  const [listingRequests, setListingRequests] = useState<BookingRequestDto[]>([])
  const [loadingLister, setLoadingLister] = useState(false)
  const [isOwner, setIsOwner] = useState(false)
  const [processingId, setProcessingId] = useState<number | null>(null)

  const [feedback, setFeedback] = useState<PanelFeedback | null>(null)

  useEffect(() => {
    let active = true
    if (!canUseListerDashboard) return

    getListingBookingRequests(listing.id)
      .then(reqs => {
        if (!active) return
        setIsOwner(true)
        setListingRequests(reqs)
      })
      .catch(err => {
        if (!active) return
        const status = (err as { status?: number })?.status
        if (status === 403) {
          setIsOwner(false)
          setListingRequests([])
        }
      })

    return () => {
      active = false
    }
  }, [canUseListerDashboard, listing.id])

  useEffect(() => {
    let active = true
    if (isSeeker) {
      getMyBookingStatusForListing(listing.id)
        .then(req => {
          if (!active) return
          setMyRequest(req)
          if (req && req.status === 'PENDING' && req.active) {
            setPeopleCount(String(req.peopleCount))
            setEndDate(req.endDate)
            setRenewable(req.renewable)
          }
        })
        .catch(err => {
          if (!active) return
          setFeedback({ type: 'error', message: formatBookingError(err, 'load') })
        })
        .finally(() => {
          if (active) setLoadingSeeker(false)
        })
    } else {
      getListingBookingRequests(listing.id)
        .then(reqs => {
          if (!active) return
          setIsOwner(true)
          setListingRequests(reqs)
        })
        .catch(err => {
          if (!active) return
          const status = (err as { status?: number })?.status
          if (status === 403) {
            setIsOwner(false)
            setListingRequests([])
          } else {
            setFeedback({ type: 'error', message: formatBookingError(err, 'listing') })
          }
        })
        .finally(() => {
          if (active) setLoadingLister(false)
        })
    }
    return () => {
      active = false
    }
  }, [isSeeker, listing.id])

  async function refreshSeekerStatus() {
    try {
      const latest = await getMyBookingStatusForListing(listing.id)
      setMyRequest(latest)
      if (latest && latest.status === 'PENDING' && latest.active) {
        setPeopleCount(String(latest.peopleCount))
        setEndDate(latest.endDate)
        setRenewable(latest.renewable)
      } else {
        setIsEditing(false)
      }
    } catch {
      // Keep current error feedback visible if background sync fails
    }
  }

  async function refreshListingRequests() {
    setLoadingLister(true)
    setFeedback(null)
    try {
      const reqs = await getListingBookingRequests(listing.id)
      setIsOwner(true)
      setListingRequests(reqs)
    } catch (err) {
      const status = (err as { status?: number })?.status
      if (status === 403) {
        setIsOwner(false)
      } else {
        setFeedback({ type: 'error', message: formatBookingError(err, 'listing') })
      }
    } finally {
      setLoadingLister(false)
    }
  }

  async function handleCreateSubmit(e: FormEvent) {
    e.preventDefault()
    const validationErr = validateBookingInputs(peopleCount, endDate, listing.availableSpots)
    if (validationErr) {
      setFeedback({ type: 'error', message: validationErr })
      return
    }

    setSubmitting(true)
    setFeedback(null)
    try {
      const created = await createBookingRequest({
        listId: listing.id,
        peopleCount: Number(peopleCount),
        endDate,
        renewable,
      })
      setMyRequest(created)
      setFeedback({
        type: 'success',
        message: `Booking request #${created.requestId} sent for ${created.peopleCount} spot${
          created.peopleCount === 1 ? '' : 's'
        }. You can edit it anytime while it's pending review.`,
      })
    } catch (err) {
      setFeedback({ type: 'error', message: formatBookingError(err, 'create') })
      const status = (err as { status?: number })?.status
      if (status === 409) {
        void refreshSeekerStatus()
      }
    } finally {
      setSubmitting(false)
    }
  }

  async function handleUpdateSubmit(e: FormEvent) {
    e.preventDefault()
    if (!myRequest) return

    const maxEditableSpots = Math.max(listing.availableSpots, myRequest.peopleCount)
    const validationErr = validateBookingInputs(peopleCount, endDate, maxEditableSpots)
    if (validationErr) {
      setFeedback({ type: 'error', message: validationErr })
      return
    }

    setSubmitting(true)
    setFeedback(null)
    try {
      const updated = await updateBookingRequest(myRequest.requestId, {
        listId: listing.id,
        peopleCount: Number(peopleCount),
        endDate,
        renewable,
      })
      setMyRequest(updated)
      setIsEditing(false)
      setFeedback({
        type: 'success',
        message: `Request #${updated.requestId} updated (${updated.peopleCount} spot${
          updated.peopleCount === 1 ? '' : 's'
        } until ${updated.endDate}).`,
      })
    } catch (err) {
      setFeedback({ type: 'error', message: formatBookingError(err, 'update') })
      const status = (err as { status?: number })?.status
      if (status === 409) {
        void refreshSeekerStatus()
      }
    } finally {
      setSubmitting(false)
    }
  }

  async function handleListerDecision(req: BookingRequestDto, action: 'accept' | 'reject') {
    setProcessingId(req.requestId)
    setFeedback(null)
    try {
      const updated =
        action === 'accept'
          ? await acceptBookingRequest(req.requestId)
          : await rejectBookingRequest(req.requestId)

      setListingRequests(prev =>
        prev.map(item => (item.requestId === updated.requestId ? updated : item))
      )

      if (action === 'accept') {
        const nextSpots = Math.max(0, listing.availableSpots - req.peopleCount)
        onSpotsUpdated(nextSpots)
        setFeedback({
          type: 'success',
          message: `Accepted @${req.seekerUsername}'s request for ${req.peopleCount} spot${
            req.peopleCount === 1 ? '' : 's'
          }. Remaining availability: ${nextSpots} spot${nextSpots === 1 ? '' : 's'}.`,
        })
      } else {
        setFeedback({
          type: 'success',
          message: `Declined @${req.seekerUsername}'s request. Availability remains unchanged and they may submit a new request later.`,
        })
      }
    } catch (err) {
      setFeedback({ type: 'error', message: formatBookingError(err, action) })
      const status = (err as { status?: number })?.status
      if (status === 409) {
        void refreshListingRequests()
      }
    } finally {
      setProcessingId(null)
    }
  }

  const targetSummary = onClose ? (
    <div className="booking-target-summary">
      <div>
        <span className="eyebrow">
          {[listing.areaName, listing.governateName].filter(Boolean).join(' · ') ||
            `RESIDENCE #${listing.id}`}
        </span>
        <h2 className="booking-modal-title">{listing.title}</h2>
        <div className="booking-specs-row">
          <span className="mono-caption">#{listing.id}</span>
          <span>
            <strong>{listing.availableSpots}</strong>
            {typeof listing.capacity === 'number' ? ` / ${listing.capacity}` : ''} spots open
          </span>
          {typeof listing.price === 'number' && (
            <span>
              <strong>{Number(listing.price).toLocaleString()} EGP</strong> / mo
            </span>
          )}
        </div>
      </div>
      <button
        type="button"
        className="btn-editorial-ghost btn-sm"
        onClick={onClose}
        aria-label="Close booking dialog"
      >
        Close ×
      </button>
    </div>
  ) : null

  if (isSeeker) {
    const canBookNew = !myRequest || myRequest.status === 'REJECTED' || !myRequest.active
    const tomorrow = getTomorrowIsoDate()

    return (
      <div className="booking-studio">
        {targetSummary}
        <div className="booking-studio-head">
          <div>
            <span className="eyebrow">BOOKING // YOUR REQUEST</span>
            <h3 className="booking-studio-title">Reserve a Spot</h3>
          </div>
          <div className="booking-head-actions">
            {canUseListerDashboard && isOwner && (
              <button
                type="button"
                className="btn-editorial-primary btn-sm"
                onClick={() => setViewMode('lister')}
              >
                Manage Requests
              </button>
            )}
            <Link to="/bookings" className="btn-editorial-ghost btn-sm">
              My Bookings →
            </Link>
          </div>
        </div>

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

        {loadingSeeker ? (
          <div className="loading-inline">
            <div className="inline-spinner" />
            <span className="mono-caption">CHECKING YOUR BOOKING STATUS…</span>
          </div>
        ) : myRequest && myRequest.status === 'ACCEPTED' ? (
          <div className="booking-status-card is-accepted">
            <div className="booking-status-top">
              <span className="status-pill is-accepted">Accepted · Spot Reserved</span>
              <span className="mono-caption">REQUEST #{myRequest.requestId}</span>
            </div>
            <p className="booking-status-note">
              Your booking for <strong>{listing.title}</strong> has been confirmed by the lister.
            </p>
            <div className="booking-specs-row">
              <span>
                <strong>{myRequest.peopleCount}</strong> spot
                {myRequest.peopleCount === 1 ? '' : 's'}
              </span>
              <span>Until {myRequest.endDate}</span>
              <span>{myRequest.renewable ? 'Renewable lease' : 'Fixed-term lease'}</span>
              <span>Requested {formatBookingTimestamp(myRequest.requestedAt)}</span>
            </div>
          </div>
        ) : myRequest && myRequest.status === 'PENDING' && myRequest.active ? (
          <div className="booking-status-card is-pending">
            <div className="booking-status-top">
              <span className="status-pill is-pending">Pending Review</span>
              <button
                type="button"
                className="btn-editorial-ghost btn-sm"
                onClick={() => {
                  setIsEditing(prev => !prev)
                  setPeopleCount(String(myRequest.peopleCount))
                  setEndDate(myRequest.endDate)
                  setRenewable(myRequest.renewable)
                  setFeedback(null)
                }}
              >
                {isEditing ? 'Cancel Edit' : 'Edit Request'}
              </button>
            </div>

            <p className="booking-status-note">
              Waiting for the lister to respond. You can update the details below anytime before a
              decision is made.
            </p>

            <div className="booking-specs-row">
              <span>
                <strong>{myRequest.peopleCount}</strong> spot
                {myRequest.peopleCount === 1 ? '' : 's'}
              </span>
              <span>Until {myRequest.endDate}</span>
              <span>{myRequest.renewable ? 'Renewable lease' : 'Fixed-term lease'}</span>
              <span>Requested {formatBookingTimestamp(myRequest.requestedAt)}</span>
            </div>

            {isEditing && (
              <form className="inline-edit-drawer" onSubmit={handleUpdateSubmit}>
                <div className="form-grid">
                  <div className="field-block">
                    <label htmlFor={`edit-people-${listing.id}`}>People Count *</label>
                    <input
                      id={`edit-people-${listing.id}`}
                      type="number"
                      min={1}
                      max={Math.max(listing.availableSpots, myRequest.peopleCount, 1)}
                      required
                      value={peopleCount}
                      onChange={e => setPeopleCount(e.target.value)}
                    />
                    <span className="mono-caption">
                      {listing.availableSpots} spot{listing.availableSpots === 1 ? '' : 's'}{' '}
                      currently open
                    </span>
                  </div>

                  <div className="field-block">
                    <label htmlFor={`edit-end-${listing.id}`}>Lease End Date *</label>
                    <input
                      id={`edit-end-${listing.id}`}
                      type="date"
                      min={tomorrow}
                      required
                      value={endDate}
                      onChange={e => setEndDate(e.target.value)}
                    />
                  </div>

                  <label className="renewable-toggle span-2">
                    <input
                      type="checkbox"
                      checked={renewable}
                      onChange={e => setRenewable(e.target.checked)}
                    />
                    <div>
                      <strong>Renewable Lease Option</strong>
                      <span className="mono-caption">
                        Allow extending the stay after the end date
                      </span>
                    </div>
                  </label>
                </div>

                <div className="form-actions">
                  <button
                    type="submit"
                    className="btn-editorial-primary btn-sm"
                    disabled={submitting}
                  >
                    {submitting ? 'Saving…' : 'Save Changes'}
                  </button>
                </div>
              </form>
            )}
          </div>
        ) : (
          canBookNew && (
            <>
              {myRequest && myRequest.status === 'REJECTED' && (
                <div className="editorial-alert is-info" role="status">
                  Your previous request ({myRequest.peopleCount} spot
                  {myRequest.peopleCount === 1 ? '' : 's'}, until {myRequest.endDate}) was declined
                  by the lister. You can submit a new request below.
                </div>
              )}

              {listing.availableSpots <= 0 ? (
                <div className="editorial-alert is-warning" role="status">
                  This residence currently has <strong>0 available spots</strong>. New booking
                  requests are paused until capacity opens up.
                </div>
              ) : (
                <form className="booking-create-form" onSubmit={handleCreateSubmit}>
                  <div className="form-grid">
                    <div className="field-block">
                      <label htmlFor={`book-people-${listing.id}`}>People Count *</label>
                      <input
                        id={`book-people-${listing.id}`}
                        type="number"
                        min={1}
                        max={listing.availableSpots}
                        required
                        value={peopleCount}
                        onChange={e => setPeopleCount(e.target.value)}
                      />
                      <span className="mono-caption">
                        Up to {listing.availableSpots} spot
                        {listing.availableSpots === 1 ? '' : 's'} available
                      </span>
                    </div>

                    <div className="field-block">
                      <label htmlFor={`book-end-${listing.id}`}>Lease End Date *</label>
                      <input
                        id={`book-end-${listing.id}`}
                        type="date"
                        min={tomorrow}
                        required
                        value={endDate}
                        onChange={e => setEndDate(e.target.value)}
                      />
                      <span className="mono-caption">Must be tomorrow or later</span>
                    </div>

                    <label className="renewable-toggle span-2">
                      <input
                        type="checkbox"
                        checked={renewable}
                        onChange={e => setRenewable(e.target.checked)}
                      />
                      <div>
                        <strong>Renewable Lease</strong>
                        <span className="mono-caption">
                          Ask the lister for the option to renew when this lease ends
                        </span>
                      </div>
                    </label>
                  </div>

                  <div className="form-actions">
                    <button
                      type="submit"
                      className="btn-editorial-primary"
                      disabled={submitting}
                    >
                      {submitting ? 'Sending Request…' : 'Send Booking Request'}
                    </button>
                  </div>
                </form>
              )}
            </>
          )
        )}
      </div>
    )
  }

  // Lister / Admin view inside listing details
  const pendingCount = listingRequests.filter(
    r => r.status === 'PENDING' && r.active
  ).length

  return (
    <div className="booking-studio">
      {targetSummary}
      <div className="booking-studio-head">
        <div>
          <span className="eyebrow">LISTER MANAGEMENT // INCOMING REQUESTS</span>
          <h3 className="booking-studio-title">
            Requests for This Residence
            {isOwner && pendingCount > 0 && (
              <span className="status-pill is-pending">{pendingCount} Pending</span>
            )}
          </h3>
        </div>
        <div className="booking-head-actions">
          <button
            type="button"
            className="btn-editorial-ghost btn-sm"
            onClick={() => setViewMode('seeker')}
          >
            Back to My Request
          </button>
          {isOwner && (
            <button
              type="button"
              className="btn-editorial-ghost btn-sm"
              onClick={() => void refreshListingRequests()}
              disabled={loadingLister}
            >
              Refresh
            </button>
          )}
          <Link to="/bookings" className="btn-editorial-ghost btn-sm">
            All Requests →
          </Link>
        </div>
      </div>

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

      {loadingLister ? (
        <div className="loading-inline">
          <div className="inline-spinner" />
          <span className="mono-caption">LOADING REQUESTS FOR THIS LISTING…</span>
        </div>
      ) : !isOwner ? (
        <div className="editorial-alert is-info" role="status">
          Viewing public residence details. Incoming booking requests are only shown on listings you
          own — check your owned properties in the{' '}
          <Link to="/bookings" className="alert-action">
            Booking Requests workspace
          </Link>
          .
        </div>
      ) : listingRequests.length === 0 ? (
        <div className="booking-empty-inline">
          <span className="mono-caption">NO BOOKING REQUESTS YET FOR THIS RESIDENCE</span>
        </div>
      ) : (
        <div className="bookings-list">
          {listingRequests.map(req => {
            const meta = getBookingStatusMeta(req.status)
            const isActionable = req.status === 'PENDING' && req.active
            const isBusy = processingId === req.requestId
            const notEnoughSpots =
              isActionable && listing.availableSpots < req.peopleCount

            return (
              <article key={req.requestId} className="booking-row-card">
                <div className="booking-row-main">
                  <div className="booking-row-title-line">
                    <strong>@{req.seekerUsername}</strong>
                    <span className={`status-pill ${meta.pillClass}`}>{meta.label}</span>
                    <span className="mono-caption">#{req.requestId}</span>
                  </div>

                  <div className="booking-specs-row">
                    <span>
                      <strong>{req.peopleCount}</strong> spot
                      {req.peopleCount === 1 ? '' : 's'}
                    </span>
                    <span>Until {req.endDate}</span>
                    <span>{req.renewable ? 'Renewable' : 'Fixed term'}</span>
                    <span>{formatBookingTimestamp(req.requestedAt)}</span>
                  </div>

                  {notEnoughSpots && (
                    <span className="capacity-warn-text">
                      Needs {req.peopleCount} spots, but only {listing.availableSpots} remain.
                    </span>
                  )}
                </div>

                {isActionable && (
                  <div className="booking-decision-actions">
                    <button
                      type="button"
                      className="btn-accept"
                      disabled={isBusy}
                      onClick={() => void handleListerDecision(req, 'accept')}
                    >
                      {isBusy ? 'Processing…' : 'Accept'}
                    </button>
                    <button
                      type="button"
                      className="btn-reject"
                      disabled={isBusy}
                      onClick={() => void handleListerDecision(req, 'reject')}
                    >
                      Decline
                    </button>
                  </div>
                )}
              </article>
            )
          })}
        </div>
      )}
    </div>
  )
}
