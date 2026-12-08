import { HeartHandshake, MapPin, ShieldCheck } from 'lucide-react'
import donationIllustration from '../../assets/blood-donation.svg'
import Logo from '../common/Logo'

const benefits = [
  {
    icon: MapPin,
    title: 'Géolocalisation',
    description: 'Faciliter la découverte de besoins dans une zone pertinente.',
  },
  {
    icon: HeartHandshake,
    title: 'Solidarité',
    description: 'Encourager l’entraide autour du don de sang.',
  },
  {
    icon: ShieldCheck,
    title: 'Sécurité',
    description: 'Placer la protection des comptes au cœur du service.',
  },
]

export default function AuthPresentation() {
  return (
    <aside className="auth-presentation" aria-labelledby="auth-presentation-title">
      <div className="auth-presentation__content">
        <Logo href="/" />
        <p className="auth-presentation__eyebrow">BloodLink · Don et solidarité</p>
        <h2 id="auth-presentation-title">Chaque don peut sauver une vie.</h2>
        <p className="auth-presentation__description">
          BloodLink facilite la mise en relation entre les personnes qui souhaitent donner
          du sang et celles qui en recherchent, dans le respect du parcours des centres de
          transfusion.
        </p>
        <ul className="auth-presentation__benefits">
          {benefits.map(({ icon: Icon, title, description }) => (
            <li className="auth-presentation__benefit" key={title}>
              <span className="auth-presentation__benefit-icon" aria-hidden="true">
                <Icon size={20} strokeWidth={2} />
              </span>
              <span>
                <strong>{title}</strong>
                <span>{description}</span>
              </span>
            </li>
          ))}
        </ul>
        <div className="auth-presentation__art">
          <img
            src={donationIllustration}
            alt="Illustration d'une poche de don de sang avec une croix et une goutte rouge"
            width="520"
            height="480"
          />
        </div>
      </div>
    </aside>
  )
}
