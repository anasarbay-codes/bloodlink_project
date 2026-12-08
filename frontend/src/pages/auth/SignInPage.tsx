import { SignIn } from '@clerk/react'
import AuthLayout from '../../layouts/AuthLayout'
import authAppearance from '../../components/auth/authAppearance'

export default function SignInPage() {
  return (
    <AuthLayout>
      <SignIn
        routing="path"
        path="/sign-in"
        forceRedirectUrl="/account"
        signUpUrl="/sign-up"
        appearance={authAppearance}
      />
    </AuthLayout>
  )
}
