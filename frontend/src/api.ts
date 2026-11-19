// Shared User type matching the backend UserResponseDto
export interface User {
  id?:          number
  firebaseUid?: string
  username:     string
  email:        string
  role:         string
  profilePic?:  string
  phoneNumber?: string
}

const BASE = 'http://localhost:8080'

/** POST /users/signup — 200 OK | 409 Conflict */
export async function signup(idToken: string): Promise<User> {
  const res = await fetch(`${BASE}/users/signup`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${idToken}` },
  })
  if (res.status === 409) {
    const err = new Error('This email already exists. Please sign in instead.')
    ;(err as Error & { status: number }).status = 409
    throw err
  }
  if (!res.ok) {
    const msg = await res.text().catch(() => '')
    throw new Error(msg || `Signup failed (${res.status})`)
  }
  return res.json()
}

/** POST /users/login — 200 OK | 404 Not Found */
export async function loginUser(idToken: string): Promise<User> {
  const res = await fetch(`${BASE}/users/login`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${idToken}` },
  })
  if (res.status === 404) {
    const err = new Error('No account found with this email. Please sign up first.')
    ;(err as Error & { status: number }).status = 404
    throw err
  }
  if (!res.ok) {
    const msg = await res.text().catch(() => '')
    throw new Error(msg || `Login failed (${res.status})`)
  }
  return res.json()
}
