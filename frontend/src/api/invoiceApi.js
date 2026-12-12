import authApi from './authApi.js'

export const generateInvoices = async ({ billingYear, billingMonth }) => {
  const response = await authApi.post('/api/invoices/generate', { billingYear, billingMonth })
  return response.data
}

export const getInvoices = async ({ year, month, apartmentId, status, outstandingOnly, page = 0, size = 20 } = {}) => {
  const response = await authApi.get('/api/invoices', {
    params: {
      ...(year ? { year } : {}),
      ...(month ? { month } : {}),
      ...(apartmentId ? { apartmentId } : {}),
      ...(status ? { status } : {}),
      ...(outstandingOnly ? { outstandingOnly: true } : {}),
      page,
      size,
    },
  })
  return response.data
}
