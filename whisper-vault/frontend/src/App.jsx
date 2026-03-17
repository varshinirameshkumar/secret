import React, { useState, useEffect } from 'react'
import { Routes, Route, Navigate, BrowserRouter } from 'react-router-dom'
import { Toaster } from 'react-hot-toast'
import Login from './pages/Login'
import Register from './pages/Register'
import Dashboard from './pages/Dashboard'
import Inbox from './pages/Inbox'
import Sent from './pages/Sent'
import Layout from './components/Layout'
import { authService } from './api/authService'
import './theme/global.css'

export const AuthContext = React.createContext(null)

function AppRoutes() {
  const { user } = React.useContext(AuthContext)

  return (
    <Routes>
      <Route path="/login"    element={!user ? <Login />    : <Navigate to="/dashboard" replace />} />
      <Route path="/register" element={!user ? <Register /> : <Navigate to="/dashboard" replace />} />
      <Route path="/" element={user ? <Layout /> : <Navigate to="/login" replace />}>
        <Route index element={<Navigate to="/dashboard" replace />} />
        <Route path="dashboard" element={<Dashboard />} />
        <Route path="inbox"     element={<Inbox />} />
        <Route path="sent"      element={<Sent />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default function App() {
  const [user, setUser]       = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const token = localStorage.getItem('wv_token')
    if (token) {
      authService.getMe()
        .then(u => setUser(u))
        .catch(() => localStorage.removeItem('wv_token'))
        .finally(() => setLoading(false))
    } else {
      setLoading(false)
    }
  }, [])

  if (loading) return (
    <div style={{
      display: 'flex', alignItems: 'center', justifyContent: 'center',
      height: '100vh', background: '#080808'
    }}>
      <div className="vault-spinner" />
    </div>
  )

  return (
    <AuthContext.Provider value={{ user, setUser }}>
      <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <AppRoutes />
      </BrowserRouter>
      <Toaster
        position="top-right"
        toastOptions={{
          style: {
            background: '#1a1a1a',
            color: '#e0e0e0',
            border: '1px solid #333',
            fontFamily: "'Space Mono', monospace",
            fontSize: '13px',
          },
          success: { iconTheme: { primary: '#ff6b35', secondary: '#1a1a1a' } },
          error:   { iconTheme: { primary: '#ff4444', secondary: '#1a1a1a' } },
        }}
      />
    </AuthContext.Provider>
  )
}