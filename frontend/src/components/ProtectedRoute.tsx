import type { ReactNode } from 'react'
import { Navigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

interface ProtectedRouteProps {
  children: ReactNode
  disallowedRoles?: string[]
  allowedRoles?: string[]
}

export default function ProtectedRoute({ children, disallowedRoles, allowedRoles }: ProtectedRouteProps) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (disallowedRoles && disallowedRoles.includes(user.role)) {
    return <Navigate to="/" replace />
  }
  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to="/" replace />
  }
  return <>{children}</>
}