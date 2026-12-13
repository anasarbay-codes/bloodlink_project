import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { StrictMode } from 'react'
import { MemoryRouter, useNavigate } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from '../App'
import type { Account } from '../types/user'

const mocks = vi.hoisted(() => ({
  state: { isLoaded: false, isSignedIn: false, session: null as null | { id: string; getToken: () => Promise<string> } },
  me: vi.fn(),
  onboard: vi.fn(),
  switchMode: vi.fn(),
  donorProfile: vi.fn(),
  saveDonor: vi.fn(),
  bloodRequests: vi.fn(),
  sendOffer: vi.fn(),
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

function view(path = '/account') {
  return <StrictMode><MemoryRouter initialEntries={[path]}><App /></MemoryRouter></StrictMode>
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
    const emptyPage = { items: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }
    mocks.donorProfile.mockResolvedValue(null)
    mocks.bloodRequests.mockResolvedValue(emptyPage)
    mocks.create.mockImplementation(() => ({ me: mocks.me, onboard: mocks.onboard, switchMode: mocks.switchMode,
      workspaces: { donorProfile: mocks.donorProfile, saveDonor: mocks.saveDonor, bloodRequests: mocks.bloodRequests,
        sendOffer: mocks.sendOffer, reports: async () => emptyPage, donors: async () => emptyPage,
        ownRequests: async () => emptyPage, interactions: async () => emptyPage } }))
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
    const requester = await screen.findByRole('button', { name: 'Demandeur' }) as HTMLButtonElement
    const donorChoice = screen.getByRole('button', { name: 'Donneur' }) as HTMLButtonElement
    expect(donorChoice.getAttribute('aria-pressed')).toBe('true')
    expect(requester.getAttribute('aria-pressed')).toBe('false')
    fireEvent.click(donorChoice)
    expect(mocks.switchMode).not.toHaveBeenCalled()
    fireEvent.click(requester)
    expect(mocks.switchMode).toHaveBeenCalledExactlyOnceWith('REQUESTER')
    expect(donorChoice.disabled).toBe(true)
    expect(requester.disabled).toBe(true)
    expect(donorChoice.getAttribute('aria-pressed')).toBe('true')
    expect(screen.getByText('Changement de mode…')).toBeTruthy()
    expect(screen.getByRole('heading', { name: 'Espace donneur' })).toBeTruthy()
    resolve({ ...donor, activeMode: 'REQUESTER' })
    expect(await screen.findByRole('heading', { name: 'Espace demandeur' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Demandeur' }).getAttribute('aria-pressed')).toBe('true')
    const dashboard = screen.getByRole('link', { name: 'Tableau de bord' })
    expect(dashboard.getAttribute('href')).toBe('/account/requester')
    expect(dashboard.getAttribute('aria-current')).toBe('page')
  })

  it('revient du mode demandeur au tableau de bord donneur après confirmation', async () => {
    session('A')
    mocks.me.mockResolvedValue({ ...donor, activeMode: 'REQUESTER' })
    mocks.switchMode.mockResolvedValue(donor)
    render(view('/account/requester'))
    expect((await screen.findByRole('button', { name: 'Demandeur' })).getAttribute('aria-pressed')).toBe('true')
    fireEvent.click(screen.getByRole('button', { name: 'Donneur' }))
    expect(await screen.findByRole('heading', { name: 'Espace donneur' })).toBeTruthy()
    expect(mocks.switchMode).toHaveBeenCalledExactlyOnceWith('DONOR')
    expect(screen.getByRole('button', { name: 'Donneur' }).getAttribute('aria-pressed')).toBe('true')
    expect(screen.getByRole('link', { name: 'Tableau de bord' }).getAttribute('aria-current')).toBe('page')
  })

  it('redirige un utilisateur vers son espace actif depuis une route ADMIN', async () => {
    session('A')
    mocks.me.mockResolvedValue(donor)
    render(view('/account/admin'))

    expect(await screen.findByRole('heading', { name: 'Espace donneur' })).toBeTruthy()
    expect(screen.getByRole('link', { name: 'Tableau de bord' }).getAttribute('href')).toBe('/account/donor')
    expect(screen.queryByRole('heading', { name: 'Espace administration' })).toBeNull()
    expect(mocks.switchMode).not.toHaveBeenCalled()
  })

  it('applique le thème à l’espace connecté et mémorise le choix', async () => {
    session('A')
    mocks.me.mockResolvedValue(donor)
    window.localStorage.setItem('bloodlink-theme', 'light')
    try {
      render(view('/account/donor'))
      const main = await screen.findByRole('main')
      fireEvent.click(screen.getByRole('button', { name: 'Activer le mode sombre' }))
      expect(main.closest('[data-theme]')?.getAttribute('data-theme')).toBe('dark')
      expect(window.localStorage.getItem('bloodlink-theme')).toBe('dark')
    } finally {
      window.localStorage.removeItem('bloodlink-theme')
    }
  })

  it('envoie le formulaire du profil donneur avec une disponibilité et un consentement explicites', async () => {
    session('donor')
    mocks.me.mockResolvedValue(donor)
    mocks.saveDonor.mockResolvedValue({ userId: 1, bloodType: 'O_POS', city: 'Rabat', available: true,
      shareContact: false, published: true, moderatedHidden: false, updatedAt: '2026-12-10T12:00:00Z' })
    render(view('/account/donor/profil'))
    fireEvent.change(await screen.findByLabelText('Groupe sanguin déclaré'), { target: { value: 'O_POS' } })
    fireEvent.change(screen.getByLabelText('Ville'), { target: { value: 'Rabat' } })
    fireEvent.change(screen.getByLabelText('Disponibilité'), { target: { value: 'yes' } })
    fireEvent.click(screen.getByRole('button', { name: 'Créer mon profil' }))

    expect(await screen.findByText('Profil mis à jour.')).toBeTruthy()
    expect(mocks.saveDonor.mock.calls[0][0]).toEqual({ bloodType: 'O_POS', city: 'Rabat', available: true,
      shareContact: false, phone: null, contactEmail: null, lastDonationDate: null })
  })

  it('envoie une offre liée à l’identifiant de la demande', async () => {
    session('donor')
    mocks.me.mockResolvedValue(donor)
    mocks.donorProfile.mockResolvedValue({ userId: 1, moderatedHidden: false, available: false })
    mocks.bloodRequests.mockResolvedValue({ page: 0, size: 20, totalElements: 1, totalPages: 1,
      items: [{ id: 41, requesterId: 2, title: 'Recherche à Rabat', bloodType: 'O_POS', city: 'Rabat', urgencyLevel: 'URGENT' }] })
    mocks.sendOffer.mockResolvedValue({ id: 77, status: 'PENDING' })
    render(view('/account/donor/demandes'))

    const offer = await screen.findByRole('button', { name: 'Proposer mon aide' }) as HTMLButtonElement
    await waitFor(() => expect(offer.disabled).toBe(false))
    fireEvent.click(offer)
    expect(await screen.findByRole('button', { name: 'Proposition envoyée' })).toBeTruthy()
    expect(mocks.sendOffer.mock.calls[0][0]).toBe(41)
  })

  it('relit le mode après une réponse perdue et affiche le mode réellement enregistré', async () => {
    session('A')
    mocks.me.mockResolvedValueOnce(donor).mockResolvedValue({ ...donor, activeMode: 'REQUESTER' })
    mocks.switchMode.mockRejectedValue(new Error('timeout'))
    render(view())
    fireEvent.click(await screen.findByRole('button', { name: 'Demandeur' }))
    expect(await screen.findByRole('heading', { name: 'Espace demandeur' })).toBeTruthy()
    expect(mocks.me).toHaveBeenCalledTimes(2)
  })

  it('conserve le mode courant si une panne empêche de confirmer le switch', async () => {
    session('A')
    mocks.me.mockResolvedValueOnce(donor).mockRejectedValue({ code: 'SERVICE_UNAVAILABLE' })
    mocks.switchMode.mockRejectedValue(new Error('timeout'))
    render(view())
    fireEvent.click(await screen.findByRole('button', { name: 'Demandeur' }))
    expect((await screen.findByRole('alert')).textContent).toContain('n’a pas été confirmé')
    expect(screen.getByRole('heading', { name: 'Espace donneur' })).toBeTruthy()
    expect(screen.queryByRole('heading', { name: 'Espace demandeur' })).toBeNull()
  })

  it('masque les données privées quand une relecture indique une suspension', async () => {
    session('A')
    mocks.me.mockResolvedValueOnce(donor).mockRejectedValue({ code: 'ACCOUNT_SUSPENDED' })
    mocks.switchMode.mockRejectedValue(new Error('account suspended'))
    render(view())
    fireEvent.click(await screen.findByRole('button', { name: 'Demandeur' }))
    expect(await screen.findByText('Votre compte est suspendu.')).toBeTruthy()
    expect(screen.queryByText('Bonjour, Alice.')).toBeNull()
    expect(screen.queryByRole('group', { name: 'Mode d’utilisation' })).toBeNull()
  })

  it('masque immédiatement le compte si le switch confirme la suspension', async () => {
    session('A')
    mocks.me.mockResolvedValueOnce(donor).mockRejectedValue({ code: 'SERVICE_UNAVAILABLE' })
    mocks.switchMode.mockRejectedValue({ code: 'ACCOUNT_SUSPENDED' })
    render(view())
    fireEvent.click(await screen.findByRole('button', { name: 'Demandeur' }))
    expect(await screen.findByText('Votre compte est suspendu.')).toBeTruthy()
    expect(screen.queryByText('Bonjour, Alice.')).toBeNull()
    expect(mocks.me).toHaveBeenCalledTimes(1)
  })

  it('ouvre l’espace ADMIN sans switch et masque le compte quand la session expire', async () => {
    session('admin')
    mocks.me.mockResolvedValue({ ...donor, role: 'ADMIN' })
    const app = render(view())
    expect(await screen.findByRole('heading', { name: 'Espace administration' })).toBeTruthy()
    expect(screen.queryByRole('group', { name: 'Mode d’utilisation' })).toBeNull()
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
