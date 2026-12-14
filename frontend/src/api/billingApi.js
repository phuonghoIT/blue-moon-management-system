import authApi from './authApi.js'

export const getVehicles = async (apartmentId) => {
  const response = await authApi.get('/api/vehicles', {
    params: apartmentId ? { apartmentId } : {},
  })
  return response.data
}

export const registerVehicle = async (request) => {
  const response = await authApi.post('/api/vehicles', request)
  return response.data
}

export const closeVehicle = async (id) => {
  const response = await authApi.patch(`/api/vehicles/${id}/close`, {})
  return response.data
}

export const getUtilityCharge = async (apartmentId, year, month) => {
  const response = await authApi.get('/api/utility-charges', {
    params: { apartmentId, year, month },
  })
  return response.data
}

export const saveUtilityCharge = async (request) => {
  const response = await authApi.put('/api/utility-charges', request)
  return response.data
}
