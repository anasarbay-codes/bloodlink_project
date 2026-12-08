import donationIllustration from '../../assets/blood-donation.svg'

export default function HeroSection() {
  return (
    <section className="hero-section page-container" id="home" aria-labelledby="home-title">
      <div className="hero-section__content">
        <p className="eyebrow">BloodLink · Don et solidarité</p>
        <h1 id="home-title">Chaque don peut sauver une vie.</h1>
        <p className="hero-section__description">
          BloodLink facilite la mise en relation entre les personnes qui souhaitent donner
          du sang et celles qui en recherchent, dans le respect du parcours des centres de
          transfusion.
        </p>
        <div className="hero-section__actions">
          <a className="button button--primary" href="/sign-up">Donner du sang</a>
          <a className="button button--outline" href="/sign-up">Demander du sang</a>
        </div>
      </div>
      <div className="hero-section__art">
        <img
          src={donationIllustration}
          alt="Illustration d'une poche de don de sang avec une croix et une goutte rouge"
          width="520"
          height="480"
        />
      </div>
    </section>
  )
}
