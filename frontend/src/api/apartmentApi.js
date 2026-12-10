import authApi from './authApi.js'

export const getApartments = async () => {
  const response = await authApi.get('/api/apartments')
  return response.data
}

export const createApartment = async (apartment) => {
  const response = await authApi.post('/api/apartments', apartment)
  return response.data
}

export const updateApartment = async (id, apartment) => {
  const response = await authApi.put(`/api/apartments/${id}`, apartment)
  return response.data
}

export const deleteApartment = async (id) => {
  await authApi.delete(`/api/apartments/${id}`)
}
