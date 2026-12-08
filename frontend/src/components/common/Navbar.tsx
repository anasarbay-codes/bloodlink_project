import { Menu, X } from 'lucide-react'
import { useState } from 'react'
import type { Theme } from '../../hooks/useTheme'
import Logo from './Logo'
import ThemeToggle from './ThemeToggle'

type NavbarProps = {
  theme: Theme
  onThemeToggle: () => void
}

export default function Navbar({ theme, onThemeToggle }: NavbarProps) {
  const [menuOpen, setMenuOpen] = useState(false)

  const closeMenu = () => setMenuOpen(false)

  return (
    <header className="site-header">
      <nav className="site-nav page-container" aria-label="Navigation principale">
        <Logo onClick={closeMenu} />
        <button
          className="site-nav__menu-toggle"
          type="button"
          aria-label={menuOpen ? 'Fermer le menu' : 'Ouvrir le menu'}
          aria-expanded={menuOpen}
          aria-controls="primary-navigation"
          onClick={() => setMenuOpen((isOpen) => !isOpen)}
        >
          {menuOpen ? <X aria-hidden="true" /> : <Menu aria-hidden="true" />}
        </button>
        <div
          className="site-nav__content"
          id="primary-navigation"
          data-open={menuOpen}
        >
          <div className="site-nav__links">
            <a href="#home" onClick={closeMenu}>Accueil</a>
            <a href="#how-it-works" onClick={closeMenu}>Fonctionnement</a>
            <a href="#why-bloodlink" onClick={closeMenu}>Pourquoi BloodLink</a>
          </div>
          <div className="site-nav__actions">
            <ThemeToggle theme={theme} onToggle={onThemeToggle} />
            <a className="button button--text" href="/sign-in" onClick={closeMenu}>Connexion</a>
            <a className="button button--primary button--small" href="/sign-up" onClick={closeMenu}>Inscription</a>
          </div>
        </div>
      </nav>
    </header>
  )
}
