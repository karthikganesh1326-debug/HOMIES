import React, { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import { useLocation, useNavigate } from 'react-router-dom'

function Sidebar() {
  const navigate = useNavigate()
  const location = useLocation()
  const [createOpen, setCreateOpen] = useState(false)
  const [moreOpen, setMoreOpen] = useState(false)
  const [createMenuPosition, setCreateMenuPosition] = useState(null)
  const createRef = useRef(null)
  const createMenuRef = useRef(null)
  const moreRef = useRef(null)
  const isHome = location.pathname === '/home'

  useEffect(() => {
    function closeMenus(event) {
      if (createRef.current && !createRef.current.contains(event.target) && !createMenuRef.current?.contains(event.target)) setCreateOpen(false)
      if (moreRef.current && !moreRef.current.contains(event.target)) setMoreOpen(false)
    }
    document.addEventListener('click', closeMenus)
    return () => document.removeEventListener('click', closeMenus)
  }, [])

  useLayoutEffect(() => {
    if (!createOpen) return undefined

    function positionCreateMenu() {
      const trigger = document.querySelector(
  '.homie-sidebar-main-nav .homie-nav-item[data-tooltip="Create"]'
)
      const menu = createMenuRef.current
      if (!trigger || !menu) return

    const label = trigger.querySelector('.homie-nav-label')
    const icon = trigger.querySelector('.bi')
    const target = label && label.getClientRects().length > 0 ? label : icon
    const triggerRect = target.getBoundingClientRect()
    const menuRect = menu.getBoundingClientRect()
      const gap = 8
      const viewportEdge = 8
      const mobile = window.matchMedia('(max-width: 767.98px)').matches
      let left = mobile ? triggerRect.right - menuRect.width : triggerRect.right + gap
      let top = mobile
        ? triggerRect.top - menuRect.height - gap
        : triggerRect.top + (triggerRect.height - menuRect.height) / 2

      if (!mobile && left + menuRect.width > window.innerWidth - viewportEdge) {
        left = triggerRect.left - menuRect.width - gap
      }
      left = Math.max(viewportEdge, Math.min(left, window.innerWidth - menuRect.width - viewportEdge))
      top = Math.max(viewportEdge, Math.min(top, window.innerHeight - menuRect.height - viewportEdge))
      setCreateMenuPosition({ top, left })
    }

    positionCreateMenu()
    window.addEventListener('resize', positionCreateMenu)
    window.addEventListener('scroll', positionCreateMenu, true)
    return () => {
      window.removeEventListener('resize', positionCreateMenu)
      window.removeEventListener('scroll', positionCreateMenu, true)
    }
  }, [createOpen])

  function goHome() {
    navigate('/home')
    window.dispatchEvent(new Event('homie:home-refresh'))
  }

  function go(path) {
    setCreateOpen(false)
    setMoreOpen(false)
    navigate(path)
  }

  function navItem({ label, icon, path, onClick, className = '' }) {
    const active = path && (location.pathname === path || (path === '/userprofile' && location.pathname.startsWith('/userprofile')))
    return (
      <div key={label} role="button" tabIndex={0}
        className={`homie-nav-item ${active ? 'active' : ''} ${className}`}
        data-tooltip={label} aria-label={label} aria-current={active ? 'page' : undefined}
        onClick={onClick || (() => go(path))}
        onKeyDown={event => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); (onClick || (() => go(path)))() } }}>
        <i className={`bi ${icon}`} aria-hidden="true"></i><span className="homie-nav-label">{label}</span>
      </div>
    )
  }

  return (
    <div className={`homie-sidebar-shell ${isHome ? 'homie-sidebar-home' : 'homie-sidebar-compact'}`}>
      <nav className="homie-sidebar-main-nav" aria-label="Main navigation">
        <img className="logo" src="/assets/homie-img.png" alt="Homie" />
        {navItem({ label: 'Home', icon: 'bi-house-door', path: '/home', onClick: goHome })}
        {navItem({ label: 'Search', icon: 'bi-search', path: '/search' })}
        {navItem({ label: 'Reels', icon: 'bi-camera-reels', path: '/reels' })}
        {navItem({ label: 'Messages', icon: 'bi-chat-dots', path: '/messages', className: 'homie-desktop-only' })}
        <div ref={createRef} className="homie-create-wrap">
          {navItem({ label: 'Create', icon: 'bi-plus-square', onClick: () => {
            setCreateMenuPosition(null)
            setCreateOpen(value => !value)
          } })}
          {createOpen && createPortal(<div ref={createMenuRef} className="homie-create-menu shadow border rounded-3 bg-white" style={{ position: 'fixed', top: createMenuPosition?.top ?? 0, left: createMenuPosition?.left ?? 0, visibility: createMenuPosition ? 'visible' : 'hidden' }}>
            <button type="button" onClick={() => go('/create/post')}><i className="bi bi-image me-2"></i>Post</button>
            <button type="button" onClick={() => go('/create/reel')}><i className="bi bi-camera-reels me-2"></i>Reel</button>
          </div>, document.body)}
        </div>
        {navItem({ label: 'Profile', icon: 'bi-person', path: '/userprofile' })}
        <div ref={moreRef} className="homie-more-wrap">
          {navItem({ label: 'More', icon: 'bi-list', onClick: () => setMoreOpen(value => !value), className: 'homie-mobile-only' })}
          {moreOpen && <div className="homie-more-menu shadow border rounded-3 bg-white">
            <button type="button" onClick={() => go('/messages')}><i className="bi bi-chat-dots me-2"></i>Messages</button>
            <button type="button" onClick={() => go('/join')}><i className="bi bi-box-arrow-up-right me-2"></i>Join</button>
            <button type="button" onClick={() => go('/premium')}><i className="bi bi-patch-check me-2"></i>Premium</button>
            <button type="button" onClick={() => go('/create/reel')}><i className="bi bi-camera-reels me-2"></i>Create Reel</button>
          </div>}
        </div>
      </nav>
      <nav className="homie-sidebar-secondary-nav" aria-label="Additional navigation">
        {navItem({ label: 'Join', icon: 'bi-box-arrow-up-right', path: '/join' })}
        {navItem({ label: 'Premium', icon: 'bi-patch-check', path: '/premium' })}
      </nav>
    </div>
  )
}

export default Sidebar
