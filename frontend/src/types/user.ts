export type SignupRole = 'SEEKER' | 'LISTER'

/** Mirrors backend com.rommies.dto.UserResponseDto */
export interface UserProfile {
  username: string
  email: string
  role: string
}
