import { useState } from 'react'
import AuthPage from './pages/AuthPage.jsx'
import ResidentPage from './pages/ResidentPage.jsx'
import ApartmentPage from './pages/ApartmentPage.jsx'
import FeeConfigPage from './pages/FeeConfigPage.jsx'
import './App.css'

function getStoredToken() {
  return localStorage.getItem('accessToken') || sessionStorage.getItem('accessToken')
}

function getStoredRole() {
  const storage = localStorage.getItem('accessToken') ? localStorage : sessionStorage
  return storage.getItem('role')
}

function App() {
  const [authenticated, setAuthenticated] = useState(() => Boolean(getStoredToken()))
  const [page, setPage] = useState(() => getStoredRole() === 'RESIDENT' ? 'residents' : 'apartments')

  const handleLogin = (role) => {
    setPage(role === 'RESIDENT' ? 'residents' : 'apartments')
    setAuthenticated(true)
  }

  if (authenticated) {
    if (getStoredRole() === 'RESIDENT') {
      return <ResidentPage onLogout={() => setAuthenticated(false)} />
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
    return <ApartmentPage
      onNavigate={setPage}
      onLogout={() => setAuthenticated(false)}
    />
  }

  return <AuthPage onLogin={handleLogin} />
}

export default App
