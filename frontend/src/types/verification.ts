export type VerificationGestureType = 'PEACE_SIGN' | 'THUMBS_UP'

export type VerificationState = 'UNSUBMITTED' | 'PENDING_REVIEW' | 'VERIFIED'

/** Mirrors backend com.rommies.dto.VerificationStatusDto */
export interface VerificationStatusDto {
  isVerified: boolean
  hasGovId: boolean
  uploadedGestures: VerificationGestureType[]
  requiredGestures: VerificationGestureType[]
  verificationStatus: VerificationState
}

export const GESTURE_LABELS: Record<
  VerificationGestureType,
  { title: string; instruction: string }
> = {
  PEACE_SIGN: {
    title: 'Peace Sign Selfie',
    instruction: 'Clear face with a peace sign next to your cheek.',
  },
  THUMBS_UP: {
    title: 'Thumbs Up Selfie',
    instruction: 'Clear face with a thumbs up held near your shoulder.',
  },
}
