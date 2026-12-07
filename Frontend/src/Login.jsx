import React, { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { loginUser } from './services/authService'
import AuthLoadingOverlay from './components/AuthLoadingOverlay'
import { finishCurrentLogoPlayback, preloadLogoVideo } from './services/logoPlayback'
import { googleLogin } from './services/authService'
import GoogleSignInButton from './components/GoogleSignInButton'

function Login() {

  const navigate = useNavigate()

  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [suspension, setSuspension] = useState(null)
  const [supportUnavailable, setSupportUnavailable] = useState(false)
  const [loading, setLoading] = useState(false)
  const loadingRef = useRef(false)
  const loadingVideoRef = useRef(null)

  useEffect(() => preloadLogoVideo(), [])

  useEffect(() => {
    if (sessionStorage.getItem('homie:account-deleted') === 'true') {
      sessionStorage.removeItem('homie:account-deleted')
      setSuccessMessage('Your account has been deleted successfully.')
    }
  }, [])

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
      if (err.status === 403 && err.data?.code === 'ACCOUNT_SUSPENDED') {
        setError('')
        setSuspension({ supportEmail: err.data.supportEmail || '' })
      } else {
        setError(err.message || 'Google sign-in failed')
      }
      setLoading(false)
      loadingRef.current = false
    }
  }, [navigate])


async function login(e) {
    e.preventDefault()
    if (loadingRef.current) return

    loadingRef.current = true
    setError('')
    setLoading(true)

    try {
        const data = await loginUser({
            email: username,
            password: password
        })

        localStorage.setItem('token', data.token)

        localStorage.setItem('username', data.username)
        localStorage.setItem('email', data.email)
        await finishCurrentLogoPlayback(loadingVideoRef.current)
        window.dispatchEvent(new Event('homie:auth-changed'))

        loadingRef.current = false
        navigate('/home')

    } catch (err) {
        if (err.status === 403 && err.data?.code === 'ACCOUNT_SUSPENDED') {
            setError('')
            setSuspension({ supportEmail: err.data.supportEmail || '' })
        } else {
            setError(err.message)
        }
        loadingRef.current = false
        setLoading(false)
    }
}


  const configuredSupportEmail = suspension?.supportEmail?.trim()
  const supportSubject = encodeURIComponent('HOMIE Account Suspension Appeal')
  const supportBody = encodeURIComponent('Hello HOMIE Support Team,\n\nI believe my account suspension may have been made in error. Could you please review my account and let me know if you need any additional information?\n\nThank you for your time.')
  const supportMailto = configuredSupportEmail
    ? `mailto:${configuredSupportEmail}?subject=${supportSubject}&body=${supportBody}`
    : ''

  function contactSupport(event) {
    event.preventDefault()
    event.stopPropagation()
    if (!supportMailto) {
      setSupportUnavailable(true)
      return
    }
    window.location.assign(supportMailto)
  }

  return (
    loading ? <AuthLoadingOverlay videoRef={loadingVideoRef} label="Logging in" /> :
    <div className="container-fluid min-vh-100">

      <div className="row min-vh-100">

        {/* LEFT SIDE */}
        <div className="col-md-6   d-flex flex-column justify-content-center align-items-center border-end  mt-n5
        "style={{ transform: 'translateY(0px)' }}>


          <h1 className="fw-bold mt-4 ">
            HOMIES
          </h1>

          <h2 className="text-center fw-normal">
            See everyday moments from
            <br />
            your <span className="text-primary">close friends.</span>
          </h2>

          <img
            src="/assets/login.png"
            alt="HOMIE"
            className="img-fluid "
            style={{ width: '400px',marginTop: '80px'} }
 
          
          />

        </div>


        {/* RIGHT SIDE */}
        <div className="col-md-6 d-flex flex-column justify-content-center align-items-center">

          <div style={{ width: '420px', maxWidth: '90%' }}>

            <h3 className="fw-bold mb-4">
              Log into HOMIES
            </h3>

            <form onSubmit={login}>

              {/* Username */}
              <input
                type="text"
                className="form-control form-control-lg mb-3 rounded-3"
                placeholder="Email"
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

              {error && <p className="text-danger">{error}</p>}
              {successMessage && <p className="text-success">{successMessage}</p>}

            <button
                type="submit"
                className="btn btn-primary btn-lg w-100 rounded-pill"
                disabled={loading}
            >
                {loading ? 'Logging in...' : 'Log in'}
            </button>

            </form>


            {/* Forgot password */}
            <div className="text-center mt-4">
              <button type="button" className="btn btn-link p-0 text-decoration-none" onClick={() => navigate('/forgot-password')}>
                Forgot password?
              </button>
            </div>

            <div className="mt-3 mb-2">
              <GoogleSignInButton onCredential={handleGoogleCredential} />
            </div>


            {/* OR */}
            <div className="d-flex align-items-center gap-3 my-4">

              <hr className="flex-grow-1" />

              <span className="text-muted">
                OR
              </span>

              <hr className="flex-grow-1" />

            </div>


        


            {/* Register */}
            <button
              className="btn btn-outline-primary w-100 btn-lg rounded-pill mt-3"
              onClick={() => navigate('/register')}
            >
              Create new account
            </button>

          </div>

        </div>

      </div>

      {suspension && <div className="homie-edit-overlay" style={{ zIndex: 3000 }} onMouseDown={event => { if (event.target === event.currentTarget) setSuspension(null) }}>
        <section className="homie-edit-dialog bg-white rounded-3 p-4 w-100" style={{ width: 'min(480px, 94vw)' }} role="dialog" aria-modal="true" aria-labelledby="suspension-dialog-title" onMouseDown={event => event.stopPropagation()}>
          <h2 id="suspension-dialog-title" className="h4 fw-bold mb-3">Your Account Has Been Suspended</h2>
          <p className="text-muted mb-4">Your HOMIE account has been suspended by an administrator. You cannot access your account at this time. If you believe this decision was made by mistake, please contact our support team.</p>
          {(!configuredSupportEmail || supportUnavailable) && <p className="small text-muted mb-3" role="status">{configuredSupportEmail ? 'Unable to open the support email application. Please try again later.' : 'Support contact is not configured. Please try again later.'}</p>}
          <div className="d-flex justify-content-end flex-wrap gap-2">
            <button type="button" className="btn btn-primary rounded-3" onClick={contactSupport}>Contact Support</button>
            <button type="button" className="btn btn-light border rounded-3" onClick={() => setSuspension(null)}>Close</button>
          </div>
        </section>
      </div>}

    </div>
  )
}

export default Login
