import { useState } from 'react'
import AuthPage from './pages/AuthPage.jsx'
import ResidentPage from './pages/ResidentPage.jsx'
import './App.css'

function getStoredToken() {
  return localStorage.getItem('accessToken') || sessionStorage.getItem('accessToken')
}

function App() {
  const [authenticated, setAuthenticated] = useState(() => Boolean(getStoredToken()))

  if (authenticated) {
    return <ResidentPage onLogout={() => setAuthenticated(false)} />
  }

  return <AuthPage onLogin={() => setAuthenticated(true)} />
}

export default App
