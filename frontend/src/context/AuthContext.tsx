import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from 'react'
import { onAuthStateChanged } from 'firebase/auth'
import { AUTH_SESSION_CLEARED_EVENT } from '../auth/clientSession'
import { getCurrentUser } from '../api/userApi'
import { auth } from '../firebase'
import type { UserProfile } from '../types/user'

const STORAGE_KEY = 'rommies_user'

function loadStoredUser(): UserProfile | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return null
    const stored = JSON.parse(raw) as Partial<UserProfile>
    if (
      typeof stored.id !== 'number' ||
      typeof stored.username !== 'string' ||
      typeof stored.email !== 'string' ||
      typeof stored.role !== 'string'
    ) {
      return null
    }
    return {
      id: stored.id,
      username: stored.username,
      email: stored.email,
      role: stored.role,
      isVerified: typeof stored.isVerified === 'boolean' ? stored.isVerified : false,
    }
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

  useEffect(() => {
    const clearSession = () => setUserState(null)
    const clearSessionInOtherTabs = (event: StorageEvent) => {
      if (event.key === STORAGE_KEY && event.newValue === null) {
        setUserState(null)
      }
    }
    window.addEventListener(AUTH_SESSION_CLEARED_EVENT, clearSession)
    window.addEventListener('storage', clearSessionInOtherTabs)
    return () => {
      window.removeEventListener(AUTH_SESSION_CLEARED_EVENT, clearSession)
      window.removeEventListener('storage', clearSessionInOtherTabs)
    }
  }, [])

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

  const userId = user?.id
  useEffect(() => {
    if (!auth || !userId) return
    let active = true
    const unsubscribe = onAuthStateChanged(auth, firebaseUser => {
      if (!firebaseUser) return
      getCurrentUser()
        .then(fresh => {
          if (active) setUser(fresh)
        })
        .catch(() => {
          // Keep current state on transient network error; ACCOUNT_BANNED is handled by client.ts
        })
    })
    return () => {
      active = false
      unsubscribe()
    }
  }, [userId, setUser])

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
