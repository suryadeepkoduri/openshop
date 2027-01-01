import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import axios from 'axios'
import { useQueryClient } from '@tanstack/react-query'
import { api, REFRESH_TOKEN_KEY, TOKEN_KEY } from '@/lib/api'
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

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const queryClient = useQueryClient()
  const [token, setToken] = useState<string | null>(() =>
    localStorage.getItem(TOKEN_KEY),
  )
  const [user, setUser] = useState<User | null>(null)
  const [isAdmin, setIsAdmin] = useState(false)
  const [loading, setLoading] = useState(true)

  const loadProfile = useCallback(async (t: string) => {
    try {
      const me = await api.get<User>('/api/users/me', {
        headers: { Authorization: `Bearer ${t}` },
      })
      setUser(me.data)
      setIsAdmin((me.data.roles ?? []).includes('ADMIN'))
    } catch (error) {
      if (axios.isAxiosError(error) && error.response?.status === 401) {
        localStorage.removeItem(TOKEN_KEY)
        localStorage.removeItem(REFRESH_TOKEN_KEY)
        setToken(null)
        queryClient.clear()
      }
      setUser(null)
      setIsAdmin(false)
    }
  }, [queryClient])

  useEffect(() => {
    if (!token) {
      setLoading(false)
      return
    }
    loadProfile(token).finally(() => setLoading(false))
  }, [token, loadProfile])

  const login = useCallback(
    async (email: string, password: string) => {
      const res = await api.post<{
        accessToken: string
        refreshToken: string
      }>('/api/auth/login', {
        email,
        password,
      })
      const nextToken = res.data.accessToken
      queryClient.clear()
      localStorage.setItem(TOKEN_KEY, nextToken)
      localStorage.setItem(REFRESH_TOKEN_KEY, res.data.refreshToken)
      setToken(nextToken)
      await loadProfile(nextToken)
    },
    [loadProfile, queryClient],
  )

  const signup = useCallback(async (data: UserRegisterRequest) => {
    await api.post('/api/auth/signup', data)
  }, [])

  const logout = useCallback(() => {
    const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY)
    if (refreshToken) {
      void api
        .post('/api/auth/logout', { refreshToken })
        .catch(() => undefined)
    }
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(REFRESH_TOKEN_KEY)
    setToken(null)
    setUser(null)
    setIsAdmin(false)
    queryClient.clear()
  }, [queryClient])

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