export interface Category {
  categoryId: number
  name: string
}

export interface Habit {
  id: number
  name: string
  description: string
  category?: string
  categories?: Category[]
}

export interface User {
  id?:          number
  firebaseUid?: string
  username:     string
  email:        string
  role:         string
  profilePic?:  string
  phoneNumber?: string
  habits?: Habit[]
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

export async function getAllHabits(): Promise<Habit[]> {
  const res = await fetch(`${BASE}/habits`)
  if (!res.ok) throw new Error('Failed to fetch habits')
  return res.json()
}

export async function updateUserHabits(userId: number, habitIds: number[]): Promise<User> {
  const res = await fetch(`${BASE}/users/${userId}/habits`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(habitIds),
  })
  if (!res.ok) throw new Error('Failed to update habits')
  return res.json()
}
