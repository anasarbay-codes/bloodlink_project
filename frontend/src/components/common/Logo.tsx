import { HeartPulse } from 'lucide-react'

type LogoProps = {
  onClick?: () => void
}

export default function Logo({ onClick }: LogoProps) {
  return (
    <a className="brand-logo" href="#home" aria-label="BloodLink — Accueil" onClick={onClick}>
      <span className="brand-logo__mark" aria-hidden="true">
        <HeartPulse size={22} strokeWidth={2.5} />
      </span>
      <span>BloodLink</span>
    </a>
  )
}
