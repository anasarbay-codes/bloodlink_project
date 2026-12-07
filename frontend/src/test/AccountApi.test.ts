import axios, { AxiosHeaders } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { createAccountApi } from '../api/axios'

describe('Client Axios par session', () => {
  afterEach(() => vi.restoreAllMocks())

  function transport() {
    const adapter = vi.fn(async (config) => ({
      config, data: {}, status: 200, statusText: 'OK', headers: new AxiosHeaders(),
    }))
    const client = axios.create({ adapter })
    vi.spyOn(axios, 'create').mockReturnValue(client)
    return adapter
  }

  it('demande un jeton avant chaque appel et ne réutilise pas le précédent', async () => {
    const adapter = transport()
    const controller = new AbortController()
    const token = vi.fn<() => Promise<string>>().mockResolvedValueOnce('first').mockResolvedValueOnce('second')
    const api = createAccountApi(token, controller.signal)
    await api.me()
    await api.switchMode('REQUESTER')
    expect(adapter.mock.calls.map(([config]) => config.headers.get('Authorization')))
      .toEqual(['Bearer first', 'Bearer second'])
  })

  it('annule un appel si la session se termine pendant l’obtention du jeton', async () => {
    const adapter = transport()
    const controller = new AbortController()
    let release!: (token: string) => void
    const pending = new Promise<string>(resolve => { release = resolve })
    const api = createAccountApi(() => pending, controller.signal)
    const request = api.me()
    controller.abort()
    release('old-token')
    await expect(request).rejects.toMatchObject({ code: 'ERR_CANCELED' })
    expect(adapter).not.toHaveBeenCalled()
  })
})
