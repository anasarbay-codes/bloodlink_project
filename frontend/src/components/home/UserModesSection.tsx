import { Heart, Search } from 'lucide-react'

const activities = [
  {
    icon: Heart,
    title: 'Je souhaite donner du sang',
    description: 'Découvrez les demandes et les possibilités de participer à une démarche de don.',
    action: 'M’inscrire comme donneur',
  },
  {
    icon: Search,
    title: "J'ai besoin de sang",
    description: 'Publiez une demande afin de faciliter la mise en relation avec des donneurs potentiels.',
    action: 'M’inscrire pour une demande',
  },
]

export default function UserModesSection() {
  return (
    <section className="modes-section" aria-labelledby="modes-title">
      <div className="page-container">
        <div className="section-heading">
          <p className="eyebrow">Deux façons de participer</p>
          <h2 id="modes-title">Choisissez votre activité</h2>
          <p>Les activités de donneur et de demandeur sont accessibles avec le même compte utilisateur.</p>
        </div>
        <div className="modes-grid">
          {activities.map(({ icon: Icon, title, description, action }) => (
            <article className="mode-card" key={title}>
              <span className="capability-card__icon" aria-hidden="true">
                <Icon size={22} strokeWidth={2} />
              </span>
              <h3>{title}</h3>
              <p>{description}</p>
              <a className="button button--outline" href="/sign-up">{action}</a>
            </article>
          ))}
        </div>
        <p className="modes-note">Un même compte utilisateur permet d’accéder aux deux activités.</p>
      </div>
    </section>
  )
}
