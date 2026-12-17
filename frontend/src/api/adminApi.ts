import { apiRequest } from './client'
import type {
  AdminListingDto,
  ListingDetailsDto,
  ListingResponse,
  ListingStatus,
  PageResponse,
} from '../types/listing'

/** GET /admin/listings?status={status}&page={page}&size={size} (ADMIN only) */
export function getAdminListings(
  status: ListingStatus | null,
  page = 0,
  size = 12
): Promise<PageResponse<AdminListingDto>> {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  if (status) params.set('status', status)
  return apiRequest<PageResponse<AdminListingDto>>(`/admin/listings?${params}`)
}

/** GET /admin/listings/{id} */
export function getAdminListingDetails(id: number): Promise<ListingDetailsDto> {
  return apiRequest<ListingDetailsDto>(`/admin/listings/${id}`)
}

/** PUT /admin/listings/{id}/approve */
export function approveListing(id: number): Promise<ListingResponse> {
  return apiRequest<ListingResponse>(`/admin/listings/${id}/approve`, { method: 'PUT' })
}

/** PUT /admin/listings/{id}/decline */
export function declineListing(id: number): Promise<ListingResponse> {
  return apiRequest<ListingResponse>(`/admin/listings/${id}/decline`, { method: 'PUT' })
}
