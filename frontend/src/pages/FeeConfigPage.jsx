import { useEffect, useState } from 'react'
import AppSidebar from '../components/AppSidebar.jsx'
import {
  getCurrentFeeConfig,
  getFeeConfigHistory,
  saveFeeConfig,
} from '../api/feeConfigApi.js'
import { generateInvoices } from '../api/historyApi.js'
import '../styles/fees.css'
import '../styles/workflows.css'

function getStorage() {
  return localStorage.getItem('accessToken') ? localStorage : sessionStorage
}

const formatMoney = (value) =>
  value === null || value === undefined
    ? '—'
    : new Intl.NumberFormat('vi-VN').format(value) + ' VNĐ/m²'

export default function FeeConfigPage({ onLogout, onNavigate }) {
  const storage = getStorage()
  const role = storage.getItem('role') || ''
  const username = storage.getItem('username') || ''
  const canConfigure = role === 'MANAGER'

  const [current, setCurrent] = useState(null)
  const [history, setHistory] = useState({ content: [], page: 0, totalPages: 0 })
  const [form, setForm] = useState({ serviceFee: '', managementFee: '' })
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [generating, setGenerating] = useState(false)
  const [billingPeriod, setBillingPeriod] = useState(() => {
    const now = new Date()
    return { billingYear: now.getFullYear(), billingMonth: now.getMonth() + 1 }
  })
  const [message, setMessage] = useState(null)

  const loadData = async (page = 0) => {
    setLoading(true)
    setMessage(null)
    try {
      const [currentData, historyData] = await Promise.all([
        getCurrentFeeConfig(),
        getFeeConfigHistory(page, 10),
      ])
      setCurrent(currentData)
      setForm({
        serviceFee: currentData.serviceFee ?? '',
        managementFee: currentData.managementFee ?? '',
      })
      setHistory({
        content: historyData.content || [],
        page: historyData.page || 0,
        totalPages: historyData.totalPages || 0,
      })
    } catch (error) {
      const status = error.response?.status
      if (status === 404) {
        setCurrent(null)
        setForm({ serviceFee: '', managementFee: '' })
      }
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể tải cấu hình phí.',
      })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadData()
  }, [])

  const submitConfig = async (event) => {
    event.preventDefault()
    setMessage(null)

    const serviceFee = Number(form.serviceFee)
    const managementFee = Number(form.managementFee)

    if (!Number.isInteger(serviceFee) || serviceFee < 2500 || serviceFee > 16500) {
      setMessage({ type: 'error', text: 'Phí dịch vụ phải từ 2.500 đến 16.500 VNĐ/m².' })
      return
    }
    if (!Number.isInteger(managementFee) || managementFee < 7000) {
      setMessage({ type: 'error', text: 'Phí quản lý phải lớn hơn hoặc bằng 7.000 VNĐ/m².' })
      return
    }

    setSaving(true)
    try {
      await saveFeeConfig({ serviceFee, managementFee })
      setMessage({ type: 'success', text: 'Đã lưu cấu hình phí mới.' })
      await loadData(0)
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể lưu cấu hình phí.',
      })
    } finally {
      setSaving(false)
    }
  }

  const submitInvoiceGeneration = async (event) => {
    event.preventDefault()
    setMessage(null)
    setGenerating(true)
    try {
      const result = await generateInvoices({
        billingYear: Number(billingPeriod.billingYear),
        billingMonth: Number(billingPeriod.billingMonth),
      })
      setMessage({
        type: 'success',
        text: `Đã lập ${result.totalInvoicesCreated} hóa đơn kỳ ${String(result.billingMonth).padStart(2, '0')}/${result.billingYear}, tổng ${new Intl.NumberFormat('vi-VN').format(result.totalAmount)} VNĐ.`,
      })
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể lập hóa đơn cho kỳ này.',
      })
    } finally {
      setGenerating(false)
    }
  }

  const handleLogout = () => {
    logout()
    onLogout?.()
  }

  return (
    <main className="fee-layout">
      <AppSidebar active="fees" role={role} onNavigate={onNavigate} onLogout={onLogout} />

      <section className="fee-content">
        <header className="fee-header">
          <div>
            <p>CẤU HÌNH CHI PHÍ</p>
            <h1>Khoản thu bắt buộc</h1>
          </div>
          <div className="fee-account">{username} · {role}</div>
        </header>

        {message && <div className={`fee-message ${message.type}`}>{message.text}</div>}

        <div className="fee-grid">
          <section className="fee-card">
            <h2>Cấu hình hiện tại</h2>
            {loading ? (
              <p className="fee-muted">Đang tải...</p>
            ) : (
              <div className="fee-current">
                <div>
                  <span>Phí dịch vụ</span>
                  <strong>{formatMoney(current?.serviceFee)}</strong>
                </div>
                <div>
                  <span>Phí quản lý</span>
                  <strong>{formatMoney(current?.managementFee)}</strong>
                </div>
              </div>
            )}

            {canConfigure ? (
              <form className="fee-form" onSubmit={submitConfig}>
                <label>
                  Phí dịch vụ (VNĐ/m²)
                  <input
                    type="number"
                    min="2500"
                    max="16500"
                    step="1"
                    value={form.serviceFee}
                    onChange={(event) => setForm({ ...form, serviceFee: event.target.value })}
                    required
                  />
                </label>
                <label>
                  Phí quản lý (VNĐ/m²)
                  <input
                    type="number"
                    min="7000"
                    step="1"
                    value={form.managementFee}
                    onChange={(event) => setForm({ ...form, managementFee: event.target.value })}
                    required
                  />
                </label>
                <button type="submit" disabled={saving || loading}>
                  {saving ? 'Đang lưu...' : 'Lưu cấu hình'}
                </button>
              </form>
            ) : (
              <p className="fee-readonly">Chỉ tài khoản quản trị mới được chỉnh sửa đơn giá.</p>
            )}
          </section>

          {canConfigure && (
            <section className="fee-card">
              <h2>Lập hóa đơn định kỳ</h2>
              <p className="fee-muted">Tạo bảng kê phí cho toàn bộ căn hộ theo đơn giá có hiệu lực trong kỳ.</p>
              <form className="fee-form invoice-generation-form" onSubmit={submitInvoiceGeneration}>
                <label>
                  Năm thu phí
                  <input
                    type="number"
                    min="2000"
                    max="2100"
                    required
                    value={billingPeriod.billingYear}
                    onChange={(event) => setBillingPeriod({
                      ...billingPeriod,
                      billingYear: event.target.value,
                    })}
                  />
                </label>
                <label>
                  Tháng thu phí
                  <select
                    required
                    value={billingPeriod.billingMonth}
                    onChange={(event) => setBillingPeriod({
                      ...billingPeriod,
                      billingMonth: event.target.value,
                    })}
                  >
                    {Array.from({ length: 12 }, (_, index) => index + 1).map((month) => (
                      <option key={month} value={month}>Tháng {month}</option>
                    ))}
                  </select>
                </label>
                <button type="submit" disabled={generating || loading}>
                  {generating ? 'Đang lập hóa đơn...' : 'Lập hóa đơn kỳ này'}
                </button>
              </form>
            </section>
          )}

          <section className="fee-card fee-history-card">
            <h2>Lịch sử thay đổi</h2>
            {loading ? (
              <p className="fee-muted">Đang tải...</p>
            ) : history.content.length === 0 ? (
              <p className="fee-muted">Chưa có lịch sử cấu hình.</p>
            ) : (
              <>
                <div className="fee-table-wrap">
                  <table className="fee-table">
                    <thead>
                      <tr>
                        <th>Thời gian</th>
                        <th>Phí dịch vụ</th>
                        <th>Phí quản lý</th>
                        <th>Người thay đổi</th>
                      </tr>
                    </thead>
                    <tbody>
                      {history.content.map((item) => (
                        <tr key={item.id}>
                          <td>{item.changedAt ? new Date(item.changedAt).toLocaleString('vi-VN') : '—'}</td>
                          <td>{item.oldServiceFee ?? '—'} → {item.newServiceFee ?? '—'}</td>
                          <td>{item.oldManagementFee ?? '—'} → {item.newManagementFee ?? '—'}</td>
                          <td>{item.changedBy || 'Hệ thống'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <div className="fee-pagination">
                  <button type="button" disabled={history.page <= 0} onClick={() => loadData(history.page - 1)}>Trước</button>
                  <span>Trang {history.page + 1}/{Math.max(history.totalPages, 1)}</span>
                  <button type="button" disabled={history.page + 1 >= history.totalPages} onClick={() => loadData(history.page + 1)}>Sau</button>
                </div>
              </>
            )}
          </section>
        </div>
      </section>
    </main>
  )
}
