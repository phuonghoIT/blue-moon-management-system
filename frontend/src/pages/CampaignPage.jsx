import { useEffect, useMemo, useRef, useState } from 'react'
import { logout } from '../api/authApi.js'
import { getApartments } from '../api/apartmentApi.js'
import {
  createCampaign,
  getCampaigns,
  updateCampaignStatus,
} from '../api/campaignApi.js'
import {
  createContribution,
  getContributions,
  getMyContributions,
  updateContributionStatus,
} from '../api/contributionApi.js'
import '../styles/CampaignPage.css'

const emptyCampaignForm = {
  name: '',
  description: '',
  startDate: '',
  endDate: '',
  suggestedAmount: '',
}

const emptyContributionForm = {
  apartmentId: '',
  amount: '',
}

const CAMPAIGN_STATUS_LABELS = {
  OPEN: 'Đang mở',
  CLOSED: 'Đã đóng',
  CANCELLED: 'Đã hủy',
}

const CAMPAIGN_ACTIONS = {
  OPEN: [
    { status: 'CLOSED', label: 'Đóng đợt' },
    { status: 'CANCELLED', label: 'Hủy đợt' },
  ],
  CLOSED: [{ status: 'OPEN', label: 'Mở lại' }],
  CANCELLED: [],
}

const CONTRIBUTION_STATUS_LABELS = {
  PENDING: 'Chờ thu',
  PARTIAL: 'Thu một phần',
  PAID: 'Đã thu đủ',
  CANCELLED: 'Đã hủy',
}

// Giống ContributionService.isAllowedTransition ở backend.
const CONTRIBUTION_ACTIONS = {
  PENDING: [
    { status: 'PARTIAL', label: 'Thu một phần' },
    { status: 'PAID', label: 'Đã thu đủ' },
    { status: 'CANCELLED', label: 'Hủy' },
  ],
  PARTIAL: [
    { status: 'PAID', label: 'Đã thu đủ' },
    { status: 'CANCELLED', label: 'Hủy' },
  ],
  PAID: [],
  CANCELLED: [],
}

const AMOUNT_PATTERN = /^\d{1,12}(\.\d{1,2})?$/
const moneyFormatter = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 })

function getStorage() {
  return localStorage.getItem('accessToken') ? localStorage : sessionStorage
}

// Backend kiểm tra hạn đợt theo ngày ở Việt Nam (TimeConfig.ZONE).
function getToday() {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh' }).format(new Date())
}

function formatMoney(value) {
  if (value === null || value === undefined || value === '') return '—'
  return `${moneyFormatter.format(Number(value))} đ`
}

function formatDate(value) {
  if (!value) return '—'
  const [year, month, day] = String(value).slice(0, 10).split('-')
  return `${day}/${month}/${year}`
}

function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString('vi-VN')
}

function isAcceptingContributions(campaign) {
  if (!campaign || campaign.status !== 'OPEN') return false
  const today = getToday()
  return today >= campaign.startDate && today <= campaign.endDate
}

function sumAmount(items) {
  return items.reduce((total, item) => total + Number(item.amount || 0), 0)
}

function getErrorMessage(error, fallback) {
  const data = error.response?.data
  const detail = data?.details?.find((item) => item?.message)?.message
  if (data?.message && detail) return `${data.message}: ${detail}`
  return data?.message || fallback
}

