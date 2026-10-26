import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import { App } from './App.jsx'
import './index.css'

// follow the system theme until the user picks one (the theme setting arrives with Account, M6)
matchMedia('(prefers-color-scheme: dark)').addEventListener('change', (e) => {
  let stored = null
  try {
    stored = localStorage.getItem('theme')
  } catch {
    // storage blocked: keep following the system
  }
  if (!stored || stored === 'system') document.documentElement.dataset.theme = e.matches ? 'dark' : 'light'
})

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </StrictMode>,
)
