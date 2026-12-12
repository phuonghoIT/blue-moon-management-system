import authApi from './authApi.js'

export const getOwnerships = async ({ apartmentId, personId } = {}) => {
  const response = await authApi.get('/api/ownerships', {
    params: {
      ...(apartmentId ? { apartmentId } : {}),
      ...(personId ? { personId } : {}),
    },
  })
  return response.data
}

export const createOwnership = async (ownership) => {
  const response = await authApi.post('/api/ownerships', ownership)
  return response.data
}

export const transferOwnership = async (ownership) => {
  const response = await authApi.post('/api/ownerships/transfer', ownership)
  return response.data
}

export const closeOwnership = async (id, validTo) => {
  const response = await authApi.patch(`/api/ownerships/${id}/close`, { validTo })
  return response.data
}
