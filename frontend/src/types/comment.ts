export interface CommentDto {
  id: number
  listingId: number
  userId: number
  username: string
  content: string
  createdAt: string
}

export interface CreateCommentRequest {
  content: string
}
