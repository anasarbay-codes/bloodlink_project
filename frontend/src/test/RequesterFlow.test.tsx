import { act, cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import axios, { AxiosError, AxiosHeaders, type InternalAxiosRequestConfig } from 'axios'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from '../App'
import type { DonorView, Interaction, Page, RequestOwn, RequestWrite } from '../api/bloodlink'
import type { Account } from '../types/user'

const clerk = vi.hoisted(() => ({ session: { id: 'A', getToken: async () => 'A' } }))
vi.mock('@clerk/react', () => ({
  useSession: () => ({ isLoaded: true, isSignedIn: true, session: clerk.session }),
  useUser: () => ({ user: null }),
  UserButton: () => <button>Compte Clerk</button>,
  SignIn: () => <h1>Connexion</h1>,
  SignUp: () => <h1>Inscription</h1>,
}))

const now = '2026-12-13T12:00:00Z'
const account: Account = { id: 1, displayName: 'Alice', role: 'USER', activeMode: 'REQUESTER',
  accountStatus: 'ACTIVE', createdAt: now }
const donor: DonorView = { userId: 7, displayName: 'Donneur Rabat', bloodType: 'O_POS', city: 'Rabat',
  available: true, lastDonationDate: null, createdAt: now, updatedAt: now }
const own: RequestOwn = { id: 41, requesterId: 1, title: 'Don à Rabat', bloodType: 'O_POS', city: 'Rabat',
  urgencyLevel: 'NORMAL', description: 'Entrée côté nord', collectionCenter: 'Centre de Rabat', phone: null,
  contactEmail: 'alice@example.test', shareContact: true, moderatedHidden: true, status: 'OPEN', createdAt: now, updatedAt: now }
const offer: Interaction = { id: 81, senderId: 7, senderDisplayName: 'Nora', receiverId: 1, receiverDisplayName: 'Alice',
  type: 'OFFER', status: 'PENDING', bloodRequestId: 41, message: 'Je peux aider.', createdAt: now, updatedAt: now }
const solicitation: Interaction = { ...offer, id: 80, senderId: 1, senderDisplayName: 'Alice', receiverId: 7,
  receiverDisplayName: 'Nora', type: 'SOLICITATION', message: null, bloodRequestId: null }

function list<T>(items: T[], page = 0, totalElements = items.length, totalPages = totalElements ? 1 : 0): Page<T> {
  return { items, page, size: 20, totalElements, totalPages }
}

function reject(config: InternalAxiosRequestConfig, status: number, code: string): never {
  throw new AxiosError('Erreur de recette', undefined, config, undefined,
    { config, status, data: { status, code }, statusText: code, headers: new AxiosHeaders() })
}

function transport(handler: (config: InternalAxiosRequestConfig) => unknown) {
  const create = axios.create.bind(axios)
  const adapter = vi.fn(async (config: InternalAxiosRequestConfig) => {
    const data = config.url === '/users/me'
      ? config.headers.get('Authorization') === 'Bearer B' ? { ...account, id: 2, displayName: 'Bob' } : account
      : await handler(config)
    const status = config.method === 'post' ? 201 : config.method !== 'get' && config.url?.endsWith('/contact-share') ? 204 : 200
    return { config, data, status, statusText: 'OK', headers: new AxiosHeaders() }
  })
  vi.spyOn(axios, 'create').mockImplementation(config => create({ ...config, adapter }))
  return adapter
}

function view(section = '') {
  return <MemoryRouter initialEntries={[`/account/requester${section}`]}><App /></MemoryRouter>
}

function enter(label: string, value: string) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } })
}

function actions(name: string) {
  return screen.getByRole('button', { name })
}