export default function CampaignPage({ onLogout, onNavigate }) {
  const storage = getStorage()
  const role = storage.getItem('role') || ''
  const username = storage.getItem('username') || ''
  const isResident = role === 'RESIDENT'
  const canManageCampaign = role === 'MANAGER' || role === 'ACCOUNTANT'
  const canRecordContribution = canManageCampaign || role === 'CASHIER'

  const [campaigns, setCampaigns] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)
  const [campaignModalOpen, setCampaignModalOpen] = useState(false)
  const [campaignForm, setCampaignForm] = useState(emptyCampaignForm)

  const [apartments, setApartments] = useState([])
  // null = tất cả đợt; '' = tất cả căn hộ.
  const [selectedCampaignId, setSelectedCampaignId] = useState(null)
  const [apartmentFilter, setApartmentFilter] = useState('')
  const [contributions, setContributions] = useState([])
  const [contributionsLoading, setContributionsLoading] = useState(true)
  const contributionRequest = useRef(0)
  const [contributionModalOpen, setContributionModalOpen] = useState(false)
  const [contributionForm, setContributionForm] = useState(emptyContributionForm)
  const [saving, setSaving] = useState(false)

  const loadCampaigns = async (status) => {
    setLoading(true)
    try {
      const data = await getCampaigns(status || undefined)
      setCampaigns(data)
    } catch (error) {
      setCampaigns([])
      setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể tải danh sách đợt vận động.') })
    } finally {
      setLoading(false)
    }
  }

  // Ban quản trị: GET /api/contributions theo bộ lọc đợt/căn hộ (cư dân được nạp một lần khi mở trang).
  const loadContributions = async (campaignId, apartmentId) => {
    const requestId = ++contributionRequest.current
    setContributionsLoading(true)
    try {
      const data = await getContributions({
        campaignId: campaignId ? Number(campaignId) : undefined,
        apartmentId: apartmentId ? Number(apartmentId) : undefined,
      })
      if (requestId === contributionRequest.current) setContributions(data)
    } catch (error) {
      if (requestId !== contributionRequest.current) return
      setContributions([])
      setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể tải danh sách đóng góp.') })
    } finally {
      if (requestId === contributionRequest.current) setContributionsLoading(false)
    }
  }

  const changeContributionFilters = (campaignId, apartmentId) => {
    setMessage(null)
    setSelectedCampaignId(campaignId)
    setApartmentFilter(apartmentId)
    setContributions([])
    loadContributions(campaignId, apartmentId)
  }

  useEffect(() => {
    let ignore = false

    getCampaigns()
      .then((data) => { if (!ignore) setCampaigns(data) })
      .catch((error) => {
        if (!ignore) setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể tải danh sách đợt vận động.') })
      })
      .finally(() => { if (!ignore) setLoading(false) })

    if (isResident) {
      getMyContributions()
        .then((data) => { if (!ignore) setContributions(data) })
        .catch((error) => {
          if (!ignore) setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể tải danh sách đóng góp.') })
        })
        .finally(() => { if (!ignore) setContributionsLoading(false) })
    } else {
      getApartments()
        .then((data) => { if (!ignore) setApartments(data) })
        .catch(() => { if (!ignore) setApartments([]) })
      getContributions()
        .then((data) => { if (!ignore) setContributions(data) })
        .catch((error) => {
          if (!ignore) setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể tải danh sách đóng góp.') })
        })
        .finally(() => { if (!ignore) setContributionsLoading(false) })
    }

    return () => { ignore = true }
  }, [isResident])

  const filteredCampaigns = useMemo(() => {
    const keyword = search.trim().toLowerCase()
    if (!keyword) return campaigns
    return campaigns.filter((campaign) =>
      [campaign.name, campaign.description]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(keyword)),
    )
  }, [campaigns, search])

  const selectedCampaign = campaigns.find((campaign) => campaign.id === selectedCampaignId) || null
  const activeContributions = contributions.filter((item) => item.status !== 'CANCELLED')
  const paidContributions = contributions.filter((item) => item.status === 'PAID')

  const residentTotals = useMemo(() => {
    const totals = {}
    contributions
      .filter((item) => item.status !== 'CANCELLED')
      .forEach((item) => {
        totals[item.campaignId] = (totals[item.campaignId] || 0) + Number(item.amount || 0)
      })
    return totals
  }, [contributions])

  const getRoomNumber = (apartmentId) =>
    apartments.find((apartment) => apartment.id === apartmentId)?.roomNumber || `#${apartmentId}`

  const getCampaignName = (campaignId) =>
    campaigns.find((campaign) => campaign.id === campaignId)?.name || `Đợt #${campaignId}`

  const handleStatusFilter = (value) => {
    setStatusFilter(value)
    loadCampaigns(value)
    // Đợt đang lọc đóng góp sẽ biến khỏi danh sách -> quay về "Tất cả đợt".
    if (selectedCampaign && value && selectedCampaign.status !== value) {
      changeContributionFilters(null, apartmentFilter)
    }
  }

  const selectCampaign = (campaign) => {
    const nextId = selectedCampaignId === campaign.id ? null : campaign.id
    changeContributionFilters(nextId, apartmentFilter)
  }

  const openCreateCampaign = () => {
    const today = getToday()
    setMessage(null)
    setCampaignForm({ ...emptyCampaignForm, startDate: today, endDate: today })
    setCampaignModalOpen(true)
  }

  const submitCampaign = async (event) => {
    event.preventDefault()
    setMessage(null)

    const name = campaignForm.name.trim()
    if (!name || !campaignForm.startDate || !campaignForm.endDate) {
      setMessage({ type: 'error', text: 'Vui lòng nhập tên đợt, ngày bắt đầu và ngày kết thúc.' })
      return
    }
    if (campaignForm.endDate < campaignForm.startDate) {
      setMessage({ type: 'error', text: 'Ngày kết thúc phải từ ngày bắt đầu trở đi.' })
      return
    }
    if (campaignForm.suggestedAmount !== '' && Number(campaignForm.suggestedAmount) < 0) {
      setMessage({ type: 'error', text: 'Mức ủng hộ gợi ý không được âm.' })
      return
    }

    const payload = {
      name,
      description: campaignForm.description.trim() || null,
      startDate: campaignForm.startDate,
      endDate: campaignForm.endDate,
      suggestedAmount: campaignForm.suggestedAmount === '' ? null : Number(campaignForm.suggestedAmount),
    }

    setSaving(true)
    try {
      const created = await createCampaign(payload)
      setMessage({
        type: 'success',
        text: `Tạo đợt thu "${created.name}" thành công. Trạng thái: ${CAMPAIGN_STATUS_LABELS[created.status] || created.status}.`,
      })
      setCampaignModalOpen(false)
      await loadCampaigns(statusFilter)
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể tạo đợt vận động.') })
    } finally {
      setSaving(false)
    }
  }

  const changeCampaignStatus = async (campaign, action) => {
    if (!window.confirm(`${action.label} "${campaign.name}"?`)) return
    setMessage(null)
    try {
      await updateCampaignStatus(campaign.id, action.status)
      setMessage({
        type: 'success',
        text: `Đợt "${campaign.name}" đã chuyển sang trạng thái ${CAMPAIGN_STATUS_LABELS[action.status]}.`,
      })
      await loadCampaigns(statusFilter)
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể cập nhật trạng thái đợt vận động.') })
    }
  }

  const openCreateContribution = () => {
    setMessage(null)
    setContributionForm({
      ...emptyContributionForm,
      apartmentId: apartmentFilter,
      amount: selectedCampaign?.suggestedAmount ?? '',
    })
    setContributionModalOpen(true)
  }

  const submitContribution = async (event) => {
    event.preventDefault()
    setMessage(null)

    const amount = String(contributionForm.amount).trim()
    if (!contributionForm.apartmentId) {
      setMessage({ type: 'error', text: 'Vui lòng chọn căn hộ đóng góp.' })
      return
    }
    if (!AMOUNT_PATTERN.test(amount) || Number(amount) <= 0) {
      setMessage({ type: 'error', text: 'Số tiền phải lớn hơn 0, tối đa 12 chữ số phần nguyên và 2 chữ số thập phân.' })
      return
    }

    const payload = {
      campaignId: Number(selectedCampaign.id),
      apartmentId: Number(contributionForm.apartmentId),
      amount: Number(amount),
    }

    setSaving(true)
    try {
      await createContribution(payload)
      setMessage({ type: 'success', text: `Đã ghi nhận đóng góp của căn hộ ${getRoomNumber(payload.apartmentId)}.` })
      setContributionModalOpen(false)
      await loadContributions(selectedCampaignId, apartmentFilter)
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể ghi nhận đóng góp.') })
      // 409: đợt đã bị người khác đóng/hủy, tải lại để giao diện hiện đúng trạng thái.
      if (error.response?.status === 409) await loadCampaigns(statusFilter)
    } finally {
      setSaving(false)
    }
  }

  const changeContributionStatus = async (contribution, action) => {
    const room = getRoomNumber(contribution.apartmentId)
    if (!window.confirm(`Chuyển khoản đóng góp của căn hộ ${room} sang "${CONTRIBUTION_STATUS_LABELS[action.status]}"?`)) return
    setMessage(null)
    try {
      await updateContributionStatus(contribution.id, action.status)
      setMessage({ type: 'success', text: `Đã cập nhật khoản đóng góp của căn hộ ${room}.` })
      await loadContributions(selectedCampaignId, apartmentFilter)
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể cập nhật trạng thái đóng góp.') })
    }
  }

  const handleLogout = () => {
    logout()
    onLogout?.()
  }

  const acceptingContributions = isAcceptingContributions(selectedCampaign)

  return (
    <main className="campaign-layout">
      <aside className="campaign-sidebar">
        <div className="campaign-brand">BLUE MOON</div>
        <nav>
          <button type="button" onClick={() => onNavigate?.('apartments')}>Căn hộ</button>
          <button type="button" onClick={() => onNavigate?.('residents')}>Nhân khẩu</button>
          <button type="button" className="active">Khoản thu</button>
        </nav>
        <button type="button" className="campaign-logout" onClick={handleLogout}>Đăng xuất</button>
      </aside>

      <section className="campaign-content">
        <header className="campaign-header">
          <div>
            <p>QUẢN LÝ QUỸ TỰ NGUYỆN</p>
            <h1>Đợt vận động đóng góp</h1>
          </div>
          <div className="campaign-account">{username} · {role}</div>
        </header>

        <div className="campaign-toolbar">
          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Tìm theo tên hoặc mô tả đợt vận động..."
          />
          <select value={statusFilter} onChange={(event) => handleStatusFilter(event.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(CAMPAIGN_STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          {canManageCampaign && (
            <button type="button" className="campaign-add" onClick={openCreateCampaign}>+ Tạo đợt thu</button>
          )}
        </div>

        {message && <div className={`campaign-message ${message.type}`}>{message.text}</div>}

        <div className="campaign-table-wrap">
          {loading ? (
            <p className="campaign-empty">Đang tải dữ liệu...</p>
          ) : filteredCampaigns.length === 0 ? (
            <p className="campaign-empty">Không có đợt vận động phù hợp.</p>
          ) : (
            <table className="campaign-table">
              <thead>
                <tr>
                  <th>Tên đợt</th>
                  <th>Thời gian</th>
                  <th>Mức gợi ý</th>
                  <th>Trạng thái</th>
                  {isResident ? <th>Hộ đã đóng góp</th> : <th>Thao tác</th>}
                </tr>
              </thead>
              <tbody>
                {filteredCampaigns.map((campaign) => (
                  <tr key={campaign.id} className={campaign.id === selectedCampaignId ? 'selected' : undefined}>
                    <td>
                      <strong>{campaign.name}</strong>
                      {campaign.description && <span className="campaign-description">{campaign.description}</span>}
                    </td>
                    <td className="campaign-nowrap">{formatDate(campaign.startDate)} – {formatDate(campaign.endDate)}</td>
                    <td className="campaign-nowrap">{formatMoney(campaign.suggestedAmount)}</td>
                    <td>
                      <span className={`campaign-status ${String(campaign.status).toLowerCase()}`}>
                        {CAMPAIGN_STATUS_LABELS[campaign.status] || campaign.status}
                      </span>
                    </td>
                    {isResident ? (
                      <td className="campaign-nowrap">
                        {residentTotals[campaign.id] ? formatMoney(residentTotals[campaign.id]) : '—'}
                      </td>
                    ) : (
                      <td className="campaign-actions">
                        <button type="button" className="campaign-link" onClick={() => selectCampaign(campaign)}>
                          {campaign.id === selectedCampaignId ? 'Ẩn đóng góp' : 'Xem đóng góp'}
                        </button>
                        {canManageCampaign && (CAMPAIGN_ACTIONS[campaign.status] || []).map((action) => (
                          <button
                            key={action.status}
                            type="button"
                            className={action.status === 'CANCELLED' ? 'campaign-danger' : 'campaign-link'}
                            onClick={() => changeCampaignStatus(campaign, action)}
                          >
                            {action.label}
                          </button>
                        ))}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        {!isResident && (
          <section className="campaign-detail">
            <div className="campaign-detail-header">
              <div>
                <p>KHOẢN ĐÓNG GÓP</p>
                <h2>{selectedCampaignId ? getCampaignName(selectedCampaignId) : 'Tất cả đợt vận động'}</h2>
              </div>
              {canRecordContribution && (
                <button
                  type="button"
                  className="campaign-add"
                  onClick={openCreateContribution}
                  disabled={!acceptingContributions}
                  title={acceptingContributions ? undefined : 'Chọn một đợt đang mở để ghi nhận đóng góp'}
                >
                  + Ghi nhận đóng góp
                </button>
              )}
            </div>

            <div className="campaign-filters">
              <select
                value={selectedCampaignId ?? ''}
                onChange={(event) => changeContributionFilters(event.target.value ? Number(event.target.value) : null, apartmentFilter)}
              >
                <option value="">Tất cả đợt</option>
                {campaigns.map((campaign) => (
                  <option key={campaign.id} value={campaign.id}>{campaign.name}</option>
                ))}
              </select>
              <select
                value={apartmentFilter}
                onChange={(event) => changeContributionFilters(selectedCampaignId, event.target.value)}
              >
                <option value="">Tất cả căn hộ</option>
                {apartments.map((apartment) => (
                  <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>
                ))}
              </select>
            </div>

            {canRecordContribution && !selectedCampaign && (
              <p className="campaign-hint">Chọn một đợt cụ thể đang mở để ghi nhận đóng góp mới.</p>
            )}
            {canRecordContribution && selectedCampaign && !acceptingContributions && (
              <p className="campaign-hint">
                Đợt vận động chỉ nhận đóng góp khi đang mở và trong thời gian {formatDate(selectedCampaign.startDate)} – {formatDate(selectedCampaign.endDate)}.
              </p>
            )}

            <div className="campaign-stats">
              <div><span>Số khoản đóng góp</span><strong>{activeContributions.length}</strong></div>
              <div><span>Tổng cam kết</span><strong>{formatMoney(sumAmount(activeContributions))}</strong></div>
              <div><span>Đã thu đủ</span><strong>{formatMoney(sumAmount(paidContributions))}</strong></div>
            </div>

            <div className="campaign-table-wrap">
              {contributionsLoading ? (
                <p className="campaign-empty">Đang tải dữ liệu...</p>
              ) : contributions.length === 0 ? (
                <p className="campaign-empty">Không có khoản đóng góp phù hợp bộ lọc.</p>
              ) : (
                <table className="campaign-table">
                  <thead>
                    <tr>
                      {!selectedCampaignId && <th>Đợt vận động</th>}
                      <th>Căn hộ</th>
                      <th>Số tiền</th>
                      <th>Trạng thái</th>
                      <th>Ngày ghi nhận</th>
                      {canRecordContribution && <th>Thao tác</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {contributions.map((contribution) => (
                      <tr key={contribution.id}>
                        {!selectedCampaignId && <td>{getCampaignName(contribution.campaignId)}</td>}
                        <td><strong>{getRoomNumber(contribution.apartmentId)}</strong></td>
                        <td className="campaign-nowrap">{formatMoney(contribution.amount)}</td>
                        <td>
                          <span className={`campaign-status ${String(contribution.status).toLowerCase()}`}>
                            {CONTRIBUTION_STATUS_LABELS[contribution.status] || contribution.status}
                          </span>
                        </td>
                        <td className="campaign-nowrap">{formatDateTime(contribution.createdAt)}</td>
                        {canRecordContribution && (
                          <td className="campaign-actions">
                            {(CONTRIBUTION_ACTIONS[contribution.status] || []).length === 0 && <span className="campaign-muted">—</span>}
                            {(CONTRIBUTION_ACTIONS[contribution.status] || []).map((action) => (
                              <button
                                key={action.status}
                                type="button"
                                className={action.status === 'CANCELLED' ? 'campaign-danger' : 'campaign-link'}
                                onClick={() => changeContributionStatus(contribution, action)}
                              >
                                {action.label}
                              </button>
                            ))}
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </section>
        )}

        {isResident && (
          <section className="campaign-detail">
            <div className="campaign-detail-header">
              <div>
                <p>LỊCH SỬ ĐÓNG GÓP</p>
                <h2>Đóng góp của hộ gia đình</h2>
              </div>
            </div>
            <div className="campaign-table-wrap">
              {contributionsLoading ? (
                <p className="campaign-empty">Đang tải dữ liệu...</p>
              ) : contributions.length === 0 ? (
                <p className="campaign-empty">Hộ gia đình chưa có khoản đóng góp nào.</p>
              ) : (
                <table className="campaign-table">
                  <thead>
                    <tr>
                      <th>Đợt vận động</th>
                      <th>Số tiền</th>
                      <th>Trạng thái</th>
                      <th>Ngày ghi nhận</th>
                    </tr>
                  </thead>
                  <tbody>
                    {contributions.map((contribution) => (
                      <tr key={contribution.id}>
                        <td><strong>{getCampaignName(contribution.campaignId)}</strong></td>
                        <td className="campaign-nowrap">{formatMoney(contribution.amount)}</td>
                        <td>
                          <span className={`campaign-status ${String(contribution.status).toLowerCase()}`}>
                            {CONTRIBUTION_STATUS_LABELS[contribution.status] || contribution.status}
                          </span>
                        </td>
                        <td className="campaign-nowrap">{formatDateTime(contribution.createdAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </section>
        )}
      </section>

      {campaignModalOpen && (
        <div className="campaign-modal-backdrop">
          <form className="campaign-modal" onSubmit={submitCampaign}>
            <div className="campaign-modal-header">
              <h2>Tạo đợt vận động</h2>
              <button type="button" onClick={() => setCampaignModalOpen(false)}>×</button>
            </div>
            <div className="campaign-form-grid">
              <label className="campaign-span">Tên đợt<input required maxLength={150} value={campaignForm.name} onChange={(event) => setCampaignForm({ ...campaignForm, name: event.target.value })} /></label>
              <label className="campaign-span">Mô tả<textarea rows={3} value={campaignForm.description} onChange={(event) => setCampaignForm({ ...campaignForm, description: event.target.value })} /></label>
              <label>Ngày bắt đầu<input required type="date" value={campaignForm.startDate} onChange={(event) => setCampaignForm({ ...campaignForm, startDate: event.target.value })} /></label>
              <label>Ngày kết thúc<input required type="date" min={campaignForm.startDate || undefined} value={campaignForm.endDate} onChange={(event) => setCampaignForm({ ...campaignForm, endDate: event.target.value })} /></label>
              <label className="campaign-span">Mức ủng hộ gợi ý (đ, không bắt buộc)<input type="number" min="0" step="0.01" value={campaignForm.suggestedAmount} onChange={(event) => setCampaignForm({ ...campaignForm, suggestedAmount: event.target.value })} /></label>
            </div>
            {message?.type === 'error' && <div className="campaign-message error">{message.text}</div>}
            <div className="campaign-modal-actions">
              <button type="button" className="campaign-cancel" onClick={() => setCampaignModalOpen(false)}>Hủy</button>
              <button type="submit" className="campaign-save" disabled={saving}>Tạo đợt thu</button>
            </div>
          </form>
        </div>
      )}

      {contributionModalOpen && selectedCampaign && (
        <div className="campaign-modal-backdrop">
          <form className="campaign-modal" onSubmit={submitContribution}>
            <div className="campaign-modal-header">
              <h2>Ghi nhận đóng góp</h2>
              <button type="button" onClick={() => setContributionModalOpen(false)}>×</button>
            </div>
            <p className="campaign-modal-subtitle">{selectedCampaign.name}</p>
            <div className="campaign-form-grid">
              <label>Căn hộ<select required value={contributionForm.apartmentId} onChange={(event) => setContributionForm({ ...contributionForm, apartmentId: event.target.value })}><option value="">Chọn căn hộ</option>{apartments.map((apartment) => <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>)}</select></label>
              <label>Số tiền (đ)<input required type="number" min="0.01" step="0.01" value={contributionForm.amount} onChange={(event) => setContributionForm({ ...contributionForm, amount: event.target.value })} /></label>
            </div>
            {message?.type === 'error' && <div className="campaign-message error">{message.text}</div>}
            <div className="campaign-modal-actions">
              <button type="button" className="campaign-cancel" onClick={() => setContributionModalOpen(false)}>Hủy</button>
              <button type="submit" className="campaign-save" disabled={saving}>Lưu đóng góp</button>
            </div>
          </form>
        </div>
      )}
    </main>
  )
}
