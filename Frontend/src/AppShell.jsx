import React from 'react'
import { Outlet, useLocation } from 'react-router-dom'
import Sidebar from './sidebar'

function AppShell({ following, setfollowing }) {
  const location = useLocation()
  const isHome = location.pathname === '/home'
  return (
    <div className={`homie-app-shell ${isHome ? 'homie-route-home' : 'homie-route-compact'}`}>
      <aside className="homie-app-sidebar">
        <Sidebar following={following} setfollowing={setfollowing} />
      </aside>
      <main className="homie-app-main">
        <Outlet />
      </main>
    </div>
  )
}

export default AppShell
