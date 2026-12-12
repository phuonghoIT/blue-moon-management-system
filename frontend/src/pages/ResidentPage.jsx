import { useEffect, useMemo, useState } from 'react'
import { logout } from '../api/authApi.js'
import {
  createResident,
  deleteResident,
  getApartments,
  getMyResidencies,
  getResidents,
  updateResident,
} from '../api/residentApi.js'
import '../styles/residents.css'

const emptyForm = {
  apartmentId: '',
  fullName: '',
  nationalId: '',
  dateOfBirth: '',
  gender: 'OTHER',
  phoneNumber: '',
  relationshipWithHead: '',
  isHouseholdHead: false,
  residenceStatus: 'PERMANENT',
}

function getStorage() {
  return localStorage.getItem('accessToken') ? localStorage : sessionStorage
}

export default function ResidentPage({ onLogout, onNavigate }) {
  const storage = getStorage()
  const role = storage.getItem('role') || ''
  const username = storage.getItem('username') || ''
  const canManage = role === 'MANAGER'

  const [residents, setResidents] = useState([])
  const [apartments, setApartments] = useState([])
  const [apartmentId, setApartmentId] = useState('')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(emptyForm)

  const loadResidents = async (filter) => {
    setLoading(true)
    try {
      const data = role === 'RESIDENT'
        ? await getMyResidencies()
        : await getResidents(filter || undefined)
      setResidents(data)
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể tải danh sách cư dân.' })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadResidents()
    if (role !== 'RESIDENT') {
      getApartments().then(setApartments).catch(() => setApartments([]))
    }
  }, [])

  const filteredResidents = useMemo(() => {
    const keyword = search.trim().toLowerCase()
    if (!keyword) return residents
    return residents.filter((resident) =>
      [resident.fullName, resident.nationalId, resident.phoneNumber, resident.residenceStatus]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(keyword)),
    )
  }, [residents, search])

  const openCreate = () => {
    setEditing(null)
    setForm({ ...emptyForm, apartmentId: apartmentId || '' })
    setModalOpen(true)
  }

  const openEdit = (resident) => {
    setEditing(resident)
    setForm({
      apartmentId: resident.apartmentId || '',
      fullName: resident.fullName || '',
      nationalId: resident.nationalId || '',
      dateOfBirth: resident.dateOfBirth || '',
      gender: resident.gender || 'OTHER',
      phoneNumber: resident.phoneNumber || '',
      relationshipWithHead: resident.relationshipWithHead || '',
      isHouseholdHead: Boolean(resident.isHouseholdHead),
      residenceStatus: resident.residenceStatus || 'PERMANENT',
    })
    setModalOpen(true)
  }

  const submitResident = async (event) => {
    event.preventEvent?.()
    event.preventDefault()
    setMessage(null)

    if (!form.fullName.trim() || !form.relationshipWithHead.trim() || !form.apartmentId) {
      setMessage({ type: 'error', text: 'Vui lòng nhập họ tên, quan hệ chủ hộ và căn hộ.' })
      return
    }

    const payload = {
      ...form,
      apartmentId: Number(form.apartmentId),
      dateOfBirth: form.dateOfBirth || null,
    }

    try {
      if (editing) {
        await updateResident(editing.id, payload)
        setMessage({ type: 'success', text: 'Cập nhật cư dân thành công.' })
      } else {
        await createResident(payload)
        setMessage({ type: 'success', text: 'Thêm cư dân thành công.' })
      }
      setModalOpen(false)
      await loadResidents(apartmentId)
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể lưu cư dân.' })
    }
  }

  const removeResident = async (resident) => {
    if (!window.confirm(`Chuyển cư dân "${resident.fullName}" sang trạng thái đã chuyển đi?`)) return
    try {
      await deleteResident(resident.id)
      setMessage({ type: 'success', text: 'Đã xóa mềm cư dân.' })
      await loadResidents(apartmentId)
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể xóa cư dân.' })
    }
  }

  const handleApartmentFilter = (value) => {
    setApartmentId(value)
    loadResidents(value)
  }

  const handleLogout = () => {
    logout()
    onLogout?.()
  }

  return (
    <main className="resident-layout">
      <aside className="resident-sidebar">
        <div className="resident-brand">BLUE MOON</div>
        <nav>
          {role === 'MANAGER' && <button onClick={() => onNavigate?.('apartments')}>Căn hộ</button>}
          <button className="resident-nav-active">Nhân khẩu</button>
          <button type="button" onClick={() => onNavigate?.('history')}>Lịch sử nộp phí</button>
          {role === 'MANAGER' && <button onClick={() => onNavigate?.('fees')}>Khoản thu</button>}
          <button type="button" onClick={() => onNavigate?.('account')}>Tài khoản</button>
        </nav>
        <button className="resident-logout" type="button" onClick={handleLogout}>Đăng xuất</button>
      </aside>

      <section className="resident-content">
        <header className="resident-header">
          <div>
            <p>QUẢN LÝ CƯ DÂN</p>
            <h1>Nhân khẩu</h1>
          </div>
          <div className="resident-account">{username} · {role}</div>
        </header>

        <div className="resident-toolbar">
          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Tìm theo tên, CCCD, số điện thoại..."
          />
          {role !== 'RESIDENT' && (
            <select value={apartmentId} onChange={(event) => handleApartmentFilter(event.target.value)}>
              <option value="">Tất cả căn hộ</option>
              {apartments.map((apartment) => (
                <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>
              ))}
            </select>
          )}
          {canManage && <button type="button" className="resident-add" onClick={openCreate}>+ Thêm cư dân</button>}
        </div>

        {message && <div className={`resident-message ${message.type}`}>{message.text}</div>}

        <div className="resident-table-wrap">
          {loading ? (
            <p className="resident-empty">Đang tải dữ liệu...</p>
          ) : filteredResidents.length === 0 ? (
            <p className="resident-empty">Không có cư dân phù hợp.</p>
          ) : (
            <table className="resident-table">
              <thead>
                <tr>
                  <th>Họ tên</th>
                  <th>CCCD</th>
                  <th>Căn hộ</th>
                  <th>Quan hệ</th>
                  <th>Trạng thái</th>
                  {canManage && <th>Thao tác</th>}
                </tr>
              </thead>
              <tbody>
                {filteredResidents.map((resident) => (
                  <tr key={resident.id}>
                    <td>
                      <strong>{resident.fullName}</strong>
                      {resident.isHouseholdHead && <span className="resident-head">Chủ hộ</span>}
                    </td>
                    <td>{resident.nationalId || '—'}</td>
                    <td>{apartments.find((item) => item.id === resident.apartmentId)?.roomNumber || resident.apartmentId || '—'}</td>
                    <td>{resident.relationshipWithHead}</td>
                    <td><span className="resident-status">{resident.residenceStatus}</span></td>
                    {canManage && (
                      <td>
                        <button type="button" className="resident-edit" onClick={() => openEdit(resident)}>Sửa</button>
                        <button type="button" className="resident-delete" onClick={() => removeResident(resident)}>Xóa</button>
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
        <div className="resident-modal-backdrop" role="presentation">
          <form className="resident-modal" onSubmit={submitResident}>
            <div className="resident-modal-header">
              <h2>{editing ? 'Cập nhật cư dân' : 'Thêm cư dân'}</h2>
              <button type="button" onClick={() => setModalOpen(false)}>×</button>
            </div>
            <div className="resident-form-grid">
              <label>Căn hộ<select required value={form.apartmentId} onChange={(event) => setForm({ ...form, apartmentId: event.target.value })}><option value="">Chọn căn hộ</option>{apartments.map((item) => <option key={item.id} value={item.id}>{item.roomNumber}</option>)}</select></label>
              <label>Họ tên<input required value={form.fullName} onChange={(event) => setForm({ ...form, fullName: event.target.value })} /></label>
              <label>CCCD<input value={form.nationalId} onChange={(event) => setForm({ ...form, nationalId: event.target.value })} /></label>
              <label>Ngày sinh<input type="date" value={form.dateOfBirth} onChange={(event) => setForm({ ...form, dateOfBirth: event.target.value })} /></label>
              <label>Giới tính<select value={form.gender} onChange={(event) => setForm({ ...form, gender: event.target.value })}><option value="MALE">Nam</option><option value="FEMALE">Nữ</option><option value="OTHER">Khác</option></select></label>
              <label>Số điện thoại<input value={form.phoneNumber} onChange={(event) => setForm({ ...form, phoneNumber: event.target.value })} /></label>
              <label>Quan hệ với chủ hộ<input required value={form.relationshipWithHead} onChange={(event) => setForm({ ...form, relationshipWithHead: event.target.value })} /></label>
              <label>Trạng thái cư trú<select value={form.residenceStatus} onChange={(event) => setForm({ ...form, residenceStatus: event.target.value })}><option value="PERMANENT">PERMANENT</option><option value="TEMPORARY">TEMPORARY</option><option value="ABSENT">ABSENT</option><option value="MOVED_OUT">MOVED_OUT</option></select></label>
              <label className="resident-check"><input type="checkbox" checked={form.isHouseholdHead} onChange={(event) => setForm({ ...form, isHouseholdHead: event.target.checked })} /> Là chủ hộ</label>
            </div>
            <div className="resident-modal-actions">
              <button type="button" className="resident-cancel" onClick={() => setModalOpen(false)}>Hủy</button>
              <button type="submit" className="resident-save">Lưu cư dân</button>
            </div>
          </form>
        </div>
      )}
    </main>
  )
}
