import { useState } from 'react'
import AuthPage from './pages/AuthPage.jsx'
import ResidentPage from './pages/ResidentPage.jsx'
import ApartmentPage from './pages/ApartmentPage.jsx'
import FeeConfigPage from './pages/FeeConfigPage.jsx'
import CampaignPage from './pages/CampaignPage.jsx'
import './App.css'

function getStoredToken() {
  return localStorage.getItem('accessToken') || sessionStorage.getItem('accessToken')
}

function App() {
  const [authenticated, setAuthenticated] = useState(() => Boolean(getStoredToken()))
  const [page, setPage] = useState('apartments')

  if (authenticated) {
    if (page === 'account') {
      return <AuthPage
        onLogin={() => setAuthenticated(true)}
        onLogout={() => setAuthenticated(false)}
        onNavigate={setPage}
      />
    }
    if (page === 'residents') {
      return <ResidentPage
        onNavigate={setPage}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (page === 'fees') {
      return <FeeConfigPage
        onNavigate={setPage}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (page === 'campaigns') {
      return <CampaignPage
        onNavigate={setPage}
        onLogout={() => setAuthenticated(false)}
      />
    }
    return <ApartmentPage
      onNavigate={setPage}
      onLogout={() => setAuthenticated(false)}
    />
  }

  return <AuthPage onLogin={() => setAuthenticated(true)} />
}

export default App
