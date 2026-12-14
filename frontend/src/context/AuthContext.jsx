import { createContext, useContext, useState, useEffect } from 'react'
import { authApi } from '../api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [token, setToken] = useState(localStorage.getItem('pm_token'))
  const [orgId, setOrgId] = useState(localStorage.getItem('pm_org_id'))
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (token) {
      authApi.me()
        .then((u) => { setUser(u); setLoading(false) })
        .catch(() => { logout(); setLoading(false) })
    } else {
      setLoading(false)
    }
  }, [token])

  const login = (data) => {
    setToken(data.token)
    setUser(data.user)
    localStorage.setItem('pm_token', data.token)
  }

  const logout = () => {
    setToken(null)
    setOrgId(null)
    setUser(null)
    localStorage.removeItem('pm_token')
    localStorage.removeItem('pm_org_id')
  }

  const selectOrg = (id) => {
    setOrgId(id)
    localStorage.setItem('pm_org_id', id)
  }

  const value = { token, orgId, user, loading, login, logout, selectOrg }
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth used outside AuthProvider')
  return ctx
}
