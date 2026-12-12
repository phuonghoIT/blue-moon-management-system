import authApi from './authApi.js'

export const getPayableItems = async (apartmentId) => {
  const response = await authApi.get(`/api/payments/apartments/${apartmentId}/payable-items`)
  return response.data
}

export const createPayment = async (payment) => {
  const response = await authApi.post('/api/payments', payment)
  return response.data
}
