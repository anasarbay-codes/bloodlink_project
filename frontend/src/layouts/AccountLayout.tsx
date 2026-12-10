import type { PropsWithChildren, ReactNode } from 'react'
import Logo from '../components/common/Logo'
import ThemeToggle from '../components/common/ThemeToggle'
import useTheme from '../hooks/useTheme'
import '../styles/theme.css'
import '../styles/account.css'
import '../styles/workspaces.css'

export default function AccountLayout({ children, accountMenu }: PropsWithChildren<{ accountMenu: ReactNode }>) {
  const { theme, toggleTheme } = useTheme()

  return (
    <div className="account-layout" data-theme={theme}>
      <header className="account-layout__header">
        <Logo href="/" />
        <div className="account-layout__actions">
          <ThemeToggle theme={theme} onToggle={toggleTheme} />
          {accountMenu}
        </div>
      </header>
      <main className="account-layout__main">{children}</main>
    </div>
  )
}
