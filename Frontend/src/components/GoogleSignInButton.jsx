import React, { useEffect, useRef, useState } from 'react'

const CLIENT_ID = (import.meta.env.VITE_GOOGLE_CLIENT_ID || '').trim()

function GoogleSignInButton({ onCredential }) {
  const hostRef = useRef(null)
  const [loadError, setLoadError] = useState('')

  useEffect(() => {
    if (!CLIENT_ID) {
      setLoadError('Google sign-in is not configured. Set VITE_GOOGLE_CLIENT_ID and restart Vite.')
      return undefined
    }
    if (!hostRef.current) return undefined
    let timeoutId
    let cancelled = false
    const startedAt = Date.now()

    function renderButton() {
      if (cancelled) return
      const google = window.google?.accounts?.id
      if (!google) {
        if (Date.now() - startedAt >= 8000) {
          setLoadError('Google sign-in could not load. Check your connection and try again.')
          return
        }
        timeoutId = window.setTimeout(renderButton, 100)
        return
      }
      try {
        google.initialize({
          client_id: CLIENT_ID,
          callback: response => {
            if (response?.credential) onCredential(response.credential)
            else setLoadError('Google did not return an authentication token. Try again.')
          },
          error_callback: error => {
            setLoadError(error?.type === 'popup_failed_to_open'
              ? 'Your browser blocked the Google sign-in popup.'
              : 'Google sign-in was cancelled or could not be completed.')
          },
        })
        google.renderButton(hostRef.current, {
          type: 'standard',
          theme: 'outline',
          size: 'large',
          text: 'continue_with',
          shape: 'pill',
          width: Math.min(hostRef.current.clientWidth || 420, 420),
        })
        setLoadError('')
      } catch {
        setLoadError('Google sign-in could not start. Check the configured Web Client ID.')
      }
    }

    renderButton()
    return () => {
      cancelled = true
      window.clearTimeout(timeoutId)
      if (hostRef.current) hostRef.current.replaceChildren()
    }
  }, [onCredential])

  if (!CLIENT_ID) {
    return <div className="text-center text-danger small" role="alert">{loadError}</div>
  }

  return <div>
    <div ref={hostRef} className="d-flex justify-content-center" aria-label="Continue with Google" />
    {loadError && <div className="text-center text-danger small mt-2" role="alert">{loadError}</div>}
  </div>
}

export default GoogleSignInButton
