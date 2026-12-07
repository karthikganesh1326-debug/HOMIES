export function preloadLogoVideo() {
  if (typeof document === 'undefined') return () => {}
  const existing = document.querySelector('link[data-homie-logo-preload]')
  if (existing) return () => {}

  const preload = document.createElement('link')
  preload.rel = 'preload'
  preload.as = 'video'
  preload.type = 'video/mp4'
  preload.href = '/assets/logo%20gif.mp4'
  preload.dataset.homieLogoPreload = 'true'
  document.head.appendChild(preload)
  return () => preload.remove()
}

export function finishCurrentLogoPlayback(video) {
  if (!video) return Promise.resolve()

  return new Promise(resolve => {
    let finished = false
    const finish = () => {
      if (finished) return
      finished = true
      video.removeEventListener('ended', finish)
      video.removeEventListener('error', finish)
      video.removeEventListener('canplay', stopLoop)
      resolve()
    }

    const stopLoop = () => {
      if (video.error) {
        finish()
        return
      }
      if (video.readyState < HTMLMediaElement.HAVE_CURRENT_DATA) {
        video.addEventListener('canplay', stopLoop, { once: true })
        return
      }

      video.addEventListener('ended', finish, { once: true })
      video.loop = false
      if (video.ended) {
        finish()
        return
      }
      if (video.paused) video.play().catch(finish)
    }

    video.addEventListener('error', finish, { once: true })
    stopLoop()
  })
}
