import authApi from './authApi.js'

export const getContributions = async ({ campaignId, apartmentId } = {}) => {
  const params = {}
  if (campaignId) params.campaignId = campaignId
  if (apartmentId) params.apartmentId = apartmentId
  const response = await authApi.get('/api/contributions', {
    params: Object.keys(params).length ? params : undefined,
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

export const createContribution = async (contribution) => {
  const response = await authApi.post('/api/contributions', contribution)
  return response.data
}

export const updateContributionStatus = async (id, status) => {
  const response = await authApi.patch(`/api/contributions/${id}/status`, { status })
  return response.data
}
