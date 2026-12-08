import { cleanup, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from '../App'

vi.mock('@clerk/react', () => ({
  SignIn: () => <h1>Connexion Clerk</h1>,
  SignUp: () => <h1>Inscription Clerk</h1>,
  UserButton: () => null,
  useSession: () => ({ isLoaded: true, isSignedIn: false, session: null }),
  useUser: () => ({ user: null }),
}))

function renderHomePage() {
  return render(
    <MemoryRouter initialEntries={['/']}>
      <App />
    </MemoryRouter>,
  )
}

afterEach(cleanup)

describe('HomePage discovery', () => {
  it('is publicly available and introduces BloodLink in French', () => {
    renderHomePage()

    expect(screen.getByRole('heading', { name: 'Chaque don peut sauver une vie.' })).toBeTruthy()
    expect(screen.getByRole('main')).toBeTruthy()
  })

  it('provides internal links to the HomePage sections', () => {
    renderHomePage()

    const navigation = within(screen.getByRole('navigation', { name: 'Navigation principale' }))
    expect(navigation.getByRole('link', { name: 'Accueil' }).getAttribute('href')).toBe('#home')
    expect(navigation.getByRole('link', { name: 'Fonctionnement' }).getAttribute('href')).toBe('#how-it-works')
    expect(navigation.getByRole('link', { name: 'Pourquoi BloodLink' }).getAttribute('href')).toBe('#why-bloodlink')
    expect(document.getElementById('home')).toBeTruthy()
    expect(document.getElementById('how-it-works')).toBeTruthy()
    expect(document.getElementById('why-bloodlink')).toBeTruthy()
  })

  it('presents the intended platform capabilities without fabricated proof', () => {
    renderHomePage()

    for (const capability of [
      'Géolocalisation',
      'Notifications en temps réel',
      'Compatibilité sanguine',
      'Sécurité des comptes',
      'Rapidité de mise en relation',
      'Solidarité communautaire',
    ]) {
      expect(screen.getByText(capability)).toBeTruthy()
    }

    expect(screen.queryByText(/témoignage|donneurs inscrits|dons réalisés/i)).toBeNull()
  })
})
