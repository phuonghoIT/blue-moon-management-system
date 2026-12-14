import { useEffect, useMemo, useState } from 'react'
import AppSidebar from '../components/AppSidebar.jsx'
import {
  createApartment,
  deleteApartment,
  getApartments,
  updateApartment,
} from '../api/apartmentApi.js'
import {
  closeOwnership,
  createOwnership,
  getOwnerships,
  transferOwnership,
} from '../api/ownershipApi.js'
import { getResidents } from '../api/residentApi.js'
import '../styles/apartments.css'
import '../styles/workflows.css'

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
  const [ownershipApartment, setOwnershipApartment] = useState(null)
  const [ownerships, setOwnerships] = useState([])
  const [people, setPeople] = useState([])
  const [ownershipForm, setOwnershipForm] = useState({ personId: '', validFrom: '' })
  const [closeDate, setCloseDate] = useState(new Date().toISOString().slice(0, 10))
  const [ownershipLoading, setOwnershipLoading] = useState(false)
  const [ownershipSaving, setOwnershipSaving] = useState(false)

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
    getResidents().then(setPeople).catch(() => setPeople([]))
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

  const openOwnerships = async (apartment) => {
    setOwnershipApartment(apartment)
    setOwnershipForm({ personId: '', validFrom: '' })
    setOwnershipLoading(true)
    try {
      setOwnerships(await getOwnerships({ apartmentId: apartment.id }))
    } catch (error) {
      setOwnerships([])
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể tải lịch sử sở hữu.' })
    } finally {
      setOwnershipLoading(false)
    }
  }

  const saveOwnership = async (event) => {
    event.preventDefault()
    if (!ownershipApartment || !ownershipForm.personId) return
    setOwnershipSaving(true)
    setMessage(null)
    try {
      const request = {
        apartmentId: ownershipApartment.id,
        personId: Number(ownershipForm.personId),
        ...(ownershipForm.validFrom ? { validFrom: ownershipForm.validFrom } : {}),
      }
      const currentOwnership = ownerships.find((ownership) => !ownership.validTo)
      if (currentOwnership) {
        await transferOwnership(request)
        setMessage({ type: 'success', text: 'Đã chuyển chủ sở hữu căn hộ.' })
      } else {
        await createOwnership(request)
        setMessage({ type: 'success', text: 'Đã tạo quyền sở hữu.' })
      }
      setOwnershipForm({ personId: '', validFrom: '' })
      setOwnerships(await getOwnerships({ apartmentId: ownershipApartment.id }))
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể lưu quyền sở hữu.' })
    } finally {
      setOwnershipSaving(false)
    }
  }

  const submitCloseOwnership = async (id) => {
    try {
      await closeOwnership(id, closeDate)
      setMessage({ type: 'success', text: 'Đã đóng quyền sở hữu.' })
      setOwnerships(await getOwnerships({ apartmentId: ownershipApartment.id }))
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể đóng quyền sở hữu.' })
    }
  }

  const handleLogout = () => {
    logout()
    onLogout?.()
  }

  return (
    <main className="apartment-layout">
      <AppSidebar active="apartments" role={role} onNavigate={onNavigate} onLogout={onLogout} />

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
                          <button type="button" className="apartment-owner" onClick={() => openOwnerships(apartment)}>Sở hữu</button>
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
      {ownershipApartment && (
        <div className="apartment-modal-backdrop" role="presentation">
          <section className="apartment-modal ownership-modal" role="dialog" aria-modal="true" aria-labelledby="ownership-title">
            <div className="apartment-modal-header">
              <div>
                <p className="ownership-eyebrow">LỊCH SỬ SỞ HỮU</p>
                <h2 id="ownership-title">Căn hộ {ownershipApartment.roomNumber}</h2>
              </div>
              <button type="button" aria-label="Đóng" onClick={() => setOwnershipApartment(null)}>×</button>
            </div>
            {message && <div className={`apartment-message ${message.type}`}>{message.text}</div>}
            {ownershipLoading ? (
              <p className="apartment-empty">Đang tải lịch sử sở hữu...</p>
            ) : ownerships.length === 0 ? (
              <p className="apartment-empty">Chưa có lịch sử sở hữu.</p>
            ) : (
              <div className="apartment-table-wrap ownership-table-wrap">
                <table className="apartment-table">
                  <thead><tr><th>Chủ sở hữu</th><th>Từ ngày</th><th>Đến ngày</th><th>Trạng thái</th><th /></tr></thead>
                  <tbody>
                    {ownerships.map((ownership) => (
                      <tr key={ownership.id}>
                        <td>{ownership.personName} <small>#{ownership.personId}</small></td>
                        <td>{ownership.validFrom || '—'}</td>
                        <td>{ownership.validTo || '—'}</td>
                        <td>{ownership.validTo ? 'Đã kết thúc' : 'Hiện tại'}</td>
                        <td>
                          {!ownership.validTo && (
                            <button
                              type="button"
                              className="apartment-delete"
                              onClick={() => submitCloseOwnership(ownership.id)}
                            >
                              Đóng
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
            {ownerships.some((ownership) => !ownership.validTo) && (
              <label className="ownership-close-date">
                Ngày kết thúc chủ sở hữu hiện tại
                <input type="date" value={closeDate} onChange={(event) => setCloseDate(event.target.value)} />
              </label>
            )}
            <form className="ownership-form" onSubmit={saveOwnership}>
              <h3>{ownerships.some((ownership) => !ownership.validTo) ? 'Chuyển chủ sở hữu' : 'Thêm chủ sở hữu'}</h3>
              <label>
                ID hồ sơ người sở hữu
                <input
                  type="number"
                  required
                  value={ownershipForm.personId}
                  onChange={(event) => setOwnershipForm({ ...ownershipForm, personId: event.target.value })}
                  list="ownership-person-options"
                  placeholder="Chọn hoặc nhập person ID"
                />
                <datalist id="ownership-person-options">
                  {people.map((person) => (
                    <option key={person.personId || person.id} value={person.personId}>
                      {person.fullName}
                    </option>
                  ))}
                </datalist>
              </label>
              <label>
                Ngày bắt đầu
                <input
                  type="date"
                  value={ownershipForm.validFrom}
                  onChange={(event) => setOwnershipForm({ ...ownershipForm, validFrom: event.target.value })}
                />
              </label>
              <p className="ownership-help">Có thể chọn cư dân hiện hành hoặc nhập ID People đã tồn tại. Ngày bắt đầu để trống sẽ dùng ngày hôm nay.</p>
              <div className="apartment-modal-actions">
                <button type="button" className="apartment-cancel" onClick={() => setOwnershipApartment(null)}>Đóng cửa sổ</button>
                <button type="submit" className="apartment-save" disabled={ownershipSaving}>
                  {ownershipSaving ? 'Đang lưu...' : ownerships.some((ownership) => !ownership.validTo) ? 'Chuyển chủ' : 'Tạo ownership'}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}
    </main>
  )
}
