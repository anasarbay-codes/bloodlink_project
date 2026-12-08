export default function CTASection() {
  return (
    <section className="cta-section" aria-labelledby="cta-title">
      <div className="page-container cta-section__content">
        <div>
          <p className="eyebrow">La solidarité commence ici</p>
          <h2 id="cta-title">Ensemble, sauvons des vies.</h2>
          <p>Rejoignez BloodLink ou connectez-vous à votre compte.</p>
        </div>
        <div className="cta-section__actions">
          <a className="button button--light" href="/sign-up">Créer un compte</a>
          <a className="button button--outline-light" href="/sign-in">Connexion</a>
        </div>
      </div>
    </section>
  )
}
