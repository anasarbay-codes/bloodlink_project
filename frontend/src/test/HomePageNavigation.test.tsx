import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import HomePage from '../pages/HomePage'

afterEach(cleanup)

describe('HomePage authentication navigation', () => {
  it('uses only the existing Clerk routes for sign-in and registration actions', () => {
    render(<HomePage />)

    expect(screen.getAllByRole('link', { name: 'Connexion' })
      .every((link) => link.getAttribute('href') === '/sign-in')).toBe(true)
    expect(screen.getAllByRole('link', { name: /inscri|compte|donner du sang|demander du sang/i })
      .every((link) => link.getAttribute('href') === '/sign-up')).toBe(true)
    expect(screen.getByRole('link', { name: /créer un compte/i }).getAttribute('href')).toBe('/sign-up')
  })

  it('limits all links to the HomePage anchors and the two Clerk routes', () => {
    render(<HomePage />)

    const allowedDestinations = new Set([
      '#home',
      '#how-it-works',
      '#why-bloodlink',
      '/sign-in',
      '/sign-up',
    ])
    const destinations = screen.getAllByRole('link').map((link) => link.getAttribute('href'))

    expect(destinations.every((destination) => destination && allowedDestinations.has(destination))).toBe(true)
  })
})
