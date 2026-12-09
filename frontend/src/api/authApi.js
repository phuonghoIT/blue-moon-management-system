import axios from 'axios'
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL;
const authApi = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

export const login = async ({ email, password }) => {
  const response = await authApi.post('/api/auth/login', { username: email, password })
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
