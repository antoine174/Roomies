export type BookingStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED'

/** Mirrors backend com.rommies.dto.CreateBookingRequestDto */
export interface CreateBookingRequestPayload {
  listId: number
  peopleCount: number
  endDate: string
  renewable: boolean
}

/** Mirrors backend com.rommies.dto.BookingRequestResponseDto */
export interface BookingRequestDto {
  requestId: number
  listId: number
  listingTitle: string
  seekerUsername: string
  peopleCount: number
  endDate: string
  renewable: boolean
  requestedAt: string
  status: BookingStatus
  active: boolean
}
