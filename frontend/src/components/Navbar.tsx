import { NavLink, useNavigate } from 'react-router-dom'
import { signOut } from 'firebase/auth'
import { Clock } from 'lucide-react'
import { auth } from '../firebase'
import { useAuth } from '../context/AuthContext'

export default function Navbar() {
  const { user, setUser } = useAuth()
  const navigate = useNavigate()

  async function handleLogout() {
    if (auth) {
      await signOut(auth).catch(() => {
        /* best-effort */
      })
    }
    setUser(null)
    navigate('/login', { replace: true })
  }

  return (
    <header className="masthead">
      <div className="masthead-left">
        <NavLink to="/" className="wordmark">
          Rommies
        </NavLink>
        <span className="masthead-divider" aria-hidden="true" />
        <nav className="workspace-nav" aria-label="Primary navigation">
          <NavLink
            to="/"
            end
            className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
          >
            Listings
          </NavLink>
          <NavLink
            to="/bookings"
            className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
          >
            My Bookings
          </NavLink>
          <NavLink
            to="/map"
            className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
          >
            Map View
          </NavLink>


          <NavLink
            to="/favorites"
            className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
          >
            Favorites
          </NavLink>
          {user?.role === 'LISTER' && (
            <NavLink
              to="/upload"
              className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
            >
              Upload Listing
            </NavLink>
          )}
          {user?.role === 'LISTER' && (
            <NavLink
              to="/my-listings"
              className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
            >
              My Listings
            </NavLink>
          )}
        {user?.role === 'ADMIN' && (
          <>
            <NavLink
              to="/admin/listings"
              className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
            >
              Admin listings
            </NavLink>
            <NavLink
              to="/admin/alerts"
              className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
            >
              Scam alerts
            </NavLink>
            <NavLink
              to="/admin/verifications"
              className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
            >
              Verifications
            </NavLink>
          </>
        )}
          <NavLink
            to="/profile"
            className={({ isActive }) => `workspace-nav-btn ${isActive ? 'is-active' : ''}`}
          >
            Profile &amp; Habits
          </NavLink>
        </nav>
      </div>

      <div className="masthead-right">
        {user && (
          <div className="user-chip hide-sm">
            <span className="user-chip-name">{user.username}</span>
            <span className="role-stamp">{user.role}</span>
            {user.role === 'LISTER' && !user.isVerified && (
              <span className="status-pill is-pending nav-pending-badge">
                <Clock size={11} aria-hidden="true" />
                Pending Verification
              </span>
            )}
          </div>
        )}
        <button type="button" className="btn-editorial-ghost btn-sm" onClick={handleLogout}>
          Sign Out
        </button>
      </div>
    </header>
  )
}
