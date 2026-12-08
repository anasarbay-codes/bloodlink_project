import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from '../App'

type ClerkPageProps = {
  path?: string
  routing?: string
  forceRedirectUrl?: string
  signInUrl?: string
  signUpUrl?: string
  appearance?: {
    variables?: {
      colorPrimary?: string
    }
  }
}

const clerkProps = vi.hoisted(() => ({
  signIn: null as ClerkPageProps | null,
  signUp: null as ClerkPageProps | null,
}))

vi.mock('@clerk/react', () => ({
  SignIn: (props: ClerkPageProps) => {
    clerkProps.signIn = props
    return <div data-testid="clerk-sign-in" />
  },
  SignUp: (props: ClerkPageProps) => {
    clerkProps.signUp = props
    return <div data-testid="clerk-sign-up" />
  },
  UserButton: () => null,
  useSession: () => ({ isLoaded: true, isSignedIn: false, session: null }),
  useUser: () => ({ user: null }),
}))

function renderRoute(path: string) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>,
  )
}

afterEach(() => {
  cleanup()
  window.localStorage.clear()
  clerkProps.signIn = null
  clerkProps.signUp = null
})

describe('BloodLink authentication pages', () => {
  it('keeps Clerk Sign In routing and provides HomePage and theme controls', () => {
    renderRoute('/sign-in')

    expect(screen.getByTestId('clerk-sign-in')).toBeTruthy()
    expect(clerkProps.signIn?.routing).toBe('path')
    expect(clerkProps.signIn?.path).toBe('/sign-in')
    expect(clerkProps.signIn?.forceRedirectUrl).toBe('/account')
    expect(clerkProps.signIn?.signUpUrl).toBe('/sign-up')
    expect(clerkProps.signIn?.appearance?.variables?.colorPrimary).toBe('var(--color-primary)')
    expect(screen.getByRole('link', { name: 'Retour à l’accueil' }).getAttribute('href')).toBe('/')
    expect(screen.getByRole('heading', { name: 'Chaque don peut sauver une vie.' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Activer le mode sombre' })).toBeTruthy()
  })

  it('keeps Clerk Sign Up routing and restores the theme preference', async () => {
    const firstPage = renderRoute('/sign-in')
    fireEvent.click(screen.getByRole('button', { name: 'Activer le mode sombre' }))
    await waitFor(() => expect(window.localStorage.getItem('bloodlink-theme')).toBe('dark'))
    firstPage.unmount()

    renderRoute('/sign-up')

    expect(screen.getByTestId('clerk-sign-up')).toBeTruthy()
    expect(clerkProps.signUp?.routing).toBe('path')
    expect(clerkProps.signUp?.path).toBe('/sign-up')
    expect(clerkProps.signUp?.forceRedirectUrl).toBe('/account')
    expect(clerkProps.signUp?.signInUrl).toBe('/sign-in')
    expect(screen.getByRole('button', { name: 'Activer le mode clair' })).toBeTruthy()
    expect(document.querySelector('.auth-layout')?.getAttribute('data-theme')).toBe('dark')
  })
})
