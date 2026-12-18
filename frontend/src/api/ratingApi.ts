import { apiRequest } from './client'
import type {
  ListingRatingSummaryDto,
  MyListingRatingDto,
  RateListingRequest,
  RateListingResponseDto,
} from '../types/rating'

/** GET /api/listings/{listingId}/ratings */
export function getListingRatingSummary(listingId: number): Promise<ListingRatingSummaryDto> {
  return apiRequest<ListingRatingSummaryDto>(`/api/listings/${listingId}/ratings`)
}

/** GET /api/listings/{listingId}/ratings/me */
export function getMyListingRating(listingId: number): Promise<MyListingRatingDto> {
  return apiRequest<MyListingRatingDto>(`/api/listings/${listingId}/ratings/me`)
}

/** PUT /api/listings/{listingId}/ratings */
export function rateListing(
  listingId: number,
  request: RateListingRequest
): Promise<RateListingResponseDto> {
  return apiRequest<RateListingResponseDto>(`/api/listings/${listingId}/ratings`, {
    method: 'PUT',
    body: request,
  })
}
