import { useState } from 'react'
import { type User } from './api'
import LoginPage from './pages/LoginPage'
import ProfilePage from './pages/ProfilePage'

type Page = 'login' | 'profile'

export default function App() {
  const [page, setPage] = useState<Page>('login')
  const [user, setUser] = useState<User | null>(null)

  function handleLogin(loggedInUser: User) {
    setUser(loggedInUser)
    setPage('profile')
  }

  function handleLogout() {
    setUser(null)
    setPage('login')
  }

  function handleUpdateUser(updatedUser: User) {
    setUser(updatedUser)
  }

  if (page === 'profile' && user) {
    return (
      <ProfilePage
        user={user}
        onLogout={handleLogout}
        onUpdateUser={handleUpdateUser}
      />
    )
  }

  return <LoginPage onLogin={handleLogin} />
}
