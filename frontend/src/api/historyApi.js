import authApi from './authApi.js'

export const getMyInvoices = async ({ year, month, status, outstandingOnly, page = 0, size = 20 } = {}) => {
  const response = await authApi.get('/api/invoices/mine', {
    params: {
      ...(year ? { year } : {}),
      ...(month ? { month } : {}),
      ...(status ? { status } : {}),
      ...(outstandingOnly ? { outstandingOnly: true } : {}),
      page,
      size,
    },
  })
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

export const getMyPayments = async ({ fromDate, toDate, page = 0, size = 20 } = {}) => {
  const response = await authApi.get('/api/payments/mine', {
    params: {
      ...(fromDate ? { fromDate } : {}),
      ...(toDate ? { toDate } : {}),
      page,
      size,
    },
  })
  return response.data
}

export const getPayments = async ({ apartmentId, fromDate, toDate, page = 0, size = 20 } = {}) => {
  const response = await authApi.get('/api/payments', {
    params: {
      ...(apartmentId ? { apartmentId } : {}),
      ...(fromDate ? { fromDate } : {}),
      ...(toDate ? { toDate } : {}),
      page,
      size,
    },
  })
  return response.data
}

export const openMyReceiptPdf = async (paymentId) => {
  const response = await authApi.get(`/api/payments/mine/${paymentId}/receipt/pdf`, {
    params: { download: false },
    responseType: 'blob',
  })
  return response.data
}

export const openReceiptPdf = async (paymentId) => {
  const response = await authApi.get(`/api/payments/${paymentId}/receipt/pdf`, {
    params: { download: false },
    responseType: 'blob',
  })
  return response.data
}
