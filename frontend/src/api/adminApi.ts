import { apiRequest } from './client'
import type { AdminListingDto, ListingStatus, PageResponse } from '../types/listing'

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