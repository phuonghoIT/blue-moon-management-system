import { useEffect, useState } from 'react'
import { logout } from '../api/authApi.js'
import {
  getCurrentFeeConfig,
  getFeeConfigHistory,
  saveFeeConfig,
} from '../api/feeConfigApi.js'
import '../styles/fees.css'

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
  const canConfigure = role === 'ACCOUNTANT'

  const [current, setCurrent] = useState(null)
  const [history, setHistory] = useState({ content: [], page: 0, totalPages: 0 })
  const [form, setForm] = useState({ serviceFee: '', managementFee: '' })
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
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

  const handleLogout = () => {
    logout()
    onLogout?.()
  }

  return (
    <main className="fee-layout">
      <aside className="fee-sidebar">
        <div className="fee-brand">BLUE MOON</div>
        <nav>
          <button type="button" onClick={() => onNavigate?.('apartments')}>Căn hộ</button>
          <button type="button" onClick={() => onNavigate?.('residents')}>Nhân khẩu</button>
          <button type="button" className="active">Khoản thu</button>
          <button type="button" onClick={() => onNavigate?.('campaigns')}>Quỹ đóng góp</button>
          <button type="button" onClick={() => onNavigate?.('account')}>Tài khoản</button>
        </nav>
        <button type="button" className="fee-logout" onClick={handleLogout}>Đăng xuất</button>
      </aside>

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
              <p className="fee-readonly">Chỉ tài khoản kế toán mới được chỉnh sửa đơn giá.</p>
            )}
          </section>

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
