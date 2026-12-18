import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { signInWithPopup, signOut } from 'firebase/auth'
import { auth, googleProvider, isFirebaseConfigured } from '../firebase'
import { loginWithToken, signupWithToken } from '../api/userApi'
import { useAuth } from '../context/AuthContext'
import type { SignupRole } from '../types/user'

interface AuthShellProps {
  mode: 'login' | 'signup'
}

const ROLE_OPTIONS: ReadonlyArray<{
  value: SignupRole
  title: string
  description: string
}> = [
  {
    value: 'SEEKER',
    title: 'Seeker',
    description: 'Browse verified rooms & match roommate habits.',
  },
  {
    value: 'LISTER',
    title: 'Lister',
    description: 'Publish rooms or apartments and manage listings.',
  },
]

export default function AuthShell({ mode }: AuthShellProps) {
  const { setUser } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [selectedRole, setSelectedRole] = useState<SignupRole>('SEEKER')
  const [error, setError] = useState('')
  const [errorStatus, setErrorStatus] = useState<number | null>(null)
  const [loading, setLoading] = useState(false)

  const isLogin = mode === 'login'
  const accountSuspended = isLogin &&
    new URLSearchParams(location.search).get('reason') === 'account-suspended'

  async function handleGoogleAuth() {
    setError('')
    setErrorStatus(null)

    if (!isFirebaseConfigured || !auth) {
      setError('Firebase configuration is missing in frontend/.env.')
      return
    }

    setLoading(true)
    try {
      const result = await signInWithPopup(auth, googleProvider)
      const idToken = await result.user.getIdToken()
      const user = isLogin
        ? await loginWithToken(idToken)
        : await signupWithToken(idToken, selectedRole)
      setUser(user)
      const returnPath = (location.state as { from?: unknown } | null)?.from
      const safeReturnPath =
        typeof returnPath === 'string' &&
        returnPath.startsWith('/') &&
        !returnPath.startsWith('//')
          ? returnPath
          : '/'
      navigate(safeReturnPath, { replace: true })
    } catch (err: unknown) {
      if (auth) {
        await signOut(auth).catch(() => {
          /* best-effort */
        })
      }
      const status =
        typeof err === 'object' && err !== null && 'status' in err
          ? Number((err as { status: unknown }).status)
          : null
      const code =
        typeof err === 'object' && err !== null && 'code' in err
          ? (err as { code: unknown }).code
          : null
      setErrorStatus(status)
      if (code === 'ACCOUNT_BANNED') {
        setError(accountSuspended
          ? ''
          : 'Your account has been suspended. You have been signed out and cannot sign in while the suspension is active.')
      } else if (status === 404 && isLogin) {
        setError('No account found with this Google account. Please sign up first.')
      } else if (status === 409 && !isLogin) {
        setError('An account with this email already exists. Please sign in instead.')
      } else {
        setError(
          err instanceof Error
            ? err.message
            : isLogin
              ? 'Sign in failed. Please try again.'
              : 'Sign up failed. Please try again.'
        )
      }
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-shell">
      <header className="masthead">
        <div className="masthead-left">
          <Link to={isLogin ? '/login' : '/signup'} className="wordmark">
            Rommies
          </Link>
          <span className="masthead-divider" aria-hidden="true" />
          <span className="mono-tag hide-sm">CO-LIVING &amp; ROOMMATE PLATFORM</span>
        </div>

        <div className="masthead-right">
          <Link to={isLogin ? '/signup' : '/login'} className="btn-editorial-ghost btn-sm">
            {isLogin ? 'Sign Up' : 'Sign In'}
          </Link>
        </div>
      </header>

      <main className="auth-grid">
        <section className="auth-showcase">
          <span className="eyebrow">SHARED LIVING</span>
          <h1 className="display-hero">
            {isLogin ? (
              <>
                Find spaces shaped around <em>how you live</em>.
              </>
            ) : (
              <>
                Create your account &amp; join the <em>Rommies</em> community.
              </>
            )}
          </h1>
          <p className="lead-copy">
            Browse verified shared rooms, private quarters, and apartments, publish spaces
            with Cloudinary media, and curate your personal &amp; religious lifestyle habits.
          </p>
        </section>

        <section className="auth-studio">
          <div className="studio-panel">
            <div className="studio-tabs" role="tablist" aria-label="Authentication mode">
              <Link
                to="/login"
                role="tab"
                aria-selected={isLogin}
                className={`studio-tab ${isLogin ? 'is-active' : ''}`}
              >
                Sign In
              </Link>
              <Link
                to="/signup"
                role="tab"
                aria-selected={!isLogin}
                className={`studio-tab ${!isLogin ? 'is-active' : ''}`}
              >
                Sign Up
              </Link>
            </div>

            <div className="studio-header">
              <span className="eyebrow">
                {isLogin ? 'AUTHENTICATION // SIGN IN' : 'REGISTRATION // SIGN UP'}
              </span>
              <h2 className="studio-title">
                {isLogin ? 'Welcome back' : 'Create your account'}
              </h2>
              <p className="studio-sub">
                {isLogin
                  ? 'Continue with your Google account to access listings and your profile.'
                  : 'Choose your role and sign up using your Google account.'}
              </p>
            </div>

            {accountSuspended && (
              <div className="editorial-alert is-error" role="alert">
                Your account has been suspended. You have been signed out and cannot sign in
                while the suspension is active.
              </div>
            )}

            {!isLogin && (
              <div className="role-picker" role="radiogroup" aria-label="Account role">
                <span className="role-picker-label">I AM SIGNING UP AS A</span>
                <div className="role-picker-grid">
                  {ROLE_OPTIONS.map(option => {
                    const active = selectedRole === option.value
                    return (
                      <button
                        key={option.value}
                        type="button"
                        role="radio"
                        aria-checked={active}
                        className={`role-option ${active ? 'is-active' : ''}`}
                        onClick={() => setSelectedRole(option.value)}
                        disabled={loading}
                      >
                        <span className="role-option-header">
                          <span className="role-option-title">{option.title}</span>
                          <span className="role-option-badge">{option.value}</span>
                        </span>
                        <span className="role-option-desc">{option.description}</span>
                      </button>
                    )
                  })}
                </div>
              </div>
            )}

            {error && (
              <div className="editorial-alert is-error" role="alert">
                <span>{error}</span>
                {errorStatus === 404 && isLogin && (
                  <Link to="/signup" className="alert-action">
                    Go to Sign Up →
                  </Link>
                )}
                {errorStatus === 409 && !isLogin && (
                  <Link to="/login" className="alert-action">
                    Go to Sign In →
                  </Link>
                )}
              </div>
            )}

            <button
              type="button"
              className="btn-oauth"
              onClick={handleGoogleAuth}
              disabled={loading}
            >
              <span className="btn-oauth-emblem">
                {loading ? (
                  <span className="inline-spinner" aria-hidden="true" />
                ) : (
                  <svg width="18" height="18" viewBox="0 0 48 48" aria-hidden="true">
                    <path
                      fill="#EA4335"
                      d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"
                    />
                    <path
                      fill="#4285F4"
                      d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"
                    />
                    <path
                      fill="#FBBC05"
                      d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"
                    />
                    <path
                      fill="#34A853"
                      d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"
                    />
                  </svg>
                )}
              </span>
              <span className="btn-oauth-label">
                {loading
                  ? isLogin
                    ? 'Signing in…'
                    : 'Creating account…'
                  : isLogin
                    ? 'Sign in with Google'
                    : 'Sign up with Google'}
              </span>
              <span className="btn-oauth-arrow" aria-hidden="true">
                →
              </span>
            </button>

            <p className="studio-footnote">
              {isLogin ? (
                <>
                  Don&apos;t have an account? <Link to="/signup">Sign up with Google</Link>.
                </>
              ) : (
                <>
                  Already have an account? <Link to="/login">Sign in with Google</Link>.
                </>
              )}
            </p>
          </div>
        </section>
      </main>
    </div>
  )
}
