import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, TOKEN_KEY } from '@/lib/api'
import type { User, UserRegisterRequest } from '@/types'

interface AuthContextValue {
  token: string | null
  user: User | null
  isAdmin: boolean
  loading: boolean
  login: (email: string, password: string) => Promise<void>
  signup: (data: UserRegisterRequest) => Promise<void>
  logout: () => void
  refreshProfile: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)

async function detectAdmin(token: string): Promise<boolean> {
  try {
    const res = await api.get('/api/admin/orders', {
      params: { page: 0, size: 1 },
      headers: { Authorization: `Bearer ${token}` },
    })
    return res.status === 200
  } catch {
    return false
  }
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [token, setToken] = useState<string | null>(() =>
    localStorage.getItem(TOKEN_KEY),
  )
  const [user, setUser] = useState<User | null>(null)
  const [isAdmin, setIsAdmin] = useState(false)
  const [loading, setLoading] = useState(true)

  const loadProfile = useCallback(async (t: string) => {
    const [me, admin] = await Promise.allSettled([
      api.get<User>('/api/users/me', { headers: { Authorization: `Bearer ${t}` } }),
      detectAdmin(t),
    ])
    if (me.status === 'fulfilled') {
      setUser(me.value.data)
    }
    setIsAdmin(admin.status === 'fulfilled' && admin.value)
  }, [])

  useEffect(() => {
    if (!token) {
      setLoading(false)
      return
    }
    loadProfile(token).finally(() => setLoading(false))
  }, [token, loadProfile])

  const login = useCallback(
    async (email: string, password: string) => {
      const res = await api.post<{ accessToken: string }>('/api/auth/login', {
        email,
        password,
      })
      const nextToken = res.data.accessToken
      localStorage.setItem(TOKEN_KEY, nextToken)
      setToken(nextToken)
      await loadProfile(nextToken)
    },
    [loadProfile],
  )

  const signup = useCallback(async (data: UserRegisterRequest) => {
    await api.post('/api/auth/signup', data)
  }, [])

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY)
    setToken(null)
    setUser(null)
    setIsAdmin(false)
  }, [])

  const refreshProfile = useCallback(async () => {
    if (token) await loadProfile(token)
  }, [token, loadProfile])

  return (
    <AuthContext.Provider
      value={{ token, user, isAdmin, loading, login, signup, logout, refreshProfile }}
    >
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used within an AuthProvider')
  return context
}