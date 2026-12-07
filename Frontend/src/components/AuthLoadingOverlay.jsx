import React from 'react'

const LOGO_VIDEO_URL = '/assets/logo%20gif.mp4'

function AuthLoadingOverlay({ videoRef, label = 'Please wait' }) {
  return (
    <div className="homie-auth-loading-overlay" role="status" aria-live="polite" aria-label={label}>
      <video
        ref={videoRef}
        className="homie-auth-loading-video"
        src={LOGO_VIDEO_URL}
        autoPlay
        muted
        loop
        playsInline
        preload="auto"
        aria-hidden="true"
      />
    </div>
  )
}

export default AuthLoadingOverlay
