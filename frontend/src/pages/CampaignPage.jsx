import { useEffect, useMemo, useState } from 'react'
import { logout } from '../api/authApi.js'
import {
  createCampaign,
  getCampaigns,
  updateCampaignStatus,
} from '../api/campaignApi.js'
import ContributionSection from '../components/ContributionSection.jsx'
import '../styles/campaigns.css'

const emptyForm = {
  name: '',
  description: '',
  startDate: '',
  endDate: '',
  suggestedAmount: '',
}

function getStorage() {
  return localStorage.getItem('accessToken') ? localStorage : sessionStorage
}

const formatMoney = (value) =>
  value === null || value === undefined
    ? '—'
    : new Intl.NumberFormat('vi-VN').format(value) + ' VNĐ'

export default function CampaignPage({ onLogout, onNavigate }) {
  const storage = getStorage()
  const role = storage.getItem('role') || ''
  const username = storage.getItem('username') || ''
  const canManage = role === 'MANAGER' || role === 'ACCOUNTANT'

  const [campaigns, setCampaigns] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)
  const [modalOpen, setModalOpen] = useState(false)
  const [form, setForm] = useState(emptyForm)

  const loadCampaigns = async (status = statusFilter) => {
    setLoading(true)
    setMessage(null)
    try {
      const data = await getCampaigns(status || undefined)
      setCampaigns(data)
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể tải danh sách đợt vận động.',
      })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadCampaigns()
  }, [])

  const filteredCampaigns = useMemo(() => {
    const keyword = search.trim().toLowerCase()
    if (!keyword) return campaigns
    return campaigns.filter((campaign) =>
      [campaign.name, campaign.description, campaign.status]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(keyword)),
    )
  }, [campaigns, search])

  const submitCampaign = async (event) => {
    event.preventDefault()
    setMessage(null)

    if (!form.name.trim() || !form.startDate || !form.endDate) {
      setMessage({ type: 'error', text: 'Vui lòng nhập tên và thời gian đợt vận động.' })
      return
    }
    if (form.endDate < form.startDate) {
      setMessage({ type: 'error', text: 'Ngày kết thúc phải từ ngày bắt đầu trở đi.' })
      return
    }

    const payload = {
      name: form.name.trim(),
      description: form.description.trim() || null,
      startDate: form.startDate,
      endDate: form.endDate,
      suggestedAmount: form.suggestedAmount === ''
        ? null
        : Number(form.suggestedAmount),
    }

    if (payload.suggestedAmount !== null && payload.suggestedAmount < 0) {
      setMessage({ type: 'error', text: 'Mức ủng hộ gợi ý không được âm.' })
      return
    }

    try {
      await createCampaign(payload)
      setMessage({ type: 'success', text: 'Đã tạo đợt vận động đóng góp.' })
      setModalOpen(false)
      setForm(emptyForm)
      await loadCampaigns(statusFilter)
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể tạo đợt vận động.',
      })
    }
  }

  const changeStatus = async (campaign, status) => {
    try {
      await updateCampaignStatus(campaign.id, status)
      setMessage({ type: 'success', text: `Đã cập nhật đợt vận động sang ${status}.` })
      await loadCampaigns(statusFilter)
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể cập nhật trạng thái.',
      })
    }
  }

  const handleLogout = () => {
    logout()
    onLogout?.()
  }

  return (
    <main className="campaign-layout">
      <aside className="campaign-sidebar">
        <div className="campaign-brand">BLUE MOON</div>
        <nav>
          <button type="button" onClick={() => onNavigate?.('apartments')}>Căn hộ</button>
          <button type="button" onClick={() => onNavigate?.('residents')}>Nhân khẩu</button>
          <button type="button" onClick={() => onNavigate?.('fees')}>Khoản thu</button>
          <button type="button" className="active">Quỹ đóng góp</button>
          <button type="button" onClick={() => onNavigate?.('account')}>Tài khoản</button>
        </nav>
        <button type="button" className="campaign-logout" onClick={handleLogout}>Đăng xuất</button>
      </aside>

      <section className="campaign-content">
        <header className="campaign-header">
          <div>
            <p>QUẢN LÝ QUỸ CỘNG ĐỒNG</p>
            <h1>Đợt vận động đóng góp</h1>
          </div>
          <div className="campaign-account">{username} · {role}</div>
        </header>

        <div className="campaign-toolbar">
          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Tìm theo tên đợt, mô tả hoặc trạng thái..."
          />
          <select
            value={statusFilter}
            onChange={(event) => {
              setStatusFilter(event.target.value)
              loadCampaigns(event.target.value)
            }}
          >
            <option value="">Tất cả trạng thái</option>
            <option value="OPEN">OPEN</option>
            <option value="CLOSED">CLOSED</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>
          {canManage && (
            <button type="button" className="campaign-add" onClick={() => setModalOpen(true)}>
              + Tạo đợt thu
            </button>
          )}
        </div>

        {message && <div className={`campaign-message ${message.type}`}>{message.text}</div>}

        <div className="campaign-table-wrap">
          {loading ? (
            <p className="campaign-empty">Đang tải dữ liệu...</p>
          ) : filteredCampaigns.length === 0 ? (
            <p className="campaign-empty">Chưa có đợt vận động phù hợp.</p>
          ) : (
            <table className="campaign-table">
              <thead>
                <tr>
                  <th>Tên đợt</th>
                  <th>Thời gian</th>
                  <th>Mức gợi ý</th>
                  <th>Trạng thái</th>
                  {canManage && <th>Thao tác</th>}
                </tr>
              </thead>
              <tbody>
                {filteredCampaigns.map((campaign) => (
                  <tr key={campaign.id}>
                    <td>
                      <strong>{campaign.name}</strong>
                      {campaign.description && <span className="campaign-description">{campaign.description}</span>}
                    </td>
                    <td>{campaign.startDate} → {campaign.endDate}</td>
                    <td>{formatMoney(campaign.suggestedAmount)}</td>
                    <td><span className={`campaign-status ${String(campaign.status).toLowerCase()}`}>{campaign.status}</span></td>
                    {canManage && (
                      <td>
                        {campaign.status !== 'CLOSED' && (
                          <button type="button" className="campaign-close" onClick={() => changeStatus(campaign, 'CLOSED')}>Đóng</button>
                        )}
                        {campaign.status !== 'CANCELLED' && (
                          <button type="button" className="campaign-cancel" onClick={() => changeStatus(campaign, 'CANCELLED')}>Hủy</button>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        <ContributionSection campaigns={campaigns} />
      </section>

      {modalOpen && (
        <div className="campaign-modal-backdrop">
          <form className="campaign-modal" onSubmit={submitCampaign}>
            <div className="campaign-modal-header">
              <h2>Tạo đợt vận động</h2>
              <button type="button" onClick={() => setModalOpen(false)}>×</button>
            </div>
            <div className="campaign-form-grid">
              <label>Tên đợt<input required maxLength={150} value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} /></label>
              <label>Mức ủng hộ gợi ý (VNĐ)<input type="number" min="0" step="1000" value={form.suggestedAmount} onChange={(event) => setForm({ ...form, suggestedAmount: event.target.value })} /></label>
              <label>Ngày bắt đầu<input type="date" required value={form.startDate} onChange={(event) => setForm({ ...form, startDate: event.target.value })} /></label>
              <label>Ngày kết thúc<input type="date" required value={form.endDate} onChange={(event) => setForm({ ...form, endDate: event.target.value })} /></label>
              <label className="campaign-description-field">Mô tả<textarea rows="4" value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} /></label>
            </div>
            <div className="campaign-modal-actions">
              <button type="button" className="campaign-form-cancel" onClick={() => setModalOpen(false)}>Hủy</button>
              <button type="submit" className="campaign-save">Tạo đợt thu</button>
            </div>
          </form>
        </div>
      )}
    </main>
  )
}
