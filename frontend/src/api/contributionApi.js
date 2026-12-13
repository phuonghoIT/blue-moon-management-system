import authApi from './authApi.js'

export const getContributions = async ({ campaignId, apartmentId } = {}) => {
  const response = await authApi.get('/api/contributions', {
    params: {
      ...(campaignId ? { campaignId } : {}),
      ...(apartmentId ? { apartmentId } : {}),
    },
  })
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
