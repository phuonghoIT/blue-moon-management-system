import { useState } from 'react'
import AuthPage from './pages/AuthPage.jsx'
import ResidentPage from './pages/ResidentPage.jsx'
import ApartmentPage from './pages/ApartmentPage.jsx'
import FeeConfigPage from './pages/FeeConfigPage.jsx'
import CampaignPage from './pages/CampaignPage.jsx'
import HistoryPage from './pages/HistoryPage.jsx'
import FinancePage from './pages/FinancePage.jsx'
import './App.css'

function getStoredToken() {
  return localStorage.getItem('accessToken') || sessionStorage.getItem('accessToken')
}

function getStoredRole() {
  const storage = localStorage.getItem('accessToken') ? localStorage : sessionStorage
  return storage.getItem('role') || ''
}

function App() {
  const [authenticated, setAuthenticated] = useState(() => Boolean(getStoredToken()))
  const [page, setPage] = useState(() => getStoredRole() === 'RESIDENT' ? 'residents' : 'apartments')

  const navigateByRole = (nextPage) => {
    const role = getStoredRole()
    if (role === 'RESIDENT' && ['apartments', 'fees', 'finance'].includes(nextPage)) {
      setPage('residents')
      return
    }
    setPage(nextPage)
  }

  const handleLogin = (role) => {
    setPage(role === 'RESIDENT' ? 'residents' : 'apartments')
    setAuthenticated(true)
  }

  if (authenticated) {
    if (getStoredRole() === 'RESIDENT' && !['account', 'history', 'campaigns'].includes(page)) {
      return <ResidentPage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (page === 'account') {
      return <AuthPage
        onLogin={() => setAuthenticated(true)}
        onLogout={() => setAuthenticated(false)}
        onNavigate={navigateByRole}
      />
    }
    if (page === 'history') {
      return <HistoryPage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (page === 'finance' && getStoredRole() === 'MANAGER') {
      return <FinancePage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (page === 'fees' && getStoredRole() === 'MANAGER') {
      return <FeeConfigPage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (page === 'campaigns' && ['MANAGER', 'RESIDENT'].includes(getStoredRole())) {
      return <CampaignPage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (page === 'residents' && getStoredRole() === 'MANAGER') {
      return <ResidentPage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
    if (getStoredRole() === 'MANAGER') {
      return <ApartmentPage
        onNavigate={navigateByRole}
        onLogout={() => setAuthenticated(false)}
      />
    }
  }

  return <AuthPage onLogin={handleLogin} />
}

export default App
