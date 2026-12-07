import React, { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import AuthLoadingOverlay from './components/AuthLoadingOverlay'
import { finishCurrentLogoPlayback, preloadLogoVideo } from './services/logoPlayback'
import { requestPasswordReset, verifyPasswordResetOtp, resetPassword } from './services/authService'

function ForgotPassword() {
  const navigate = useNavigate()
  const [step, setStep] = useState('email')
  const [email, setEmail] = useState('')
  const [otp, setOtp] = useState('')
  const [resetToken, setResetToken] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [resendIn, setResendIn] = useState(0)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const pendingRef = useRef(false)
  const videoRef = useRef(null)

  useEffect(() => preloadLogoVideo(), [])
  useEffect(() => {
    if (resendIn <= 0) return undefined
    const timer = window.setTimeout(() => setResendIn(value => Math.max(0, value - 1)), 1000)
    return () => window.clearTimeout(timer)
  }, [resendIn])

  async function runRequest(action, success) {
    if (pendingRef.current) return
    pendingRef.current = true
    setLoading(true)
    setError('')
    try {
      const data = await action()
      success(data)
      setLoading(false)
      pendingRef.current = false
    } catch (err) {
      setError(err.message || 'Unable to complete this request')
      setLoading(false)
      pendingRef.current = false
    }
  }

  function sendCode(event) {
    event.preventDefault()
    runRequest(() => requestPasswordReset(email), data => {
      setMessage(data.message)
      setResendIn(data.resendAfterSeconds || 45)
      setStep('otp')
    })
  }

  function resendCode() {
    if (resendIn > 0) return
    runRequest(() => requestPasswordReset(email), data => {
      setMessage(data.message)
      setResendIn(data.resendAfterSeconds || 45)
    })
  }

  function verifyCode(event) {
    event.preventDefault()
    runRequest(() => verifyPasswordResetOtp(email, otp), data => {
      setResetToken(data.resetToken)
      setStep('password')
    })
  }

  function savePassword(event) {
    event.preventDefault()
    if (password !== confirmPassword) {
      setError('Passwords do not match')
      return
    }
    runRequest(() => resetPassword({ email, resetToken, password }), async () => {
      setMessage('Your password has been reset. You can now log in.')
      setStep('success')
    })
  }

  async function goToLogin() {
    await finishCurrentLogoPlayback(videoRef.current)
    navigate('/')
  }

  return loading ? <AuthLoadingOverlay videoRef={videoRef} label="Updating your account" /> : (
    <div className="container-fluid min-vh-100">
      <div className="row min-vh-100">
        <div className="col-md-6 d-flex flex-column justify-content-center align-items-center border-end mt-n5" style={{ transform: 'translateY(0px)' }}>
          <h1 className="fw-bold mt-4">HOMIES</h1>
          <h2 className="text-center fw-normal">Reset your <span className="text-primary">password.</span></h2>
          <img src="/assets/login.png" alt="HOMIE" className="img-fluid" style={{ width: '400px', marginTop: '80px' }} />
        </div>
        <div className="col-md-6 d-flex flex-column justify-content-center align-items-center">
          <div style={{ width: '420px', maxWidth: '90%' }}>
            <h3 className="fw-bold mb-4">Forgot password?</h3>
            {step === 'email' && <form onSubmit={sendCode}>
              <p className="text-muted">Enter your email address. If an account exists, we will send a verification code.</p>
              <input type="email" className="form-control form-control-lg mb-3 rounded-3" placeholder="Email" value={email} onChange={event => setEmail(event.target.value)} required />
              {error && <p className="text-danger">{error}</p>}
              <button type="submit" className="btn btn-primary btn-lg w-100 rounded-pill">Send verification code</button>
            </form>}
            {step === 'otp' && <form onSubmit={verifyCode}>
              <p className="text-muted">{message}</p>
              <input type="text" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6} className="form-control form-control-lg mb-3 rounded-3" placeholder="6-digit verification code" value={otp} onChange={event => setOtp(event.target.value.replace(/\D/g, '').slice(0, 6))} required />
              {error && <p className="text-danger">{error}</p>}
              <button type="submit" className="btn btn-primary btn-lg w-100 rounded-pill" disabled={otp.length !== 6}>Verify code</button>
              <div className="text-end mt-3"><button type="button" className="btn btn-link p-0" onClick={resendCode} disabled={resendIn > 0 || loading}>{resendIn > 0 ? `Resend code in ${resendIn}s` : 'Resend code'}</button></div>
            </form>}
            {step === 'password' && <form onSubmit={savePassword}>
              <input type="password" autoComplete="new-password" minLength={8} maxLength={72} className="form-control form-control-lg mb-3 rounded-3" placeholder="New password" value={password} onChange={event => setPassword(event.target.value)} required />
              <input type="password" autoComplete="new-password" minLength={8} maxLength={72} className="form-control form-control-lg mb-3 rounded-3" placeholder="Confirm password" value={confirmPassword} onChange={event => setConfirmPassword(event.target.value)} required />
              {error && <p className="text-danger">{error}</p>}
              <button type="submit" className="btn btn-primary btn-lg w-100 rounded-pill">Reset password</button>
            </form>}
            {step === 'success' && <div>
              <p className="text-success">{message}</p>
              <button type="button" className="btn btn-primary btn-lg w-100 rounded-pill" onClick={goToLogin}>Back to login</button>
            </div>}
            <div className="text-center mt-4"><button type="button" className="btn btn-link text-decoration-none" onClick={() => navigate('/')}>Back to login</button></div>
          </div>
        </div>
      </div>
    </div>
  )
}

export default ForgotPassword
