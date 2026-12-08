import '@fontsource-variable/inter'
import Footer from '../components/common/Footer'
import Navbar from '../components/common/Navbar'
import CTASection from '../components/home/CTASection'
import HeroSection from '../components/home/HeroSection'
import HowItWorksSection from '../components/home/HowItWorksSection'
import UserModesSection from '../components/home/UserModesSection'
import WhyBloodLinkSection from '../components/home/WhyBloodLinkSection'
import useTheme from '../hooks/useTheme'
import '../styles/theme.css'
import './HomePage.css'

export default function HomePage() {
  const { theme, toggleTheme } = useTheme()

  return (
    <div className="public-homepage" data-theme={theme}>
      <Navbar theme={theme} onThemeToggle={toggleTheme} />
      <main>
        <HeroSection />
        <HowItWorksSection />
        <UserModesSection />
        <WhyBloodLinkSection />
        <CTASection />
      </main>
      <Footer />
    </div>
  )
}
