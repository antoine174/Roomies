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
  id: number
  username: string
  email: string
  role: string
  profilePic?: string
  phoneNumber?: string
  habits?: Habit[]
}

const BASE = 'http://localhost:8080'

export async function login(email: string, password: string): Promise<User> {
  const res = await fetch(`${BASE}/users/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  })
  if (!res.ok) {
    const msg = await res.text()
    throw new Error(msg || 'Login failed')
  }
  return res.json()
}

export async function getUser(id: number): Promise<User> {
  const res = await fetch(`${BASE}/users/${id}`)
  if (!res.ok) throw new Error('User not found')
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
