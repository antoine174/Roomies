export interface User {
  id: number
  username: string
  email: string
  role: string
  profilePic?: string
  phoneNumber?: string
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