describe('Espace REQUESTER', () => {
  const missingShowModal = typeof HTMLDialogElement.prototype.showModal !== 'function'
  beforeEach(() => {
    if (missingShowModal) Object.defineProperty(HTMLDialogElement.prototype, 'showModal', {
      configurable: true,
      value(this: HTMLDialogElement) { this.open = true },
    })
  })
  afterEach(() => {
    cleanup()
    vi.restoreAllMocks()
    if (missingShowModal) Reflect.deleteProperty(HTMLDialogElement.prototype, 'showModal')
    clerk.session = { id: 'A', getToken: async () => 'A' }
  })

  it('filtre et pagine les résultats du serveur, puis lit les coordonnées du détail séparément', async () => {
    const adapter = transport(config => {
      if (config.url === '/donors/7') return { ...donor, phone: '+212 612 345 678' }
      if (config.url === '/donors/8') return { ...donor, userId: 8, displayName: 'Second donneur' }
      if (config.url === '/donors') {
        if (config.params.city === 'Tanger') return list([])
        return config.params.page === 0 ? list([donor], 0, 21, 2)
          : list([{ ...donor, userId: 8, displayName: 'Second donneur' }], 1, 21, 2)
      }
      if (config.url === '/requests/me' || config.url === '/interactions') return list([])
      throw new Error('Route inattendue')
    })
    render(view())
    const nav = await screen.findByRole('navigation', { name: 'Navigation de l’espace compte' })
    fireEvent.click(within(nav).getByRole('link', { name: 'Trouver un donneur' }))
    await screen.findByRole('heading', { name: 'Donneur Rabat' })
    enter('Groupe sanguin', 'O_POS')
    enter('Ville', ' Rabat ')
    fireEvent.click(actions('Rechercher'))
    await screen.findByText('Page 1 sur 2')
    fireEvent.click(actions('Suivante'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir le profil de Second donneur' }))
    expect(await screen.findByText('Aucune coordonnée partagée.')).toBeTruthy()
    expect(screen.queryByRole('link', { name: '+212 612 345 678' })).toBeNull()
    fireEvent.click(actions('Retour à l’annuaire'))
    fireEvent.click(actions('Précédente'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir le profil de Donneur Rabat' }))
    expect((await screen.findByRole('link', { name: '+212 612 345 678' })).getAttribute('href')).toBe('tel:+212612345678')
    expect((actions('Envoyer une sollicitation') as HTMLButtonElement).disabled).toBe(false)
    expect((actions('Signaler le profil') as HTMLButtonElement).disabled).toBe(false)
    fireEvent.click(actions('Retour à l’annuaire'))
    enter('Ville', 'Tanger')
    fireEvent.click(actions('Rechercher'))
    expect(await screen.findByText('Aucun donneur trouvé pour ces filtres.')).toBeTruthy()
    expect(adapter.mock.calls.filter(([config]) => config.url === '/donors' && config.params.size === undefined).map(([config]) => config.params)).toEqual([
      { page: 0 }, { bloodType: 'O_POS', city: 'Rabat', page: 0 }, { bloodType: 'O_POS', city: 'Rabat', page: 1 },
      { bloodType: 'O_POS', city: 'Rabat', page: 0 }, { bloodType: 'O_POS', city: 'Tanger', page: 0 },
    ])
  }, 12_000)

  it('crée une annonce sans centre, avec consentement explicite et sans envoyer l’auteur', async () => {
    let record: RequestOwn | undefined
    const adapter = transport(config => {
      if (config.url === '/requests' && config.method === 'post') {
        const body: RequestWrite = JSON.parse(config.data)
        record = { ...own, ...body, moderatedHidden: false }
        return record
      }
      if (config.url === '/requests/me') return list(record ? [record] : [])
      throw new Error('Route inattendue')
    })
    render(view('/creer'))
    await screen.findByRole('heading', { name: 'Créer une annonce' })
    enter('Titre de l’annonce', '  Recherche de sang  ')
    enter('Groupe sanguin', 'AB_NEG')
    enter('Ville', ' Rabat ')
    enter('Niveau d’urgence', 'URGENT')
    const consent = screen.getByRole('checkbox', { name: /autoriser le partage/i }) as HTMLInputElement
    expect(consent.checked).toBe(false)
    fireEvent.click(consent)
    fireEvent.click(actions('Publier mon annonce'))
    expect(await screen.findByRole('alert')).toHaveProperty('textContent', 'Ajoutez un téléphone ou une adresse email pour partager vos coordonnées.')
    expect(adapter.mock.calls.some(([config]) => config.method === 'post')).toBe(false)
    enter('Email (facultatif)', 'aide@example.test')
    fireEvent.click(actions('Publier mon annonce'))
    expect(await screen.findByRole('heading', { name: 'Recherche de sang' })).toBeTruthy()
    const post = adapter.mock.calls.find(([config]) => config.method === 'post')?.[0]
    expect(post?.headers.get('Authorization')).toBe('Bearer A')
    expect(JSON.parse(post?.data)).toEqual({ title: 'Recherche de sang', bloodType: 'AB_NEG', city: 'Rabat',
      urgencyLevel: 'URGENT', description: null, collectionCenter: null, phone: null, contactEmail: 'aide@example.test', shareContact: true })
  })

  it.each([
    { action: 'Clôturer l’annonce', confirm: 'Confirmer la clôture', status: 'CLOSED', label: 'Clôturée' },
    { action: 'Annuler l’annonce', confirm: 'Confirmer l’annulation', status: 'CANCELLED', label: 'Annulée' },
  ])('conserve les valeurs facultatives dans le PUT et classe l’annonce finale ($status) dans l’historique', async ({ action, confirm, status, label }) => {
    let record = own
    const previous = { ...own, id: 22, title: 'Ancienne annonce', status: 'CANCELLED' }
    const adapter = transport(config => {
      if (config.url === '/requests/me') return config.params.page === 0 ? list([record], 0, 21, 2) : list([previous], 1, 21, 2)
      if (config.url === '/requests/41' && config.method === 'get') return record
      if (config.url === '/requests/41' && config.method === 'put') return record = { ...record, ...JSON.parse(config.data) }
      if (config.url === '/requests/41/status' && config.method === 'patch') return record = { ...record, ...JSON.parse(config.data) }
      throw new Error('Route inattendue')
    })
    render(view('/annonces'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir le détail de Don à Rabat' }))
    expect(await within(screen.getByRole('dialog')).findByText('Masquée par la modération')).toBeTruthy()
    await screen.findByText('alice@example.test')
    fireEvent.click(actions('Modifier'))
    enter('Titre de l’annonce', 'Don actualisé')
    fireEvent.click(actions('Enregistrer les modifications'))
    await screen.findByText('Annonce mise à jour.')
    const put = adapter.mock.calls.find(([config]) => config.method === 'put')?.[0]
    expect(JSON.parse(put?.data)).toEqual({ title: 'Don actualisé', bloodType: 'O_POS', city: 'Rabat', urgencyLevel: 'NORMAL',
      description: 'Entrée côté nord', collectionCenter: 'Centre de Rabat', phone: null, contactEmail: 'alice@example.test', shareContact: true })
    fireEvent.click(actions(action))
    fireEvent.click(actions('Revenir'))
    expect(adapter.mock.calls.some(([config]) => config.method === 'patch')).toBe(false)
    fireEvent.click(actions(action))
    fireEvent.click(actions(confirm))
    await screen.findByText(`Annonce ${label.toLowerCase()}.`)
    const patch = adapter.mock.calls.find(([config]) => config.method === 'patch')?.[0]
    expect(JSON.parse(patch?.data)).toEqual({ status })
    expect(screen.queryByRole('button', { name: 'Modifier' })).toBeNull()
    fireEvent.click(actions('Retour à mes annonces'))
    expect(await screen.findByText(label)).toBeTruthy()
    fireEvent.click(actions('Suivante'))
    expect(await screen.findByText('Annulée')).toBeTruthy()
    expect(screen.getByRole('heading', { name: 'Historique' })).toBeTruthy()
  })

  it('affiche les erreurs serveur 400, 409 et 404 tout en relisant l’état après conflit', async () => {
    let record = own
    const adapter = transport(config => {
      if (config.url === '/requests/me') return list([record])
      if (config.url === '/requests/41' && config.method === 'get') return record
      if (config.method === 'put') return reject(config, 400, 'VALIDATION_ERROR')
      if (config.url === '/requests/41/status') {
        record = { ...record, status: 'CANCELLED' }
        return reject(config, 409, 'INVALID_TRANSITION')
      }
      if (config.url === '/donors') return list([donor])
      return reject(config, 404, 'NOT_FOUND')
    })
    render(view('/annonces'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir le détail de Don à Rabat' }))
    fireEvent.click(await screen.findByRole('button', { name: 'Modifier' }))
    enter('Titre de l’annonce', 'Titre à corriger')
    fireEvent.click(actions('Enregistrer les modifications'))
    expect(await screen.findByText('Vérifiez les informations saisies.')).toBeTruthy()
    expect(screen.getByLabelText('Titre de l’annonce')).toHaveProperty('value', 'Titre à corriger')
    fireEvent.click(actions('Abandonner la modification'))
    fireEvent.click(actions('Annuler l’annonce'))
    fireEvent.click(actions('Confirmer l’annulation'))
    expect(await screen.findByText(/L’état a changé/)).toBeTruthy()
    expect(await within(screen.getByRole('dialog')).findByText('Annulée')).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Modifier' })).toBeNull()
    const patch = adapter.mock.calls.find(([config]) => config.method === 'patch')?.[0]
    expect(JSON.parse(patch?.data)).toEqual({ status: 'CANCELLED' })
    fireEvent.click(actions('Retour à mes annonces'))
    fireEvent.click(screen.getByRole('link', { name: 'Trouver un donneur' }))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir le profil de Donneur Rabat' }))
    expect(await screen.findByText('Cette ressource est introuvable ou inaccessible.')).toBeTruthy()
  })

  it('écarte un détail privé arrivé après un changement de session', async () => {
    let release!: (request: RequestOwn) => void
    const pending = new Promise<RequestOwn>(resolve => { release = resolve })
    const adapter = transport(config => {
      if (config.url === '/requests/41') return pending
      return list(config.headers.get('Authorization') === 'Bearer A' ? [own] : [])
    })
    const app = render(view('/annonces'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir le détail de Don à Rabat' }))
    await waitFor(() => expect(adapter.mock.calls.some(([config]) => config.url === '/requests/41')).toBe(true))
    const oldCall = adapter.mock.calls.find(([config]) => config.url === '/requests/41')?.[0]
    clerk.session = { id: 'B', getToken: async () => 'B' }
    app.rerender(view('/annonces'))
    await screen.findByText('Vous n’avez encore publié aucune annonce.')
    await act(async () => release(own))
    expect(oldCall?.signal?.aborted).toBe(true)
    expect(screen.queryByText('alice@example.test')).toBeNull()
    expect(screen.queryByRole('heading', { name: 'Don à Rabat' })).toBeNull()
  })

  it('sollicite un donneur avec une annonce accessible, gère un doublon et confirme le signalement après POST', async () => {
    let sent = false
    let finishReport!: (report: { id: number }) => void
    const reportResponse = new Promise<{ id: number }>(resolve => { finishReport = resolve })
    const adapter = transport(config => {
      if (config.url === '/donors') return list([donor])
      if (config.url === '/donors/7') return donor
      if (config.url === '/requests/me') return list([
        { ...own, moderatedHidden: false }, { ...own, id: 42, title: 'Masquée' },
        { ...own, id: 43, title: 'Clôturée', status: 'CLOSED', moderatedHidden: false },
      ])
      if (config.url === '/interactions') {
        if (sent) return reject(config, 409, 'DUPLICATE_INTERACTION')
        sent = true
        return solicitation
      }
      if (config.url === '/reports') return reportResponse
      throw new Error('Route inattendue')
    })
    render(view('/donneurs'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir le profil de Donneur Rabat' }))
    for (const expected of ['Sollicitation envoyée.', 'Une sollicitation identique est déjà en attente.']) {
      fireEvent.click(await screen.findByRole('button', { name: 'Envoyer une sollicitation' }))
      await screen.findByRole('option', { name: own.title })
      expect(screen.queryByRole('option', { name: 'Masquée' })).toBeNull()
      expect(screen.queryByRole('option', { name: 'Clôturée' })).toBeNull()
      enter('Annonce associée (facultative)', '41')
      enter('Message (facultatif)', '  Pouvez-vous aider ? ')
      fireEvent.click(actions('Envoyer'))
      expect(await screen.findByText(expected)).toBeTruthy()
    }
    const posts = adapter.mock.calls.filter(([config]) => config.url === '/interactions')
    expect(posts.map(([config]) => JSON.parse(config.data))).toEqual(Array(2).fill({
      type: 'SOLICITATION', receiverId: 7, bloodRequestId: 41, message: 'Pouvez-vous aider ?',
    }))
    fireEvent.click(actions('Annuler'))
    fireEvent.click(actions('Signaler le profil'))
    enter('Motif du signalement', '  Contenu trompeur.  ')
    fireEvent.click(actions('Confirmer le signalement'))
    expect(screen.queryByText('Signalement envoyé.')).toBeNull()
    await act(async () => finishReport({ id: 22 }))
    expect(await screen.findByText('Signalement envoyé.')).toBeTruthy()
    const report = adapter.mock.calls.find(([config]) => config.url === '/reports')?.[0]
    expect(JSON.parse(report?.data)).toEqual({ targetType: 'DONOR_PROFILE', targetId: 7, reason: 'Contenu trompeur.' })
  })

  it('conserve la pagination serveur des flux mixtes et permet le refus ou l’annulation selon le sens', async () => {
    const adapter = transport(config => {
      if (config.url === '/interactions') {
        if (config.params.direction === 'sent') return list([solicitation, { ...offer, id: 90, receiverDisplayName: 'Personne hors filtre' }])
        return config.params.page === 0 ? list([{ ...solicitation, receiverId: 1 }], 0, 21, 2) : list([offer], 1, 21, 2)
      }
      if (config.url === '/interactions/81/status') return { ...offer, status: 'REJECTED' }
      if (config.url === '/interactions/80/status') return { ...solicitation, status: 'CANCELLED' }
      throw new Error('Route inattendue')
    })
    render(view('/interactions'))
    expect(await screen.findByRole('heading', { name: 'Aucune proposition sur cette page' })).toBeTruthy()
    expect(screen.getByRole('tab', { name: 'Propositions d’aide reçues' }).getAttribute('aria-selected')).toBe('true')
    expect(screen.queryByText(/21 propositions/)).toBeNull()
    fireEvent.click(actions('Suivante'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir les détails' }))
    expect(screen.getByText(offer.message!)).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Annuler l’envoi' })).toBeNull()
    fireEvent.click(actions('Refuser'))
    fireEvent.click(actions('Confirmer'))
    const dialog = screen.getByRole('dialog')
    expect(await within(dialog).findByText('Refusée')).toBeTruthy()
    expect(within(dialog).queryByRole('button', { name: 'Accepter' })).toBeNull()
    fireEvent.click(within(dialog).getByRole('button', { name: 'Fermer' }))
    fireEvent.keyDown(screen.getByRole('tab', { name: 'Propositions d’aide reçues' }), { key: 'ArrowRight' })
    fireEvent.click(await screen.findByRole('button', { name: 'Voir les détails' }))
    expect(screen.queryByText('Personne hors filtre')).toBeNull()
    expect(screen.queryByRole('button', { name: 'Refuser' })).toBeNull()
    fireEvent.click(actions('Annuler l’envoi'))
    fireEvent.click(actions('Confirmer'))
    expect(await within(screen.getByRole('dialog')).findByText('Annulée')).toBeTruthy()
    expect(adapter.mock.calls.filter(([config]) => config.method === 'patch').map(([config]) => [config.url, JSON.parse(config.data)]))
      .toEqual([['/interactions/81/status', { status: 'REJECTED' }], ['/interactions/80/status', { status: 'CANCELLED' }]])
    expect(adapter.mock.calls.filter(([config]) => config.url === '/interactions').map(([config]) => config.params)).toEqual([
      { direction: 'received', page: 0, size: 20 }, { direction: 'received', page: 1, size: 20 },
      { direction: 'sent', page: 0, size: 20 },
    ])
  })

  it('accepte sans partage automatique, exige le consentement pour un PUT et retire le partage via DELETE', async () => {
    const accepted = { ...offer, status: 'ACCEPTED' }
    let canRead = true
    const adapter = transport(config => {
      if (config.url === '/interactions') return list([offer])
      if (config.url === '/interactions/81/status') return accepted
      if (config.url === '/interactions/81/contact-share') {
        if (config.method === 'get') {
          if (!canRead) return reject(config, 404, 'NOT_FOUND')
          return { fromUserId: 7, contactEmail: 'nora@example.test' }
        }
        if (config.method === 'delete') canRead = false
        return undefined
      }
      throw new Error('Route inattendue')
    })
    render(view('/interactions'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir les détails' }))
    expect(screen.queryByLabelText('Téléphone à partager')).toBeNull()
    fireEvent.click(actions('Accepter'))
    fireEvent.click(actions('Confirmer'))
    expect(await screen.findByRole('link', { name: 'nora@example.test' })).toBeTruthy()
    expect(adapter.mock.calls.some(([config]) => config.method === 'put')).toBe(false)
    enter('Téléphone à partager', '+212 612 345 678')
    fireEvent.click(actions('Partager mes coordonnées'))
    expect(screen.getByRole('alert').textContent).toMatch(/Cochez la case/)
    expect(adapter.mock.calls.some(([config]) => config.method === 'put')).toBe(false)
    fireEvent.click(screen.getByRole('checkbox', { name: /Je consens/ }))
    fireEvent.click(actions('Partager mes coordonnées'))
    expect(await screen.findByText('Vos coordonnées ont été partagées.')).toBeTruthy()
    expect(screen.getByLabelText('Téléphone à partager')).toHaveProperty('value', '')
    fireEvent.click(actions('Retirer mon partage'))
    expect(screen.queryByRole('link', { name: 'nora@example.test' })).toBeNull()
    expect(await screen.findByText('Votre partage a été retiré.')).toBeTruthy()
    fireEvent.click(actions('Consulter les coordonnées'))
    expect(await screen.findByText(/Aucune coordonnée de l’autre participant/)).toBeTruthy()
    const writes = adapter.mock.calls.map(([config]) => config).filter(config => config.url?.endsWith('/contact-share') && config.method !== 'get')
    expect(writes.map(config => config.method)).toEqual(['put', 'delete'])
    expect(JSON.parse(writes[0].data)).toEqual({ consent: true, phone: '+212 612 345 678' })
  })

  it('annule une lecture de coordonnées au retrait et à la relève de session, même si le transport répond ensuite', async () => {
    const replies: Array<(contact: { fromUserId: number; contactEmail: string }) => void> = []
    const adapter = transport(config => {
      if (config.url === '/interactions') return list(config.headers.get('Authorization') === 'Bearer A' ? [{ ...offer, status: 'ACCEPTED' }] : [])
      if (config.method === 'delete') return undefined
      return new Promise(resolve => { replies.push(resolve) })
    })
    const app = render(view('/interactions'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir les détails' }))
    await waitFor(() => expect(replies).toHaveLength(1))
    fireEvent.click(actions('Retirer mon partage'))
    await screen.findByText('Votre partage a été retiré.')
    await act(async () => replies[0]({ fromUserId: 7, contactEmail: 'retard@example.test' }))
    expect(screen.queryByRole('link', { name: 'retard@example.test' })).toBeNull()
    fireEvent.click(actions('Consulter les coordonnées'))
    await waitFor(() => expect(replies).toHaveLength(2))
    fireEvent.click(actions('Fermer'))
    await act(async () => replies[1]({ fromUserId: 7, contactEmail: 'ferme@example.test' }))
    fireEvent.click(actions('Voir les détails'))
    await waitFor(() => expect(replies).toHaveLength(3))
    expect(screen.queryByRole('link', { name: 'ferme@example.test' })).toBeNull()
    clerk.session = { id: 'B', getToken: async () => 'B' }
    app.rerender(view('/interactions'))
    await screen.findByRole('heading', { name: 'Aucune proposition sur cette page' })
    await act(async () => replies[2]({ fromUserId: 7, contactEmail: 'ancienne-session@example.test' }))
    expect(screen.queryByRole('link', { name: 'ancienne-session@example.test' })).toBeNull()
    const reads = adapter.mock.calls.filter(([config]) => config.method === 'get' && config.url?.endsWith('/contact-share'))
    expect(reads).toHaveLength(3)
    expect(reads.every(([config]) => config.signal?.aborted)).toBe(true)
    expect(adapter.mock.calls.some(([config]) => config.method === 'put')).toBe(false)
  })

  it('efface les coordonnées affichées quand le serveur refuse le partage après un changement d’état', async () => {
    const adapter = transport(config => {
      if (config.url === '/interactions') return list([{ ...offer, status: 'ACCEPTED' }])
      if (config.method === 'get') return { fromUserId: 7, contactEmail: 'prive@example.test' }
      return reject(config, 409, 'INVALID_TRANSITION')
    })
    render(view('/interactions'))
    fireEvent.click(await screen.findByRole('button', { name: 'Voir les détails' }))
    await screen.findByRole('link', { name: 'prive@example.test' })
    enter('Email à partager', 'contact@example.test')
    fireEvent.click(screen.getByRole('checkbox', { name: /Je consens/ }))
    fireEvent.click(actions('Partager mes coordonnées'))
    expect(await screen.findByText(/L’état a changé/)).toBeTruthy()
    expect(screen.queryByRole('link', { name: 'prive@example.test' })).toBeNull()
    expect(screen.getByLabelText('Email à partager')).toHaveProperty('value', '')
    expect(adapter.mock.calls.filter(([config]) => config.method === 'put')).toHaveLength(1)
  })

  it('affiche les totaux complets et un aperçu ordonné des interactions sans afficher de coordonnées', async () => {
    const adapter = transport(config => {
      if (config.url === '/donors') return list([{ ...donor, phone: '+212 612 345 678' }], 0, 87, 87)
      if (config.url === '/requests/me') return list([own], 0, 12, 4)
      if (config.url === '/interactions' && config.params.direction === 'received') return list([
        { ...offer, id: 90, senderDisplayName: 'Hors aperçu', type: 'SOLICITATION' }, offer,
      ], 0, 32, 6)
      if (config.url === '/interactions') return list([
        { ...solicitation, receiverDisplayName: 'Karim', createdAt: '2026-12-13T13:00:00Z' },
      ], 0, 22, 4)
      throw new Error('Route inattendue')
    })
    render(view())
    const nav = within(await screen.findByRole('navigation', { name: 'Raccourcis demandeur' }))
    expect((await nav.findByRole('link', { name: /Trouver un donneur.*87 dans l’annuaire/ })).getAttribute('href')).toBe('/account/requester/donneurs')
    expect((await nav.findByRole('link', { name: /Mes annonces.*12 au total/ })).getAttribute('href')).toBe('/account/requester/annonces')
    expect(nav.getByRole('link', { name: /Créer une annonce/ }).getAttribute('href')).toBe('/account/requester/creer')
    expect(nav.getByRole('link', { name: /Mes interactions/ }).getAttribute('href')).toBe('/account/requester/interactions')
    const activity = within(screen.getByRole('region', { name: 'Interactions récentes' }))
    await activity.findByText('Karim')
    await activity.findByText('Nora')
    expect(activity.getAllByRole('listitem').map(item => item.querySelector('strong')?.textContent)).toEqual(['Karim', 'Nora'])
    expect(activity.queryByText('Hors aperçu')).toBeNull()
    expect(activity.queryByText(/32 propositions|22 sollicitations|Je peux aider/)).toBeNull()
    expect(screen.queryByText('alice@example.test')).toBeNull()
    expect(screen.queryByText('+212 612 345 678')).toBeNull()
    expect(screen.getByText('Don à Rabat')).toBeTruthy()
    expect(adapter.mock.calls.some(([config]) => config.url?.endsWith('/contact-share'))).toBe(false)
  })

  it('affiche le chargement et tolère un seul flux en erreur avant sa relance', async () => {
    let failed = false
    let finishLoading!: (data: Page<RequestOwn>) => void
    const loading = new Promise<Page<RequestOwn>>(resolve => { finishLoading = resolve })
    transport(config => {
      if (config.url === '/requests/me') return loading
      if (config.url === '/interactions' && config.params.direction === 'received') return list([offer])
      if (config.url === '/interactions' && !failed) {
        failed = true
        return reject(config, 503, 'UNAVAILABLE')
      }
      return list([])
    })
    render(view())
    expect(await screen.findByText('Chargement des annonces…')).toBeTruthy()
    expect(await screen.findByText('Aucun donneur disponible pour le moment.')).toBeTruthy()
    expect(await screen.findByText('Nora')).toBeTruthy()
    expect(await screen.findByText('Les interactions envoyées sont indisponibles.')).toBeTruthy()
    fireEvent.click(actions('Réessayer les interactions envoyées'))
    await waitFor(() => expect(screen.queryByText('Les interactions envoyées sont indisponibles.')).toBeNull())
    await act(async () => finishLoading(list([])))
    expect(await screen.findByText('Vos annonces publiées apparaîtront ici.')).toBeTruthy()
    expect(screen.getByText('Nora')).toBeTruthy()
  })

  it('isole les aperçus du tableau de bord après un changement de session', async () => {
    let release!: (data: Page<RequestOwn>) => void
    const old = new Promise<Page<RequestOwn>>(resolve => { release = resolve })
    const adapter = transport(config => config.url === '/requests/me' && config.headers.get('Authorization') === 'Bearer A' ? old : list([]))
    const app = render(view())
    await waitFor(() => expect(adapter.mock.calls.some(([config]) => config.url === '/requests/me')).toBe(true))
    const oldSignal = adapter.mock.calls.find(([config]) => config.url === '/requests/me')?.[0].signal
    clerk.session = { id: 'B', getToken: async () => 'B' }
    app.rerender(view())
    expect(await screen.findByText('Bonjour, Bob.')).toBeTruthy()
    await screen.findByText('Vos annonces publiées apparaîtront ici.')
    await act(async () => release(list([own], 0, 12, 4)))
    expect(oldSignal?.aborted).toBe(true)
    expect(screen.queryByText(own.title)).toBeNull()
    expect(screen.queryByText('12 au total')).toBeNull()
  })
})
