import authApi from './authApi.js'

export const getFinancialReport = async ({ fromDate, toDate }) => {
  const response = await authApi.get('/api/reports/financial', { params: { fromDate, toDate } })
  return response.data
}

export const downloadFinancialReport = async ({ fromDate, toDate }) => {
  const response = await authApi.get('/api/reports/financial/export.pdf', {
    params: { fromDate, toDate },
    responseType: 'blob',
  })
  return response.data
}

export const getExpenses = async ({ fromDate, toDate, page = 0, size = 100 } = {}) => {
  const response = await authApi.get('/api/expenses', {
    params: { fromDate, toDate, page, size },
  })
  return response.data
}

export const createExpense = async (expense) => {
  const response = await authApi.post('/api/expenses', expense)
  return response.data
}

export const downloadResidentReport = async () => {
  const response = await authApi.get('/api/reports/residents/export.pdf', { responseType: 'blob' })
  return response.data
}

export const downloadResidentSpreadsheet = async () => {
  const response = await authApi.get('/api/reports/residents/export.xlsx', { responseType: 'blob' })
  return response.data
}
