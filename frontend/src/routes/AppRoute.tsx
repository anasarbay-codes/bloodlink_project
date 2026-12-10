import { Route, Routes } from 'react-router-dom'
import AuthBoundary from '../auth/AuthBoundary'
import HomePage from '../pages/HomePage'
import SignInPage from '../pages/auth/SignInPage'
import SignUpPage from '../pages/auth/SignUpPage'
import ProtectedRoute from './ProtectedRoute'

export default function AppRoute() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="/sign-in/*" element={<SignInPage />} />
      <Route path="/sign-up/*" element={<SignUpPage />} />
      <Route element={<ProtectedRoute />}>
        <Route path="/account/:space?/:section?" element={<AuthBoundary />} />
      </Route>
    </Routes>
  )
}
