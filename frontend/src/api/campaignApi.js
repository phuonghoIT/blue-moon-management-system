import authApi from './authApi.js'

export const getCampaigns = async (status) => {
  const response = await authApi.get('/api/campaigns', {
    params: status ? { status } : undefined,
  })
  return response.data
}

export const getCampaign = async (id) => {
  const response = await authApi.get(`/api/campaigns/${id}`)
  return response.data
}

export const createCampaign = async (campaign) => {
  const response = await authApi.post('/api/campaigns', campaign)
  return response.data
}

export const updateCampaignStatus = async (id, status) => {
  const response = await authApi.patch(`/api/campaigns/${id}/status`, { status })
  return response.data
}
