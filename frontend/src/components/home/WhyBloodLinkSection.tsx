import { Bell, Clock3, Droplet, MapPin, ShieldCheck, Users } from 'lucide-react'

const capabilities = [
  {
    icon: MapPin,
    title: 'Géolocalisation',
    description: 'Faciliter la découverte de besoins dans une zone pertinente.',
  },
  {
    icon: Bell,
    title: 'Notifications en temps réel',
    description: 'Prévoir des alertes utiles au suivi des demandes.',
  },
  {
    icon: Droplet,
    title: 'Compatibilité sanguine',
    description: 'Aider au rapprochement selon les groupes déclarés, sans avis médical.',
  },
  {
    icon: ShieldCheck,
    title: 'Sécurité des comptes',
    description: 'Placer la protection des comptes et des informations au cœur du service.',
  },
  {
    icon: Clock3,
    title: 'Rapidité de mise en relation',
    description: 'Simplifier la coordination entre demandes et personnes volontaires.',
  },
  {
    icon: Users,
    title: 'Solidarité communautaire',
    description: 'Encourager une participation solidaire autour du don de sang.',
  },
]

export default function WhyBloodLinkSection() {
  return (
    <section
      className="why-section"
      id="why-bloodlink"
      aria-labelledby="why-bloodlink-title"
    >
      <div className="page-container">
        <div className="section-heading">
          <p className="eyebrow">Une entraide mieux coordonnée</p>
          <h2 id="why-bloodlink-title">Pourquoi BloodLink ?</h2>
          <p>
            BloodLink prévoit des outils pour faciliter la coordination, sans remplacer
            l'évaluation ni le parcours d'un centre de transfusion.
          </p>
        </div>
        <div className="capability-grid">
          {capabilities.map(({ icon: Icon, title, description }) => (
            <article className="capability-card" key={title}>
              <span className="capability-card__icon" aria-hidden="true">
                <Icon size={22} strokeWidth={2} />
              </span>
              <h3>{title}</h3>
              <p>{description}</p>
            </article>
          ))}
        </div>
      </div>
    </section>
  )
}
