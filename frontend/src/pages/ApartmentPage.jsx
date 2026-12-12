import { useEffect, useMemo, useState } from 'react'
import { logout } from '../api/authApi.js'
import {
  createApartment,
  deleteApartment,
  getApartments,
  updateApartment,
} from '../api/apartmentApi.js'
import '../styles/apartments.css'

const emptyForm = {
  roomNumber: '',
  floor: '',
  areaM2: '',
  roomType: 'RESIDENTIAL',
}

function getStorage() {
  return localStorage.getItem('accessToken') ? localStorage : sessionStorage
}

export default function ApartmentPage({ onLogout, onNavigate }) {
  const storage = getStorage()
  const role = storage.getItem('role') || ''
  const username = storage.getItem('username') || ''
  const canManage = role === 'MANAGER'

  const [apartments, setApartments] = useState([])
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(emptyForm)

  //load apartments
  const loadApartments = async () => {
    setLoading(true)
    try {
      const data = await getApartments()
      setApartments(data)
    } catch (error) {
      setApartments([])
      setMessage(null)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadApartments()
  }, [])

  const filteredApartments = useMemo(() => {
    const keyword = search.trim().toLowerCase()
    if (!keyword) return apartments
    return apartments.filter((apartment) =>
      [apartment.roomNumber, apartment.floor, apartment.roomType, apartment.status]
        .filter((value) => value !== null && value !== undefined)
        .some((value) => String(value).toLowerCase().includes(keyword)),
    )
  }, [apartments, search])

  const openCreate = () => {
    setEditing(null)
    setForm(emptyForm)
    setModalOpen(true)
  }

  const openEdit = (apartment) => {
    setEditing(apartment)
    setForm({
      roomNumber: apartment.roomNumber || '',
      floor: apartment.floor ?? '',
      areaM2: apartment.areaM2 ?? '',
      roomType: apartment.roomType || 'RESIDENTIAL',
    })
    setModalOpen(true)
  }

  const submitApartment = async (event) => {
    event.preventDefault()
    setMessage(null)

    if (!form.roomNumber.trim() || !form.floor || Number(form.areaM2) <= 0) {
      setMessage({ type: 'error', text: 'Vui lòng nhập mã phòng, tầng và diện tích lớn hơn 0.' })
      return
    }

    const payload = {
      roomNumber: form.roomNumber.trim(),
      floor: Number(form.floor),
      areaM2: Number(form.areaM2),
      roomType: form.roomType,
    }

    //add + update apartment 
    try {
      if (editing) {
        await updateApartment(editing.id, payload)
        setMessage({ type: 'success', text: 'Cập nhật căn hộ thành công.' })
      } else {
        await createApartment(payload)
        setMessage({ type: 'success', text: 'Thêm căn hộ thành công.' })
      }
      setModalOpen(false)
      await loadApartments()
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể lưu căn hộ.' })
    }
  }
  // delete aparment
  const removeApartment = async (apartment) => {
    if (!window.confirm(`Xóa căn hộ ${apartment.roomNumber}?`)) return

    try {
      await deleteApartment(apartment.id)
      setMessage({ type: 'success', text: 'Đã xóa căn hộ.' })
      await loadApartments()
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể xóa căn hộ.' })
    }
  }

  const handleLogout = () => {
    logout()
    onLogout?.()
  }

  return (
    <main className="apartment-layout">
      <aside className="apartment-sidebar">
        <div className="apartment-brand">BLUE MOON</div>
        <nav>
          <button type="button" onClick={() => onNavigate?.('apartments')} className="active">Căn hộ</button>
          <button type="button" onClick={() => onNavigate?.('residents')}>Nhân khẩu</button>
          <button type="button" onClick={() => onNavigate?.('history')}>Tra cứu tài chính</button>
          <button type="button" onClick={() => onNavigate?.('fees')}>Khoản thu</button>
          <button type="button" onClick={() => onNavigate?.('finance')}>Báo cáo tài chính</button>
          {canManage && <button type="button" onClick={() => onNavigate?.('campaigns')}>Quỹ đóng góp</button>}
          {canManage && <button type="button" onClick={() => onNavigate?.('account')}>Tài khoản</button>}
        </nav>
        <button type="button" className="apartment-logout" onClick={handleLogout}>Đăng xuất</button>
      </aside>

      <section className="apartment-content">
        <header className="apartment-header">
          <div>
            <p>QUẢN LÝ CĂN HỘ</p>
            <h1>Danh sách căn hộ</h1>
          </div>
          <div className="apartment-account">{username} · {role}</div>
        </header>

        <div className="apartment-toolbar">
          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Tìm theo mã phòng, tầng, loại phòng hoặc trạng thái..."
          />
          {canManage && <button type="button" className="apartment-add" onClick={openCreate}>+ Thêm căn hộ</button>}
        </div>

        {message && <div className={`apartment-message ${message.type}`}>{message.text}</div>}

        <div className="apartment-table-wrap">
          {loading ? (
            <p className="apartment-empty">Đang tải dữ liệu...</p>
          ) : filteredApartments.length === 0 ? (
            <p className="apartment-empty">Không có căn hộ phù hợp.</p>
          ) : (
            <table className="apartment-table">
              <thead>
                <tr>
                  <th>Mã phòng</th>
                  <th>Tầng</th>
                  <th>Diện tích</th>
                  <th>Loại phòng</th>
                  <th>Trạng thái</th>
                  {canManage && <th>Thao tác</th>}
                </tr>
              </thead>
              <tbody>
                {filteredApartments.map((apartment) => (
                  <tr key={apartment.id}>
                    <td><strong>{apartment.roomNumber}</strong></td>
                    <td>{apartment.floor}</td>
                    <td>{apartment.areaM2} m²</td>
                    <td>{apartment.roomType}</td>
                    <td><span className={`apartment-status ${String(apartment.status).toLowerCase()}`}>{apartment.status}</span></td>
                    {canManage && (
                      <td>
                        <button type="button" className="apartment-edit" onClick={() => openEdit(apartment)}>Sửa</button>
                        <button type="button" className="apartment-delete" onClick={() => removeApartment(apartment)}>Xóa</button>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </section>

      {modalOpen && (
        <div className="apartment-modal-backdrop">
          <form className="apartment-modal" onSubmit={submitApartment}>
            <div className="apartment-modal-header">
              <h2>{editing ? 'Cập nhật căn hộ' : 'Thêm căn hộ'}</h2>
              <button type="button" onClick={() => setModalOpen(false)}>×</button>
            </div>
            <div className="apartment-form-grid">
              <label>Mã phòng<input required maxLength={20} value={form.roomNumber} onChange={(event) => setForm({ ...form, roomNumber: event.target.value })} /></label>
              <label>Tầng<input required type="number" value={form.floor} onChange={(event) => setForm({ ...form, floor: event.target.value })} /></label>
              <label>Diện tích (m²)<input required type="number" min="0.01" step="0.01" value={form.areaM2} onChange={(event) => setForm({ ...form, areaM2: event.target.value })} /></label>
              <label>Loại phòng<select value={form.roomType} onChange={(event) => setForm({ ...form, roomType: event.target.value })}><option value="KIOT">KIOT</option><option value="PODIUM">PODIUM</option><option value="RESIDENTIAL">RESIDENTIAL</option><option value="PENTHOUSE">PENTHOUSE</option></select></label>
            </div>
            <div className="apartment-modal-actions">
              <button type="button" className="apartment-cancel" onClick={() => setModalOpen(false)}>Hủy</button>
              <button type="submit" className="apartment-save">Lưu căn hộ</button>
            </div>
          </form>
        </div>
      )}
    </main>
  )
}
