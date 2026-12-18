import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getUserProfile } from '../api/userApi'
import ReportAction from '../components/ReportAction'
import Navbar from '../components/Navbar'
import type { UserProfile } from '../types/user'

export default function PublicProfilePage() {
  const { userId } = useParams()
  const targetId = Number(userId)
  const validId = Number.isSafeInteger(targetId) && targetId > 0
  const [loadedProfile, setLoadedProfile] = useState<{
    id: number
    profile: UserProfile | null
    error: string
  } | null>(null)

  useEffect(() => {
    if (!validId) return

    let active = true
    getUserProfile(targetId)
      .then(data => {
        if (active) setLoadedProfile({ id: targetId, profile: data, error: '' })
      })
      .catch(() => {
        if (active) {
          setLoadedProfile({
            id: targetId,
            profile: null,
            error: 'This profile could not be found.',
          })
        }
      })

    return () => {
      active = false
    }
  }, [targetId, validId])

  const loading = validId && loadedProfile?.id !== targetId
  const profile = loadedProfile?.id === targetId ? loadedProfile.profile : null
  const error = loadedProfile?.id === targetId ? loadedProfile.error : ''

  return (
    <div className="page-shell">
      <Navbar />
      <main className="public-profile-page">
        <Link to="/" className="btn-editorial-ghost btn-sm">
          ← Back to listings
        </Link>

        {!validId || error ? (
          <div className="empty-box" role="status">
            <span className="eyebrow">PROFILE</span>
            <h1>Profile unavailable</h1>
            <p>{error || 'This profile could not be found.'}</p>
          </div>
        ) : loading ? (
          <div className="loading-box" aria-live="polite">
            <div className="editorial-spinner" />
            <span className="mono-caption">LOADING PROFILE…</span>
          </div>
        ) : (
          profile && (
            <section className="surface-card public-profile-card">
              <div className="dossier-top">
                <span className="mono-caption">ROOMIES PROFILE</span>
                <span className="role-stamp">{profile.role}</span>
              </div>
              <div className="resident-identity">
                <div className="resident-monogram" aria-hidden="true">
                  {profile.username.slice(0, 2).toUpperCase()}
                </div>
                <div className="resident-meta">
                  <h1 className="resident-name">{profile.username}</h1>
                  <p className="resident-email">{profile.role === 'LISTER' ? 'Lister' : 'Seeker'}</p>
                </div>
              </div>
              <div className="public-profile-actions">
                <ReportAction
                  targetType="ACCOUNT"
                  targetId={profile.id}
                  targetOwnerId={profile.id}
                  targetLabel={`${profile.username}'s profile`}
                />
              </div>
            </section>
          )
        )}
      </main>
    </div>
  )
}
