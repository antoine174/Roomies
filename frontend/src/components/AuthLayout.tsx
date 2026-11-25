import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { signInWithPopup, signOut } from 'firebase/auth'
import { auth, googleProvider } from '../firebase'
import { FALLBACK_HABITS, loginUser, signup } from '../api'
import { useAuth } from '../AuthContext'
import HabitIcon from './HabitIcon'

interface AuthLayoutProps {
  mode: 'login' | 'signup'
}

const SPECIMEN_IDS = [1, 4, 5, 8]
const SPECIMENS = FALLBACK_HABITS.filter(h => SPECIMEN_IDS.includes(h.id))

export default function AuthLayout({ mode }: AuthLayoutProps) {
  const { setUser } = useAuth()
  const navigate = useNavigate()
  const [error, setError] = useState('')
  const [errorCode, setErrorCode] = useState<number | null>(null)
  const [loading, setLoading] = useState(false)

  const isLogin = mode === 'login'

  async function handleGoogleAuth() {
    setError('')
    setErrorCode(null)
    setLoading(true)
    try {
      const result = await signInWithPopup(auth, googleProvider)
      const idToken = await result.user.getIdToken()
      const user = isLogin ? await loginUser(idToken) : await signup(idToken)
      setUser({
        ...user,
        profilePic: user.profilePic || result.user.photoURL || undefined,
      })
      navigate('/', { replace: true })
    } catch (err: unknown) {
      await signOut(auth).catch(() => {
        /* best-effort */
      })
      const status =
        typeof err === 'object' && err !== null && 'status' in err
          ? Number((err as { status: unknown }).status)
          : null
      setErrorCode(status)
      setError(
        err instanceof Error
          ? err.message
          : isLogin
            ? 'Sign in failed. Please try again.'
            : 'Sign up failed. Please try again.'
      )
    } finally {
      setLoading(false)
    }
  }

  function handleEnterPreview() {
    setUser({
      username: 'nadia.mansour',
      email: 'nadia.mansour@rommies.app',
      role: 'SEEKER',
      phoneNumber: '+20 100 412 8890',
      habits: FALLBACK_HABITS.filter(h => [1, 4, 5, 8].includes(h.id)),
      isPreview: true,
    })
    navigate('/', { replace: true })
  }

  return (
    <div className="auth-shell">
      <header className="masthead">
        <div className="masthead-left">
          <Link to={isLogin ? '/login' : '/signup'} className="wordmark">
            Rommies
          </Link>
          <span className="masthead-divider" aria-hidden="true" />
          <span className="mono-tag">DOMESTIC RHYTHM &amp; CO-LIVING INDEX</span>
        </div>

        <div className="masthead-right">
          <span className="mono-caption hide-sm">ISSUE 01 — ALEXANDRIA · CAIRO · GIZA</span>
          <Link
            to={isLogin ? '/signup' : '/login'}
            className="btn-editorial-ghost btn-sm"
          >
            {isLogin ? 'Create Dossier' : 'Resident Sign In'}
          </Link>
        </div>
      </header>

      <main className="auth-grid">
        {/* Left Editorial Showcase */}
        <section className="auth-showcase" aria-label="Compatibility overview">
          <div className="showcase-top">
            <span className="eyebrow">RESIDENTIAL COMPATIBILITY ARCHIVE</span>
            <h1 className="display-hero">
              {isLogin ? (
                <>
                  A home is built on <em>shared rituals</em>, not just square meters.
                </>
              ) : (
                <>
                  Begin your <em>resident dossier</em> &amp; find your household rhythm.
                </>
              )}
            </h1>
            <p className="lead-copy">
              Rommies pairs apartment seekers and verified listers through structured
              domestic habits — from study quietness and morning schedules to
              spiritual and dietary observance.
            </p>
          </div>

          <div className="blueprint-card">
            <div className="blueprint-head">
              <div>
                <span className="mono-caption">SPECIMEN DOSSIER // NO. 04</span>
                <h2 className="blueprint-title">Camp Caesar Household Profile</h2>
              </div>
              <span className="mono-tag blueprint-coords">31.2001° N, 29.9187° E</span>
            </div>

            <div className="specimen-list">
              {SPECIMENS.map((habit, idx) => {
                const cat = (habit.category || 'personal').toLowerCase()
                const isReligious = cat.startsWith('relig')
                return (
                  <div className="specimen-row" key={habit.id}>
                    <div className="specimen-index">0{idx + 1}</div>
                    <div className="specimen-icon">
                      <HabitIcon name={habit.name} category={cat} size={18} />
                    </div>
                    <div className="specimen-body">
                      <div className="specimen-name">{habit.name}</div>
                      <div className="specimen-desc">{habit.description}</div>
                    </div>
                    <span
                      className={`cat-pill ${isReligious ? 'cat-religious' : 'cat-personal'}`}
                    >
                      {isReligious ? 'Religious' : 'Personal'}
                    </span>
                  </div>
                )
              })}
            </div>

            <div className="blueprint-foot">
              <div className="blueprint-stat">
                <span className="stat-val">02</span>
                <span className="stat-label">HABIT TAXONOMIES</span>
              </div>
              <div className="blueprint-stat">
                <span className="stat-val">10+</span>
                <span className="stat-label">CURATED TRAIT SPECS</span>
              </div>
              <div className="blueprint-stat">
                <span className="stat-val">100%</span>
                <span className="stat-label">VERIFIED GOOGLE ID</span>
              </div>
            </div>
          </div>
        </section>

        {/* Right Authentication Studio */}
        <section className="auth-studio" aria-label={isLogin ? 'Sign in form' : 'Sign up form'}>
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
                Create Account
              </Link>
            </div>

            <div className="studio-header">
              <span className="eyebrow">
                {isLogin ? 'SECTION A // RESIDENT ACCESS' : 'SECTION B // NEW RESIDENT DOSSIER'}
              </span>
              <h2 className="studio-title">
                {isLogin ? 'Welcome back home' : 'Open your resident file'}
              </h2>
              <p className="studio-sub">
                {isLogin
                  ? 'Authenticate with your verified Google account to access your profile and curate your lifestyle habits.'
                  : 'Register once with Google to establish your seeker profile and set your household preferences.'}
              </p>
            </div>

            {error && (
              <div className="editorial-alert is-error" role="alert">
                <span>{error}</span>
                {errorCode === 404 && isLogin && (
                  <Link to="/signup" className="alert-action">
                    Create an account →
                  </Link>
                )}
                {errorCode === 409 && !isLogin && (
                  <Link to="/login" className="alert-action">
                    Sign in instead →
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
                    ? 'Verifying credentials…'
                    : 'Creating resident dossier…'
                  : isLogin
                    ? 'Continue with Google'
                    : 'Sign up with Google'}
              </span>
              <span className="btn-oauth-arrow" aria-hidden="true">
                →
              </span>
            </button>

            <div className="studio-divider">
              <span>OR EXPLORE STUDIO</span>
            </div>

            <button
              type="button"
              className="btn-preview"
              onClick={handleEnterPreview}
            >
              <span>Preview Resident Workspace</span>
              <span className="mono-caption">DEMO DOSSIER</span>
            </button>

            <p className="studio-footnote">
              Secured via Firebase identity verification. No separate password is stored.{' '}
              {isLogin ? (
                <>
                  New to Rommies? <Link to="/signup">Create a dossier</Link>.
                </>
              ) : (
                <>
                  Already registered? <Link to="/login">Sign in here</Link>.
                </>
              )}
            </p>
          </div>
        </section>
      </main>
    </div>
  )
}
