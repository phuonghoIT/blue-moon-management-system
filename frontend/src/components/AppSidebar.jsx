import { logout } from '../api/authApi.js'

export default function AppSidebar({ active, role, onNavigate, onLogout }) {
  const isManager = role === 'MANAGER'

  const handleLogout = () => {
    logout()
    onLogout?.()
  }

  const items = isManager
    ? [
        { id: 'apartments', label: 'Căn hộ' },
        { id: 'residents', label: 'Nhân khẩu' },
        { id: 'history', label: 'Lịch sử nộp phí' },
        { id: 'fees', label: 'Khoản thu' },
        { id: 'campaigns', label: 'Quỹ đóng góp' },
        { id: 'billing', label: 'Xe & tiện ích V2' },
        { id: 'finance', label: 'Báo cáo tài chính' },
        { id: 'account', label: 'Tài khoản' },
      ]
    : [
        { id: 'residents', label: 'Nhân khẩu' },
        { id: 'history', label: 'Lịch sử nộp phí' },
        { id: 'fees', label: 'Biểu phí' },
        { id: 'campaigns', label: 'Quỹ đóng góp' },
        { id: 'account', label: 'Tài khoản' },
      ]

  return (
    <aside className="app-sidebar">
      <div className="app-sidebar-brand">BLUE MOON</div>
      <nav aria-label="Điều hướng chính">
        {items.map((item) => (
          <button
            type="button"
            key={item.id}
            className={active === item.id ? 'active' : ''}
            onClick={() => onNavigate?.(item.id)}
          >
            {item.label}
          </button>
        ))}
      </nav>
      <button type="button" className="app-sidebar-logout" onClick={handleLogout}>
        Đăng xuất
      </button>
    </aside>
  )
}
