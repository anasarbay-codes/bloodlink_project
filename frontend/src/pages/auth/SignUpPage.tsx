import { SignUp } from '@clerk/react'
import AuthLayout from '../../layouts/AuthLayout'
import authAppearance from '../../components/auth/authAppearance'

export default function SignUpPage() {
  return (
    <AuthLayout>
      <SignUp
        routing="path"
        path="/sign-up"
        forceRedirectUrl="/account"
        signInUrl="/sign-in"
        appearance={authAppearance}
      />
    </AuthLayout>
  )
}
