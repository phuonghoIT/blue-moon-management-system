import { useEffect, useState } from 'react'
import AppSidebar from '../components/AppSidebar.jsx'
import { getApartments } from '../api/residentApi.js'
import {
  closeVehicle,
  getUtilityCharge,
  getVehicles,
  registerVehicle,
  saveUtilityCharge,
} from '../api/billingApi.js'
import '../styles/billing.css'

const currentPeriod = () => {
  const now = new Date()
  return { year: now.getFullYear(), month: now.getMonth() + 1 }
}

function getStorage() {
  return localStorage.getItem('accessToken') ? localStorage : sessionStorage
}

export default function BillingPage({ onLogout, onNavigate }) {
  const storage = getStorage()
  const role = storage.getItem('role') || ''
  const username = storage.getItem('username') || ''
  const [apartments, setApartments] = useState([])
  const [apartmentId, setApartmentId] = useState('')
  const [period, setPeriod] = useState(currentPeriod)
  const [vehicles, setVehicles] = useState([])
  const [vehicleForm, setVehicleForm] = useState({ vehicleType: 'MOTORCYCLE', plateNumber: '' })
  const [utilityForm, setUtilityForm] = useState({
    electricityAmount: '0',
    waterAmount: '0',
    internetAmount: '0',
    providerReference: '',
  })
  const [loading, setLoading] = useState(true)
  const [savingVehicle, setSavingVehicle] = useState(false)
  const [savingUtilities, setSavingUtilities] = useState(false)
  const [message, setMessage] = useState(null)

  const loadData = async (selectedApartmentId, selectedPeriod) => {
    if (!selectedApartmentId) return
    setLoading(true)
    try {
      const [vehicleData, utilityData] = await Promise.all([
        getVehicles(selectedApartmentId),
        getUtilityCharge(selectedApartmentId, selectedPeriod.year, selectedPeriod.month),
      ])
      setVehicles(vehicleData || [])
      setUtilityForm({
        electricityAmount: String(utilityData.electricityAmount ?? 0),
        waterAmount: String(utilityData.waterAmount ?? 0),
        internetAmount: String(utilityData.internetAmount ?? 0),
        providerReference: utilityData.providerReference || '',
      })
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể tải dữ liệu phí V2.',
      })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    let cancelled = false
    getApartments()
      .then((items) => {
        if (cancelled) return
        setApartments(items || [])
        if (items?.length) setApartmentId(String(items[0].id))
        else setLoading(false)
      })
      .catch((error) => {
        if (!cancelled) {
          setMessage({
            type: 'error',
            text: error.response?.data?.message || 'Không thể tải danh sách căn hộ.',
          })
          setLoading(false)
        }
      })
    return () => { cancelled = true }
  }, [])

  useEffect(() => {
    if (!apartmentId) return undefined
    let cancelled = false
    Promise.all([
      getVehicles(apartmentId),
      getUtilityCharge(apartmentId, period.year, period.month),
    ])
      .then(([vehicleData, utilityData]) => {
        if (cancelled) return
        setVehicles(vehicleData || [])
        setUtilityForm({
          electricityAmount: String(utilityData.electricityAmount ?? 0),
          waterAmount: String(utilityData.waterAmount ?? 0),
          internetAmount: String(utilityData.internetAmount ?? 0),
          providerReference: utilityData.providerReference || '',
        })
      })
      .catch((error) => {
        if (!cancelled) {
          setMessage({
            type: 'error',
            text: error.response?.data?.message || 'Không thể tải dữ liệu phí V2.',
          })
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => { cancelled = true }
  }, [apartmentId, period.year, period.month])

  const activeVehicles = vehicles.filter((vehicle) => !vehicle.validTo)
  const submitVehicle = async (event) => {
    event.preventDefault()
    if (!apartmentId) return
    setSavingVehicle(true)
    setMessage(null)
    try {
      await registerVehicle({
        apartmentId: Number(apartmentId),
        vehicleType: vehicleForm.vehicleType,
        plateNumber: vehicleForm.plateNumber.trim(),
      })
      setVehicleForm((current) => ({ ...current, plateNumber: '' }))
      setMessage({
        type: 'success',
        text: 'Đã đăng ký phương tiện. Phí tính đủ tháng khi ngày đăng ký giao với kỳ thu; nếu hóa đơn đã phát hành, hệ thống bổ sung phí hoặc tạo hóa đơn điều chỉnh.',
      })
      await loadData(apartmentId, period)
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể đăng ký phương tiện.',
      })
    } finally {
      setSavingVehicle(false)
    }
  }

  const submitUtilities = async (event) => {
    event.preventDefault()
    if (!apartmentId) return
    const amounts = ['electricityAmount', 'waterAmount', 'internetAmount']
      .map((key) => Number(utilityForm[key]))
    if (amounts.some((amount) => !Number.isFinite(amount) || amount < 0)) {
      setMessage({ type: 'error', text: 'Số tiền tiện ích phải lớn hơn hoặc bằng 0.' })
      return
    }
    setSavingUtilities(true)
    setMessage(null)
    try {
      await saveUtilityCharge({
        apartmentId: Number(apartmentId),
        billingYear: Number(period.year),
        billingMonth: Number(period.month),
        electricityAmount: amounts[0],
        waterAmount: amounts[1],
        internetAmount: amounts[2],
        providerReference: utilityForm.providerReference.trim() || null,
      })
      setMessage({ type: 'success', text: 'Đã lưu khoản điện, nước và internet cho kỳ thu.' })
      await loadData(apartmentId, period)
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể lưu khoản tiện ích.',
      })
    } finally {
      setSavingUtilities(false)
    }
  }

  const endVehicle = async (id) => {
    setMessage(null)
    try {
      await closeVehicle(id)
      setMessage({ type: 'success', text: 'Đã kết thúc đăng ký phương tiện.' })
      await loadData(apartmentId, period)
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể kết thúc đăng ký phương tiện.',
      })
    }
  }

  return (
    <main className="billing-layout">
      <AppSidebar active="billing" role={role} onNavigate={onNavigate} onLogout={onLogout} />
      <section className="billing-content">
        <header className="billing-header">
          <div>
            <p>PHIÊN BẢN 2.0</p>
            <h1>Phí gửi xe và tiện ích</h1>
          </div>
          <div>{username} · {role}</div>
        </header>

        {message && <div className={`billing-message ${message.type}`}>{message.text}</div>}

        <div className="billing-toolbar">
          <label>
            Căn hộ
            <select value={apartmentId} onChange={(event) => setApartmentId(event.target.value)}>
              {apartments.map((apartment) => (
                <option key={apartment.id} value={apartment.id}>
                  {apartment.roomNumber}
                </option>
              ))}
            </select>
          </label>
          <label>
            Năm thu
            <input
              type="number"
              min="2000"
              max="2100"
              value={period.year}
              onChange={(event) => setPeriod({ ...period, year: event.target.value })}
            />
          </label>
          <label>
            Tháng thu
            <select
              value={period.month}
              onChange={(event) => setPeriod({ ...period, month: event.target.value })}
            >
              {Array.from({ length: 12 }, (_, index) => index + 1).map((month) => (
                <option key={month} value={month}>{month}</option>
              ))}
            </select>
          </label>
        </div>

        {loading ? <p className="billing-empty">Đang tải dữ liệu...</p> : (
          <div className="billing-grid">
            <section className="billing-card">
              <h2>Phương tiện đang đăng ký</h2>
              <p className="billing-note">
                Phí tháng: xe máy 70.000 VNĐ/xe; ô tô 1.200.000 VNĐ/xe.
                Đăng ký bất kỳ ngày nào trong tháng tính đủ tháng đó; ngừng trước tháng sau thì không tính kỳ sau.
              </p>
              <form className="billing-form" onSubmit={submitVehicle}>
                <label>
                  Loại xe
                  <select
                    value={vehicleForm.vehicleType}
                    onChange={(event) => setVehicleForm({ ...vehicleForm, vehicleType: event.target.value })}
                  >
                    <option value="MOTORCYCLE">Xe máy</option>
                    <option value="CAR">Ô tô</option>
                  </select>
                </label>
                <label>
                  Biển số
                  <input
                    required
                    maxLength="20"
                    value={vehicleForm.plateNumber}
                    onChange={(event) => setVehicleForm({ ...vehicleForm, plateNumber: event.target.value })}
                  />
                </label>
                <button type="submit" disabled={savingVehicle || !apartmentId}>
                  {savingVehicle ? 'Đang lưu...' : 'Đăng ký xe'}
                </button>
              </form>
              {activeVehicles.length === 0 ? <p className="billing-empty">Chưa có xe đăng ký.</p> : (
                <div className="billing-table-wrap">
                  <table>
                    <thead><tr><th>Loại xe</th><th>Biển số</th><th>Ngày bắt đầu</th><th /></tr></thead>
                    <tbody>
                      {activeVehicles.map((vehicle) => (
                        <tr key={vehicle.id}>
                          <td>{vehicle.vehicleType === 'CAR' ? 'Ô tô' : 'Xe máy'}</td>
                          <td>{vehicle.plateNumber}</td>
                          <td>{vehicle.validFrom}</td>
                          <td><button type="button" onClick={() => endVehicle(vehicle.id)}>Ngừng</button></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>

            <section className="billing-card">
              <h2>Tiền thu hộ theo thông báo</h2>
              <p className="billing-note">
                Nhập số tiền cho căn hộ và kỳ đã chọn. Nếu khoản nào không phát sinh, giữ bằng 0.
              </p>
              <form className="billing-form" onSubmit={submitUtilities}>
                <label>
                  Điện (VNĐ)
                  <input
                    type="number"
                    min="0"
                    step="0.01"
                    value={utilityForm.electricityAmount}
                    onChange={(event) => setUtilityForm({ ...utilityForm, electricityAmount: event.target.value })}
                  />
                </label>
                <label>
                  Nước (VNĐ)
                  <input
                    type="number"
                    min="0"
                    step="0.01"
                    value={utilityForm.waterAmount}
                    onChange={(event) => setUtilityForm({ ...utilityForm, waterAmount: event.target.value })}
                  />
                </label>
                <label>
                  Internet (VNĐ)
                  <input
                    type="number"
                    min="0"
                    step="0.01"
                    value={utilityForm.internetAmount}
                    onChange={(event) => setUtilityForm({ ...utilityForm, internetAmount: event.target.value })}
                  />
                </label>
                <label>
                  Mã tham chiếu nhà cung cấp
                  <input
                    maxLength="200"
                    value={utilityForm.providerReference}
                    onChange={(event) => setUtilityForm({ ...utilityForm, providerReference: event.target.value })}
                  />
                </label>
                <button type="submit" disabled={savingUtilities || !apartmentId}>
                  {savingUtilities ? 'Đang lưu...' : `Lưu kỳ ${String(period.month).padStart(2, '0')}/${period.year}`}
                </button>
              </form>
            </section>
          </div>
        )}
      </section>
    </main>
  )
}
