export interface CommentDto {
  id: number
  listingId: number
  userId: number
  username: string
  content: string
  createdAt: string
  rating?: number | null
}

export interface CreateCommentRequest {
  content: string
}
