import axios, { AxiosError } from 'axios'

export const TOKEN_KEY = 'openshop_token'
export const REFRESH_TOKEN_KEY = 'openshop_refresh_token'

export const api = axios.create({
  baseURL: '/',
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token && !String(config.url).startsWith('/api/auth/')) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

let refreshPromise: Promise<string | null> | null = null

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY)
  if (!refreshToken) return null
  if (!refreshPromise) {
    refreshPromise = axios
      .post<{ accessToken: string; refreshToken: string }>('/api/auth/refresh', {
        refreshToken,
      })
      .then((res) => {
        localStorage.setItem(TOKEN_KEY, res.data.accessToken)
        localStorage.setItem(REFRESH_TOKEN_KEY, res.data.refreshToken)
        return res.data.accessToken
      })
      .catch(() => {
        localStorage.removeItem(TOKEN_KEY)
        localStorage.removeItem(REFRESH_TOKEN_KEY)
        return null
      })
      .finally(() => {
        refreshPromise = null
      })
  }
  return refreshPromise
}

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as
      | (NonNullable<typeof error.config> & { _retry?: boolean })
      | undefined
    if (
      error.response?.status === 401 &&
      original &&
      !original._retry &&
      !String(original.url).startsWith('/api/auth/')
    ) {
      original._retry = true
      const nextToken = await refreshAccessToken()
      if (nextToken) {
        original.headers.Authorization = `Bearer ${nextToken}`
        try {
          return await api(original)
        } catch (retryError) {
          if (
            axios.isAxiosError(retryError) &&
            retryError.response?.status === 401
          ) {
            localStorage.removeItem(TOKEN_KEY)
            localStorage.removeItem(REFRESH_TOKEN_KEY)
            if (!window.location.pathname.startsWith('/login')) {
              window.location.assign('/login')
            }
          }
          throw retryError
        }
      }
      if (!window.location.pathname.startsWith('/login')) {
        window.location.assign('/login')
      }
    }
    return Promise.reject(error)
  },
)

export function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data
    if (typeof data === 'string') return data
    if (typeof data === 'object' && data !== null) {
      const message = (data as { message?: string }).message
      if (message) return message
    }
    if (error.response?.status === 401) return 'Invalid email or password'
    if (error.response?.status === 403) return 'You do not have permission to do that'
    if (error.response?.status === 404) return 'Not found'
  }
  return 'Something went wrong. Please try again.'
}

export async function downloadAsFile(url: string, filename: string) {
  const response = await api.get(url, { responseType: 'blob' })
  const blobUrl = URL.createObjectURL(response.data as Blob)
  const link = document.createElement('a')
  link.href = blobUrl
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(blobUrl)
}
