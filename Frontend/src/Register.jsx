import React, { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { registerUser, verifyRegistrationOtp, googleLogin } from './services/authService'
import AuthLoadingOverlay from './components/AuthLoadingOverlay'
import { finishCurrentLogoPlayback, preloadLogoVideo } from './services/logoPlayback'
import GoogleSignInButton from './components/GoogleSignInButton'

function Register() {

  const navigate = useNavigate()

  const [email, setEmail] = useState('')
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [step, setStep] = useState('details')
  const [otp, setOtp] = useState('')
  const [resendIn, setResendIn] = useState(0)
  const loadingRef = useRef(false)
  const loadingVideoRef = useRef(null)

  useEffect(() => preloadLogoVideo(), [])

  useEffect(() => {
    if (resendIn <= 0) return undefined
    const timer = window.setTimeout(() => setResendIn(value => Math.max(0, value - 1)), 1000)
    return () => window.clearTimeout(timer)
  }, [resendIn])

  const handleGoogleCredential = useCallback(async idToken => {
    if (loadingRef.current) return
    loadingRef.current = true
    setError('')
    setLoading(true)
    try {
      const data = await googleLogin(idToken)
      localStorage.setItem('token', data.token)
      localStorage.setItem('username', data.username)
      localStorage.setItem('email', data.email)
      await finishCurrentLogoPlayback(loadingVideoRef.current)
      window.dispatchEvent(new Event('homie:auth-changed'))
      navigate('/home')
    } catch (err) {
      setError(err.message || 'Google sign-in failed')
      setLoading(false)
      loadingRef.current = false
    }
  }, [navigate])

  async function register(e) {
    e.preventDefault()
    if (loadingRef.current) return

    loadingRef.current = true
    setMessage('')
    setError('')
    setLoading(true)

    try {
        const data = await registerUser({
            email: email,
            username: username,
            password: password
        })
        setMessage(data.message)
        setStep('otp')
        setResendIn(data.resendAfterSeconds || 45)
        setLoading(false)
        loadingRef.current = false

    } catch (err) {
        setError(err.message)
        loadingRef.current = false
        setLoading(false)
    }
}

  async function verifyOtp(e) {
    e.preventDefault()
    if (loadingRef.current) return
    loadingRef.current = true
    setError('')
    setLoading(true)
    try {
      const data = await verifyRegistrationOtp({ email, otp })
      localStorage.setItem('token', data.token)
      localStorage.setItem('username', data.username)
      localStorage.setItem('email', data.email)
      await finishCurrentLogoPlayback(loadingVideoRef.current)
      window.dispatchEvent(new Event('homie:auth-changed'))
      navigate('/home')
    } catch (err) {
      setError(err.message || 'Unable to verify this code')
      setLoading(false)
      loadingRef.current = false
    }
  }

  async function resendOtp() {
    if (loadingRef.current || resendIn > 0) return
    loadingRef.current = true
    setError('')
    setLoading(true)
    try {
      const data = await registerUser({ email, username, password })
      setMessage(data.message)
      setResendIn(data.resendAfterSeconds || 45)
      setLoading(false)
      loadingRef.current = false
    } catch (err) {
      setError(err.message || 'Unable to resend verification code')
      setLoading(false)
      loadingRef.current = false
    }
  }

  return (
    loading ? <AuthLoadingOverlay videoRef={loadingVideoRef} label="Creating your account" /> :
    <div className="container-fluid min-vh-100">

      <div className="row min-vh-100">

        {/* LEFT SIDE */}
        <div className="col-md-6 d-flex flex-column justify-content-center align-items-center border-end
          mt-n5"
        style={{ transform: 'translateY(-9px)' }}>

          <h1 className="fw-bold mb-4">
            HOMIES
          </h1>

          <h2 className="text-center fw-normal">
            See everyday moments from
            <br />
            your <span className="text-primary">close friends.</span>
          </h2>

          <img
            src="/assets/register.png"
            alt="HOMIE"
           className="img-fluid "
            style={{ width: '300px',marginTop: '80px'}}
          />

        </div>


        {/* RIGHT SIDE */}
        <div className="col-md-6 d-flex flex-column justify-content-center align-items-center">

          <div style={{ width: '420px', maxWidth: '90%' }}>

            <h3 className="fw-bold mb-2">
              Sign up for HOMIES
            </h3>

            <p className="text-muted text-center mb-4">
              Sign up to see photos and videos from your friends.
            </p>


            {step === 'details' ? <form onSubmit={register}>

              {/* Email */}
              <input
                type="email"
                className="form-control form-control-lg mb-3 rounded-3"
                placeholder="Mobile number or email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />


              {/* Username */}
              <input
                type="text"
                className="form-control form-control-lg mb-3 rounded-3"
                placeholder="Username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
              />


              {/* Password */}
              <input
                type="password"
                className="form-control form-control-lg mb-3 rounded-3"
                placeholder="Password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />

              {message && <p className="text-success">{message}</p>}
              {error && <p className="text-danger">{error}</p>}


              {/* Register */}
            <button
                  type="submit"
                  className="btn btn-primary btn-lg w-100 rounded-pill"
                  disabled={loading}>
                  {loading ? 'Creating account...' : 'Sign up'}
            </button>

            </form> : <form onSubmit={verifyOtp}>
              <p className="text-muted text-center mb-4">Enter the 6-digit code sent to {email}</p>
              <input
                type="text"
                inputMode="numeric"
                autoComplete="one-time-code"
                pattern="[0-9]{6}"
                maxLength={6}
                className="form-control form-control-lg mb-3 rounded-3"
                placeholder="6-digit verification code"
                value={otp}
                onChange={event => setOtp(event.target.value.replace(/\D/g, '').slice(0, 6))}
                required
              />
              {message && <p className="text-success">{message}</p>}
              {error && <p className="text-danger">{error}</p>}
              <button type="submit" className="btn btn-primary btn-lg w-100 rounded-pill" disabled={loading || otp.length !== 6}>
                Verify email
              </button>
              <div className="d-flex justify-content-between mt-3">
                <button type="button" className="btn btn-link p-0" onClick={() => { setStep('details'); setOtp(''); setError('') }}>Edit email</button>
                <button type="button" className="btn btn-link p-0" disabled={resendIn > 0 || loading} onClick={resendOtp}>
                  {resendIn > 0 ? `Resend code in ${resendIn}s` : 'Resend code'}
                </button>
              </div>
            </form>}


            {/* OR */}
            <div className="d-flex align-items-center gap-3 my-4">

              <hr className="flex-grow-1" />

              <span className="text-muted">
                OR
              </span>

              <hr className="flex-grow-1" />

            </div>

            {step === 'details' && <GoogleSignInButton onCredential={handleGoogleCredential} />}


           


            {/* Login */}
            <div className="border p-4 text-center mt-4">

              <span>
                Have an account?
              </span>

              <button
                className="btn btn-link fw-bold text-decoration-none"
                onClick={() => navigate('/')}
              >
                Log in
              </button>

            </div>

          </div>

        </div>

      </div>

    </div>
  )
}

export default Register
