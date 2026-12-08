import { useSession } from '@clerk/react'
import { Navigate, Outlet } from 'react-router-dom'

export type ProtectedRouteContext = {
  session: NonNullable<ReturnType<typeof useSession>['session']>
}

export default function ProtectedRoute() {
  const { isLoaded, isSignedIn, session } = useSession()

  if (!isLoaded) return <p role="status">Chargement de la session…</p>
  if (!isSignedIn || !session) return <Navigate to="/sign-in" replace />

  return <Outlet context={{ session }} />
}
