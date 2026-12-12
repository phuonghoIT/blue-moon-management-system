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
  const getRole = () => {
    const storage = localStorage.getItem('accessToken') ? localStorage : sessionStorage
    return storage.getItem('role') || ''
  }
  const [page, setPage] = useState(() => getRole() === 'RESIDENT' ? 'residents' : 'apartments')

  const navigateByRole = (nextPage) => {
    const role = getRole()
    if (role === 'RESIDENT' && ['apartments', 'fees', 'campaigns'].includes(nextPage)) {
      setPage('residents')
      return
    }
    setPage(nextPage)
  }

  if (authenticated) {
    if (page === 'account') {
      return <AuthPage
        onLogin={() => setAuthenticated(true)}
        onLogout={() => setAuthenticated(false)}
        onNavigate={navigateByRole}
      />
    }
    if (page === 'residents') {
      return <ResidentPage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (page === 'fees') {
      return <FeeConfigPage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (page === 'campaigns') {
      return <CampaignPage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
    return <ApartmentPage
      onNavigate={navigateByRole}
      onLogout={() => setAuthenticated(false)}
    />
  }

  return <AuthPage
    onLogin={() => {
      setAuthenticated(true)
      setPage(getRole() === 'RESIDENT' ? 'residents' : 'apartments')
    }}
  />
}

export default App
