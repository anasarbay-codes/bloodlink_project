import { NavLink } from 'react-router-dom'
import { ArrowLeftRight, Droplets, LayoutDashboard, UserRound } from 'lucide-react'

const donorLinks = [
  { section: 'demandes', label: 'Demandes de sang', icon: Droplets },
  { section: 'interactions', label: 'Mes interactions', icon: ArrowLeftRight },
  { section: 'profil', label: 'Mon profil donneur', icon: UserRound },
] as const

export default function AccountNavigation({ dashboardPath, donor }: { dashboardPath: string; donor: boolean }) {
  return (
    <nav className="account-navigation" aria-label="Navigation de l’espace compte">
      <NavLink to={dashboardPath} end><LayoutDashboard size={17} aria-hidden="true" />Tableau de bord</NavLink>
      {donor && donorLinks.map(({ section, label, icon: Icon }) => <NavLink key={section} to={`${dashboardPath}/${section}`} end>
        <Icon size={17} aria-hidden="true" />{label}
      </NavLink>)}
    </nav>
  )
}
