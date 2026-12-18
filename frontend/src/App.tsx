import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './context/AuthContext'
import ProtectedRoute from './components/ProtectedRoute'
import LoginPage from './pages/LoginPage'
import SignUpPage from './pages/SignUpPage'
import HomePage from './pages/HomePage'
import ExploreMapPage from './pages/ExploreMapPage'
import FavoritesPage from './pages/FavoritesPage'
import UploadListingPage from './pages/UploadListingPage'
import ListerVerificationPage from './pages/ListerVerificationPage'
import ProfilePage from './pages/ProfilePage'
import BookingsPage from './pages/BookingsPage'
import AdminListingsPage from './pages/AdminListingsPage'
import AdminAlertsPage from './pages/AdminAlertsPage'
import AdminAlertDetailPage from './pages/AdminAlertDetailPage'
import AdminVerificationPage from './pages/AdminVerificationPage'
import PublicProfilePage from './pages/PublicProfilePage'
import MyListings from './pages/MyListings'

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route
            path="/admin/listings"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminListingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/alerts"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminAlertsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/alerts/:id"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminAlertDetailPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/verifications"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminVerificationPage />
              </ProtectedRoute>
            }
          />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/signup" element={<SignUpPage />} />

          <Route
            path="/"
            element={
              <ProtectedRoute>
                <HomePage />
              </ProtectedRoute>
            }
          />
            <Route
              path="/map"
              element={
                <ProtectedRoute>
                  <ExploreMapPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/favorites"
              element={
                <ProtectedRoute>
                  <FavoritesPage />
                </ProtectedRoute>
              }
            />
          <Route
            path="/upload"
            element={
              <ProtectedRoute allowedRoles={['LISTER']}>
                <UploadListingPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/verify-identity"
            element={
              <ProtectedRoute allowedRoles={['LISTER']}>
                <ListerVerificationPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/bookings"
            element={
              <ProtectedRoute>
                <BookingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/profile"
            element={
              <ProtectedRoute>
                <ProfilePage />
              </ProtectedRoute>
            }
          />
          <Route path="/profile/:userId" element={<PublicProfilePage />} />
          <Route
            path="/my-listings"
            element={
              <ProtectedRoute allowedRoles={['LISTER']}>
                <MyListings />
              </ProtectedRoute>
            }
          />

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}
