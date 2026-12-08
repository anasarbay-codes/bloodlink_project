import { HeartPulse } from 'lucide-react'

type LogoProps = {
  href?: string
  onClick?: () => void
}

export default function Logo({ href = '#home', onClick }: LogoProps) {
  return (
    <a className="brand-logo" href={href} aria-label="BloodLink — Accueil" onClick={onClick}>
      <span className="brand-logo__mark" aria-hidden="true">
        <HeartPulse size={22} strokeWidth={2.5} />
      </span>
      <span>BloodLink</span>
    </a>
  )
}
