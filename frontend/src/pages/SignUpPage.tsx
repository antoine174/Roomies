import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { signInWithPopup, signOut } from 'firebase/auth'
import { auth, googleProvider } from '../firebase'
import { signup } from '../api'
import { useAuth } from '../AuthContext'

export default function SignUpPage() {
  const { setUser }  = useAuth()
  const navigate     = useNavigate()
  const [error, setError]     = useState('')
  const [loading, setLoading] = useState(false)

  async function handleGoogleSignUp() {
    setError('')
    setLoading(true)
    try {
      const result  = await signInWithPopup(auth, googleProvider)
      const idToken = await result.user.getIdToken()
      const user    = await signup(idToken)
      setUser(user)
      navigate('/', { replace: true })
    } catch (err: unknown) {
      // If 409 or any other error, sign out of Firebase so the user isn't
      // left in a half-authenticated state.
      await signOut(auth).catch(() => {/* best-effort */})
      setError(err instanceof Error ? err.message : 'Sign up failed. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="page-center">
      <div className="card">
        <div className="brand">Rommies</div>
        <h2 className="card-title">Create an account</h2>
        <p className="card-sub">Get started — sign up with your Google account</p>

        {error && <div className="alert alert-error">{error}</div>}

        <button
          className="btn btn-google"
          onClick={handleGoogleSignUp}
          disabled={loading}
        >
          {!loading && (
            <svg width="18" height="18" viewBox="0 0 48 48" aria-hidden="true">
              <path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"/>
              <path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"/>
              <path fill="#FBBC05" d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"/>
              <path fill="#34A853" d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"/>
              <path fill="none" d="M0 0h48v48H0z"/>
            </svg>
          )}
          {loading ? 'Signing up…' : 'Sign up with Google'}
        </button>

        <p className="auth-link">
          Already have an account?{' '}
          <Link to="/login">Sign in</Link>
        </p>
      </div>
    </div>
  )
}
