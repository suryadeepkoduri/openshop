import axios, { AxiosError } from 'axios'

export const TOKEN_KEY = 'openshop_token'

export const api = axios.create({
  baseURL: '/',
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    if (
      error.response?.status === 401 &&
      !window.location.pathname.startsWith('/login') &&
      !String(error.config?.url).startsWith('/api/auth/')
    ) {
      localStorage.removeItem(TOKEN_KEY)
      window.location.assign('/login')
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
