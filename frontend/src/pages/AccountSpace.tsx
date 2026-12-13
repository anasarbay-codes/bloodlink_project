import { useState } from 'react'
import { HeartPulse, Search } from 'lucide-react'
import { Navigate, useParams } from 'react-router-dom'
import AccountNavigation from '../components/common/AccountNavigation'
import type { BloodlinkApi } from '../api/bloodlink'
import type { Account, UserMode } from '../types/user'
import AdminReportsPage from './admin/AdminReportsPage'
import BloodRequestsPage from './donor/BloodRequestsPage'
import DonorDashboard from './donor/DonorDashboard'
import DonorInteractionsPage from './donor/DonorInteractionsPage'
import DonorProfilePage from './donor/DonorProfilePage'
import CreateRequestPage from './requester/CreateRequestPage'
import DonorDirectoryPage from './requester/DonorDirectoryPage'
import OwnRequestsPage from './requester/OwnRequestsPage'
import RequesterDashboard from './requester/RequesterDashboard'
import RequesterInteractionsPage from './requester/RequesterInteractionsPage'

const memberSpaces = {
  DONOR: { slug: 'donor', label: 'Donneur', icon: HeartPulse },
  REQUESTER: { slug: 'requester', label: 'Demandeur', icon: Search },
}

const adminSpace = { slug: 'admin', label: 'administration' }

export function OnboardingPage({ submit }: { submit: (mode: UserMode) => Promise<void> }) {
  const [error, setError] = useState(false)
  const [busy, setBusy] = useState(false)
  async function choose(mode: UserMode) {
    setBusy(true)
    setError(false)
    try {
      await submit(mode)
    } catch {
      setError(true)
    } finally {
      setBusy(false)
    }
  }
  return <section className="account-panel">
    <h1>Comment souhaitez-vous utiliser BloodLink ?</h1>
    <div className="account-panel__actions">
      <button className="account-action" type="button" disabled={busy} onClick={() => void choose('DONOR')}>
        Donner du sang
      </button>
      <button className="account-action" type="button" disabled={busy} onClick={() => void choose('REQUESTER')}>
        Chercher un donneur
      </button>
    </div>
    {error && <p role="alert">Le choix n’a pas été confirmé. Réessayez.</p>}
  </section>
}

export function AccountSpace({ account, api, changeMode }: {
  account: Account
  api: BloodlinkApi
  changeMode: (mode: UserMode) => Promise<void>
}) {
  const { space, section } = useParams<'space' | 'section'>()
  const [error, setError] = useState(false)
  const [busy, setBusy] = useState(false)
  const isAdmin = account.role === 'ADMIN'
  const isDonor = !isAdmin && account.activeMode === 'DONOR'
  const current = isAdmin ? adminSpace : memberSpaces[account.activeMode]
  const dashboardPath = `/account/${current.slug}`
  const next = account.activeMode === 'DONOR' ? 'REQUESTER' : 'DONOR'
  async function change() {
    setBusy(true)
    setError(false)
    try {
      await changeMode(next)
    } catch {
      setError(true)
    } finally {
      setBusy(false)
    }
  }
  const sections = isAdmin ? [] : isDonor ? ['demandes', 'interactions', 'profil'] : ['donneurs', 'annonces', 'creer', 'interactions']
  if (space !== current.slug || (section && !sections.includes(section))) {
    return <Navigate to={dashboardPath} replace />
  }

  let page
  if (isAdmin) page = <AdminReportsPage api={api} />
  else if (isDonor) {
    switch (section) {
      case 'demandes': page = <BloodRequestsPage api={api} userId={account.id} />; break
      case 'interactions': page = <DonorInteractionsPage api={api} />; break
      case 'profil': page = <DonorProfilePage api={api} />; break
      default: page = <DonorDashboard api={api} displayName={account.displayName} />
    }
  } else {
    switch (section) {
      case 'donneurs': page = <DonorDirectoryPage api={api} accountId={account.id} />; break
      case 'annonces': page = <OwnRequestsPage api={api} accountId={account.id} />; break
      case 'creer': page = <CreateRequestPage api={api} />; break
      case 'interactions': page = <RequesterInteractionsPage api={api} accountId={account.id} />; break
      default: page = <RequesterDashboard api={api} accountId={account.id} displayName={account.displayName} />
    }
  }

  return <>
    <div className="workspace-shell">
      <aside className={isAdmin ? 'workspace-sidebar' : 'workspace-sidebar workspace-sidebar--member'}>
        {!isAdmin && <div className="workspace-mode" role="group" aria-label="Mode d’utilisation">
          {(['DONOR', 'REQUESTER'] as const).map(mode => {
            const { label, icon: Icon } = memberSpaces[mode]
            const active = account.activeMode === mode
            return <button key={mode} type="button" aria-pressed={active} disabled={busy}
              onClick={() => { if (!active && !busy) void change() }}>
              <Icon size={16} aria-hidden="true" />{label}
            </button>
          })}
        </div>}
        {busy && <p className="workspace-mode-status" role="status">Changement de mode…</p>}
        {error && <p className="workspace-mode-status" role="alert">Le changement de mode n’a pas été confirmé. Réessayez.</p>}
        <AccountNavigation dashboardPath={dashboardPath} mode={isAdmin ? 'ADMIN' : account.activeMode} />
      </aside>
      <div className="workspace-stack">{page}</div>
    </div>
  </>
}
