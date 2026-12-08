import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import HomePage from '../pages/HomePage'

afterEach(cleanup)
beforeEach(() => window.localStorage.clear())

describe('HomePage theme preference', () => {
  it('defaults to Light Mode and persists a selected Dark Mode', async () => {
    const firstRender = render(<HomePage />)
    const root = firstRender.container.querySelector('.public-homepage')

    expect(root?.getAttribute('data-theme')).toBe('light')
    fireEvent.click(screen.getByRole('button', { name: 'Activer le mode sombre' }))
    expect(root?.getAttribute('data-theme')).toBe('dark')
    await waitFor(() => expect(window.localStorage.getItem('bloodlink-theme')).toBe('dark'))
    firstRender.unmount()

    render(<HomePage />)
    expect(document.querySelector('.public-homepage')?.getAttribute('data-theme')).toBe('dark')
    expect(screen.getByRole('button', { name: 'Activer le mode clair' })).toBeTruthy()
  })

  it('remains usable in Light Mode when the saved preference cannot be read', () => {
    const warning = vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new DOMException('Storage unavailable', 'SecurityError')
    })

    render(<HomePage />)

    expect(document.querySelector('.public-homepage')?.getAttribute('data-theme')).toBe('light')
    expect(screen.getByRole('button', { name: 'Activer le mode sombre' })).toBeTruthy()
    expect(warning).toHaveBeenCalled()
    vi.restoreAllMocks()
  })
})
