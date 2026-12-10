import axios from 'axios'
import type { Account, UserMode } from '../types/user'
import { createBloodlinkApi } from './bloodlink'

export function createAccountApi(getToken: () => Promise<string | null>, signal: AbortSignal) {
  const client = axios.create({
    baseURL: import.meta.env.VITE_API_URL,
    timeout: 10000,
    allowAbsoluteUrls: false,
  })
  client.interceptors.request.use(async (request) => {
    const token = await getToken()
    if (signal.aborted) throw new axios.CanceledError()
    if (!token) throw new Error('SESSION_UNAVAILABLE')
    request.headers.set('Authorization', 'Bearer ' + token)
    return request
  })
  return {
    workspaces: createBloodlinkApi(client, signal),
    me: () => client.get<Account>('/users/me', { signal }).then(response => response.data),
    onboard: (activeMode: UserMode, displayName?: string) =>
      client.post<Account>('/users/onboarding', { activeMode, displayName }, { signal }).then(response => response.data),
    switchMode: (activeMode: UserMode) =>
      client.patch<Account>('/users/me/mode', { activeMode }, { signal }).then(response => response.data),
  }
}

export function accountError(error: unknown) {
  return axios.isAxiosError<{ code?: string }>(error) ? error.response?.data?.code : undefined
}
