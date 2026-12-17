import {
  createContext,
  useCallback,
  useContext,
  useState,
  type ReactNode,
} from 'react'
import type { UserProfile } from '../types/user'

const STORAGE_KEY = 'rommies_user'

function loadStoredUser(): UserProfile | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return null
    const stored = JSON.parse(raw) as Partial<UserProfile>
    return typeof stored.id === 'number' &&
      typeof stored.username === 'string' &&
      typeof stored.email === 'string' &&
      typeof stored.role === 'string'
      ? (stored as UserProfile)
      : null
  } catch {
    return null
  }
}

interface AuthContextValue {
  user: UserProfile | null
  setUser: (user: UserProfile | null) => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUserState] = useState<UserProfile | null>(loadStoredUser)

  const setUser = useCallback((next: UserProfile | null) => {
    setUserState(next)
    try {
      if (next) {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(next))
      } else {
        localStorage.removeItem(STORAGE_KEY)
      }
    } catch {
      // Ignore storage quota errors
    }
  }, [])

  return (
    <AuthContext.Provider value={{ user, setUser }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within <AuthProvider>')
  return ctx
}
