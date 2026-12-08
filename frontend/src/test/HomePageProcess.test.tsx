import { cleanup, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import HomePage from '../pages/HomePage'

afterEach(cleanup)

describe('HomePage donation process', () => {
  it('presents the three required steps in order and includes transfusion-center safeguards', () => {
    render(<HomePage />)

    const steps = within(screen.getByRole('list')).getAllByRole('heading', { level: 3 })
    expect(steps.map((step) => step.textContent)).toEqual([
      'Créer un compte',
      'Trouver une correspondance',
      'Participer au don via un centre de transfusion',
    ])
    expect(screen.getByText(/centre de transfusion, selon son évaluation et ses consignes/i)).toBeTruthy()
    expect(screen.queryByText(/échange direct|validation médicale/i)).toBeNull()
  })
})
