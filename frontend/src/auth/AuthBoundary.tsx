import { UserButton, useSession, useUser } from '@clerk/react'
import { useQuery, QueryClient, QueryClientProvider, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { useCallback, useLayoutEffect, useState } from 'react'
import { useOutletContext } from 'react-router-dom'
import { accountError, createAccountApi } from '../api/axios'
import AccountLayout from '../layouts/AccountLayout'
import type { ProtectedRouteContext } from '../routes/ProtectedRoute'
import { AccountSpace, OnboardingPage } from '../pages/AccountSpace'
import type { UserMode } from '../types/user'
import ApiAuthBridge from './ApiAuthBridge'

type AccountApi = ReturnType<typeof createAccountApi>
const accountKey = ['account'] as const

function SessionAccount({ api }: { api: AccountApi }) {
  const cache = useQueryClient()
  const { user } = useUser()
  const [accessDenied, setAccessDenied] = useState<string>()
  const account = useQuery({
    queryKey: accountKey,
    queryFn: api.me,
    retry: false,
    refetchOnWindowFocus: 'always',
  })
  const code = accessDenied ?? accountError(account.error)
  function hideAfterAccessRefusal(error: unknown) {
    const refusal = accountError(error)
    if (refusal === 'ACCOUNT_SUSPENDED' || refusal === 'UNAUTHENTICATED' || refusal === 'EMAIL_NOT_VERIFIED') {
      setAccessDenied(refusal)
      return true
    }
    return false
  }
  if (account.isPending) return <p role="status">Chargement du compte…</p>
  if (code === 'UNAUTHENTICATED' || account.error?.message === 'SESSION_UNAVAILABLE') {
    return <p role="alert">Session refusée. Déconnectez-vous puis reconnectez-vous.</p>
  }
  if (code === 'ACCOUNT_SUSPENDED') return <p role="alert">Votre compte est suspendu.</p>
  if (code === 'EMAIL_NOT_VERIFIED') return <p role="alert">Vérifiez votre adresse email dans votre compte Clerk.</p>
  if (code === 'PROFILE_NOT_FOUND') return <OnboardingPage submit={async (mode) => {
    try {
      const result = await api.onboard(mode, user?.fullName?.trim() || undefined)
      await cache.cancelQueries({ queryKey: accountKey })
      cache.setQueryData(accountKey, result)
    } catch (error) {
      hideAfterAccessRefusal(error)
      throw error
    }
  }} />
  if (!account.data) return <p role="alert">Compte indisponible.{' '}
    <button onClick={() => void account.refetch()}>Réessayer</button>
  </p>

  return <AccountSpace account={account.data} api={api.workspaces} changeMode={async (mode: UserMode) => {
    try {
      const result = await api.switchMode(mode)
      await cache.cancelQueries({ queryKey: accountKey })
      cache.setQueryData(accountKey, result)
    } catch (error) {
      if (hideAfterAccessRefusal(error)) throw error
      const status = isAxiosError(error) ? error.response?.status : undefined
      if (!status || status >= 500 || status === 401 || status === 403) {
        const refreshed = await account.refetch()
        if (refreshed.data?.activeMode === mode && !refreshed.isError) return
      }
      throw error
    }
  }} />
}

function SessionSpace({ session }: { session: NonNullable<ReturnType<typeof useSession>['session']> }) {
  const [cache] = useState(() => new QueryClient())
  const getToken = useCallback(() => session.getToken(), [session])

  useLayoutEffect(() => () => {
    void cache.cancelQueries()
    cache.clear()
  }, [cache])

  return <QueryClientProvider client={cache}>
    <AccountLayout accountMenu={<UserButton />}>
      <ApiAuthBridge getToken={getToken}>{api => <SessionAccount api={api} />}</ApiAuthBridge>
    </AccountLayout>
  </QueryClientProvider>
}

export default function AuthBoundary() {
  const { session } = useOutletContext<ProtectedRouteContext>()
  return <SessionSpace key={session.id} session={session} />
}
