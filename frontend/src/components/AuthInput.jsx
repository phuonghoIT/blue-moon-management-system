import { useState } from 'react'
import './AuthInput.css'

function EyeIcon({ open }) {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      {open ? (
        <>
          <path d="M3 3l18 18" />
          <path d="M10.6 10.7a2 2 0 002.7 2.7M9.9 4.3A10.8 10.8 0 0112 4c5.5 0 9.5 5.5 9.5 8 0 1-.7 2.4-1.9 3.7M6.2 6.2C4.2 7.6 2.5 9.8 2.5 12c0 2.5 4 8 9.5 8 1.1 0 2.2-.2 3.2-.6" />
        </>
      ) : (
        <>
          <path d="M2.5 12S6.5 5 12 5s9.5 7 9.5 7-4 7-9.5 7-9.5-7-9.5-7z" />
          <circle cx="12" cy="12" r="2.5" />
        </>
      )}
    </svg>
  )
}

export default function AuthInput({
  label,
  name,
  type = 'text',
  value,
  onChange,
  placeholder,
  error,
  autoComplete,
  required,
  minLength,
  endLabel,
}) {
  const [showPassword, setShowPassword] = useState(false)
  const isPassword = type === 'password'

  return (
    <label className={`auth-field${error ? ' auth-field-error' : ''}`}>
      <span className="auth-field-label-row">
        <span>{label}</span>
        {endLabel}
      </span>
      <span className="auth-input-wrap">
        <input
          type={isPassword && showPassword ? 'text' : type}
          name={name}
          value={value}
          onChange={onChange}
          placeholder={placeholder}
          autoComplete={autoComplete}
          required={required}
          minLength={minLength}
          aria-invalid={Boolean(error)}
        />
        {isPassword && (
          <button
            type="button"
            className="auth-password-toggle"
            onClick={() => setShowPassword((current) => !current)}
            aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
          >
            <EyeIcon open={showPassword} />
          </button>
        )}
      </span>
      {error && <span className="auth-field-error-text">{error}</span>}
    </label>
  )
}
