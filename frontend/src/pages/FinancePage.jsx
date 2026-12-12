import { useEffect, useState } from 'react'
import AppSidebar from '../components/AppSidebar.jsx'
import { getApartments } from '../api/apartmentApi.js'
import { generateInvoices } from '../api/invoiceApi.js'
import { createPayment, getPayableItems } from '../api/paymentApi.js'
import {
  createExpense,
  downloadResidentReport,
  downloadResidentXlsx,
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
const currentYear = new Date().getFullYear()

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
  const [apartments, setApartments] = useState([])
  const [invoiceForm, setInvoiceForm] = useState({ billingYear: currentYear, billingMonth: new Date().getMonth() + 1 })
  const [paymentForm, setPaymentForm] = useState({ apartmentId: '', paymentMethod: 'CASH', payerName: '', note: '' })
  const [payableItems, setPayableItems] = useState(null)
  const [paymentItems, setPaymentItems] = useState([{ target: '', amount: '' }])
  const [paymentLoading, setPaymentLoading] = useState(false)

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
        const [reportData, expenseData, apartmentData] = await Promise.all([
          getFinancialReport(initialPeriod),
          getExpenses({ page: 0, size: 100 }),
          getApartments(),
        ])
        if (!cancelled) {
          setReport(reportData)
          setExpenses((expenseData.content || []).filter((expense) =>
            expense.expenseDate >= initialPeriod.fromDate && expense.expenseDate <= initialPeriod.toDate
          ))
          setApartments(apartmentData)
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

  const submitInvoices = async (event) => {
    event.preventDefault()
    setMessage(null)
    try {
      const result = await generateInvoices({
        billingYear: Number(invoiceForm.billingYear),
        billingMonth: Number(invoiceForm.billingMonth),
      })
      setMessage({ type: 'success', text: `Đã tạo ${result.totalInvoicesCreated} hóa đơn, tổng cộng ${money(result.totalAmount)}.` })
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể tạo hóa đơn.' })
    }
  }

  const loadPayableItems = async () => {
    if (!paymentForm.apartmentId) return
    setPaymentLoading(true)
    setMessage(null)
    try {
      const data = await getPayableItems(paymentForm.apartmentId)
      setPayableItems(data)
      setPaymentForm((current) => ({ ...current, payerName: current.payerName || data.householdHeadName || '' }))
      setPaymentItems([{ target: '', amount: '' }])
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể tải các khoản cần thu.' })
    } finally {
      setPaymentLoading(false)
    }
  }

  const paymentTargets = [
    ...(payableItems?.unpaidInvoices || []).map((item) => ({
      value: `invoice:${item.invoiceId}`,
      label: `Hóa đơn ${item.billingMonth}/${item.billingYear} · còn ${money(item.remainingAmount)}`,
    })),
    ...(payableItems?.pendingContributions || []).map((item) => ({
      value: `contribution:${item.contributionId}`,
      label: `${item.campaignName} · còn ${money(item.remainingAmount)}`,
    })),
    ...(payableItems?.openCampaigns || []).map((item) => ({
      value: `campaign:${item.campaignId}`,
      label: `${item.name}${item.suggestedAmount ? ` · gợi ý ${money(item.suggestedAmount)}` : ''}`,
    })),
  ]

  const submitPayment = async (event) => {
    event.preventDefault()
    setMessage(null)
    const items = paymentItems
      .filter((item) => item.target && Number(item.amount) > 0)
      .map((item) => {
        const [targetType, targetId] = item.target.split(':')
        return { [`${targetType}Id`]: Number(targetId), amount: Number(item.amount) }
      })
    if (!paymentForm.apartmentId || items.length === 0) {
      setMessage({ type: 'error', text: 'Vui lòng chọn căn hộ và ít nhất một khoản thu.' })
      return
    }
    try {
      const result = await createPayment({ ...paymentForm, apartmentId: Number(paymentForm.apartmentId), items })
      setMessage({ type: 'success', text: `Đã ghi nhận biên lai ${result.receiptNumber || result.id} với số tiền ${money(result.totalAmount)}.` })
      setPaymentItems([{ target: '', amount: '' }])
      await loadPayableItems()
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể ghi nhận thanh toán.' })
    }
  }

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
      const blob = await downloadResidentXlsx()
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = 'danh-sach-nhan-khau.xlsx'
      link.click()
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000)
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể xuất danh sách XLSX.' })
    }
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
          <button type="button" className="finance-export" onClick={exportResidentsXlsx}>↓ Xuất nhân khẩu XLSX</button>
        </div>

        {message && <div className={`finance-message ${message.type}`}>{message.text}</div>}

        <section className="finance-actions" aria-label="Nghiệp vụ tài chính">
          <form className="finance-action-form" onSubmit={submitInvoices}>
            <div className="finance-section-heading"><h2>Sinh hóa đơn tháng</h2><span>Áp dụng cho các căn hộ hiện có</span></div>
            <div className="finance-form-row">
              <label>Năm<input required type="number" min="2000" max="2100" value={invoiceForm.billingYear} onChange={(event) => setInvoiceForm({ ...invoiceForm, billingYear: event.target.value })} /></label>
              <label>Tháng<select required value={invoiceForm.billingMonth} onChange={(event) => setInvoiceForm({ ...invoiceForm, billingMonth: event.target.value })}>{Array.from({ length: 12 }, (_, index) => <option key={index + 1} value={index + 1}>{index + 1}</option>)}</select></label>
              <button type="submit">Tạo hóa đơn</button>
            </div>
          </form>

          <form className="finance-action-form payment-form" onSubmit={submitPayment}>
            <div className="finance-section-heading"><h2>Ghi nhận thanh toán</h2><span>{payableItems ? `${paymentTargets.length} khoản có thể thu` : 'Chọn căn hộ để tải khoản thu'}</span></div>
            <div className="finance-form-row payment-meta-row">
              <label>Căn hộ<select required value={paymentForm.apartmentId} onChange={(event) => { setPaymentForm({ ...paymentForm, apartmentId: event.target.value }); setPayableItems(null) }}><option value="">Chọn căn hộ</option>{apartments.map((apartment) => <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>)}</select></label>
              <button type="button" className="finance-secondary-button" onClick={loadPayableItems} disabled={!paymentForm.apartmentId || paymentLoading}>{paymentLoading ? 'Đang tải...' : 'Tải khoản thu'}</button>
              <label>Hình thức<select value={paymentForm.paymentMethod} onChange={(event) => setPaymentForm({ ...paymentForm, paymentMethod: event.target.value })}><option value="CASH">Tiền mặt</option><option value="BANK_TRANSFER">Chuyển khoản</option></select></label>
            </div>
            {payableItems && <>
              <div className="finance-payment-items">
                {paymentItems.map((item, index) => <div className="finance-payment-row" key={index}>
                  <select value={item.target} onChange={(event) => setPaymentItems(paymentItems.map((current, itemIndex) => itemIndex === index ? { ...current, target: event.target.value } : current))}>
                    <option value="">Chọn khoản thu</option>
                    {paymentTargets.map((target) => <option key={target.value} value={target.value}>{target.label}</option>)}
                  </select>
                  <input type="number" min="0.01" step="0.01" placeholder="Số tiền" value={item.amount} onChange={(event) => setPaymentItems(paymentItems.map((current, itemIndex) => itemIndex === index ? { ...current, amount: event.target.value } : current))} />
                  {paymentItems.length > 1 && <button type="button" className="finance-icon-button" aria-label="Xóa khoản thu" onClick={() => setPaymentItems(paymentItems.filter((_, itemIndex) => itemIndex !== index))}>×</button>}
                </div>)}
              </div>
              <div className="finance-payment-actions"><button type="button" className="finance-secondary-button" onClick={() => setPaymentItems([...paymentItems, { target: '', amount: '' }])}>+ Thêm khoản</button><button type="submit">Lưu biên lai</button></div>
            </>}
            <div className="finance-form-row"><label>Người nộp<input maxLength="100" value={paymentForm.payerName} onChange={(event) => setPaymentForm({ ...paymentForm, payerName: event.target.value })} /></label><label>Ghi chú<input maxLength="500" value={paymentForm.note} onChange={(event) => setPaymentForm({ ...paymentForm, note: event.target.value })} /></label></div>
          </form>
        </section>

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