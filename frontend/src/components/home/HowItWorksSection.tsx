import { ClipboardPlus, HeartHandshake, MapPinned } from 'lucide-react'

const steps = [
  {
    icon: ClipboardPlus,
    title: 'Créer un compte',
    description: 'Inscrivez-vous pour accéder aux activités proposées par BloodLink.',
  },
  {
    icon: MapPinned,
    title: 'Trouver une correspondance',
    description: 'Consultez les demandes et les possibilités de mise en relation.',
  },
  {
    icon: HeartHandshake,
    title: 'Participer au don via un centre de transfusion',
    description: 'Toute démarche de don s’effectue dans un centre de transfusion, selon son évaluation et ses consignes.',
  },
]

export default function HowItWorksSection() {
  return (
    <section
      className="process-section"
      id="how-it-works"
      aria-labelledby="how-it-works-title"
    >
      <div className="page-container">
        <div className="section-heading">
          <p className="eyebrow">Un parcours accompagné</p>
          <h2 id="how-it-works-title">Comment ça fonctionne ?</h2>
          <p>BloodLink facilite la coordination. Le centre de transfusion reste au cœur du parcours de don.</p>
        </div>
        <ol className="process-grid">
          {steps.map(({ icon: Icon, title, description }, index) => (
            <li className="process-card" key={title}>
              <span className="process-card__number" aria-hidden="true">0{index + 1}</span>
              <span className="capability-card__icon" aria-hidden="true">
                <Icon size={22} strokeWidth={2} />
              </span>
              <h3>{title}</h3>
              <p>{description}</p>
            </li>
          ))}
        </ol>
      </div>
    </section>
  )
}
