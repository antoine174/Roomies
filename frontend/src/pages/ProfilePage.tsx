import { useEffect, useState, type FormEvent } from 'react'
import Navbar from '../components/Navbar'
import HabitIcon from '../components/HabitIcon'
import ReportAction from '../components/ReportAction'
import { useAuth } from '../context/AuthContext'
import { createHabit, getAllHabits, getHabitsByCategory } from '../api/habitApi'
import { getMyHabits, updateMyHabits } from '../api/userApi'
import type { Habit } from '../types/habit'

type CategoryFilter = 'all' | 'personal' | 'religious'

function getInitials(name: string): string {
  const cleaned = name.replace(/[._-]+/g, ' ').trim()
  return (
    cleaned
      .split(/\s+/)
      .map(w => w[0])
      .join('')
      .toUpperCase()
      .slice(0, 2) || 'RM'
  )
}

function getCategoryLabel(habit: Habit): string {
  if (habit.category) return habit.category
  if (habit.categories && habit.categories.length > 0) return habit.categories[0].name
  return 'personal'
}

export default function ProfilePage() {
  const { user } = useAuth()

  const [categoryFilter, setCategoryFilter] = useState<CategoryFilter>('all')
  const [habits, setHabits] = useState<Habit[]>([])
  const [selectedIds, setSelectedIds] = useState<Set<number>>(new Set())
  const [loadingHabits, setLoadingHabits] = useState(true)
  const [saving, setSaving] = useState(false)
  const [feedback, setFeedback] = useState<{
    type: 'success' | 'error'
    message: string
  } | null>(null)

  // Add New Habit form (POST /habits)
  const [showAddForm, setShowAddForm] = useState(false)
  const [newName, setNewName] = useState('')
  const [newDesc, setNewDesc] = useState('')
  const [newCat, setNewCat] = useState<'personal' | 'religious'>('personal')
  const [creatingHabit, setCreatingHabit] = useState(false)
  const [createError, setCreateError] = useState('')

  // Load user's saved habits once on mount (GET /users/habits)
  useEffect(() => {
    let active = true
    getMyHabits()
      .then(userHabits => {
        if (!active) return
        setSelectedIds(new Set(userHabits.map(h => h.id)))
      })
      .catch(() => {
        // Ignore if user has no habits or token isn't loaded yet
      })
    return () => {
      active = false
    }
  }, [])

  // Load habit catalog for selected category tab (GET /habits or GET /habits/category/{category})
  useEffect(() => {
    let active = true
    const req =
      categoryFilter === 'all' ? getAllHabits() : getHabitsByCategory(categoryFilter)

    req
      .then(data => {
        if (active) setHabits(data)
      })
      .catch(err => {
        if (active) {
          setFeedback({
            type: 'error',
            message: err instanceof Error ? err.message : 'Failed to load habits',
          })
        }
      })
      .finally(() => {
        if (active) setLoadingHabits(false)
      })
    return () => {
      active = false
    }
  }, [categoryFilter])

  function selectCategory(next: CategoryFilter) {
    if (next === categoryFilter) return
    setLoadingHabits(true)
    setCategoryFilter(next)
  }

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
      const saved = await updateMyHabits(Array.from(selectedIds))
      setSelectedIds(new Set(saved.map(h => h.id)))
      setFeedback({
        type: 'success',
        message: `Saved ${saved.length} lifestyle habit${saved.length === 1 ? '' : 's'}.`,
      })
    } catch (err) {
      setFeedback({
        type: 'error',
        message: err instanceof Error ? err.message : 'Failed to save habits',
      })
    } finally {
      setSaving(false)
    }
  }

  async function handleCreateHabit(e: FormEvent) {
    e.preventDefault()
    const name = newName.trim()
    const description = newDesc.trim()
    if (!name || !description) {
      setCreateError('Please enter both a habit name and a description.')
      return
    }

    setCreatingHabit(true)
    setCreateError('')
    try {
      const created = await createHabit({ name, description, category: newCat })
      if (categoryFilter === 'all' || categoryFilter === newCat) {
        setHabits(prev => [...prev, created])
      }
      setSelectedIds(prev => new Set(prev).add(created.id))
      setNewName('')
      setNewDesc('')
      setShowAddForm(false)
      setFeedback({
        type: 'success',
        message: `"${created.name}" created and selected. Click Save Habits to store it to your profile.`,
      })
    } catch (err) {
      setCreateError(err instanceof Error ? err.message : 'Failed to create habit')
    } finally {
      setCreatingHabit(false)
    }
  }

  return (
    <div className="page-shell">
      <Navbar />

      <main className="profile-grid">
        {/* Left: Read-Only User Profile Info (mirrors UserResponseDto: username, email, role) */}
        <aside className="profile-rail">
          <section className="surface-card">
            <div className="dossier-top">
              <span className="mono-caption">USER PROFILE</span>
              {user && <span className="role-stamp">{user.role}</span>}
            </div>

            {user && (
              <>
                <div className="resident-identity">
                  <div className="resident-monogram" aria-hidden="true">
                    {getInitials(user.username)}
                  </div>
                  <div className="resident-meta">
                    <h1 className="resident-name">{user.username}</h1>
                    <p className="resident-email">{user.email}</p>
                  </div>
                </div>

                <dl className="profile-specs">
                  <div className="spec-row">
                    <dt>USERNAME</dt>
                    <dd>{user.username}</dd>
                  </div>
                  <div className="spec-row">
                    <dt>EMAIL</dt>
                    <dd>{user.email}</dd>
                  </div>
                  <div className="spec-row">
                    <dt>ROLE</dt>
                    <dd>{user.role}</dd>
                  </div>
                  <div className="spec-row">
                    <dt>SELECTED HABITS</dt>
                    <dd>{selectedIds.size}</dd>
                  </div>
                </dl>
                <ReportAction
                  targetType="ACCOUNT"
                  targetId={user.id}
                  targetOwnerId={user.id}
                  targetLabel={`${user.username}'s profile`}
                />
              </>
            )}
          </section>

          {/* Add New Habit (POST /habits) */}
          <section className="surface-card">
            <button
              type="button"
              className="propose-toggle"
              aria-expanded={showAddForm}
              onClick={() => {
                setShowAddForm(prev => !prev)
                setCreateError('')
              }}
            >
              <div>
                <span className="eyebrow">CATALOG // POST /habits</span>
                <div className="propose-title">Add New Habit</div>
              </div>
              <span className="propose-plus">{showAddForm ? '−' : '+'}</span>
            </button>

            {showAddForm && (
              <form className="propose-form" onSubmit={handleCreateHabit}>
                {createError && (
                  <div className="editorial-alert is-error" role="alert">
                    {createError}
                  </div>
                )}

                <div className="field-block">
                  <label htmlFor="new-habit-name">Name *</label>
                  <input
                    id="new-habit-name"
                    type="text"
                    required
                    placeholder="e.g. Morning Run"
                    value={newName}
                    onChange={e => setNewName(e.target.value)}
                  />
                </div>

                <div className="field-block">
                  <label>Category *</label>
                  <div className="cat-radio-row">
                    <button
                      type="button"
                      className={`cat-radio ${newCat === 'personal' ? 'is-active' : ''}`}
                      onClick={() => setNewCat('personal')}
                    >
                      personal
                    </button>
                    <button
                      type="button"
                      className={`cat-radio ${newCat === 'religious' ? 'is-active' : ''}`}
                      onClick={() => setNewCat('religious')}
                    >
                      religious
                    </button>
                  </div>
                </div>

                <div className="field-block">
                  <label htmlFor="new-habit-desc">Description *</label>
                  <textarea
                    id="new-habit-desc"
                    rows={2}
                    required
                    placeholder="Describe this lifestyle habit"
                    value={newDesc}
                    onChange={e => setNewDesc(e.target.value)}
                  />
                </div>

                <button
                  type="submit"
                  className="btn-editorial-primary"
                  disabled={creatingHabit}
                >
                  {creatingHabit ? 'Creating…' : 'Create Habit'}
                </button>
              </form>
            )}
          </section>
        </aside>

        {/* Right: Lifestyle Habits Selection */}
        <section className="habits-column">
          <div className="page-header-card">
            <span className="eyebrow">LIFESTYLE HABITS</span>
            <h2 className="page-title">Your Living Preferences</h2>
            <p className="page-subtitle">
              Select the habits that match your living style, then save them to your profile.
            </p>

            <div className="category-tabs" role="tablist" aria-label="Habit category">
              <button
                type="button"
                role="tab"
                aria-selected={categoryFilter === 'all'}
                className={`filter-tab ${categoryFilter === 'all' ? 'is-active' : ''}`}
                onClick={() => selectCategory('all')}
              >
                All Habits
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={categoryFilter === 'personal'}
                className={`filter-tab ${categoryFilter === 'personal' ? 'is-active' : ''}`}
                onClick={() => selectCategory('personal')}
              >
                Personal
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={categoryFilter === 'religious'}
                className={`filter-tab ${categoryFilter === 'religious' ? 'is-active' : ''}`}
                onClick={() => selectCategory('religious')}
              >
                Religious
              </button>
            </div>
          </div>

          {feedback && (
            <div
              className={`editorial-alert ${
                feedback.type === 'success' ? 'is-success' : 'is-error'
              }`}
              role="status"
            >
              {feedback.message}
            </div>
          )}

          {loadingHabits ? (
            <div className="loading-box" aria-live="polite">
              <div className="editorial-spinner" />
              <span className="mono-caption">LOADING HABITS…</span>
            </div>
          ) : habits.length === 0 ? (
            <div className="empty-box">
              <span className="eyebrow">EMPTY CATEGORY</span>
              <h3>No habits found</h3>
              <p>Use the Add New Habit panel to add a habit to this category.</p>
            </div>
          ) : (
            <div className="habits-grid">
              {habits.map((habit, idx) => {
                const isSelected = selectedIds.has(habit.id)
                const cat = getCategoryLabel(habit).toLowerCase()
                const isReligious = cat.startsWith('relig')
                return (
                  <div
                    key={habit.id}
                    role="checkbox"
                    aria-checked={isSelected}
                    tabIndex={0}
                    className={`habit-card ${isSelected ? 'is-selected' : ''}`}
                    onClick={() => toggleHabit(habit.id)}
                    onKeyDown={e => {
                      if (e.key === ' ' || e.key === 'Enter') {
                        e.preventDefault()
                        toggleHabit(habit.id)
                      }
                    }}
                  >
                    <div className="habit-card-top">
                      <div className="habit-card-id">
                        <span className="mono-caption">
                          {String(idx + 1).padStart(2, '0')}
                        </span>
                        <span className="habit-icon-box">
                          <HabitIcon name={habit.name} category={cat} size={18} />
                        </span>
                      </div>
                      <span className={`habit-state ${isSelected ? 'is-active' : ''}`}>
                        {isSelected ? 'SELECTED ✓' : 'SELECT'}
                      </span>
                    </div>

                    <div className="habit-card-body">
                      <h3 className="habit-card-title">{habit.name}</h3>
                      <p className="habit-card-desc">{habit.description}</p>
                    </div>

                    <div className="habit-card-foot">
                      <span
                        className={`cat-pill ${
                          isReligious ? 'cat-sage' : 'cat-terracotta'
                        }`}
                      >
                        {isReligious ? 'Religious' : 'Personal'}
                      </span>
                    </div>
                  </div>
                )
              })}
            </div>
          )}

          <div className="save-dock">
            <div className="save-dock-count">
              <strong>{selectedIds.size}</strong> habit{selectedIds.size === 1 ? '' : 's'}{' '}
              selected
            </div>
            <button
              type="button"
              className="btn-editorial-primary"
              disabled={saving}
              onClick={handleSaveHabits}
            >
              {saving ? 'Saving…' : 'Save Habits'}
            </button>
          </div>
        </section>
      </main>
    </div>
  )
}
