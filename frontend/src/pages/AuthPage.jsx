import { useState } from 'react'
import AuthInput from '../components/AuthInput.jsx'
import { login, register } from '../api/authApi.js'
import '../styles/auth.css'

function BuildingIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 21V8l8-4 8 4v13M8 9h2m4 0h2M8 13h2m4 0h2M8 17h2m4 0h2M2 21h20" />
    </svg>
  )
}

export default function AuthPage() {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({
    name: '',
    email: '',
    password: '',
    confirmPassword: '',
  })
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState(null)
  const [loading, setLoading] = useState(false)

  const isRegister = mode === 'register'

  const updateForm = (event) => {
    setForm((current) => ({
      ...current,
      [event.target.name]: event.target.value,
    }))
    setErrors((current) => ({ ...current, [event.target.name]: '' }))
  }

  const switchMode = (nextMode) => {
    setMode(nextMode)
    setErrors({})
    setMessage(null)
  }

  const validate = () => {
    const nextErrors = {}

    if (isRegister && form.name.trim().length < 2) {
      nextErrors.name = 'Vui lòng nhập họ và tên.'
    }
    if (!/^\S+@\S+\.\S+$/.test(form.email)) { // mấy cấy !/^ nớ là định dạng input nhập vào nhá kiểu a ri [ký tự không khoảng trắng]@[ký tự không khoảng trắng].[ký tự không khoảng trắng]
      nextErrors.email = 'Email không hợp lệ.'
    }
    if (form.password.length < 8) {
      nextErrors.password = 'Mật khẩu phải có ít nhất 8 ký tự.'
    }
    if (isRegister && form.password !== form.confirmPassword) {
      nextErrors.confirmPassword = 'Mật khẩu xác nhận không khớp.'
    }

    setErrors(nextErrors)
    return Object.keys(nextErrors).length === 0
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    setMessage(null)

    if (!validate()) return

    setLoading(true)
    try {
      if (isRegister) {
        await register({
          name: form.name,
          email: form.email,
          password: form.password,
        })
        setMessage({ type: 'success', text: 'Tạo tài khoản thành công. Vui lòng đăng nhập.' })
        setMode('login')
      } else {
        const data = await login({
          email: form.email,
          password: form.password,
        })
        setMessage({ type: 'success', text: data?.message || 'Đăng nhập thành công.' })
      }
    } catch (error) {
      const text = error.response?.data?.message
        || (error.code === 'ERR_NETWORK'
          ? 'Không thể kết nối máy chủ. Kiểm tra backend đang chạy ở port 8080.'
          : 'Không thể hoàn tất yêu cầu.')
      setMessage({ type: 'error', text })
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="auth-page">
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
            <p className="auth-eyebrow">Chào mừng trở lại</p>
            <h1>{isRegister ? 'Tạo tài khoản mới' : 'Đăng nhập hệ thống'}</h1>
            <p>
              {isRegister
                ? 'Điền thông tin để bắt đầu sử dụng hệ thống quản lý chung cư.'
                : 'Nhập tài khoản để quản lý căn hộ, cư dân và hóa đơn.'}
            </p>
          </div>

          <form className="auth-form" onSubmit={handleSubmit} noValidate>
            {isRegister && (
              <AuthInput
                label="Họ và tên"
                name="name"
                value={form.name}
                onChange={updateForm}
                placeholder="Nguyễn Văn An"
                autoComplete="name"
                required
                error={errors.name}
              />
            )}

            <AuthInput
              label="Email"
              name="email"
              type="email"
              value={form.email}
              onChange={updateForm}
              placeholder="name@bluemoon.vn"
              autoComplete="email"
              required
              error={errors.email}
            />

            <AuthInput
              label="Mật khẩu"
              name="password"
              type="password"
              value={form.password}
              onChange={updateForm}
              placeholder="Nhập mật khẩu"
              autoComplete={isRegister ? 'new-password' : 'current-password'}
              required
              minLength={8}
              error={errors.password}
              endLabel={!isRegister ? (
                <button type="button" className="auth-text-button">Quên mật khẩu?</button>
              ) : null}
            />

            {isRegister && (
              <AuthInput
                label="Xác nhận mật khẩu"
                name="confirmPassword"
                type="password"
                value={form.confirmPassword}
                onChange={updateForm}
                placeholder="Nhập lại mật khẩu"
                autoComplete="new-password"
                required
                minLength={8}
                error={errors.confirmPassword}
              />
            )}

            {!isRegister && (
              <label className="auth-checkbox">
                <input type="checkbox" />
                <span>Ghi nhớ đăng nhập</span>
              </label>
            )}

            {message && (
              <p
                className={`auth-message${message.type === 'error' ? ' auth-message-error' : ''}`}
                role="status"
              >
                {message.text}
              </p>
            )}

            <button type="submit" className="auth-primary-button" disabled={loading}>
              {loading ? 'Đang xử lý...' : isRegister ? 'Tạo tài khoản' : 'Đăng nhập'}
              {!loading && <span aria-hidden="true">→</span>}
            </button>
          </form>

          <p className="auth-switch">
            {isRegister ? 'Đã có tài khoản?' : 'Chưa có tài khoản?'}
            <button type="button" onClick={() => switchMode(isRegister ? 'login' : 'register')}>
              {isRegister ? 'Đăng nhập' : 'Tạo tài khoản'}
            </button>
          </p>
        </div>
      </section>

      <aside className="auth-visual">
        <div className="auth-visual-overlay" />
        <div className="auth-visual-content">
          <span className="auth-visual-tag">QUẢN LÝ CHUNG CƯ</span>
          <h2>Cuộc sống dễ dàng<br />bắt đầu từ nơi bạn ở.</h2>
          <p>Quản lý căn hộ, cư dân và phí dịch vụ trong một hệ thống thống nhất.</p>
        </div>
      </aside>
    </main>
  )
}
