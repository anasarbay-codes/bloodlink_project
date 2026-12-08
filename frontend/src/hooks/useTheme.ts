import { useEffect, useState } from 'react'

export type Theme = 'light' | 'dark'

const storageKey = 'bloodlink-theme'

function readSavedTheme(): Theme {
  try {
    return window.localStorage.getItem(storageKey) === 'dark' ? 'dark' : 'light'
  } catch (error) {
    console.warn('Impossible de lire la préférence de thème BloodLink.', error)
    return 'light'
  }
}

export default function useTheme() {
  const [theme, setTheme] = useState<Theme>(readSavedTheme)

  useEffect(() => {
    try {
      window.localStorage.setItem(storageKey, theme)
    } catch (error) {
      console.warn('Impossible d’enregistrer la préférence de thème BloodLink.', error)
    }
  }, [theme])

  const toggleTheme = () => {
    setTheme((currentTheme) => (currentTheme === 'light' ? 'dark' : 'light'))
  }

  return { theme, toggleTheme }
}
