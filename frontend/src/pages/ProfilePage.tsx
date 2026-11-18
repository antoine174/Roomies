import { type User } from '../api'

interface Props {
  user: User
  onLogout: () => void
}

function getInitials(name: string) {
  return name
    .split(' ')
    .map(w => w[0])
    .join('')
    .toUpperCase()
    .slice(0, 2)
}

export default function ProfilePage({ user, onLogout }: Props) {
  return (
    <div className="page-center">
      <div className="card profile-card">
        <div className="brand">Rommies</div>

        <div className="profile-header">
          {user.profilePic ? (
            <img
              className="profile-avatar"
              src={user.profilePic}
              alt={user.username}
              onError={e => { (e.target as HTMLImageElement).style.display = 'none' }}
            />
          ) : (
            <div className="profile-avatar-placeholder">
              {getInitials(user.username)}
            </div>
          )}

          <div>
            <div className="profile-name">{user.username}</div>
            <div className="profile-role-badge">{user.role}</div>
          </div>
        </div>

        <div className="profile-fields">
          <div className="profile-field">
            <span className="profile-field-label">User ID</span>
            <span className="profile-field-value">#{user.id}</span>
          </div>

          <div className="profile-field">
            <span className="profile-field-label">Email</span>
            <span className="profile-field-value">{user.email}</span>
          </div>

          <div className="profile-field">
            <span className="profile-field-label">Phone</span>
            <span className="profile-field-value">
              {user.phoneNumber || '—'}
            </span>
          </div>

          <div className="profile-field">
            <span className="profile-field-label">Role</span>
            <span className="profile-field-value">{user.role}</span>
          </div>
        </div>

        <div className="profile-actions">
          <button className="btn btn-ghost" onClick={onLogout}>
            ← Sign Out
          </button>
        </div>
      </div>
    </div>
  )
}
