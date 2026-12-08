import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { StrictMode } from 'react'
import { MemoryRouter, Route, Routes, useNavigate } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import AuthBoundary from '../auth/AuthBoundary'
import App from '../App'
import ProtectedRoute from '../routes/ProtectedRoute'
import type { Account } from '../types/user'

const mocks = vi.hoisted(() => ({
  state: { isLoaded: false, isSignedIn: false, session: null as null | { id: string; getToken: () => Promise<string> } },
  me: vi.fn(),
  onboard: vi.fn(),
  switchMode: vi.fn(),
  create: vi.fn(),
}))

vi.mock('@clerk/react', () => ({
  useSession: () => mocks.state,
  useUser: () => ({ user: { fullName: 'Compte de test' } }),
  UserButton: () => <button>Compte Clerk</button>,
  SignIn: () => <h1>Connexion</h1>,
  SignUp: () => <h1>Inscription</h1>,
}))

vi.mock('../api/axios', async (original) => ({
  ...await original<typeof import('../api/axios')>(),
  createAccountApi: mocks.create,
  accountError: (error: { code?: string } | undefined) => error?.code,
}))

const donor: Account = { id: 1, displayName: 'Alice', role: 'USER', activeMode: 'DONOR',
  accountStatus: 'ACTIVE', createdAt: '2026-12-07T00:00:00Z' }

function session(id: string) {
  mocks.state = { isLoaded: true, isSignedIn: true, session: { id, getToken: async () => id } }
}

function view() {
  return <StrictMode><MemoryRouter initialEntries={['/account']}><Routes>
    <Route element={<ProtectedRoute />}>
      <Route path="/account" element={<AuthBoundary />} />
    </Route>
    <Route path="/sign-in" element={<h1>Connexion</h1>} />
  </Routes></MemoryRouter></StrictMode>
}

function BrowserActions() {
  const navigate = useNavigate()
  return <>
    <button onClick={() => void navigate('/')}>Retour à l’accueil</button>
    <button onClick={() => void navigate('/account')}>Espace compte</button>
    <button onClick={() => void navigate(-1)}>Page précédente</button>
  </>
}

