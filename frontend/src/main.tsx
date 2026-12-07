import { ClerkProvider } from '@clerk/react'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import './index.css'
import App from './App.tsx'

const publishableKey = import.meta.env.VITE_CLERK_PUBLISHABLE_KEY

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    {publishableKey ? <ClerkProvider publishableKey={publishableKey}
      signInUrl="/sign-in" signUpUrl="/sign-up" afterSignOutUrl="/">
      <BrowserRouter><App /></BrowserRouter>
    </ClerkProvider> : <p role="alert">Configurez la clé publiable Clerk pour démarrer BloodLink.</p>}
  </StrictMode>,
)
