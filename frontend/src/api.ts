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
  username: string
  email: string
  role: string
  profilePic?: string
  phoneNumber?: string
  habits?: Habit[]
  isPreview?: boolean
}

export type ListingType = 'SHARED_ROOM' | 'PRIVATE_ROOM' | 'APARTMENT'
export type GenderRestriction = 'MALE' | 'FEMALE' | 'ANY'
export type ListingStatus = 'PENDING' | 'APPROVED' | 'DECLINED'

export interface ListingCardDto {
  id: number
  title: string
  price: number
  capacity: number
  beds?: number | null
  availableSpots: number
  available: boolean
  availableFrom?: string | null
  type: ListingType
  genderRestriction: GenderRestriction
  governateName?: string | null
  areaName?: string | null
  coverUrl?: string | null
}

export interface ListingDetailsDto extends Omit<ListingCardDto, 'coverUrl'> {
  rentalTerms?: string | null
  addressDetails?: string | null
  longitude: number
  latitude: number
  imageUrls: string[]
}

export interface PageResponse<T> {
  content: T[]
  number?: number
  size?: number
  totalElements?: number
  totalPages?: number
}

export interface CreateListingPayload {
  title: string
  longitude: number
  latitude: number
  rentalTerms: string | null
  addressDetails: string | null
  areaId: number | null
  price: number
  capacity: number
  beds: number | null
  availableSpots: number
  availableFrom: string | null
  type: ListingType
  genderRestriction: GenderRestriction
}

export interface CreatedListingResponse {
  id: number
  title: string
  price: number
  capacity: number
  availableSpots: number
  type: ListingType
  status: ListingStatus
}

export interface UploadSignature {
  timestamp: number
  uploadPreset: string
  folder: string
  signature: string
  apiKey?: string
  apikey?: string
  cloudName: string
}

export interface CloudinaryUploadResult {
  public_id: string
  resource_type: string
  format?: string
  bytes: number
  secure_url?: string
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

const BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080'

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

export async function getCurrentUserHabits(): Promise<Habit[]> {
  const authHeaders = await getAuthHeaders()
  if (!authHeaders.Authorization) return []
  const res = await fetch(`${BASE}/users/habits`, {
    headers: { ...authHeaders },
  })
  if (!res.ok) return []
  return res.json()
}

export async function updateUserHabits(habitIds: number[]): Promise<Habit[]> {
  const authHeaders = await getAuthHeaders()
  const res = await fetch(`${BASE}/users/habits`, {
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

// ─── Listings API ───────────────────────────────────────────────────────────

export async function getListings(
  page = 0,
  size = 12
): Promise<PageResponse<ListingCardDto>> {
  const authHeaders = await getAuthHeaders()
  const res = await fetch(`${BASE}/listings?page=${page}&size=${size}`, {
    headers: { ...authHeaders },
  })
  if (!res.ok) {
    const msg = await res.text().catch(() => '')
    throw new Error(msg || `Failed to load listings (${res.status})`)
  }
  return res.json()
}

export async function getListingDetails(id: number): Promise<ListingDetailsDto> {
  const authHeaders = await getAuthHeaders()
  const res = await fetch(`${BASE}/listings/${id}`, {
    headers: { ...authHeaders },
  })
  if (!res.ok) {
    const msg = await res.text().catch(() => '')
    throw new Error(msg || `Failed to load listing #${id} (${res.status})`)
  }
  return res.json()
}

export async function createListing(
  payload: CreateListingPayload
): Promise<CreatedListingResponse> {
  const authHeaders = await getAuthHeaders()
  const res = await fetch(`${BASE}/listings`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...authHeaders,
    },
    body: JSON.stringify(payload),
  })
  if (!res.ok) {
    const msg = await res.text().catch(() => '')
    throw new Error(msg || `Failed to create listing (${res.status})`)
  }
  return res.json()
}

export async function uploadListingMediaFile(
  listingId: number,
  file: File,
  onProgress?: (percent: number) => void
): Promise<CloudinaryUploadResult> {
  const isImage = file.type.startsWith('image/')
  const isVideo = file.type.startsWith('video/')
  if (!isImage && !isVideo) {
    throw new Error(`${file.name}: Only images and videos are supported.`)
  }

  const authHeaders = await getAuthHeaders()

  // 1. Request signed upload params from backend
  const sigRes = await fetch(`${BASE}/listings/${listingId}/upload-signature`, {
    method: 'POST',
    headers: { ...authHeaders },
  })
  if (!sigRes.ok) {
    const msg = await sigRes.text().catch(() => '')
    throw new Error(msg || `Could not sign upload (${sigRes.status})`)
  }
  const sig: UploadSignature = await sigRes.json()

  // 2. Upload file directly to Cloudinary
  const uploaded = await new Promise<CloudinaryUploadResult>((resolve, reject) => {
    const form = new FormData()
    form.append('file', file)
    form.append('api_key', sig.apiKey ?? sig.apikey ?? '')
    form.append('timestamp', String(sig.timestamp))
    form.append('signature', sig.signature)
    form.append('upload_preset', sig.uploadPreset)
    form.append('folder', sig.folder)

    const xhr = new XMLHttpRequest()
    xhr.open('POST', `https://api.cloudinary.com/v1_1/${sig.cloudName}/auto/upload`)
    xhr.upload.onprogress = event => {
      if (event.lengthComputable && onProgress) {
        onProgress(Math.round((event.loaded / event.total) * 100))
      }
    }
    xhr.onload = () => {
      let data: Record<string, unknown> = {}
      try {
        data = JSON.parse(xhr.responseText) as Record<string, unknown>
      } catch {
        // ignore parse errors
      }
      if (xhr.status >= 200 && xhr.status < 300) {
        resolve(data as unknown as CloudinaryUploadResult)
      } else {
        const errMsg = (data.error as { message?: string } | undefined)?.message
        reject(new Error(errMsg || `Cloudinary upload failed (${xhr.status})`))
      }
    }
    xhr.onerror = () => reject(new Error('Network error uploading to Cloudinary'))
    xhr.send(form)
  })

  // 3. Persist media metadata in backend
  const saveRes = await fetch(`${BASE}/listings/${listingId}/media`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...authHeaders,
    },
    body: JSON.stringify({
      publicId: uploaded.public_id,
      resourceType: uploaded.resource_type,
      format: uploaded.format,
      bytes: uploaded.bytes,
    }),
  })
  if (!saveRes.ok) {
    const msg = await saveRes.text().catch(() => '')
    throw new Error(msg || `Failed to save media metadata (${saveRes.status})`)
  }

  return uploaded
}