describe('Espace compte', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    mocks.state = { isLoaded: false, isSignedIn: false, session: null }
    mocks.create.mockImplementation(() => ({ me: mocks.me, onboard: mocks.onboard, switchMode: mocks.switchMode }))
  })
  afterEach(cleanup)

  it('attend la session puis propose le choix sur absence confirmée du profil', async () => {
    mocks.me.mockRejectedValue({ code: 'PROFILE_NOT_FOUND' })
    mocks.onboard.mockResolvedValue(donor)
    const app = render(view())
    expect(mocks.me).not.toHaveBeenCalled()
    await act(async () => {
      session('A')
      app.rerender(view())
    })
    fireEvent.click(await screen.findByRole('button', { name: 'Donner du sang' }, { timeout: 4000 }))
    expect(await screen.findByRole('heading', { name: 'Espace donneur' })).toBeTruthy()
    expect(mocks.onboard).toHaveBeenCalledWith('DONOR', 'Compte de test')
  })

  it('ne confond pas une panne avec un compte absent', async () => {
    session('A')
    mocks.me.mockRejectedValue({ code: 'SERVICE_UNAVAILABLE' })
    render(view())
    await screen.findByRole('alert')
    expect(screen.getByRole('alert').textContent).toContain('Compte indisponible')
    expect(screen.queryByRole('button', { name: 'Donner du sang' })).toBeNull()
  })

  it('attend le mode confirmé avant de changer d’espace', async () => {
    session('A')
    mocks.me.mockResolvedValue(donor)
    let resolve!: (value: Account) => void
    mocks.switchMode.mockReturnValue(new Promise<Account>(done => { resolve = done }))
    render(view())
    fireEvent.click(await screen.findByRole('button', { name: 'Passer en mode demandeur' }))
    expect(screen.getByRole('heading', { name: 'Espace donneur' })).toBeTruthy()
    resolve({ ...donor, activeMode: 'REQUESTER' })
    expect(await screen.findByRole('heading', { name: 'Espace demandeur' })).toBeTruthy()
  })

  it('relit le mode après une réponse perdue et affiche le mode réellement enregistré', async () => {
    session('A')
    mocks.me.mockResolvedValueOnce(donor).mockResolvedValue({ ...donor, activeMode: 'REQUESTER' })
    mocks.switchMode.mockRejectedValue(new Error('timeout'))
    render(view())
    fireEvent.click(await screen.findByRole('button', { name: 'Passer en mode demandeur' }))
    expect(await screen.findByRole('heading', { name: 'Espace demandeur' })).toBeTruthy()
    expect(mocks.me).toHaveBeenCalledTimes(2)
  })

  it('conserve le mode courant si une panne empêche de confirmer le switch', async () => {
    session('A')
    mocks.me.mockResolvedValueOnce(donor).mockRejectedValue({ code: 'SERVICE_UNAVAILABLE' })
    mocks.switchMode.mockRejectedValue(new Error('timeout'))
    render(view())
    fireEvent.click(await screen.findByRole('button', { name: 'Passer en mode demandeur' }))
    expect((await screen.findByRole('alert')).textContent).toContain('n’a pas été confirmé')
    expect(screen.getByRole('heading', { name: 'Espace donneur' })).toBeTruthy()
    expect(screen.queryByRole('heading', { name: 'Espace demandeur' })).toBeNull()
  })

  it('masque les données privées quand une relecture indique une suspension', async () => {
    session('A')
    mocks.me.mockResolvedValueOnce(donor).mockRejectedValue({ code: 'ACCOUNT_SUSPENDED' })
    mocks.switchMode.mockRejectedValue(new Error('account suspended'))
    render(view())
    fireEvent.click(await screen.findByRole('button', { name: 'Passer en mode demandeur' }))
    expect(await screen.findByText('Votre compte est suspendu.')).toBeTruthy()
    expect(screen.queryByText('Bonjour, Alice.')).toBeNull()
    expect(screen.queryByRole('button', { name: /passer en mode/i })).toBeNull()
  })

  it('masque immédiatement le compte si le switch confirme la suspension', async () => {
    session('A')
    mocks.me.mockResolvedValueOnce(donor).mockRejectedValue({ code: 'SERVICE_UNAVAILABLE' })
    mocks.switchMode.mockRejectedValue({ code: 'ACCOUNT_SUSPENDED' })
    render(view())
    fireEvent.click(await screen.findByRole('button', { name: 'Passer en mode demandeur' }))
    expect(await screen.findByText('Votre compte est suspendu.')).toBeTruthy()
    expect(screen.queryByText('Bonjour, Alice.')).toBeNull()
    expect(mocks.me).toHaveBeenCalledTimes(1)
  })

  it('ouvre l’espace ADMIN sans switch et masque le compte quand la session expire', async () => {
    session('admin')
    mocks.me.mockResolvedValue({ ...donor, role: 'ADMIN' })
    const app = render(view())
    expect(await screen.findByRole('heading', { name: 'Espace administration' })).toBeTruthy()
    expect(screen.queryByRole('button', { name: /passer en mode/i })).toBeNull()
    mocks.state = { isLoaded: true, isSignedIn: false, session: null }
    app.rerender(view())
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeTruthy()
    expect(screen.queryByRole('heading', { name: 'Espace administration' })).toBeNull()
  })

  it('annule le client du compte A et ignore sa réponse tardive après déconnexion', async () => {
    let resolve!: (value: Account) => void
    mocks.me.mockImplementationOnce(() => new Promise<Account>(done => { resolve = done }))
      .mockResolvedValue({ ...donor, id: 2, displayName: 'Bob' })
    session('A')
    const app = render(view())
    await waitFor(() => expect(mocks.me).toHaveBeenCalledTimes(1))
    mocks.state = { isLoaded: true, isSignedIn: false, session: null }
    app.rerender(view())
    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeTruthy()
    expect(mocks.create.mock.calls.every(call => call[1].aborted)).toBe(true)
    resolve(donor)
    cleanup()
    session('B')
    render(view())
    expect(await screen.findByText('Bonjour, Bob.')).toBeTruthy()
    expect(screen.queryByText('Bonjour, Alice.')).toBeNull()
  })

  it('protège l’entrée précédente de l’historique après déconnexion et changement de compte', async () => {
    session('A')
    mocks.me.mockResolvedValueOnce(donor).mockResolvedValue({ ...donor, id: 2, displayName: 'Bob' })
    function historyView() {
      return <MemoryRouter initialEntries={['/account']}><BrowserActions /><App /></MemoryRouter>
    }
    const app = render(historyView())
    await screen.findByText('Bonjour, Alice.')
    // Simule le retour public du UserButton et l'état signé-out publié par Clerk.
    mocks.state = { isLoaded: true, isSignedIn: false, session: null }
    fireEvent.click(screen.getByRole('button', { name: 'Retour à l’accueil' }))
    await screen.findByRole('heading', { name: 'Chaque don peut sauver une vie.' })
    fireEvent.click(screen.getByRole('button', { name: 'Page précédente' }))
    await screen.findByRole('heading', { name: 'Connexion' })
    expect(screen.queryByText('Bonjour, Alice.')).toBeNull()
    expect(mocks.me).toHaveBeenCalledTimes(1)
    session('B')
    app.rerender(historyView())
    fireEvent.click(screen.getByRole('button', { name: 'Retour à l’accueil' }))
    fireEvent.click(screen.getByRole('button', { name: 'Espace compte' }))
    expect(await screen.findByText('Bonjour, Bob.')).toBeTruthy()
    expect(screen.queryByText('Bonjour, Alice.')).toBeNull()
  })
})
