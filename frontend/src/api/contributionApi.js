import authApi from './authApi.js'

export const createContribution = async ({ campaignId, apartmentId, amount }) => {
  const response = await authApi.post('/api/contributions', {
    campaignId,
    apartmentId,
    amount,
  })
  return response.data
}

export const getContributions = async ({ campaignId, apartmentId } = {}) => {
  const response = await authApi.get('/api/contributions', {
    params: {
      ...(campaignId ? { campaignId } : {}),
      ...(apartmentId ? { apartmentId } : {}),
    },
  })
  return response.data
}

export const getMyContributions = async () => {
  const response = await authApi.get('/api/contributions/mine')
  return response.data
}

export const getContribution = async (id) => {
  const response = await authApi.get(`/api/contributions/${id}`)
  return response.data
}

export const updateContributionStatus = async (id, status) => {
  const response = await authApi.patch(`/api/contributions/${id}/status`, { status })
  return response.data
}
