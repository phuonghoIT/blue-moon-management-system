import axios from 'axios'
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || ''
const authApi = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

authApi.interceptors.request.use((config) => {
  if (config.method?.toLowerCase() === 'post' && config.url === '/api/auth/login') {
    return config
  }
  const token = localStorage.getItem('accessToken') || sessionStorage.getItem('accessToken')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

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
  localStorage.removeItem('accessToken')
  sessionStorage.removeItem('accessToken')
  localStorage.removeItem('username')
  sessionStorage.removeItem('username')
  localStorage.removeItem('role')
  sessionStorage.removeItem('role')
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
