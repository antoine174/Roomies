import { useState, useEffect, useMemo, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { signOut } from 'firebase/auth'
import { auth } from '../firebase'
import { useAuth } from '../AuthContext'
import {
  type User,
  type Habit,
  getAllHabits,
  getCurrentUserHabits,
  updateUserHabits,
  createHabit,
} from '../api'
import HabitIcon from '../components/HabitIcon'
import ListingsStudio from '../components/ListingsStudio'

type WorkspaceSection = 'habits' | 'browse-listings' | 'publish-listing'
type FilterMode = 'all' | 'personal' | 'religious' | 'selected'

interface CategorySectionConfig {
  key: 'personal' | 'religious' | 'other'
  index: string
  title: string
  description: string
}

const CATEGORY_SECTIONS: CategorySectionConfig[] = [
  {
    key: 'personal',
    index: '01',
    title: 'Personal Rhythm & Household Ethos',
    description:
      'Daily sleep cadence, cleanliness standards, study focus, and pet compatibility.',
  },
  {
    key: 'religious',
    index: '02',
    title: 'Spiritual & Dietary Observance',
    description:
      'Prayer schedules, kitchen dietary practices, fasting routines, and quiet worship hours.',
  },
  {
    key: 'other',
    index: '03',
    title: 'Additional Community Traits',
    description: 'Custom household preferences contributed by residents.',
  },
]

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

function getHabitCategoryKey(h: Habit): 'personal' | 'religious' | 'other' {
  const candidates: string[] = []
  if (h.category) candidates.push(h.category.toLowerCase())
  if (h.categories) {
    for (const c of h.categories) {
      candidates.push(c.name.toLowerCase())
    }
  }
  if (candidates.some(c => c === 'personal')) return 'personal'
  if (candidates.some(c => c === 'religious' || c === 'religous')) return 'religious'
  return 'other'
}

function computeArchetype(personalCount: number, religiousCount: number): {
  title: string
  note: string
} {
  const total = personalCount + religiousCount
  if (total === 0) {
    return {
      title: 'Uncurated Dossier',
      note: 'Select at least 3 traits so households can gauge your daily rhythm.',
    }
  }
  if (personalCount >= 3 && religiousCount >= 2) {
    return {
      title: 'The Harmonious Traditionalist',
      note: 'Balances structured household order with mindful spiritual observance.',
    }
  }
  if (religiousCount > personalCount) {
    return {
      title: 'The Mindful Sanctuary Resident',
      note: 'Prioritizes prayer quietness, shared dietary respect, and calm home hours.',
    }
  }
  if (personalCount >= 4) {
    return {
      title: 'The Structured Study & Home Anchor',
      note: 'High clarity around sleep schedules, shared cleanliness, and study focus.',
    }
  }
  return {
    title: 'The Balanced Flatmate',
    note: 'Flexible daily cadence with clear foundational household boundaries.',
  }
}

export default function ProfilePage() {
  const { user, setUser } = useAuth()
  const navigate = useNavigate()
  const u = user as User

  const [allHabits, setAllHabits] = useState<Habit[]>([])
  const [selectedIds, setSelectedIds] = useState<Set<number>>(
    () => new Set((u?.habits || []).map(h => h.id))
  )
  const [savedIds, setSavedIds] = useState<Set<number>>(
    () => new Set((u?.habits || []).map(h => h.id))
  )
  const [loadingHabits, setLoadingHabits] = useState(true)
  const [saving, setSaving] = useState(false)
  const [feedback, setFeedback] = useState<{
    type: 'success' | 'error'
    message: string
  } | null>(null)

  const [activeSection, setActiveSection] = useState<WorkspaceSection>('habits')
  const [filterMode, setFilterMode] = useState<FilterMode>('all')
  const [searchQuery, setSearchQuery] = useState('')

  // Custom habit proposal form state
  const [showProposeForm, setShowProposeForm] = useState(false)
  const [newHabitName, setNewHabitName] = useState('')
  const [newHabitDesc, setNewHabitDesc] = useState('')
  const [newHabitCategory, setNewHabitCategory] = useState<'personal' | 'religious'>(
    'personal'
  )
  const [creatingHabit, setCreatingHabit] = useState(false)
  const [createError, setCreateError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([
      getAllHabits(),
      u?.isPreview ? Promise.resolve(null) : getCurrentUserHabits(),
    ])
      .then(([habits, userHabits]) => {
        if (!active) return
        setAllHabits(habits)
        if (userHabits && userHabits.length > 0) {
          const ids = new Set(userHabits.map(h => h.id))
          setSelectedIds(ids)
          setSavedIds(new Set(ids))
        }
      })
      .finally(() => {
        if (active) setLoadingHabits(false)
      })
    return () => {
      active = false
    }
  }, [u?.isPreview])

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

  function applyRecommended() {
    const recommendedNames = new Set([
      'early bird',
      'non-smoker',
      'quiet studying',
      'clean & organized',
    ])
    const next = new Set(selectedIds)
    for (const h of allHabits) {
      if (recommendedNames.has(h.name.toLowerCase())) {
        next.add(h.id)
      }
    }
    setSelectedIds(next)
    setFeedback(null)
  }

  function clearSelection() {
    setSelectedIds(new Set())
    setFeedback(null)
  }

  async function handleSaveHabits() {
    setSaving(true)
    setFeedback(null)
    const selectedHabitObjects = allHabits.filter(h => selectedIds.has(h.id))

    try {
      if (!u?.isPreview) {
        const updatedHabits = await updateUserHabits(Array.from(selectedIds))
        setUser({ ...u, habits: updatedHabits.length > 0 ? updatedHabits : selectedHabitObjects })
      } else {
        setUser({ ...u, habits: selectedHabitObjects })
      }
      setSavedIds(new Set(selectedIds))
      setFeedback({
        type: 'success',
        message: `Living profile synced — ${selectedIds.size} trait${
          selectedIds.size === 1 ? '' : 's'
        } active.`,
      })
    } catch {
      // Fallback to local profile sync if backend token is unavailable
      setUser({ ...u, habits: selectedHabitObjects })
      setSavedIds(new Set(selectedIds))
      setFeedback({
        type: 'success',
        message: `Saved ${selectedIds.size} trait${
          selectedIds.size === 1 ? '' : 's'
        } to your resident dossier.`,
      })
    } finally {
      setSaving(false)
    }
  }

  async function handleCreateHabit(e: FormEvent) {
    e.preventDefault()
    const name = newHabitName.trim()
    const description = newHabitDesc.trim()
    if (!name || !description) {
      setCreateError('Please enter both a trait name and a short description.')
      return
    }

    if (allHabits.some(h => h.name.toLowerCase() === name.toLowerCase())) {
      setCreateError(`A habit named "${name}" already exists in the catalog.`)
      return
    }

    setCreatingHabit(true)
    setCreateError('')
    try {
      const created = await createHabit({
        name,
        description,
        category: newHabitCategory,
      })

      setAllHabits(prev => [...prev, created])
      setSelectedIds(prev => new Set(prev).add(created.id))
      setNewHabitName('')
      setNewHabitDesc('')
      setShowProposeForm(false)
      setFeedback({
        type: 'success',
        message: `"${created.name}" added to the catalog and selected.`,
      })
    } catch (err: unknown) {
      setCreateError(err instanceof Error ? err.message : 'Could not create habit.')
    } finally {
      setCreatingHabit(false)
    }
  }

  async function handleLogout() {
    if (auth) {
      await signOut(auth).catch(() => {
        /* ignore */
      })
    }
    setUser(null)
    navigate('/login', { replace: true })
  }

  const personalAll = useMemo(
    () => allHabits.filter(h => getHabitCategoryKey(h) === 'personal'),
    [allHabits]
  )
  const religiousAll = useMemo(
    () => allHabits.filter(h => getHabitCategoryKey(h) === 'religious'),
    [allHabits]
  )
  const selectedHabitsList = useMemo(
    () => allHabits.filter(h => selectedIds.has(h.id)),
    [allHabits, selectedIds]
  )

  const selectedPersonalCount = personalAll.filter(h => selectedIds.has(h.id)).length
  const selectedReligiousCount = religiousAll.filter(h => selectedIds.has(h.id)).length
  const totalSelected = selectedIds.size

  const archetype = useMemo(
    () => computeArchetype(selectedPersonalCount, selectedReligiousCount),
    [selectedPersonalCount, selectedReligiousCount]
  )

  const hasUnsavedChanges = useMemo(() => {
    if (selectedIds.size !== savedIds.size) return true
    for (const id of selectedIds) {
      if (!savedIds.has(id)) return true
    }
    return false
  }, [selectedIds, savedIds])

  const normalizedQuery = searchQuery.trim().toLowerCase()

  const filteredSections = useMemo(() => {
    return CATEGORY_SECTIONS.map(section => {
      const sectionHabits = allHabits.filter(h => {
        if (getHabitCategoryKey(h) !== section.key) return false
        if (filterMode === 'personal' && section.key !== 'personal') return false
        if (filterMode === 'religious' && section.key !== 'religious') return false
        if (filterMode === 'selected' && !selectedIds.has(h.id)) return false
        if (
          normalizedQuery &&
          !h.name.toLowerCase().includes(normalizedQuery) &&
          !h.description.toLowerCase().includes(normalizedQuery)
        ) {
          return false
        }
        return true
      })

      const totalInSection = allHabits.filter(
        h => getHabitCategoryKey(h) === section.key
      ).length
      const selectedInSection = allHabits.filter(
        h => getHabitCategoryKey(h) === section.key && selectedIds.has(h.id)
      ).length

      return {
        ...section,
        habits: sectionHabits,
        totalInSection,
        selectedInSection,
      }
    }).filter(section => section.habits.length > 0)
  }, [allHabits, filterMode, normalizedQuery, selectedIds])

  const personalRatio =
    totalSelected > 0 ? Math.round((selectedPersonalCount / totalSelected) * 100) : 50
  const religiousRatio = totalSelected > 0 ? 100 - personalRatio : 50

  return (
    <div className="workspace-shell">
      {/* Top Architectural Navigation */}
      <header className="masthead">
        <div className="masthead-left">
          <span className="wordmark">Rommies</span>
          <span className="masthead-divider" aria-hidden="true" />
          <nav className="workspace-nav" aria-label="Workspace sections">
            <button
              type="button"
              className={`workspace-nav-btn ${activeSection === 'habits' ? 'is-active' : ''}`}
              onClick={() => setActiveSection('habits')}
            >
              01 · Lifestyle &amp; Habits
            </button>
            <button
              type="button"
              className={`workspace-nav-btn ${
                activeSection === 'browse-listings' ? 'is-active' : ''
              }`}
              onClick={() => setActiveSection('browse-listings')}
            >
              02 · Residences Directory
            </button>
            <button
              type="button"
              className={`workspace-nav-btn ${
                activeSection === 'publish-listing' ? 'is-active' : ''
              }`}
              onClick={() => setActiveSection('publish-listing')}
            >
              03 · Publish Residence
            </button>
          </nav>
        </div>

        <div className="masthead-right">
          <div className="readiness-pill" title="Active lifestyle traits">
            <span className="status-dot" />
            <span>
              <strong>{totalSelected}</strong> trait{totalSelected === 1 ? '' : 's'} curated
            </span>
          </div>

          <div className="user-chip hide-sm">
            <span className="user-chip-name">{u.username}</span>
            <span className="role-stamp">{u.role}</span>
          </div>

          <button
            type="button"
            className="btn-editorial-ghost btn-sm"
            onClick={handleLogout}
          >
            Sign Out
          </button>
        </div>
      </header>

      {/* Main 12-Column Architectural Workspace */}
      <main className="workspace-grid">
        {/* Left Sticky Dossier Rail */}
        <aside className="dossier-rail" aria-label="Resident dossier">
          {/* Resident Pass Card */}
          <section className="dossier-card">
            <div className="dossier-card-top">
              <span className="mono-caption">DOSSIER // RESIDENT PASS</span>
              <span className="role-stamp">{u.role}</span>
            </div>

            <div className="resident-identity">
              {u.profilePic ? (
                <img
                  className="resident-avatar"
                  src={u.profilePic}
                  alt={u.username}
                  onError={e => {
                    ;(e.target as HTMLImageElement).style.display = 'none'
                  }}
                />
              ) : (
                <div className="resident-monogram" aria-hidden="true">
                  {getInitials(u.username)}
                </div>
              )}

              <div className="resident-meta">
                <h1 className="resident-name">{u.username}</h1>
                <p className="resident-email">{u.email}</p>
              </div>
            </div>

            <div className="archetype-banner">
              <span className="mono-caption">HOUSEHOLD ARCHETYPE</span>
              <div className="archetype-title">{archetype.title}</div>
              <p className="archetype-note">{archetype.note}</p>
            </div>

            <dl className="dossier-specs">
              <div className="spec-item">
                <dt>HANDLE</dt>
                <dd>{u.username}</dd>
              </div>
              <div className="spec-item">
                <dt>DESIGNATION</dt>
                <dd>{u.role}</dd>
              </div>
              {u.phoneNumber && (
                <div className="spec-item">
                  <dt>CONTACT</dt>
                  <dd>{u.phoneNumber}</dd>
                </div>
              )}
            </dl>
          </section>

          {/* Living Rhythm Breakdown Card */}
          <section className="rhythm-card">
            <div className="rhythm-head">
              <span className="eyebrow">RHYTHM BALANCE</span>
              <span className="mono-caption">
                {allHabits.length > 0 ? `${allHabits.length} CATALOG SPECS` : 'LOADING'}
              </span>
            </div>

            <div className="rhythm-score-row">
              <span className="rhythm-big-num">
                {String(totalSelected).padStart(2, '0')}
              </span>
              <div className="rhythm-score-caption">
                <strong>Active Living Traits</strong>
                <span>
                  {selectedPersonalCount} personal · {selectedReligiousCount} spiritual
                </span>
              </div>
            </div>

            <div className="proportion-bar" aria-label="Trait category balance">
              <div
                className="proportion-personal"
                style={{ width: `${totalSelected > 0 ? personalRatio : 50}%` }}
              />
              <div
                className="proportion-religious"
                style={{ width: `${totalSelected > 0 ? religiousRatio : 50}%` }}
              />
            </div>

            <div className="proportion-legend">
              <span>
                <i className="legend-dot is-personal" /> Personal ({selectedPersonalCount})
              </span>
              <span>
                <i className="legend-dot is-religious" /> Religious ({selectedReligiousCount})
              </span>
            </div>

            {selectedHabitsList.length > 0 ? (
              <div className="curated-tags">
                {selectedHabitsList.map(h => (
                  <button
                    key={h.id}
                    type="button"
                    className="curated-tag"
                    onClick={() => toggleHabit(h.id)}
                    title={`Remove ${h.name}`}
                  >
                    <span>{h.name}</span>
                    <span className="curated-tag-x" aria-hidden="true">
                      ×
                    </span>
                  </button>
                ))}
              </div>
            ) : (
              <p className="empty-rhythm-note">
                Select traits from the catalog on the right to compose your living profile.
              </p>
            )}
          </section>

          {/* Propose Custom Habit */}
          <section className="propose-card">
            <button
              type="button"
              className="propose-toggle"
              onClick={() => {
                setShowProposeForm(prev => !prev)
                setCreateError('')
              }}
              aria-expanded={showProposeForm}
            >
              <div>
                <span className="eyebrow">CONTRIBUTE TO INDEX</span>
                <div className="propose-toggle-title">Propose a custom habit</div>
              </div>
              <span className="propose-plus">{showProposeForm ? '−' : '+'}</span>
            </button>

            {showProposeForm && (
              <form className="propose-form" onSubmit={handleCreateHabit}>
                {createError && (
                  <div className="editorial-alert is-error">{createError}</div>
                )}

                <div className="field-block">
                  <label htmlFor="habit-name">Trait Name</label>
                  <input
                    id="habit-name"
                    type="text"
                    placeholder="e.g. Shared Weekend Cooking"
                    value={newHabitName}
                    onChange={e => setNewHabitName(e.target.value)}
                    maxLength={60}
                  />
                </div>

                <div className="field-block">
                  <label htmlFor="habit-cat">Taxonomy</label>
                  <div className="cat-radio-row" id="habit-cat">
                    <button
                      type="button"
                      className={`cat-radio ${
                        newHabitCategory === 'personal' ? 'is-active' : ''
                      }`}
                      onClick={() => setNewHabitCategory('personal')}
                    >
                      Personal
                    </button>
                    <button
                      type="button"
                      className={`cat-radio ${
                        newHabitCategory === 'religious' ? 'is-active' : ''
                      }`}
                      onClick={() => setNewHabitCategory('religious')}
                    >
                      Religious
                    </button>
                  </div>
                </div>

                <div className="field-block">
                  <label htmlFor="habit-desc">Description</label>
                  <textarea
                    id="habit-desc"
                    rows={2}
                    placeholder="Brief explanation of this household preference"
                    value={newHabitDesc}
                    onChange={e => setNewHabitDesc(e.target.value)}
                    maxLength={140}
                  />
                </div>

                <button
                  type="submit"
                  className="btn-editorial-primary"
                  disabled={creatingHabit}
                >
                  {creatingHabit ? 'Adding trait…' : 'Add Habit to Catalog'}
                </button>
              </form>
            )}
          </section>
        </aside>

        {/* Right Main Column: Habits Matrix or Listings Studio */}
        {activeSection !== 'habits' ? (
          <ListingsStudio
            mode={activeSection === 'publish-listing' ? 'publish' : 'browse'}
            onSwitchMode={m =>
              setActiveSection(m === 'publish' ? 'publish-listing' : 'browse-listings')
            }
          />
        ) : (
        <section className="habits-workspace" aria-label="Lifestyle and habits catalog">
          <div className="matrix-header">
            <div className="matrix-title-group">
              <span className="eyebrow">CURATION MATRIX // LIVING STANDARDS</span>
              <h2 className="matrix-title">Curate Your Living Rhythm</h2>
              <p className="matrix-subtitle">
                Choose the personal routines and religious observances that define your ideal
                shared apartment. Roommate matching weights these specifications directly.
              </p>
            </div>

            <div className="matrix-toolbar">
              <div
                className="filter-tabs"
                role="tablist"
                aria-label="Filter habits by category"
              >
                <button
                  type="button"
                  role="tab"
                  aria-selected={filterMode === 'all'}
                  className={`filter-tab ${filterMode === 'all' ? 'is-active' : ''}`}
                  onClick={() => setFilterMode('all')}
                >
                  All Traits <span>{allHabits.length}</span>
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={filterMode === 'personal'}
                  className={`filter-tab ${filterMode === 'personal' ? 'is-active' : ''}`}
                  onClick={() => setFilterMode('personal')}
                >
                  Personal <span>{personalAll.length}</span>
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={filterMode === 'religious'}
                  className={`filter-tab ${filterMode === 'religious' ? 'is-active' : ''}`}
                  onClick={() => setFilterMode('religious')}
                >
                  Religious <span>{religiousAll.length}</span>
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={filterMode === 'selected'}
                  className={`filter-tab ${filterMode === 'selected' ? 'is-active' : ''}`}
                  onClick={() => setFilterMode('selected')}
                >
                  Selected <span>{totalSelected}</span>
                </button>
              </div>

              <div className="toolbar-controls">
                <div className="search-wrap">
                  <svg
                    className="search-icon"
                    width="15"
                    height="15"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="1.75"
                    aria-hidden="true"
                  >
                    <circle cx="11" cy="11" r="7" />
                    <path d="M20 20l-3.5-3.5" />
                  </svg>
                  <input
                    type="search"
                    className="search-input"
                    placeholder="Filter traits or keywords…"
                    value={searchQuery}
                    onChange={e => setSearchQuery(e.target.value)}
                    aria-label="Search habits"
                  />
                </div>

                <div className="quick-actions">
                  <button
                    type="button"
                    className="btn-link-subtle"
                    onClick={applyRecommended}
                  >
                    + Recommended
                  </button>
                  {totalSelected > 0 && (
                    <button
                      type="button"
                      className="btn-link-subtle"
                      onClick={clearSelection}
                    >
                      Clear
                    </button>
                  )}
                </div>
              </div>
            </div>
          </div>

          {loadingHabits ? (
            <div className="ledger-loading" aria-live="polite">
              <div className="editorial-spinner" />
              <span className="mono-caption">LOADING HABIT CATALOG…</span>
            </div>
          ) : filteredSections.length === 0 ? (
            <div className="empty-ledger">
              <span className="eyebrow">NO MATCHING SPECIFICATIONS</span>
              <h3>Nothing matches your current filter</h3>
              <p>
                Adjust your search term or switch back to the full habit index to view all
                available traits.
              </p>
              <button
                type="button"
                className="btn-editorial-ghost"
                onClick={() => {
                  setFilterMode('all')
                  setSearchQuery('')
                }}
              >
                Reset Filters
              </button>
            </div>
          ) : (
            <div className="ledger-stack">
              {filteredSections.map(section => (
                <section className="habit-ledger" key={section.key}>
                  <div className="ledger-head">
                    <div className="ledger-head-left">
                      <span className="ledger-index">{section.index}</span>
                      <div>
                        <h3 className="ledger-title">{section.title}</h3>
                        <p className="ledger-desc">{section.description}</p>
                      </div>
                    </div>
                    <span className="ledger-counter">
                      {section.selectedInSection} / {section.totalInSection} SELECTED
                    </span>
                  </div>

                  <div className="specs-grid">
                    {section.habits.map((habit, idx) => {
                      const isSelected = selectedIds.has(habit.id)
                      const catKey = getHabitCategoryKey(habit)
                      return (
                        <div
                          key={habit.id}
                          role="checkbox"
                          aria-checked={isSelected}
                          tabIndex={0}
                          className={`habit-spec-card ${isSelected ? 'is-selected' : ''}`}
                          onClick={() => toggleHabit(habit.id)}
                          onKeyDown={e => {
                            if (e.key === ' ' || e.key === 'Enter') {
                              e.preventDefault()
                              toggleHabit(habit.id)
                            }
                          }}
                        >
                          <div className="spec-card-top">
                            <div className="spec-card-id">
                              <span className="spec-num">
                                {String(idx + 1).padStart(2, '0')}
                              </span>
                              <span className="spec-icon-wrap">
                                <HabitIcon name={habit.name} category={catKey} size={18} />
                              </span>
                            </div>

                            <span className={`spec-state ${isSelected ? 'is-active' : ''}`}>
                              {isSelected ? 'ACTIVE ✓' : 'SELECT'}
                            </span>
                          </div>

                          <div className="spec-card-body">
                            <h4 className="spec-name">{habit.name}</h4>
                            <p className="spec-desc">{habit.description}</p>
                          </div>

                          <div className="spec-card-foot">
                            <span
                              className={`cat-pill ${
                                catKey === 'religious' ? 'cat-religious' : 'cat-personal'
                              }`}
                            >
                              {catKey === 'religious'
                                ? 'Religious'
                                : catKey === 'personal'
                                  ? 'Personal'
                                  : 'Custom'}
                            </span>
                          </div>
                        </div>
                      )
                    })}
                  </div>
                </section>
              ))}
            </div>
          )}

          {/* Sticky Command & Save Bar */}
          <div className="save-dock">
            <div className="save-dock-info">
              <div className="save-dock-count">
                <strong>{totalSelected}</strong> trait{totalSelected === 1 ? '' : 's'} in your
                living dossier
              </div>
              <div className={`save-dock-status ${hasUnsavedChanges ? 'is-dirty' : ''}`}>
                <span className="dock-dot" aria-hidden="true" />
                {hasUnsavedChanges ? 'Unsaved adjustments' : 'Synced with profile'}
              </div>
            </div>

            <div className="save-dock-actions">
              {feedback && (
                <div
                  className={`dock-feedback ${
                    feedback.type === 'success' ? 'is-success' : 'is-error'
                  }`}
                  role="status"
                >
                  {feedback.message}
                </div>
              )}

              <button
                type="button"
                className="btn-editorial-primary"
                onClick={handleSaveHabits}
                disabled={saving}
              >
                {saving ? 'Saving Profile…' : 'Save Living Profile'}
              </button>
            </div>
          </div>
        </section>
        )}
      </main>
    </div>
  )
}
