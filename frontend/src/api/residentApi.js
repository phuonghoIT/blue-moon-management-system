import authApi from './authApi.js'

export const getResidents = async (apartmentId) => {
  const response = await authApi.get('/api/residents', {
    params: apartmentId ? { apartmentId } : undefined,
  })
  return response.data
}

export const getMyResidencies = async () => {
  const response = await authApi.get('/api/residents/me')
  return response.data
}

export const getApartments = async () => {
  const response = await authApi.get('/api/apartments')
  return response.data
}

export const createResident = async (resident) => {
  const response = await authApi.post('/api/residents', resident)
  return response.data
}

export const updateResident = async (id, resident) => {
  const response = await authApi.patch(`/api/residents/${id}`, resident)
  return response.data
}

export const deleteResident = async (id) => {
  await authApi.delete(`/api/residents/${id}`)
}
