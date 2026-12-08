import type { PropsWithChildren } from 'react'
import AuthPresentation from '../components/auth/AuthPresentation'
import Logo from '../components/common/Logo'
import ThemeToggle from '../components/common/ThemeToggle'
import useTheme from '../hooks/useTheme'
import '../styles/theme.css'
import '../styles/auth.css'

export default function AuthLayout({ children }: PropsWithChildren) {
  const { theme, toggleTheme } = useTheme()

  return (
    <div className="auth-layout" data-theme={theme}>
      <section className="auth-layout__section" aria-label="Authentification BloodLink">
        <header className="auth-layout__toolbar">
          <Logo href="/" />
          <div className="auth-layout__toolbar-actions">
            <a className="auth-layout__home-link" href="/">Retour à l’accueil</a>
            <ThemeToggle theme={theme} onToggle={toggleTheme} />
          </div>
        </header>
        <main className="auth-layout__main">{children}</main>
      </section>
      <AuthPresentation />
    </div>
  )
}
