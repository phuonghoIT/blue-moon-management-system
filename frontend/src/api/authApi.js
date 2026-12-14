import axios from 'axios'
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || ''
const authApi = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

const clearStoredAuth = () => {
  for (const storage of [localStorage, sessionStorage]) {
    storage.removeItem('accessToken')
    storage.removeItem('username')
    storage.removeItem('role')
  }
}

authApi.interceptors.request.use((config) => {
  if (config.method?.toLowerCase() === 'post' && config.url === '/api/auth/login') {
    return config
  }
  const token = localStorage.getItem('accessToken') || sessionStorage.getItem('accessToken')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

authApi.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && error.config?.url !== '/api/auth/login') {
      clearStoredAuth()
      window.dispatchEvent(new Event('auth:unauthorized'))
    }
    return Promise.reject(error)
  },
)

export const login = async ({ username, password }) => {
  const response = await authApi.post('/api/auth/login', { username, password })
  return response.data
}

export const changePassword = async ({ currentPassword, newPassword }) => {
  const response = await authApi.post('/api/auth/change-password', {
    currentPassword,
    newPassword,
  })
  return response.data
}

export const logout = () => {
  clearStoredAuth()
}

export const createAccount = async ({ username, password, role, personId }) => {
  const response = await authApi.post('/api/auth/accounts', {
    username,
    password,
    role,
    personId: personId || null,
  })
  return response.data
}

export default authApi
