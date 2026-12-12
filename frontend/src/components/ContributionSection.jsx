import { useEffect, useMemo, useRef, useState } from 'react'
import { getApartments } from '../api/apartmentApi.js'
import { getCampaigns } from '../api/campaignApi.js'
import {
  createContribution,
  getContributions,
  getMyContributions,
  updateContributionStatus,
} from '../api/contributionApi.js'
import '../styles/contributions.css'

const emptyForm = {
  apartmentId: '',
  amount: '',
}

const STATUS_LABELS = {
  PENDING: 'Chờ thu',
  PARTIAL: 'Thu một phần',
  PAID: 'Đã thu đủ',
  CANCELLED: 'Đã hủy',
}

// Giống ContributionService.isAllowedTransition ở backend.
const STATUS_ACTIONS = {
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
  return `${moneyFormatter.format(Number(value))} VNĐ`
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

// Phần "Khoản đóng góp" gắn bên dưới bảng đợt vận động trong CampaignPage.
// `campaigns` là danh sách đợt của trang cha: mỗi khi trang cha tải lại (tạo đợt, đổi trạng thái)
// thì phần này tải lại danh sách đợt đầy đủ, không phụ thuộc bộ lọc trạng thái của trang cha.
export default function ContributionSection({ campaigns }) {
  const role = getStorage().getItem('role') || ''
  const isResident = role === 'RESIDENT'
  const canRecord = role === 'MANAGER'

  const [allCampaigns, setAllCampaigns] = useState([])
  const [apartments, setApartments] = useState([])
  // null = tất cả đợt; '' = tất cả căn hộ.
  const [selectedCampaignId, setSelectedCampaignId] = useState(null)
  const [apartmentFilter, setApartmentFilter] = useState('')
  const [contributions, setContributions] = useState([])
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)
  const [modalOpen, setModalOpen] = useState(false)
  const [form, setForm] = useState(emptyForm)
  const [saving, setSaving] = useState(false)
  const contributionRequest = useRef(0)

  const reloadCampaigns = () =>
    getCampaigns()
      .then(setAllCampaigns)
      .catch(() => {})

  useEffect(() => {
    let ignore = false
    getCampaigns()
      .then((data) => { if (!ignore) setAllCampaigns(data) })
      .catch(() => {})
    return () => { ignore = true }
  }, [campaigns])

  useEffect(() => {
    if (!isResident && !canRecord) return undefined
    let ignore = false
    const loadList = isResident ? getMyContributions() : getContributions()

    loadList
      .then((data) => { if (!ignore) setContributions(data) })
      .catch((error) => {
        if (!ignore) setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể tải danh sách đóng góp.') })
      })
      .finally(() => { if (!ignore) setLoading(false) })

    // RESIDENT không được gọi /api/apartments (403).
    if (canRecord) {
      getApartments()
        .then((data) => { if (!ignore) setApartments(data) })
        .catch(() => { if (!ignore) setApartments([]) })
    }

    return () => { ignore = true }
  }, [isResident, canRecord])

  const loadContributions = async (campaignId, apartmentId) => {
    const requestId = ++contributionRequest.current
    setLoading(true)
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
      if (requestId === contributionRequest.current) setLoading(false)
    }
  }

  const changeFilters = (campaignId, apartmentId) => {
    setMessage(null)
    setSelectedCampaignId(campaignId)
    setApartmentFilter(apartmentId)
    setContributions([])
    loadContributions(campaignId, apartmentId)
  }

  const selectedCampaign = allCampaigns.find((campaign) => campaign.id === selectedCampaignId) || null
  const acceptingContributions = isAcceptingContributions(selectedCampaign)

  const activeContributions = useMemo(
    () => contributions.filter((item) => item.status !== 'CANCELLED'),
    [contributions],
  )
  const paidContributions = useMemo(
    () => contributions.filter((item) => item.status === 'PAID'),
    [contributions],
  )

  const getRoomNumber = (apartmentId) =>
    apartments.find((apartment) => apartment.id === apartmentId)?.roomNumber || `#${apartmentId}`

  const getCampaignName = (campaignId) =>
    allCampaigns.find((campaign) => campaign.id === campaignId)?.name || `Đợt #${campaignId}`

  const openCreate = () => {
    setMessage(null)
    setForm({
      ...emptyForm,
      apartmentId: apartmentFilter,
      amount: selectedCampaign?.suggestedAmount ?? '',
    })
    setModalOpen(true)
  }

  const submitContribution = async (event) => {
    event.preventDefault()
    setMessage(null)

    const amount = String(form.amount).trim()
    if (!form.apartmentId) {
      setMessage({ type: 'error', text: 'Vui lòng chọn căn hộ đóng góp.' })
      return
    }
    if (!AMOUNT_PATTERN.test(amount) || Number(amount) <= 0) {
      setMessage({ type: 'error', text: 'Số tiền phải lớn hơn 0, tối đa 12 chữ số phần nguyên và 2 chữ số thập phân.' })
      return
    }

    const payload = {
      campaignId: Number(selectedCampaign.id),
      apartmentId: Number(form.apartmentId),
      amount: Number(amount),
    }

    setSaving(true)
    try {
      await createContribution(payload)
      setMessage({ type: 'success', text: `Đã ghi nhận đóng góp của căn hộ ${getRoomNumber(payload.apartmentId)}.` })
      setModalOpen(false)
      await loadContributions(selectedCampaignId, apartmentFilter)
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể ghi nhận đóng góp.') })
      // 409: đợt đã bị đóng/hủy hoặc hết hạn, tải lại để hiện đúng trạng thái.
      if (error.response?.status === 409) await reloadCampaigns()
    } finally {
      setSaving(false)
    }
  }

  const changeStatus = async (contribution, action) => {
    const room = getRoomNumber(contribution.apartmentId)
    if (!window.confirm(`Chuyển khoản đóng góp của căn hộ ${room} sang "${STATUS_LABELS[action.status]}"?`)) return
    setMessage(null)
    try {
      await updateContributionStatus(contribution.id, action.status)
      setMessage({ type: 'success', text: `Đã cập nhật khoản đóng góp của căn hộ ${room}.` })
      await loadContributions(selectedCampaignId, apartmentFilter)
    } catch (error) {
      setMessage({ type: 'error', text: getErrorMessage(error, 'Không thể cập nhật trạng thái đóng góp.') })
    }
  }

  if (!isResident && !canRecord) return null

  const renderStatus = (status) => (
    <span className={`contribution-status ${String(status).toLowerCase()}`}>
      {STATUS_LABELS[status] || status}
    </span>
  )

  if (isResident) {
    return (
      <section className="contribution-section">
        <div className="contribution-header">
          <div>
            <p>LỊCH SỬ ĐÓNG GÓP</p>
            <h2>Đóng góp của hộ gia đình</h2>
          </div>
        </div>

        {message && <div className={`campaign-message ${message.type}`}>{message.text}</div>}

        <div className="campaign-table-wrap">
          {loading ? (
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
                    <td className="contribution-nowrap">{formatMoney(contribution.amount)}</td>
                    <td>{renderStatus(contribution.status)}</td>
                    <td className="contribution-nowrap">{formatDateTime(contribution.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </section>
    )
  }

  return (
    <section className="contribution-section">
      <div className="contribution-header">
        <div>
          <p>KHOẢN ĐÓNG GÓP</p>
          <h2>{selectedCampaign ? selectedCampaign.name : 'Tất cả đợt vận động'}</h2>
        </div>
        <button
          type="button"
          className="campaign-add contribution-add"
          onClick={openCreate}
          disabled={!acceptingContributions}
          title={acceptingContributions ? undefined : 'Chọn một đợt đang mở để ghi nhận đóng góp'}
        >
          + Ghi nhận đóng góp
        </button>
      </div>

      <div className="contribution-filters">
        <select
          value={selectedCampaignId ?? ''}
          onChange={(event) => changeFilters(event.target.value ? Number(event.target.value) : null, apartmentFilter)}
        >
          <option value="">Tất cả đợt</option>
          {allCampaigns.map((campaign) => (
            <option key={campaign.id} value={campaign.id}>{campaign.name}</option>
          ))}
        </select>
        <select
          value={apartmentFilter}
          onChange={(event) => changeFilters(selectedCampaignId, event.target.value)}
        >
          <option value="">Tất cả căn hộ</option>
          {apartments.map((apartment) => (
            <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>
          ))}
        </select>
      </div>

      {!selectedCampaign && (
        <p className="contribution-hint">Chọn một đợt cụ thể đang mở để ghi nhận đóng góp mới.</p>
      )}
      {selectedCampaign && !acceptingContributions && (
        <p className="contribution-hint">
          Đợt vận động chỉ nhận đóng góp khi đang mở và trong thời gian {formatDate(selectedCampaign.startDate)} – {formatDate(selectedCampaign.endDate)}.
        </p>
      )}

      {message && !modalOpen && <div className={`campaign-message ${message.type}`}>{message.text}</div>}

      <div className="contribution-stats">
        <div><span>Số khoản đóng góp</span><strong>{activeContributions.length}</strong></div>
        <div><span>Tổng cam kết</span><strong>{formatMoney(sumAmount(activeContributions))}</strong></div>
        <div><span>Đã thu đủ</span><strong>{formatMoney(sumAmount(paidContributions))}</strong></div>
      </div>

      <div className="campaign-table-wrap">
        {loading ? (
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
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {contributions.map((contribution) => {
                const actions = STATUS_ACTIONS[contribution.status] || []
                return (
                  <tr key={contribution.id}>
                    {!selectedCampaignId && <td>{getCampaignName(contribution.campaignId)}</td>}
                    <td><strong>{getRoomNumber(contribution.apartmentId)}</strong></td>
                    <td className="contribution-nowrap">{formatMoney(contribution.amount)}</td>
                    <td>{renderStatus(contribution.status)}</td>
                    <td className="contribution-nowrap">{formatDateTime(contribution.createdAt)}</td>
                    <td className="contribution-actions">
                      {actions.length === 0 && <span className="contribution-muted">—</span>}
                      {actions.map((action) => (
                        <button
                          key={action.status}
                          type="button"
                          className={action.status === 'CANCELLED' ? 'contribution-danger' : 'contribution-link'}
                          onClick={() => changeStatus(contribution, action)}
                        >
                          {action.label}
                        </button>
                      ))}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        )}
      </div>

      {modalOpen && selectedCampaign && (
        <div className="campaign-modal-backdrop">
          <form className="campaign-modal contribution-modal" onSubmit={submitContribution}>
            <div className="campaign-modal-header">
              <h2>Ghi nhận đóng góp</h2>
              <button type="button" onClick={() => setModalOpen(false)}>×</button>
            </div>
            <p className="contribution-modal-subtitle">{selectedCampaign.name}</p>
            <div className="campaign-form-grid">
              <label>
                Căn hộ
                <select
                  required
                  value={form.apartmentId}
                  onChange={(event) => setForm({ ...form, apartmentId: event.target.value })}
                >
                  <option value="">Chọn căn hộ</option>
                  {apartments.map((apartment) => (
                    <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>
                  ))}
                </select>
              </label>
              <label>
                Số tiền (VNĐ)
                <input
                  required
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={form.amount}
                  onChange={(event) => setForm({ ...form, amount: event.target.value })}
                />
              </label>
            </div>
            {message?.type === 'error' && <div className="campaign-message error">{message.text}</div>}
            <div className="campaign-modal-actions">
              <button type="button" className="campaign-form-cancel" onClick={() => setModalOpen(false)}>Hủy</button>
              <button type="submit" className="campaign-save" disabled={saving}>Lưu đóng góp</button>
            </div>
          </form>
        </div>
      )}
    </section>
  )
}
