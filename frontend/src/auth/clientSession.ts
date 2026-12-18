import { signOut } from 'firebase/auth'
import { auth } from '../firebase'

export const AUTH_SESSION_CLEARED_EVENT = 'rommies:auth-session-cleared'
const ACCOUNT_SUSPENDED_PATH = '/login?reason=account-suspended'

let suspensionLogout: Promise<void> | null = null

function clearCachedUserData() {
  for (const key of ['rommies_user', 'rommies:favorites']) {
    try {
      localStorage.removeItem(key)
    } catch (error) {
      console.warn(`Could not clear local session data for ${key}.`, error)
    }
  }
  window.dispatchEvent(new Event(AUTH_SESSION_CLEARED_EVENT))
}

export async function signOutAndClearClientSession() {
  clearCachedUserData()
  if (!auth) return
  try {
    await signOut(auth)
  } catch (error) {
    console.warn('Firebase sign-out failed while clearing the client session.', error)
  }
}

export function handleBannedAccountResponse(): Promise<void> {
  if (suspensionLogout) return suspensionLogout

  const logout = (async () => {
    await signOutAndClearClientSession()
    if (window.location.pathname !== '/login' ||
        window.location.search !== '?reason=account-suspended') {
      window.location.replace(ACCOUNT_SUSPENDED_PATH)
    }
  })()
  suspensionLogout = logout.finally(() => {
    suspensionLogout = null
  })
  return suspensionLogout
}
