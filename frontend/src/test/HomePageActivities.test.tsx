import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import HomePage from '../pages/HomePage'

afterEach(cleanup)

describe('HomePage activity choices', () => {
  it('presents donor and requester activities under one account', () => {
    render(<HomePage />)

    expect(screen.getByRole('heading', { name: 'Je souhaite donner du sang' })).toBeTruthy()
    expect(screen.getByRole('heading', { name: "J'ai besoin de sang" })).toBeTruthy()
    expect(screen.getByText(/Les activités de donneur et de demandeur sont accessibles avec le même compte utilisateur/i)).toBeTruthy()
    expect(screen.getByText(/Un même compte utilisateur permet d’accéder aux deux activités/i)).toBeTruthy()
    expect(screen.getByRole('link', { name: 'M’inscrire comme donneur' }).getAttribute('href')).toBe('/sign-up')
    expect(screen.getByRole('link', { name: 'M’inscrire pour une demande' }).getAttribute('href')).toBe('/sign-up')
  })
})
