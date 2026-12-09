import axios from 'axios'

const authApi = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
  headers: {
    'Content-Type': 'application/json',
  },
})

export const login = async ({ email, password }) => {
  const response = await authApi.post('/api/auth/login', { email, password })
  return response.data
}

export const register = async ({ name, email, password }) => {
  const response = await authApi.post('/api/auth/register', {
    name,
    email,
    password,
  })
  return response.data
}

export default authApi
