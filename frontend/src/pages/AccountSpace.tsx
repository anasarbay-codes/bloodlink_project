import { useState } from 'react'
import type { Account, UserMode } from '../types/user'

const labels: Record<UserMode, string> = { DONOR: 'Donneur', REQUESTER: 'Demandeur' }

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
  return <section>
    <h1>Comment souhaitez-vous utiliser BloodLink ?</h1>
    <button disabled={busy} onClick={() => void choose('DONOR')}>Donner du sang</button>{' '}
    <button disabled={busy} onClick={() => void choose('REQUESTER')}>Chercher un donneur</button>
    {error && <p role="alert">Le choix n’a pas été confirmé. Réessayez.</p>}
  </section>
}

export function AccountSpace({ account, changeMode }: {
  account: Account
  changeMode: (mode: UserMode) => Promise<void>
}) {
  const [error, setError] = useState(false)
  const [busy, setBusy] = useState(false)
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
  if (account.role === 'ADMIN') return <h1>Espace administration</h1>
  return <section>
    <h1>Espace {labels[account.activeMode].toLowerCase()}</h1>
    <p>Bonjour, {account.displayName}.</p>
    {account.activeMode === 'DONOR' && <p>Un profil donneur sera nécessaire pour publier votre disponibilité.</p>}
    <button disabled={busy} onClick={() => void change()}>Passer en mode {labels[next].toLowerCase()}</button>
    {error && <p role="alert">Le changement de mode n’a pas été confirmé. Réessayez.</p>}
  </section>
}
