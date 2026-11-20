import { useState, useEffect } from 'react'
import { type User, type Habit, getAllHabits, updateUserHabits } from '../api'

interface Props {
  user: User
  onLogout: () => void
  onUpdateUser?: (updated: User) => void
}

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

export default function ProfilePage({ user, onLogout, onUpdateUser }: Props) {
  const [allHabits, setAllHabits] = useState<Habit[]>([])
  const [selectedIds, setSelectedIds] = useState<Set<number>>(
    new Set((user.habits || []).map(h => h.id))
  )
  const [loadingHabits, setLoadingHabits] = useState(true)
  const [saving, setSaving] = useState(false)
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; message: string } | null>(null)

  useEffect(() => {
    getAllHabits()
      .then(habits => {
        setAllHabits(habits)
      })
      .catch(err => {
        console.error('Failed to load habits:', err)
      })
      .finally(() => {
        setLoadingHabits(false)
      })
  }, [])

  function toggleHabit(id: number) {
    setSelectedIds(prev => {
      const next = new Set(prev)
      if (next.has(id)) {
        next.delete(id)
      } else {
        next.add(id)
      }
      return next
    })
    setFeedback(null)
  }

  async function handleSaveHabits() {
    setSaving(true)
    setFeedback(null)
    try {
      const updatedUser = await updateUserHabits(user.id, Array.from(selectedIds))
      if (onUpdateUser) {
        onUpdateUser(updatedUser)
      }
      setFeedback({ type: 'success', message: 'Lifestyle habits updated successfully!' })
    } catch (err: unknown) {
      setFeedback({
        type: 'error',
        message: err instanceof Error ? err.message : 'Failed to save habits'
      })
    } finally {
      setSaving(false)
    }
  }

  // Group habits by category
  function hasCategory(h: Habit, name: string): boolean {
    const target = name.toLowerCase()
    if (h.category && h.category.toLowerCase() === target) return true
    if (h.categories && h.categories.some(c => c.name.toLowerCase() === target)) return true
    return false
  }

  const personalHabits = allHabits.filter(h => hasCategory(h, 'personal'))
  const religiousHabits = allHabits.filter(
    h => hasCategory(h, 'religious') || hasCategory(h, 'religous')
  )
  const otherHabits = allHabits.filter(
    h => !hasCategory(h, 'personal') && !hasCategory(h, 'religious') && !hasCategory(h, 'religous')
  )

export default function HomePage() {
  const { user, setUser } = useAuth()
  const navigate = useNavigate()

  const u = user as User

  async function handleLogout() {
    await signOut(auth)
    setUser(null)
    navigate('/login', { replace: true })
  }

  return (
    <div className="page-center">
      <div className="card profile-card" style={{ maxWidth: 640 }}>
        <div className="brand">Rommies</div>

        {/* Profile Header */}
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

        {/* User Details */}
        <div className="profile-fields">
          <div className="profile-field">
            <span className="profile-field-label">Username</span>
            <span className="profile-field-value">{u.username}</span>
          </div>

          <div className="profile-field">
            <span className="profile-field-label">Email</span>
            <span className="profile-field-value">{u.email}</span>
          </div>
        </div>

        {/* Lifestyle & Habits Section */}
        <div className="habits-section">
          <h3 className="habits-title">Lifestyle & Habits</h3>
          <p className="habits-subtitle">
            Choose habits that describe your living style to match better with roommates.
          </p>

          {feedback && (
            <div className={`alert alert-${feedback.type}`}>
              {feedback.message}
            </div>
          )}

          {loadingHabits ? (
            <div className="spinner" />
          ) : (
            <>
              {/* Personal Category */}
              {personalHabits.length > 0 && (
                <div className="category-block">
                  <div className="category-header">
                    <span className="category-name">Personal Habits</span>
                    <span className="category-count">
                      {personalHabits.filter(h => selectedIds.has(h.id)).length} / {personalHabits.length}
                    </span>
                  </div>
                  <div className="habits-grid">
                    {personalHabits.map(habit => {
                      const isSelected = selectedIds.has(habit.id)
                      return (
                        <div
                          key={habit.id}
                          className={`habit-card ${isSelected ? 'selected' : ''}`}
                          onClick={() => toggleHabit(habit.id)}
                        >
                          <div className="habit-card-header">
                            <span className="habit-card-name">{habit.name}</span>
                            <div className="habit-checkbox">
                              {isSelected ? '✓' : ''}
                            </div>
                          </div>
                          <span className="habit-card-desc">{habit.description}</span>
                        </div>
                      )
                    })}
                  </div>
                </div>
              )}

              {/* Religious Category */}
              {religiousHabits.length > 0 && (
                <div className="category-block">
                  <div className="category-header">
                    <span className="category-name">Religious Habits</span>
                    <span className="category-count">
                      {religiousHabits.filter(h => selectedIds.has(h.id)).length} / {religiousHabits.length}
                    </span>
                  </div>
                  <div className="habits-grid">
                    {religiousHabits.map(habit => {
                      const isSelected = selectedIds.has(habit.id)
                      return (
                        <div
                          key={habit.id}
                          className={`habit-card ${isSelected ? 'selected' : ''}`}
                          onClick={() => toggleHabit(habit.id)}
                        >
                          <div className="habit-card-header">
                            <span className="habit-card-name">{habit.name}</span>
                            <div className="habit-checkbox">
                              {isSelected ? '✓' : ''}
                            </div>
                          </div>
                          <span className="habit-card-desc">{habit.description}</span>
                        </div>
                      )
                    })}
                  </div>
                </div>
              )}

              {/* Other Category (if any) */}
              {otherHabits.length > 0 && (
                <div className="category-block">
                  <div className="category-header">
                    <span className="category-name">Other Habits</span>
                    <span className="category-count">
                      {otherHabits.filter(h => selectedIds.has(h.id)).length} / {otherHabits.length}
                    </span>
                  </div>
                  <div className="habits-grid">
                    {otherHabits.map(habit => {
                      const isSelected = selectedIds.has(habit.id)
                      return (
                        <div
                          key={habit.id}
                          className={`habit-card ${isSelected ? 'selected' : ''}`}
                          onClick={() => toggleHabit(habit.id)}
                        >
                          <div className="habit-card-header">
                            <span className="habit-card-name">{habit.name}</span>
                            <div className="habit-checkbox">
                              {isSelected ? '✓' : ''}
                            </div>
                          </div>
                          <span className="habit-card-desc">{habit.description}</span>
                        </div>
                      )
                    })}
                  </div>
                </div>
              )}

              {/* Habits Save Bar */}
              <div className="habits-save-bar">
                <span className="habits-selected-count">
                  Selected: <strong>{selectedIds.size}</strong> habit{selectedIds.size === 1 ? '' : 's'}
                </span>
                <button
                  className="btn btn-primary"
                  style={{ width: 'auto', marginTop: 0 }}
                  onClick={handleSaveHabits}
                  disabled={saving}
                >
                  {saving ? 'Saving...' : 'Save Habits'}
                </button>
              </div>
            </>
          )}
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

        {/* Profile Actions */}
        <div className="profile-actions">
          <button className="btn btn-ghost" onClick={handleLogout}>
            ← Sign Out
          </button>
        </div>
      </div>
    </div>
  )
}
