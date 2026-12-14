import { useEffect, useState } from 'react'
import AppSidebar from '../components/AppSidebar.jsx'
import {
  createExpense,
  downloadResidentReport,
  downloadResidentSpreadsheet,
  getExpenses,
  getFinancialReport,
} from '../api/reportApi.js'
import '../styles/finance.css'

const localDate = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const currentPeriod = () => {
  const today = new Date()
  return {
    fromDate: localDate(new Date(today.getFullYear(), today.getMonth(), 1)),
    toDate: localDate(today),
  }
}

const money = (value) => new Intl.NumberFormat('vi-VN').format(value || 0) + ' VNĐ'

function getStorage() {
  return localStorage.getItem('accessToken') ? localStorage : sessionStorage
}

export default function FinancePage({ onLogout, onNavigate }) {
  const storage = getStorage()
  const username = storage.getItem('username') || ''
  const today = new Date()
  const [period, setPeriod] = useState(currentPeriod)
  const [expenseForm, setExpenseForm] = useState({
    category: '', description: '', amount: '', expenseDate: localDate(today),
  })
  const [report, setReport] = useState(null)
  const [expenses, setExpenses] = useState([])
  const [loading, setLoading] = useState(false)
  const [message, setMessage] = useState(null)

  const loadData = async (clearMessage = true) => {
    setLoading(true)
    if (clearMessage) setMessage(null)
    try {
      const [reportData, expenseData] = await Promise.all([
        getFinancialReport(period),
        getExpenses({ page: 0, size: 100 }),
      ])
      setReport(reportData)
      setExpenses((expenseData.content || []).filter((expense) =>
        expense.expenseDate >= period.fromDate && expense.expenseDate <= period.toDate
      ))
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể tải báo cáo.' })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    let cancelled = false
    const loadInitialData = async () => {
      try {
        const initialPeriod = currentPeriod()
        const [reportData, expenseData] = await Promise.all([
          getFinancialReport(initialPeriod),
          getExpenses({ page: 0, size: 100 }),
        ])
        if (!cancelled) {
          setReport(reportData)
          setExpenses((expenseData.content || []).filter((expense) =>
            expense.expenseDate >= initialPeriod.fromDate && expense.expenseDate <= initialPeriod.toDate
          ))
        }
      } catch (error) {
        if (!cancelled) {
          setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể tải báo cáo.' })
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void loadInitialData()
    return () => { cancelled = true }
  }, [])

  const submitExpense = async (event) => {
    event.preventDefault()
    setMessage(null)
    try {
      await createExpense({
        ...expenseForm,
        amount: Number(expenseForm.amount),
      })
      setExpenseForm({ ...expenseForm, category: '', description: '', amount: '' })
      setMessage({ type: 'success', text: 'Đã ghi nhận khoản chi.' })
      await loadData(false)
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể ghi nhận khoản chi.' })
    }
  }

  const exportResidents = async () => {
    try {
      const blob = await downloadResidentReport()
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = 'danh-sach-nhan-khau.pdf'
      link.click()
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000)
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể xuất danh sách.' })
    }
  }

  const exportResidentsXlsx = async () => {
    try {
      const blob = await downloadResidentSpreadsheet()
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = 'danh-sach-nhan-khau.xlsx'
      link.click()
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000)
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể xuất danh sách Excel.' })
    }
  }

  const handleLogout = () => {
    logout()
    onLogout?.()
  }

  return (
    <main className="finance-layout">
      <AppSidebar active="finance" role="MANAGER" onNavigate={onNavigate} onLogout={onLogout} />

      <section className="finance-content">
        <header className="finance-header">
          <div><p>TỔNG HỢP THU CHI</p><h1>Báo cáo tài chính</h1></div>
          <span>{username} · MANAGER</span>
        </header>

        <div className="finance-toolbar">
          <label>Từ ngày<input type="date" value={period.fromDate} onChange={(event) => setPeriod({ ...period, fromDate: event.target.value })} /></label>
          <label>Đến ngày<input type="date" value={period.toDate} onChange={(event) => setPeriod({ ...period, toDate: event.target.value })} /></label>
          <button type="button" onClick={loadData} disabled={loading}>Xem báo cáo</button>
          <button type="button" className="finance-export" onClick={exportResidents}>↓ Xuất nhân khẩu PDF</button>
          <button type="button" className="finance-export" onClick={exportResidentsXlsx}>↓ Xuất nhân khẩu Excel</button>
        </div>

        {message && <div className={`finance-message ${message.type}`}>{message.text}</div>}

        {loading ? <p className="finance-empty">Đang tải báo cáo...</p> : report && (
          <>
            <section className="finance-summary" aria-label="Tổng hợp tài chính">
              <div><span>Tổng thu</span><strong>{money(report.totalIncome)}</strong><small>{report.receiptCount} giao dịch</small></div>
              <div><span>Tổng chi</span><strong>{money(report.totalExpenses)}</strong><small>{report.expenseCount} khoản chi</small></div>
              <div><span>Thuần trong kỳ</span><strong className={report.netAmount < 0 ? 'negative' : ''}>{money(report.netAmount)}</strong><small>{period.fromDate} đến {period.toDate}</small></div>
            </section>

            <div className="finance-columns">
              <section className="finance-section">
                <div className="finance-section-heading"><h2>Khoản chi trong kỳ</h2><span>{expenses.length} mục hiển thị</span></div>
                {expenses.length === 0 ? <p className="finance-empty">Chưa có khoản chi trong kỳ.</p> : (
                  <div className="finance-table-wrap"><table>
                    <thead><tr><th>Ngày</th><th>Khoản mục</th><th>Ghi chú</th><th>Số tiền</th></tr></thead>
                    <tbody>{expenses.map((expense) => <tr key={expense.id}>
                      <td>{expense.expenseDate}</td><td>{expense.category}</td>
                      <td>{expense.description || '—'}</td><td>{money(expense.amount)}</td>
                    </tr>)}</tbody>
                  </table></div>
                )}
              </section>

              <form className="finance-expense-form" onSubmit={submitExpense}>
                <h2>Ghi nhận khoản chi</h2>
                <label>Khoản mục<input required maxLength="100" value={expenseForm.category} onChange={(event) => setExpenseForm({ ...expenseForm, category: event.target.value })} /></label>
                <label>Số tiền (VNĐ)<input required type="number" min="0.01" step="0.01" value={expenseForm.amount} onChange={(event) => setExpenseForm({ ...expenseForm, amount: event.target.value })} /></label>
                <label>Ngày chi<input required type="date" value={expenseForm.expenseDate} onChange={(event) => setExpenseForm({ ...expenseForm, expenseDate: event.target.value })} /></label>
                <label>Ghi chú<input maxLength="500" value={expenseForm.description} onChange={(event) => setExpenseForm({ ...expenseForm, description: event.target.value })} /></label>
                <button type="submit">Lưu khoản chi</button>
              </form>
            </div>
          </>
        )}
      </section>
    </main>
  )
}
