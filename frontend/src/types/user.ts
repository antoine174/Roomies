export type SignupRole = 'SEEKER' | 'LISTER'

/** Mirrors backend com.rommies.dto.UserResponseDto */
export interface UserProfile {
  id: number
  username: string
  email: string
  role: string
  isVerified: boolean
}
