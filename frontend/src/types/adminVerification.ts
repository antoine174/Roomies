import type { VerificationGestureType, VerificationState } from './verification'

/** Mirrors backend com.rommies.dto.AdminVerificationSummaryDto */
export interface AdminVerificationSummaryDto {
  userId: number
  username: string
  email: string
  hasGovId: boolean
  uploadedGestures: VerificationGestureType[]
  requiredGestures: VerificationGestureType[]
  submittedAt: string | null
  verificationStatus: VerificationState
}

/** Mirrors backend com.rommies.dto.AdminVerificationDetailDto.GesturePreviewDto */
export interface GesturePreviewDto {
  gestureType: VerificationGestureType
  imageUrl: string
  uploadedAt: string | null
}

/** Mirrors backend com.rommies.dto.AdminVerificationDetailDto */
export interface AdminVerificationDetailDto {
  userId: number
  username: string
  email: string
  isVerified: boolean
  verificationStatus: VerificationState
  govIdUrl: string | null
  gestures: GesturePreviewDto[]
}
