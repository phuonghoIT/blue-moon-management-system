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

export const getOwnership = async (id) => {
  const response = await authApi.get(`/api/ownerships/${id}`)
  return response.data
}

export const createOwnership = async ({ apartmentId, personId, validFrom }) => {
  const response = await authApi.post('/api/ownerships', {
    apartmentId,
    personId,
    ...(validFrom ? { validFrom } : {}),
  })
  return response.data
}

export const transferOwnership = async ({ apartmentId, personId, validFrom }) => {
  const response = await authApi.post('/api/ownerships/transfer', {
    apartmentId,
    personId,
    ...(validFrom ? { validFrom } : {}),
  })
  return response.data
}

export const closeOwnership = async (id, validTo) => {
  const response = await authApi.patch(`/api/ownerships/${id}/close`, { validTo })
  return response.data
}
