import { useEffect, useMemo, useState } from 'react'
import AppSidebar from '../components/AppSidebar.jsx'
import { getApartments } from '../api/apartmentApi.js'
import {
  createCampaign,
  getCampaigns,
  updateCampaignStatus,
} from '../api/campaignApi.js'
import { createContribution, getContributions, updateContributionStatus } from '../api/contributionApi.js'
import '../styles/campaigns.css'
import '../styles/contributions.css'

const emptyForm = {
  name: '',
  description: '',
  startDate: '',
  endDate: '',
  suggestedAmount: '',
}

const emptyContributionForm = { campaignId: '', apartmentId: '', amount: '' }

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
  const canManage = role === 'MANAGER'

  const [campaigns, setCampaigns] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)
  const [modalOpen, setModalOpen] = useState(false)
  const [form, setForm] = useState(emptyForm)
  const [apartments, setApartments] = useState([])
  const [contributions, setContributions] = useState([])
  const [contributionFilter, setContributionFilter] = useState({ campaignId: '', apartmentId: '' })
  const [contributionForm, setContributionForm] = useState(emptyContributionForm)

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

  const loadContributions = async (filters = contributionFilter) => {
    try {
      setContributions(await getContributions(filters))
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể tải danh sách đóng góp.' })
    }
  }

  useEffect(() => {
    let cancelled = false
    const loadInitialData = async () => {
      try {
        const [campaignData, apartmentData, contributionData] = await Promise.all([
          getCampaigns(),
          canManage ? getApartments() : Promise.resolve([]),
          canManage ? getContributions() : Promise.resolve([]),
        ])
        if (cancelled) return
        setCampaigns(campaignData)
        setApartments(apartmentData)
        setContributions(contributionData)
      } catch (error) {
        if (!cancelled) {
          setMessage({
            type: 'error',
            text: error.response?.data?.message || 'Không thể tải dữ liệu đợt vận động.',
          })
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void loadInitialData()
    return () => { cancelled = true }
  }, [canManage])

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

  const submitContribution = async (event) => {
    event.preventDefault()
    setMessage(null)
    if (!contributionForm.campaignId || !contributionForm.apartmentId || Number(contributionForm.amount) <= 0) {
      setMessage({ type: 'error', text: 'Vui lòng chọn đợt vận động, căn hộ và nhập số tiền hợp lệ.' })
      return
    }
    try {
      await createContribution({
        campaignId: Number(contributionForm.campaignId),
        apartmentId: Number(contributionForm.apartmentId),
        amount: Number(contributionForm.amount),
      })
      setContributionForm(emptyContributionForm)
      setMessage({ type: 'success', text: 'Đã tạo khoản đóng góp.' })
      await loadContributions()
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể tạo khoản đóng góp.' })
    }
  }

  const changeContributionStatus = async (contribution, status) => {
    try {
      await updateContributionStatus(contribution.id, status)
      setMessage({ type: 'success', text: `Đã cập nhật khoản đóng góp sang ${status}.` })
      await loadContributions()
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể cập nhật khoản đóng góp.' })
    }
  }

  return (
    <main className="campaign-layout">
      <AppSidebar active="campaigns" role={role} onNavigate={onNavigate} onLogout={onLogout} />

      <section className="campaign-content">
        <header className="campaign-header">
          <div>
            <p>{canManage ? 'QUẢN LÝ QUỸ CỘNG ĐỒNG' : 'TRA CỨU QUỸ CỘNG ĐỒNG'}</p>
            <h1>Quỹ đóng góp cộng đồng</h1>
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

        {canManage && <section className="contribution-section">
          <div className="contribution-heading"><div><p>THEO DÕI CAM KẾT</p><h2>Khoản đóng góp</h2></div><span>{contributions.length} khoản</span></div>
          <div className="contribution-toolbar">
            <select value={contributionFilter.campaignId} onChange={(event) => { const next = { ...contributionFilter, campaignId: event.target.value }; setContributionFilter(next); loadContributions(next) }}><option value="">Tất cả đợt vận động</option>{campaigns.map((campaign) => <option key={campaign.id} value={campaign.id}>{campaign.name}</option>)}</select>
            <select value={contributionFilter.apartmentId} onChange={(event) => { const next = { ...contributionFilter, apartmentId: event.target.value }; setContributionFilter(next); loadContributions(next) }}><option value="">Tất cả căn hộ</option>{apartments.map((apartment) => <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>)}</select>
          </div>
          <div className="campaign-table-wrap contribution-table-wrap">
            {contributions.length === 0 ? <p className="campaign-empty">Chưa có khoản đóng góp phù hợp.</p> : <table className="campaign-table"><thead><tr><th>Đợt vận động</th><th>Căn hộ</th><th>Số tiền</th><th>Trạng thái</th><th>Ngày tạo</th><th>Thao tác</th></tr></thead><tbody>{contributions.map((contribution) => <tr key={contribution.id}><td>{campaigns.find((campaign) => campaign.id === contribution.campaignId)?.name || `#${contribution.campaignId}`}</td><td>{apartments.find((apartment) => apartment.id === contribution.apartmentId)?.roomNumber || `#${contribution.apartmentId}`}</td><td>{formatMoney(contribution.amount)}</td><td><span className={`campaign-status ${String(contribution.status).toLowerCase()}`}>{contribution.status}</span></td><td>{contribution.createdAt ? new Date(contribution.createdAt).toLocaleDateString('vi-VN') : '—'}</td><td><select className="contribution-status-select" value={contribution.status} onChange={(event) => changeContributionStatus(contribution, event.target.value)}><option value="PENDING">PENDING</option><option value="PARTIAL">PARTIAL</option><option value="PAID">PAID</option><option value="CANCELLED">CANCELLED</option></select></td></tr>)}</tbody></table>}
          </div>
          <form className="contribution-form" onSubmit={submitContribution}><h3>Thêm khoản đóng góp</h3><label>Đợt vận động<select required value={contributionForm.campaignId} onChange={(event) => setContributionForm({ ...contributionForm, campaignId: event.target.value })}><option value="">Chọn đợt</option>{campaigns.filter((campaign) => campaign.status === 'OPEN').map((campaign) => <option key={campaign.id} value={campaign.id}>{campaign.name}</option>)}</select></label><label>Căn hộ<select required value={contributionForm.apartmentId} onChange={(event) => setContributionForm({ ...contributionForm, apartmentId: event.target.value })}><option value="">Chọn căn hộ</option>{apartments.map((apartment) => <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>)}</select></label><label>Số tiền (VNĐ)<input required type="number" min="0.01" step="0.01" value={contributionForm.amount} onChange={(event) => setContributionForm({ ...contributionForm, amount: event.target.value })} /></label><button type="submit" className="campaign-save">Tạo khoản đóng góp</button></form>
        </section>}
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
