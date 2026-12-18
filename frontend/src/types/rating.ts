export interface ListingRatingSummaryDto {
  listingId: number
  averageRating: number | null
  ratingCount: number
}

export interface MyListingRatingDto {
  listingId: number
  canRate: boolean
  userRating: number | null
}

export interface RateListingRequest {
  score: number
}

export interface RateListingResponseDto {
  listingId: number
  userRating: number
  averageRating: number | null
  ratingCount: number
}
