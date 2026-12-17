import { apiRequest } from './client'
import type { ListingCardDto, ListingDetailsDto, PageResponse } from '../types/listing'

/**
 * Talks to backend FavoriteController (/users/favorites)
 */

/** GET /users/favorites?page={page}&size={size} */
export function getFavorites(page = 0, size = 12): Promise<PageResponse<ListingCardDto>> {
  return apiRequest<PageResponse<ListingCardDto>>(`/users/favorites?page=${page}&size=${size}`)
}

/** GET /users/favorites/ids */
export function getFavoriteIds(): Promise<number[]> {
  return apiRequest<number[]>('/users/favorites/ids')
}

/** GET /users/favorites/{listingId} */
export function getFavoriteDetails(listingId: number): Promise<ListingDetailsDto> {
  return apiRequest<ListingDetailsDto>(`/users/favorites/${listingId}`)
}

/** POST /users/favorites/{listingId} */
export function saveFavorite(listingId: number): Promise<void> {
  return apiRequest<void>(`/users/favorites/${listingId}`, {
    method: 'POST',
  })
}

/** DELETE /users/favorites/{listingId} */
export function deleteFavorite(listingId: number): Promise<void> {
  return apiRequest<void>(`/users/favorites/${listingId}`, {
    method: 'DELETE',
  })
}
