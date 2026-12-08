import { cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import HomePage from '../pages/HomePage'

afterEach(cleanup)

describe('HomePage responsive navigation', () => {
  it('exposes an accessible mobile menu and closes it after selecting an anchor', () => {
    render(<HomePage />)

    const menuButton = screen.getByRole('button', { name: 'Ouvrir le menu' })
    expect(menuButton.getAttribute('aria-expanded')).toBe('false')
    expect(menuButton.getAttribute('aria-controls')).toBe('primary-navigation')

    fireEvent.click(menuButton)
    expect(screen.getByRole('button', { name: 'Fermer le menu' }).getAttribute('aria-expanded')).toBe('true')

    fireEvent.click(within(screen.getByRole('navigation', { name: 'Navigation principale' }))
      .getByRole('link', { name: 'BloodLink — Accueil' }))
    expect(screen.getByRole('button', { name: 'Ouvrir le menu' }).getAttribute('aria-expanded')).toBe('false')

    fireEvent.click(screen.getByRole('button', { name: 'Ouvrir le menu' }))
    fireEvent.click(within(screen.getByRole('navigation', { name: 'Navigation principale' }))
      .getByRole('link', { name: 'Fonctionnement' }))
    expect(screen.getByRole('button', { name: 'Ouvrir le menu' }).getAttribute('aria-expanded')).toBe('false')
    expect(document.getElementById('how-it-works')).toBeTruthy()
  })
})
