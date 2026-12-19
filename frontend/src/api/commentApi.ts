import { apiRequest } from './client'
import type { CommentDto, CreateCommentRequest } from '../types/comment'

/** GET /api/listings/{listingId}/comments */
export function getListingComments(listingId: number): Promise<CommentDto[]> {
  return apiRequest<CommentDto[]>(`/api/listings/${listingId}/comments`)
}

/** POST /api/listings/{listingId}/comments */
export function addListingComment(
  listingId: number,
  request: CreateCommentRequest
): Promise<CommentDto> {
  return apiRequest<CommentDto>(`/api/listings/${listingId}/comments`, {
    method: 'POST',
    body: request,
  })
}
