import { auth } from './firebase'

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
  id?: number
  firebaseUid?: string
  username: string
  email: string
  role: string
  profilePic?: string
  phoneNumber?: string
  habits?: Habit[]
  isPreview?: boolean
}

export const FALLBACK_HABITS: Habit[] = [
  {
    id: 1,
    name: 'Early Bird',
    description: 'Prefers waking up early in the morning',
    category: 'personal',
    categories: [{ categoryId: 1, name: 'personal' }],
  },
  {
    id: 2,
    name: 'Night Owl',
    description: 'Stays active late into the night',
    category: 'personal',
    categories: [{ categoryId: 1, name: 'personal' }],
  },
  {
    id: 3,
    name: 'Non-smoker',
    description: 'Does not smoke indoors or outdoors',
    category: 'personal',
    categories: [{ categoryId: 1, name: 'personal' }],
  },
  {
    id: 4,
    name: 'Quiet Studying',
    description: 'Prefers a quiet environment for studying and working',
    category: 'personal',
    categories: [{ categoryId: 1, name: 'personal' }],
  },
  {
    id: 5,
    name: 'Clean & Organized',
    description: 'Consistently keeps common areas tidy and clean',
    category: 'personal',
    categories: [{ categoryId: 1, name: 'personal' }],
  },
  {
    id: 6,
    name: 'Pet Friendly',
    description: 'Loves animals and comfortable living with pets',
    category: 'personal',
    categories: [{ categoryId: 1, name: 'personal' }],
  },
  {
    id: 7,
    name: 'Daily Prayers',
    description: 'Practices daily prayers and quiet reflection',
    category: 'religious',
    categories: [{ categoryId: 2, name: 'religious' }],
  },
  {
    id: 8,
    name: 'Halal / Kosher Food',
    description: 'Follows religious dietary restrictions',
    category: 'religious',
    categories: [{ categoryId: 2, name: 'religious' }],
  },
  {
    id: 9,
    name: 'Quiet Hours for Worship',
    description: 'Respects quiet times during prayer/worship',
    category: 'religious',
    categories: [{ categoryId: 2, name: 'religious' }],
  },
  {
    id: 10,
    name: 'Fasting Observer',
    description: 'Observes religious fasting traditions',
    category: 'religious',
    categories: [{ categoryId: 2, name: 'religious' }],
  },
]

const CUSTOM_HABITS_STORAGE_KEY = 'rommies_custom_habits'

function loadStoredCustomHabits(): Habit[] {
  try {
    const raw = localStorage.getItem(CUSTOM_HABITS_STORAGE_KEY)
    return raw ? (JSON.parse(raw) as Habit[]) : []
  } catch {
    return []
  }
}

function saveStoredCustomHabit(habit: Habit): void {
  try {
    const existing = loadStoredCustomHabits()
    localStorage.setItem(
      CUSTOM_HABITS_STORAGE_KEY,
      JSON.stringify([...existing, habit])
    )
  } catch {
    // ignore storage errors
  }
}

export function getMergedFallbackHabits(): Habit[] {
  const custom = loadStoredCustomHabits()
  const seen = new Set(FALLBACK_HABITS.map(h => h.name.toLowerCase()))
  const extras = custom.filter(h => !seen.has(h.name.toLowerCase()))
  return [...FALLBACK_HABITS, ...extras]
}

const BASE = 'http://localhost:8080'

async function getAuthHeaders(): Promise<Record<string, string>> {
  try {
    if (!auth || !auth.currentUser) return {}
    const token = await auth.currentUser.getIdToken()
    return token ? { Authorization: `Bearer ${token}` } : {}
  } catch {
    return {}
  }
}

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
  try {
    const authHeaders = await getAuthHeaders()
    const res = await fetch(`${BASE}/habits`, {
      headers: { ...authHeaders },
    })
    if (!res.ok) {
      return getMergedFallbackHabits()
    }
    const data: Habit[] = await res.json()
    return data.length > 0 ? data : getMergedFallbackHabits()
  } catch {
    return getMergedFallbackHabits()
  }
}

export async function createHabit(payload: {
  name: string
  description: string
  category: string
}): Promise<Habit> {
  const authHeaders = await getAuthHeaders()
  try {
    const res = await fetch(`${BASE}/habits`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders,
      },
      body: JSON.stringify(payload),
    })
    if (res.status === 409) {
      const msg = await res.text().catch(() => '')
      throw new Error(msg || `A habit named "${payload.name}" already exists.`)
    }
    if (res.status === 401 || res.status === 403) {
      // Unauthenticated local session: persist locally so the UI works seamlessly
      const all = getMergedFallbackHabits()
      if (all.some(h => h.name.toLowerCase() === payload.name.trim().toLowerCase())) {
        throw new Error(`A habit named "${payload.name}" already exists.`)
      }
      const nextId = all.reduce((m, h) => Math.max(m, h.id), 10) + 1
      const localHabit: Habit = {
        id: nextId,
        name: payload.name.trim(),
        description: payload.description.trim(),
        category: payload.category,
        categories: [
          {
            categoryId: payload.category === 'personal' ? 1 : 2,
            name: payload.category,
          },
        ],
      }
      saveStoredCustomHabit(localHabit)
      return localHabit
    }
    if (!res.ok) {
      const msg = await res.text().catch(() => '')
      throw new Error(msg || `Could not create habit (${res.status})`)
    }
    return res.json()
  } catch (err) {
    if (err instanceof Error && err.message.includes('already exists')) {
      throw err
    }
    const all = getMergedFallbackHabits()
    const nextId = all.reduce((m, h) => Math.max(m, h.id), 10) + 1
    const localHabit: Habit = {
      id: nextId,
      name: payload.name.trim(),
      description: payload.description.trim(),
      category: payload.category,
      categories: [
        {
          categoryId: payload.category === 'personal' ? 1 : 2,
          name: payload.category,
        },
      ],
    }
    saveStoredCustomHabit(localHabit)
    return localHabit
  }
}

export async function updateUserHabits(userId: number, habitIds: number[]): Promise<User> {
  const authHeaders = await getAuthHeaders()
  const res = await fetch(`${BASE}/users/${userId}/habits`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      ...authHeaders,
    },
    body: JSON.stringify(habitIds),
  })
  if (!res.ok) throw new Error('Failed to update habits')
  return res.json()
}
