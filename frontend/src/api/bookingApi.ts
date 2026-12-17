import { apiRequest } from './client'
import type {
  BookingRequestDto,
  BookingStatus,
  CreateBookingRequestPayload,
} from '../types/booking'

export type BookingErrorContext =
  | 'create'
  | 'update'
  | 'accept'
  | 'reject'
  | 'listing'
  | 'load'

/**
 * Talks to backend BookingRequestController (/bookings)
 */

/** POST /bookings */
export function createBookingRequest(
  payload: CreateBookingRequestPayload
): Promise<BookingRequestDto> {
  return apiRequest<BookingRequestDto>('/bookings', {
    method: 'POST',
    body: payload,
  })
}

/** PUT /bookings/{requestId} */
export function updateBookingRequest(
  requestId: number,
  payload: CreateBookingRequestPayload
): Promise<BookingRequestDto> {
  return apiRequest<BookingRequestDto>(`/bookings/${requestId}`, {
    method: 'PUT',
    body: payload,
  })
}

/** GET /bookings/my */
export function getMyBookingRequests(): Promise<BookingRequestDto[]> {
  return apiRequest<BookingRequestDto[]>('/bookings/my')
}

/** GET /bookings/my/listing/{listId} — returns null cleanly if 404 (no prior request) */
export async function getMyBookingStatusForListing(
  listId: number
): Promise<BookingRequestDto | null> {
  try {
    return await apiRequest<BookingRequestDto>(`/bookings/my/listing/${listId}`)
  } catch (err) {
    const status = (err as { status?: number })?.status
    if (status === 404) {
      return null
    }
    throw err
  }
}

/** GET /bookings/listing/{listId} */
export function getListingBookingRequests(listId: number): Promise<BookingRequestDto[]> {
  return apiRequest<BookingRequestDto[]>(`/bookings/listing/${listId}`)
}

/** GET /bookings/lister */
export function getListerBookingRequests(): Promise<BookingRequestDto[]> {
  return apiRequest<BookingRequestDto[]>('/bookings/lister')
}

/** PATCH /bookings/{requestId}/accept */
export function acceptBookingRequest(requestId: number): Promise<BookingRequestDto> {
  return apiRequest<BookingRequestDto>(`/bookings/${requestId}/accept`, {
    method: 'PATCH',
  })
}

/** PATCH /bookings/{requestId}/reject */
export function rejectBookingRequest(requestId: number): Promise<BookingRequestDto> {
  return apiRequest<BookingRequestDto>(`/bookings/${requestId}/reject`, {
    method: 'PATCH',
  })
}

function toLocalIsoDate(date: Date): string {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/** Tomorrow in local YYYY-MM-DD (satisfies backend @Future on LocalDate) */
export function getTomorrowIsoDate(): string {
  const d = new Date()
  d.setDate(d.getDate() + 1)
  return toLocalIsoDate(d)
}

/** 3 months ahead in local YYYY-MM-DD for a convenient default lease end date */
export function getDefaultEndDateIso(): string {
  const d = new Date()
  d.setMonth(d.getMonth() + 3)
  return toLocalIsoDate(d)
}

export function formatBookingTimestamp(iso: string): string {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return iso
  return date.toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function extractCleanServerText(raw: string): { isJson: boolean; message: string } {
  const trimmed = raw.trim()
  if (!trimmed.startsWith('{')) {
    return { isJson: false, message: trimmed }
  }
  try {
    const parsed = JSON.parse(trimmed) as { message?: string; error?: string }
    const candidate = typeof parsed.message === 'string' ? parsed.message.trim() : ''
    // Avoid generic Spring Boot "No message available"
    if (candidate && candidate !== 'No message available') {
      return { isJson: true, message: candidate }
    }
    return { isJson: true, message: '' }
  } catch {
    return { isJson: true, message: '' }
  }
}

export function formatBookingError(err: unknown, context: BookingErrorContext): string {
  const status = (err as { status?: number })?.status
  const raw = err instanceof Error ? err.message : ''
  const { isJson, message: serverMessage } = extractCleanServerText(raw)
  const lower = serverMessage.toLowerCase()

  if (status === 409) {
    if (lower.includes('already have an active booking request')) {
      return 'You already have an active request for this residence. Edit your pending request instead of submitting a duplicate.'
    }
    if (lower.includes('exceed available spots')) {
      return `Capacity conflict — ${serverMessage} Lower the number of people to match remaining spots.`
    }
    if (lower.includes('not enough available spots')) {
      return `Capacity conflict — ${serverMessage} Another booking may have filled the remaining spots. Decline this request or check remaining capacity.`
    }
    if (lower.includes('can be edited')) {
      return 'This request can no longer be edited because the lister has already responded to it.'
    }
    if (lower.includes('can be accepted') || lower.includes('can be rejected')) {
      return 'This request has already been processed and is no longer pending.'
    }
    if (serverMessage && !isJson) {
      return serverMessage
    }
    return 'Conflict: this action conflicts with the current booking or room availability.'
  }

  if (status === 400) {
    if (serverMessage && !isJson) {
      return serverMessage
    }
    return 'Please check your inputs: people count must be at least 1, and lease end date must be in the future (tomorrow or later).'
  }

  if (status === 401) {
    return 'Your session expired or you are not signed in. Please sign in again.'
  }

  if (status === 403) {
    if (context === 'update') {
      return 'You can only modify your own booking requests.'
    }
    if (context === 'listing' || context === 'accept' || context === 'reject') {
      return 'Access denied — you can only view or manage booking requests for residences you own.'
    }
    return "You don't have permission to perform this action."
  }

  if (status === 404) {
    if (context === 'create' || context === 'listing') {
      return 'Residence not found — check the listing ID or refresh the listings directory.'
    }
    return 'Booking request not found — it may have been removed or updated.'
  }

  if (serverMessage && !isJson) {
    return serverMessage
  }

  return 'Something went wrong while communicating with the server. Please try again.'
}

export function validateBookingInputs(
  peopleCountRaw: string | number,
  endDate: string,
  maxSpots?: number
): string | null {
  const count = Number(peopleCountRaw)
  if (!Number.isInteger(count) || count < 1) {
    return 'Please enter at least 1 person for your booking request.'
  }
  if (typeof maxSpots === 'number' && maxSpots > 0 && count > maxSpots) {
    return `You requested ${count} spots, but only ${maxSpots} spot${maxSpots === 1 ? '' : 's'} remain available.`
  }
  if (!endDate) {
    return 'Please choose a lease end date.'
  }
  const tomorrow = getTomorrowIsoDate()
  if (endDate < tomorrow) {
    return `Lease end date must be in the future (${tomorrow} or later).`
  }
  return null
}

export function getBookingStatusMeta(status: BookingStatus): {
  label: string
  pillClass: string
  seekerHint: string
} {
  switch (status) {
    case 'ACCEPTED':
      return {
        label: 'Accepted',
        pillClass: 'is-accepted',
        seekerHint: 'Confirmed — your requested spot(s) are reserved.',
      }
    case 'REJECTED':
      return {
        label: 'Declined',
        pillClass: 'is-rejected',
        seekerHint: 'Declined by lister — you can submit a new request for this residence.',
      }
    case 'PENDING':
      return {
        label: 'Pending Review',
        pillClass: 'is-pending',
        seekerHint: 'Awaiting lister review — you can still update your details.',
      }
  }
}
