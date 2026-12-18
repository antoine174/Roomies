import { auth } from '../firebase'

export const API_BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080'

export async function getAuthHeaders(explicitToken?: string): Promise<Record<string, string>> {
  if (explicitToken) {
    return { Authorization: `Bearer ${explicitToken}` }
  }
  try {
    if (!auth?.currentUser) return {}
    const token = await auth.currentUser.getIdToken()
    return token ? { Authorization: `Bearer ${token}` } : {}
  } catch {
    return {}
  }
}

export async function apiRequest<T>(
  path: string,
  options: {
    method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
    body?: unknown
    token?: string
  } = {}
): Promise<T> {
  const { method = 'GET', body, token } = options
  const authHeaders = await getAuthHeaders(token)

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers: {
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      ...authHeaders,
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })

  if (!res.ok) {
    const text = await res.text().catch(() => '')
    let message = text || `Request failed (${res.status})`
    if (text) {
      try {
        const parsed = JSON.parse(text) as {
          message?: string
          error?: string
          errors?: Array<{ field?: string; defaultMessage?: string }>
        }
        if (Array.isArray(parsed.errors) && parsed.errors.length > 0) {
          message = parsed.errors
            .map(e => (e.field ? `${e.field}: ${e.defaultMessage ?? 'invalid'}` : e.defaultMessage ?? 'Invalid value'))
            .join(' · ')
        } else if (parsed.message) {
          message = parsed.message
        } else if (parsed.error) {
          message = parsed.error
        }
      } catch {
        // Keep raw response text
      }
    }
    const err = new Error(message) as Error & { status: number }
    err.status = res.status
    throw err
  }

  if (res.status === 204) {
    return undefined as T
  }

  const text = await res.text()
  return (text ? JSON.parse(text) : undefined) as T
}
