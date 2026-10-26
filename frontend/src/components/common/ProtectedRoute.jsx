import { Navigate, useLocation } from 'react-router'
import { useAuth } from './AuthProvider.jsx'

// Sends signed-out visitors to /auth and brings them back afterwards.
export function ProtectedRoute({ children }) {
  const { session, loading } = useAuth()
  const { pathname, search } = useLocation()
  if (loading) return null
  if (!session) return <Navigate to={`/auth?next=${encodeURIComponent(pathname + search)}`} replace />
  return children
}
