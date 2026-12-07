import { useLayoutEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { createAccountApi } from '../api/axios'

type AccountApi = ReturnType<typeof createAccountApi>

export default function ApiAuthBridge({ getToken, children }: {
  getToken: () => Promise<string | null>
  children: (api: AccountApi) => ReactNode
}) {
  const [binding, setBinding] = useState<{ api: AccountApi; signal: AbortSignal; getToken: typeof getToken }>()
  useLayoutEffect(() => {
    const controller = new AbortController()
    const api = createAccountApi(getToken, controller.signal)
    queueMicrotask(() => {
      if (!controller.signal.aborted) setBinding({ api, signal: controller.signal, getToken })
    })
    return () => controller.abort()
  }, [getToken])

  return binding && !binding.signal.aborted && binding.getToken === getToken
    ? children(binding.api)
    : <p role="status">Chargement du compte…</p>
}
