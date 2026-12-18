import { apiRequest } from './client'
import type { SignupRole, UserProfile } from '../types/user'
import type { Habit } from '../types/habit'

/**
 * Talks to backend UserController (/users)
 */

/** POST /users/signup — 200 OK | 400 Bad Request | 409 Conflict */
export function signupWithToken(idToken: string, role: SignupRole): Promise<UserProfile> {
  return apiRequest<UserProfile>('/users/signup', {
    method: 'POST',
    token: idToken,
    body: { role },
  })
}

/** POST /users/login — 200 OK | 404 Not Found */
export function loginWithToken(idToken: string): Promise<UserProfile> {
  return apiRequest<UserProfile>('/users/login', {
    method: 'POST',
    token: idToken,
  })
}

/** GET /users/me — returns live authenticated user profile including isVerified */
export function getCurrentUser(): Promise<UserProfile> {
  return apiRequest<UserProfile>('/users/me')
}

/** GET /users/{id} — public account profile */
export function getUserProfile(id: number): Promise<UserProfile> {
  return apiRequest<UserProfile>(`/users/${id}`)
}

/** GET /users/habits — returns habits for authenticated user */
export function getMyHabits(): Promise<Habit[]> {
  return apiRequest<Habit[]>('/users/habits')
}

/** PUT /users/habits — updates habits for authenticated user */
export function updateMyHabits(habitIds: number[]): Promise<Habit[]> {
  return apiRequest<Habit[]>('/users/habits', {
    method: 'PUT',
    body: habitIds,
  })
}
