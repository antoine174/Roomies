import { useNavigate } from 'react-router-dom'
import { signOut } from 'firebase/auth'
import { auth } from '../firebase'
import { useAuth } from '../AuthContext'
import { type User } from '../api'

function getInitials(name: string) {
  return name
    .split(' ')
    .map(w => w[0])
    .join('')
    .toUpperCase()
    .slice(0, 2)
}

export default function HomePage() {
  const { user, setUser } = useAuth()
  const navigate = useNavigate()

  // ProtectedRoute guarantees user is non-null here, but keep the type safe.
  const u = user as User

  async function handleLogout() {
    await signOut(auth)
    setUser(null)
    navigate('/login', { replace: true })
  }

  return (
    <div className="page-center">
      <div className="card profile-card">
        <div className="brand">Rommies</div>

        <div className="profile-header">
          {u.profilePic ? (
            <img
              className="profile-avatar"
              src={u.profilePic}
              alt={u.username}
              onError={e => { (e.target as HTMLImageElement).style.display = 'none' }}
            />
          ) : (
            <div className="profile-avatar-placeholder">
              {getInitials(u.username)}
            </div>
          )}

          <div>
            <div className="profile-name">Welcome, {u.username}!</div>
            <div className="profile-role-badge">{u.role}</div>
          </div>
        </div>

        <div className="profile-fields">
          <div className="profile-field">
            <span className="profile-field-label">Username</span>
            <span className="profile-field-value">{u.username}</span>
          </div>

          <div className="profile-field">
            <span className="profile-field-label">Email</span>
            <span className="profile-field-value">{u.email}</span>
          </div>

          <div className="profile-field">
            <span className="profile-field-label">Role</span>
            <span className="profile-field-value">{u.role}</span>
          </div>

          {u.phoneNumber && (
            <div className="profile-field">
              <span className="profile-field-label">Phone</span>
              <span className="profile-field-value">{u.phoneNumber}</span>
            </div>
          )}
        </div>

        <div className="profile-actions">
          <button className="btn btn-ghost" onClick={handleLogout}>
            ← Sign Out
          </button>
        </div>
      </div>
    </div>
  )
}
