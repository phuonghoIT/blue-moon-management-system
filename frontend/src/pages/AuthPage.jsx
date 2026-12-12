import { useEffect, useState } from 'react'
import AuthInput from '../components/AuthInput.jsx'
import AppSidebar from '../components/AppSidebar.jsx'
import { changePassword, createAccount, login, logout } from '../api/authApi.js'
import { getResidents } from '../api/residentApi.js'
import '../styles/auth.css'

function BuildingIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 21V8l8-4 8 4v13M8 9h2m4 0h2M8 13h2m4 0h2M8 17h2m4 0h2M2 21h20" />
    </svg>
  )
}

export default function AuthPage({ onLogin, onLogout, onNavigate }) {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({ username: '', password: '' })
  const [passwordForm, setPasswordForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  })
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState(null)
  const [loading, setLoading] = useState(false)
  const [remember, setRemember] = useState(false)
  const [residents, setResidents] = useState([])
  const [accountForm, setAccountForm] = useState({
    username: '', password: '', role: 'RESIDENT', personId: '',
  })
  const [account, setAccount] = useState(() => {
    const storage = localStorage.getItem('accessToken') ? localStorage : sessionStorage
    return storage.getItem('accessToken')
      ? { username: storage.getItem('username'), role: storage.getItem('role') }
      : null
  })

  const updateForm = (event) => {
    const setter = mode === 'login' ? setForm : setPasswordForm
    setter((current) => ({ ...current, [event.target.name]: event.target.value }))
    setErrors((current) => ({ ...current, [event.target.name]: '' }))
  }

  const switchMode = (nextMode) => {
    setMode(nextMode)
    setErrors({})
    setMessage(null)
  }

  useEffect(() => {
    if (account?.role !== 'MANAGER') return
    getResidents()
      .then(setResidents)
      .catch(() => setResidents([]))
  }, [account])

  const validate = () => {
    const nextErrors = {}
    if (mode === 'login') {
      if (!form.username.trim()) nextErrors.username = 'Vui lòng nhập tên đăng nhập.'
      if (!form.password) nextErrors.password = 'Vui lòng nhập mật khẩu.'
    } else {
      if (!passwordForm.currentPassword) {
        nextErrors.currentPassword = 'Vui lòng nhập mật khẩu hiện tại.'
      }
      if (passwordForm.newPassword.length < 8) {
        nextErrors.newPassword = 'Mật khẩu mới phải có ít nhất 8 ký tự.'
      }
      if (passwordForm.newPassword !== passwordForm.confirmPassword) {
        nextErrors.confirmPassword = 'Mật khẩu xác nhận không khớp.'
      }
    }

    setErrors(nextErrors)
    return Object.keys(nextErrors).length === 0
  }

  const handleCreateAccount = async (event) => {
    event.preventDefault()
    setMessage(null)

    if (!accountForm.username.trim()) {
      setMessage({ type: 'error', text: 'Vui lòng nhập tên đăng nhập.' })
      return
    }
    if (accountForm.password.length < 8) {
      setMessage({ type: 'error', text: 'Mật khẩu phải có ít nhất 8 ký tự.' })
      return
    }
    if (accountForm.role === 'RESIDENT' && !accountForm.personId) {
      setMessage({ type: 'error', text: 'Vui lòng chọn cư dân cho tài khoản.' })
      return
    }

    setLoading(true)
    try {
      const created = await createAccount({
        username: accountForm.username,
        password: accountForm.password,
        role: accountForm.role,
        personId: accountForm.role === 'RESIDENT' ? Number(accountForm.personId) : null,
      })
      setAccountForm({ username: '', password: '', role: 'RESIDENT', personId: '' })
      setMessage({ type: 'success', text: `Đã tạo tài khoản ${created.username}.` })
    } catch (error) {
      setMessage({
        type: 'error',
        text: error.response?.data?.message || 'Không thể tạo tài khoản.',
      })
    } finally {
      setLoading(false)
    }
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    setMessage(null)

    if (!validate()) return

    setLoading(true)
    try {
      if (mode === 'changePassword') {
        await changePassword({
          currentPassword: passwordForm.currentPassword,
          newPassword: passwordForm.newPassword,
        })
        setPasswordForm({ currentPassword: '', newPassword: '', confirmPassword: '' })
        setMessage({ type: 'success', text: 'Đổi mật khẩu thành công.' })
      } else {
        const data = await login(form)
        const storage = remember ? localStorage : sessionStorage
        const otherStorage = remember ? sessionStorage : localStorage
        otherStorage.removeItem('accessToken')
        storage.setItem('accessToken', data.accessToken)
        storage.setItem('username', data.username)
        storage.setItem('role', data.role)
        setAccount({ username: data.username, role: data.role })
        setForm({ username: form.username, password: '' })
        setMessage({ type: 'success', text: 'Đăng nhập thành công.' })
        onLogin?.(data.role)
      }
    } catch (error) {
      const text = error.response?.data?.message
        || (error.code === 'ERR_NETWORK'
          ? 'Không thể kết nối máy chủ. Kiểm tra backend đang chạy và cấu hình API.'
          : 'Không thể hoàn tất yêu cầu.')
      setMessage({ type: 'error', text })
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className={`auth-page ${account ? 'account-page' : ''}`}>
      {account && (
        <AppSidebar
          active="account"
          role={account.role}
          onNavigate={onNavigate}
          onLogout={onLogout}
        />
      )}
      <section className="auth-panel" aria-label="Tài khoản Blue Moon">
        <div className="auth-brand">
          <div className="auth-brand-mark"><BuildingIcon /></div>
          <div>
            <strong>BLUE MOON</strong>
            <span>Management</span>
          </div>
        </div>

        <div className="auth-content">
          <div className="auth-heading">
            <p className="auth-eyebrow">{account ? 'Tài khoản Blue Moon' : 'Chào mừng trở lại'}</p>
            <h1>{mode === 'createAccount' ? 'Tạo tài khoản' : mode === 'changePassword' ? 'Đổi mật khẩu' : account ? 'Đã đăng nhập' : 'Đăng nhập hệ thống'}</h1>
            <p>{account
              ? `${account.username} · ${account.role}`
              : 'Đăng nhập bằng tài khoản do quản trị viên cấp.'}</p>
          </div>

          {!account ? (
            <form className="auth-form" onSubmit={handleSubmit} noValidate>
              <AuthInput
                label="Tên đăng nhập"
                name="username"
                value={form.username}
                onChange={updateForm}
                placeholder="Nhập tên đăng nhập"
                autoComplete="username"
                required
                error={errors.username}
              />
              <AuthInput
                label="Mật khẩu"
                name="password"
                type="password"
                value={form.password}
                onChange={updateForm}
                placeholder="Nhập mật khẩu"
                autoComplete="current-password"
                required
                error={errors.password}
              />
              <label className="auth-checkbox">
                <input
                  type="checkbox"
                  checked={remember}
                  onChange={(event) => setRemember(event.target.checked)}
                />
                <span>Ghi nhớ đăng nhập trên thiết bị này</span>
              </label>
              {message && (
                <p className={`auth-message${message.type === 'error' ? ' auth-message-error' : ''}`} role="status">
                  {message.text}
                </p>
              )}
              <button type="submit" className="auth-primary-button" disabled={loading}>
                {loading ? 'Đang xử lý...' : 'Đăng nhập'}
                {!loading && <span aria-hidden="true">→</span>}
              </button>
            </form>
          ) : mode === 'changePassword' ? (
            <form className="auth-form" onSubmit={handleSubmit} noValidate>
              <AuthInput
                label="Mật khẩu hiện tại"
                name="currentPassword"
                type="password"
                value={passwordForm.currentPassword}
                onChange={updateForm}
                autoComplete="current-password"
                required
                error={errors.currentPassword}
              />
              <AuthInput
                label="Mật khẩu mới"
                name="newPassword"
                type="password"
                value={passwordForm.newPassword}
                onChange={updateForm}
                autoComplete="new-password"
                minLength={8}
                required
                error={errors.newPassword}
              />
              <AuthInput
                label="Xác nhận mật khẩu mới"
                name="confirmPassword"
                type="password"
                value={passwordForm.confirmPassword}
                onChange={updateForm}
                autoComplete="new-password"
                required
                minLength={8}
                error={errors.confirmPassword}
              />
              {message && (
                <p className={`auth-message${message.type === 'error' ? ' auth-message-error' : ''}`} role="status">
                  {message.text}
                </p>
              )}
              <button type="submit" className="auth-primary-button" disabled={loading}>
                {loading ? 'Đang xử lý...' : 'Cập nhật mật khẩu'}
              </button>
              <button type="button" className="auth-text-button" onClick={() => switchMode('account')}>
                Quay lại tài khoản
              </button>
            </form>
          ) : mode === 'createAccount' ? (
            <form className="auth-form" onSubmit={handleCreateAccount}>
              <label className="auth-field">
                <span>Tên đăng nhập</span>
                <input
                  value={accountForm.username}
                  onChange={(event) => setAccountForm({ ...accountForm, username: event.target.value })}
                  maxLength="100"
                  required
                />
              </label>
              <label className="auth-field">
                <span>Mật khẩu</span>
                <input
                  type="password"
                  value={accountForm.password}
                  onChange={(event) => setAccountForm({ ...accountForm, password: event.target.value })}
                  minLength="8"
                  autoComplete="new-password"
                  required
                />
              </label>
              <label className="auth-field">
                <span>Vai trò</span>
                <select
                  value={accountForm.role}
                  onChange={(event) => setAccountForm({
                    ...accountForm,
                    role: event.target.value,
                    personId: event.target.value === 'MANAGER' ? '' : accountForm.personId,
                  })}
                >
                  <option value="RESIDENT">RESIDENT - Cư dân</option>
                  <option value="MANAGER">MANAGER - Quản lý</option>
                </select>
              </label>
              {accountForm.role === 'RESIDENT' && (
                <label className="auth-field">
                  <span>Hồ sơ cư dân</span>
                  <select
                    value={accountForm.personId}
                    onChange={(event) => setAccountForm({ ...accountForm, personId: event.target.value })}
                    required
                  >
                    <option value="">Chọn cư dân</option>
                    {residents.map((resident) => (
                      <option key={resident.personId || resident.id} value={resident.personId || ''}>
                        {resident.fullName} - {resident.nationalId || 'Chưa có CCCD'}
                      </option>
                    ))}
                  </select>
                </label>
              )}
              {message && (
                <p className={`auth-message${message.type === 'error' ? ' auth-message-error' : ''}`} role="status">
                  {message.text}
                </p>
              )}
              <button type="submit" className="auth-primary-button" disabled={loading}>
                {loading ? 'Đang tạo...' : 'Tạo tài khoản'}
              </button>
              <button type="button" className="auth-text-button" onClick={() => switchMode('account')}>
                Quay lại tài khoản
              </button>
            </form>
          ) : (
            <div className="auth-form">
              {message && <p className="auth-message" role="status">{message.text}</p>}
              {account?.role === 'MANAGER' && (
                <button type="button" className="auth-primary-button" onClick={() => switchMode('createAccount')}>
                  Tạo tài khoản
                </button>
              )}
              <button type="button" className="auth-primary-button" onClick={() => switchMode('changePassword')}>
                Đổi mật khẩu
              </button>
              <button
                type="button"
                className="auth-text-button"
                onClick={() => {
                  logout()
                  setAccount(null)
                  setMode('login')
                  setMessage(null)
                }}
              >
                Đăng xuất
              </button>
            </div>
          )}
        </div>
      </section>

      {!account && (
        <aside className="auth-visual">
          <div className="auth-visual-overlay" />
          <div className="auth-visual-content">
            <span className="auth-visual-tag">QUẢN LÝ CHUNG CƯ</span>
            <h2>Cuộc sống dễ dàng<br />bắt đầu từ nơi bạn ở.</h2>
            <p>Quản lý căn hộ, cư dân và phí dịch vụ trong một hệ thống thống nhất.</p>
          </div>
        </aside>
      )}
    </main>
  )
}
