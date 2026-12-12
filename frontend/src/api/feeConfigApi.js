import authApi from './authApi.js'

export const getCurrentFeeConfig = async () => {
  const response = await authApi.get('/api/fee-configs/current')
  return response.data
}

export const saveFeeConfig = async ({ serviceFee, managementFee }) => {
  const response = await authApi.post('/api/fee-configs', {
    serviceFee,
    managementFee,
  })
  return response.data
}

export const getFeeConfigHistory = async (page = 0, size = 10) => {
  const response = await authApi.get('/api/fee-configs/history', {
    params: { page, size },
  })
  return response.data
}
