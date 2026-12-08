import { Moon, Sun } from 'lucide-react'
import type { Theme } from '../../hooks/useTheme'

type ThemeToggleProps = {
  theme: Theme
  onToggle: () => void
}

export default function ThemeToggle({ theme, onToggle }: ThemeToggleProps) {
  const nextTheme = theme === 'light' ? 'sombre' : 'clair'
  const Icon = theme === 'light' ? Moon : Sun

  return (
    <button
      className="theme-toggle"
      type="button"
      onClick={onToggle}
      aria-label={`Activer le mode ${nextTheme}`}
      aria-pressed={theme === 'dark'}
    >
      <Icon aria-hidden="true" size={18} />
      <span>{theme === 'light' ? 'Mode sombre' : 'Mode clair'}</span>
    </button>
  )
}
