import { useCallback, useEffect, useMemo, useState } from 'react'
import AppSidebar from '../components/AppSidebar.jsx'
import {
  createApartment,
  deleteApartment,
  getApartments,
  updateApartment,
} from '../api/apartmentApi.js'
import { getResidents } from '../api/residentApi.js'
import {
  closeOwnership,
  createOwnership,
  getOwnerships,
  transferOwnership,
} from '../api/ownershipApi.js'
import '../styles/apartments.css'
import '../styles/ownership.css'

const emptyForm = {
  roomNumber: '',
  floor: '',
  areaM2: '',
  roomType: 'RESIDENTIAL',
}

const today = () => new Date().toISOString().slice(0, 10)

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
  const [people, setPeople] = useState([])
  const [ownerships, setOwnerships] = useState([])
  const [ownershipLoading, setOwnershipLoading] = useState(false)
  const [ownershipAction, setOwnershipAction] = useState('create')
  const [ownershipForm, setOwnershipForm] = useState({ apartmentId: '', personId: '', validFrom: today() })

  const loadOwnerships = useCallback(async (apartmentId) => {
    if (!apartmentId) return
    setOwnershipLoading(true)
    try {
      setOwnerships(await getOwnerships({ apartmentId: Number(apartmentId) }))
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể tải lịch sử sở hữu.' })
    } finally {
      setOwnershipLoading(false)
    }
  }, [])

  //load apartments
  const loadApartments = useCallback(async () => {
    setLoading(true)
    try {
      const data = await getApartments()
      setApartments(data)
      setOwnershipForm((current) => {
        const apartmentId = current.apartmentId || data[0]?.id || ''
        return { ...current, apartmentId }
      })
      const selectedApartmentId = data[0]?.id
      if (selectedApartmentId) await loadOwnerships(selectedApartmentId)
    } catch {
      setApartments([])
      setMessage(null)
    } finally {
      setLoading(false)
    }
  }, [loadOwnerships])

  useEffect(() => {
    const loadInitialApartments = async () => {
      await loadApartments()
    }
    void loadInitialApartments()
  }, [loadApartments])

  const loadPeople = async () => {
    try {
      setPeople(await getResidents())
    } catch {
      setPeople([])
    }
  }

  useEffect(() => {
    const loadInitialPeople = async () => { await loadPeople() }
    void loadInitialPeople()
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

  const submitOwnership = async (event) => {
    event.preventDefault()
    setMessage(null)
    if (!ownershipForm.apartmentId || !ownershipForm.personId || !ownershipForm.validFrom) {
      setMessage({ type: 'error', text: 'Vui lòng chọn căn hộ, người sở hữu và ngày bắt đầu.' })
      return
    }
    const payload = {
      apartmentId: Number(ownershipForm.apartmentId),
      personId: Number(ownershipForm.personId),
      validFrom: ownershipForm.validFrom,
    }
    try {
      if (ownershipAction === 'transfer') await transferOwnership(payload)
      else await createOwnership(payload)
      setMessage({ type: 'success', text: ownershipAction === 'transfer' ? 'Đã chuyển chủ sở hữu.' : 'Đã tạo ownership.' })
      await loadOwnerships(ownershipForm.apartmentId)
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể lưu ownership.' })
    }
  }

  const closeCurrentOwnership = async (ownership) => {
    if (!window.confirm(`Đóng ownership của ${ownership.personName} tại ${ownership.roomNumber}?`)) return
    try {
      await closeOwnership(ownership.id, today())
      setMessage({ type: 'success', text: 'Đã đóng ownership hiện tại.' })
      await loadOwnerships(ownershipForm.apartmentId)
    } catch (error) {
      setMessage({ type: 'error', text: error.response?.data?.message || 'Không thể đóng ownership.' })
    }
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

        {canManage && <section className="ownership-panel">
          <div className="ownership-heading"><div><p>LỊCH SỬ SỞ HỮU</p><h2>Chủ sở hữu căn hộ</h2></div><span>{ownerships.length} bản ghi</span></div>
          <div className="ownership-toolbar">
            <label>Căn hộ<select value={ownershipForm.apartmentId} onChange={(event) => { setOwnershipForm({ ...ownershipForm, apartmentId: event.target.value }); loadOwnerships(event.target.value) }}><option value="">Chọn căn hộ</option>{apartments.map((apartment) => <option key={apartment.id} value={apartment.id}>{apartment.roomNumber}</option>)}</select></label>
            <label>Thao tác<select value={ownershipAction} onChange={(event) => setOwnershipAction(event.target.value)}><option value="create">Tạo ownership</option><option value="transfer">Chuyển chủ sở hữu</option></select></label>
          </div>
          <div className="ownership-table-wrap">{ownershipLoading ? <p className="apartment-empty">Đang tải lịch sử sở hữu...</p> : ownerships.length === 0 ? <p className="apartment-empty">Căn hộ chưa có lịch sử ownership.</p> : <table className="apartment-table ownership-table"><thead><tr><th>Người sở hữu</th><th>Căn hộ</th><th>Từ ngày</th><th>Đến ngày</th><th>Trạng thái</th><th></th></tr></thead><tbody>{ownerships.map((ownership) => <tr key={ownership.id}><td><strong>{ownership.personName}</strong></td><td>{ownership.roomNumber}</td><td>{ownership.validFrom}</td><td>{ownership.validTo || '—'}</td><td><span className={`ownership-status ${ownership.validTo ? 'closed' : 'current'}`}>{ownership.validTo ? 'Đã đóng' : 'Hiện tại'}</span></td><td>{!ownership.validTo && <button type="button" className="apartment-delete" onClick={() => closeCurrentOwnership(ownership)}>Đóng</button>}</td></tr>)}</tbody></table>}</div>
          <form className="ownership-form" onSubmit={submitOwnership}><h3>{ownershipAction === 'transfer' ? 'Chuyển chủ sở hữu' : 'Thêm ownership'}</h3><label>Người sở hữu<select required value={ownershipForm.personId} onChange={(event) => setOwnershipForm({ ...ownershipForm, personId: event.target.value })}><option value="">Chọn cư dân</option>{people.map((person) => <option key={person.personId} value={person.personId}>{person.fullName} · {person.nationalId || 'Chưa có CCCD'}</option>)}</select></label><label>Ngày bắt đầu<input required type="date" value={ownershipForm.validFrom} onChange={(event) => setOwnershipForm({ ...ownershipForm, validFrom: event.target.value })} /></label><button type="submit" className="apartment-save">{ownershipAction === 'transfer' ? 'Chuyển chủ' : 'Tạo ownership'}</button></form>
        </section>}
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
