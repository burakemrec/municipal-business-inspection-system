import { useState } from 'react'
import './App.css'
import { clearSession, readSession } from './auth/session'
import type { Session } from './auth/session'
import { AdminApp } from './pages/admin/AdminApp'
import { LoginScreen } from './pages/auth/LoginScreen'
import { StaffDashboard } from './pages/dashboard/StaffDashboard'
import { OfficerInspectionForm } from './pages/officer/OfficerInspectionForm'
import { PublicPortal } from './pages/public/PublicPortal'

function App() {
  const [session, setSession] = useState<Session | null>(() => readSession())

  function handleLogout() {
    clearSession()
    setSession(null)
    if (window.location.pathname.startsWith('/officer') || window.location.pathname.startsWith('/admin')) {
      window.location.assign('/login')
    }
  }

  if (window.location.pathname.startsWith('/officer')) {
    return session?.user.role === 'OFFICER'
      ? <OfficerInspectionForm session={session} onLogout={handleLogout} />
      : <LoginScreen onLogin={setSession} />
  }

  if (window.location.pathname.startsWith('/admin')) {
    return session?.user.role === 'ADMIN'
      ? <AdminApp session={session} onLogout={handleLogout} />
      : <LoginScreen onLogin={setSession} />
  }

  if (window.location.pathname !== '/login') {
    return <PublicPortal municipalityName="Gaziantep Büyükşehir Belediyesi" />
  }

  return session && session.user.role !== 'CITIZEN'
    ? <StaffDashboard session={session} onLogout={handleLogout} />
    : <LoginScreen onLogin={setSession} />
}

export default App
