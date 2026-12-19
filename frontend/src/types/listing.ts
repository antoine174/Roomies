export type ListingType = 'SHARED_ROOM' | 'PRIVATE_ROOM' | 'APARTMENT'
export type GenderRestriction = 'MALE' | 'FEMALE' | 'ANY'
export type ListingStatus = 'PENDING' | 'APPROVED' | 'DECLINED'

/** Mirrors backend com.rommies.dto.ListingCardDto */
export interface ListingCardDto {
  id: number
  title: string
  price: number
  capacity: number
  beds: number | null
  availableSpots: number
  available: boolean
  availableFrom: string | null
  type: ListingType
  genderRestriction: GenderRestriction
  governateName: string | null
  areaName: string | null
  coverUrl: string | null
  listerId: number
  averageRating: number | null
  ratingCount: number
}

/** Mirrors backend com.rommies.dto.ListingDetailsDto */
export interface ListingDetailsDto {
  id: number
  title: string
  price: number
  capacity: number
  beds: number | null
  availableSpots: number
  available: boolean
  availableFrom: string | null
  type: ListingType
  genderRestriction: GenderRestriction
  rentalTerms: string | null
  addressDetails: string | null
  longitude: number
  latitude: number
  governateName: string | null
  areaName: string | null
  imageUrls: string[]
  listerId: number
  averageRating: number | null
  ratingCount: number
}

/** Mirrors Spring Data Page<T> */
export interface PageResponse<T> {
  content: T[]
  number: number
  size: number
  totalElements: number
  totalPages: number
}

/** Mirrors backend com.rommies.dto.CreateListingRequest */
export interface CreateListingRequest {
  title: string
  longitude: number
  latitude: number
  rentalTerms: string | null
  addressDetails: string | null
  areaId: number | null
  price: number
  capacity: number
  beds: number | null
  availableSpots: number
  availableFrom: string | null
  type: ListingType
  genderRestriction: GenderRestriction
}

/** Mirrors backend com.rommies.dto.ListingResponse */
export interface ListingResponse {
  id: number
  title: string
  price: number
  capacity: number
  availableSpots: number
  type: ListingType
  status: ListingStatus
}

/** Mirrors backend com.rommies.dto.UploadSignature */
export interface UploadSignature {
  timestamp: number
  uploadPreset: string
  folder: string
  signature: string
  apiKey?: string
  apikey?: string
  cloudName: string
}

/** Mirrors backend com.rommies.dto.SaveMediaRequest */
export interface SaveMediaRequest {
  publicId: string
  resourceType: 'image' | 'video'
  format?: string
  bytes: number
}

export interface CloudinaryUploadResult {
  public_id: string
  resource_type: 'image' | 'video'
  format?: string
  bytes: number
  secure_url?: string
}

/** Mirrors backend com.rommies.dto.MapListingDto */
export interface MapListingDto {
  id: number
  title: string
  latitude: number
  longitude: number
  addressDetails: string | null
  price: number
  capacity: number
  beds: number | null
  availableSpots: number
  available: boolean
  availableFrom: string | null
  type: ListingType
  genderRestriction: GenderRestriction
  areaId: number | null
  areaName: string | null
  governateName: string | null
  coverPublicId: string | null
  coverUrl: string | null
  distanceKm: number | null
  listerId: number
  averageRating: number | null
  ratingCount: number
}

export interface ListingMapFilters {
  maxPrice?: number
  minBeds?: number
  genderRestriction?: GenderRestriction
  areaId?: number
}

/** Mirrors backend com.rommies.dto.ListingFilterDto */
export interface ListingSearchFilters {
  minPrice?: number
  maxPrice?: number
  areaId?: number
  type?: ListingType
  minBeds?: number
  moveInDate?: string
  genderRestriction?: GenderRestriction
}

/** Mirrors backend com.rommies.dto.AdminListingDto */
export interface AdminListingDto {
  id: number
  title: string
  price: number
  status: ListingStatus
  listerId: number
  governateName: string | null
  areaName: string | null
}

/** Mirrors backend com.rommies.dto.MyListingDto */
export interface MyListing {
  id: number
  title: string
  price: number
  type: ListingType
  status: ListingStatus
  capacity: number
  availableSpots: number
  beds: number | null
  availableFrom: string | null
  countFlags: number
  areaName: string | null
  coverUrl: string | null
}