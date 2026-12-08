import { SignIn, SignUp } from '@clerk/react'
import { Route, Routes } from 'react-router-dom'
import AuthBoundary from '../auth/AuthBoundary'
import HomePage from '../pages/HomePage'
import ProtectedRoute from './ProtectedRoute'

export default function AppRoute() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="/sign-in/*" element={<SignIn routing="path" path="/sign-in" forceRedirectUrl="/account" />} />
      <Route path="/sign-up/*" element={<SignUp routing="path" path="/sign-up" forceRedirectUrl="/account" />} />
      <Route element={<ProtectedRoute />}>
        <Route path="/account" element={<AuthBoundary />} />
      </Route>
    </Routes>
  )
}
