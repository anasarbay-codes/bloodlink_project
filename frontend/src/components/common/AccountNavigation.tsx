import { NavLink } from 'react-router-dom'
import { ArrowLeftRight, Droplets, LayoutDashboard, Megaphone, Plus, Search, UserRound } from 'lucide-react'

const donorLinks = [
  { section: 'demandes', label: 'Demandes de sang', icon: Droplets },
  { section: 'interactions', label: 'Mes interactions', icon: ArrowLeftRight },
  { section: 'profil', label: 'Mon profil donneur', icon: UserRound },
] as const

const requesterLinks = [
  { section: 'donneurs', label: 'Trouver un donneur', icon: Search },
  { section: 'annonces', label: 'Mes annonces', icon: Megaphone },
  { section: 'creer', label: 'Créer une annonce', icon: Plus },
  { section: 'interactions', label: 'Mes interactions', icon: ArrowLeftRight },
] as const

export default function AccountNavigation({ dashboardPath, mode }: { dashboardPath: string; mode: 'DONOR' | 'REQUESTER' | 'ADMIN' }) {
  const links = mode === 'DONOR' ? donorLinks : mode === 'REQUESTER' ? requesterLinks : []
  return (
    <nav className="account-navigation" aria-label="Navigation de l’espace compte">
      <NavLink to={dashboardPath} end><LayoutDashboard size={17} aria-hidden="true" />Tableau de bord</NavLink>
      {links.map(({ section, label, icon: Icon }) => <NavLink key={section} to={`${dashboardPath}/${section}`} end>
        <Icon size={17} aria-hidden="true" />{label}
      </NavLink>)}
    </nav>
  )
}
