import React, { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import './admin.css'
import './admin-dialog.css'

const API = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/+$/, '')
async function adminRequest(path, { token, ...options } = {}) {
  const response = await fetch(`${API}${path}`, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}), ...options.headers }
  })
  const type = response.headers.get('content-type') || ''
  const body = type.includes('json') ? await response.json() : await response.text()
  if (!response.ok) {
    const error = new Error(typeof body === 'string' ? body : body.message || body.detail || 'Request failed')
    error.status = response.status
    throw error
  }
  return body
}

function AdminLogin() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [show, setShow] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  async function submit(event) {
    event.preventDefault()
    if (busy) return
    setBusy(true); setError('')
    try {
      const data = await adminRequest('/api/admin/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) })
      if (!data?.token || !data?.email) throw new Error('Admin login returned an incomplete authentication response.')
      localStorage.setItem('adminToken', data.token)
      localStorage.setItem('adminEmail', data.email)
      window.dispatchEvent(new Event('homie:admin-auth-changed'))
      navigate('/admin/dashboard', { replace: true })
    } catch (err) { setError(err.message) } finally { setBusy(false) }
  }
  return <main className="homie-admin-login"><form onSubmit={submit} className="homie-admin-login-card">
    <Link to="/" className="homie-admin-brand">Homie</Link><h1>Admin sign in</h1><p>Sign in to manage the HOMIE community.</p>
    <label>Email<input type="email" autoComplete="username" required value={email} onChange={e => setEmail(e.target.value)} /></label>
    <label>Password<div className="homie-admin-password"><input type={show ? 'text' : 'password'} autoComplete="current-password" required value={password} onChange={e => setPassword(e.target.value)} /><button type="button" onClick={() => setShow(!show)}>{show ? 'Hide' : 'Show'}</button></div></label>
    {error && <div className="homie-admin-error" role="alert">{error}</div>}
    <button className="homie-admin-primary" disabled={busy}>{busy ? 'Signing in…' : 'Login'}</button>
    <Link className="homie-admin-back" to="/">Back to HOMIE</Link>
  </form></main>
}

const nav = [
  ['dashboard', 'Dashboard'], ['users', 'Users'], ['posts', 'Posts'], ['reels', 'Reels'], ['stories', 'Stories'],
  ['reports', 'Reports'], ['suspended', 'Suspended Accounts'], ['activity', 'Admin Activity']
]

function AdminPanel({ token }) {
  const navigate = useNavigate()
  const [path, setPath] = useState(window.location.pathname.split('/')[2] || 'dashboard')
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [busyId, setBusyId] = useState(null)
  const [dialog, setDialog] = useState(null)
  const [dialogReason, setDialogReason] = useState('')
  function clearAdminSession() {
    localStorage.removeItem('adminToken')
    localStorage.removeItem('adminEmail')
    window.dispatchEvent(new Event('homie:admin-auth-changed'))
    navigate('/admin', { replace: true })
  }
  const load = useCallback(async () => {
    if (!token) { navigate('/admin', { replace: true }); return }
    setError('')
    const endpoint = path === 'dashboard' ? '/api/admin/dashboard'
      : path === 'users' ? `/api/admin/users?q=${encodeURIComponent(query)}&page=${page}&size=20`
        : path === 'suspended' ? `/api/admin/suspended-users?q=${encodeURIComponent(query)}&page=${page}&size=20`
          : ['posts', 'reels', 'stories'].includes(path) ? `/api/admin/${path}?q=${encodeURIComponent(query)}&page=${page}&size=20`
            : path === 'reports' ? `/api/admin/reports?page=${page}&size=20`
              : `/api/admin/activity?page=${page}&size=50`
    try { setData(await adminRequest(endpoint, { token })) } catch (err) {
      setError(err.message)
      if (err.status === 401 || err.status === 403) clearAdminSession()
    }
  }, [navigate, page, path, query, token])
  useEffect(() => { load() }, [load])
  useEffect(() => {
    const updatePath = () => { setPath(window.location.pathname.split('/')[2] || 'dashboard'); setPage(0) }
    window.addEventListener('popstate', updatePath)
    return () => window.removeEventListener('popstate', updatePath)
  }, [])
  function open(section) { setPath(section); setPage(0); setQuery(''); navigate(`/admin/${section}`) }
  async function mutate(url, method, body) {
    setBusyId(url); setError('')
    try { await adminRequest(url, { token, method, body: body ? JSON.stringify(body) : undefined }); await load() }
    catch (err) {
      setError(err.message)
      if (err.status === 401 || err.status === 403) clearAdminSession()
    } finally { setBusyId(null) }
  }
  function confirmWithReason(title, description, action) { setDialog({ title, description, action }); setDialogReason('') }
  function completeDialog() {
    if (!dialog || !dialogReason.trim()) return
    const action = dialog.action, reason = dialogReason.trim()
    setDialog(null); setDialogReason(''); action(reason)
  }
  function moderate(targetType, id, owner, action) {
    const segment = targetType === 'POST' ? 'posts' : targetType === 'REEL' ? 'reels' : 'stories'
    confirmWithReason(`${action} ${targetType.toLowerCase()}`, `This permanently removes the selected ${targetType.toLowerCase()}.`, reason => mutate(`/api/admin/${segment}/${id}`, 'DELETE', { reason }))
  }
  function deleteUser(id) { confirmWithReason('Delete account', 'This permanently deletes the account and its owned HOMIE data.', reason => mutate(`/api/admin/users/${id}`, 'DELETE', { reason })) }
  function suspendUser(user) {
    confirmWithReason('Suspend account', `Suspend @${user.username}?`, reason => mutate(`/api/admin/users/${user.id}/suspend`, 'POST', { reason }))
  }
  function reportDecision(report, dismiss) {
    confirmWithReason(dismiss ? 'Dismiss report' : 'Review report', 'Add a note describing the moderation decision.', decision => mutate(`/api/admin/reports/${report.id}/${dismiss ? 'dismiss' : 'review'}`, 'POST', { decision }))
  }
  const pageData = data && !Array.isArray(data) && data.content ? data : null
  return <div className="homie-admin-shell">
    <aside className="homie-admin-side"><Link to="/admin/dashboard" className="homie-admin-brand">Homie <small>ADMIN</small></Link><nav>{nav.map(([key, label]) => <button key={key} className={path === key ? 'active' : ''} onClick={() => open(key)}>{label}</button>)}</nav><button className="homie-admin-logout" onClick={() => { localStorage.removeItem('adminToken'); localStorage.removeItem('adminEmail'); window.dispatchEvent(new Event('homie:admin-auth-changed')); navigate('/admin', { replace: true }) }}>Logout</button></aside>
    <main className="homie-admin-main"><header><div><span>HOMIE / ADMIN</span><h1>{nav.find(([key]) => key === path)?.[1] || 'Dashboard'}</h1></div><span>{localStorage.getItem('adminEmail')}</span></header>
      {error && <div className="homie-admin-error" role="alert">{error}</div>}
      {path === 'dashboard' && data && <section className="homie-admin-stats">{[['Registered users','totalUsers'],['Active users','activeUsers'],['Suspended users','suspendedUsers'],['Posts','totalPosts'],['Reels','totalReels'],['Stories','totalStories'],['Pending reports','pendingReports']].map(([label,key]) => <article key={key}><span>{label}</span><strong>{data[key] ?? 0}</strong></article>)}<p>Support contact: <a href={`mailto:${data.supportEmail}`}>{data.supportEmail}</a></p></section>}
      {['users','suspended'].includes(path) && <><div className="homie-admin-tools"><input placeholder="Search username, email or ID" value={query} onChange={e => { setQuery(e.target.value); setPage(0) }} /></div><div className="homie-admin-table-wrap"><table><thead><tr><th>User</th><th>Email</th><th>Status</th><th>Joined / suspension</th><th>Actions</th></tr></thead><tbody>{(pageData?.content || []).map(user => <tr key={user.id}><td><div className="homie-admin-person"><img src={user.profile || '/assets/default1.jpeg'} onError={e => { e.currentTarget.src='/assets/default1.jpeg' }} /><span>{user.username}<small>#{user.id}{user.name ? ` · ${user.name}` : ''}</small></span></div></td><td>{user.email}</td><td><span className={`homie-admin-badge ${user.accountStatus?.toLowerCase()}`}>{user.accountStatus}</span>{user.suspensionReason && <small className="homie-admin-sub">{user.suspensionReason}</small>}</td><td>{user.createdAt ? new Date(user.createdAt).toLocaleDateString() : '—'}{user.suspendedAt && <small className="homie-admin-sub">Suspended {new Date(user.suspendedAt).toLocaleString()}</small>}{user.suspendedByAdminEmail && <small className="homie-admin-sub">by {user.suspendedByAdminEmail}</small>}</td><td className="homie-admin-actions">{user.accountStatus === 'SUSPENDED' ? <button disabled={busyId} onClick={() => mutate(`/api/admin/users/${user.id}/reactivate`, 'POST')}>Reactivate</button> : <button disabled={busyId || user.role === 'ADMIN'} onClick={() => suspendUser(user)}>Suspend</button>}<button className="danger" disabled={busyId || user.role === 'ADMIN'} onClick={() => deleteUser(user.id)}>Delete</button></td></tr>)}</tbody></table></div>{pageData && <Pager pageData={pageData} page={page} setPage={setPage} />}</>}
      {['posts','reels','stories'].includes(path) && <><div className="homie-admin-tools"><input placeholder="Search by username" value={query} onChange={e => { setQuery(e.target.value); setPage(0) }} /></div><div className="homie-admin-table-wrap"><table><thead><tr><th>Media</th><th>Owner</th><th>Caption</th><th>Created</th><th>Actions</th></tr></thead><tbody>{(pageData?.content || []).map(item => <tr key={item.id}><td>{path === 'reels' ? <video src={item.media} controls /> : <img className="homie-admin-media" src={item.media} />}</td><td>@{item.username}<small className="homie-admin-sub">{item.email}</small></td><td>{item.caption || '—'}</td><td>{new Date(item.createdAt).toLocaleString()}</td><td><button className="danger" disabled={busyId} onClick={() => moderate(path === 'posts' ? 'POST' : path === 'reels' ? 'REEL' : 'STORY', item.id, item.ownerId, 'Remove')}>Remove</button></td></tr>)}</tbody></table></div>{pageData && <Pager pageData={pageData} page={page} setPage={setPage} />}</>}
      {path === 'reports' && <><div className="homie-admin-table-wrap"><table><thead><tr><th>Reporter</th><th>Target</th><th>Reason</th><th>Details</th><th>Submitted</th><th>Actions</th></tr></thead><tbody>{(pageData?.content || []).map(report => <tr key={report.id}><td>{report.reporterEmail}</td><td>{report.targetType} #{report.targetId}<small className="homie-admin-sub">Owner #{report.targetOwnerId}</small></td><td>{report.reason}</td><td>{report.details || '—'}</td><td>{new Date(report.createdAt).toLocaleString()}</td><td className="homie-admin-actions">{report.targetType === 'USER' ? <button disabled={busyId} onClick={() => confirmWithReason('Suspend reported account', `Suspend account #${report.targetId}?`, reason => mutate(`/api/admin/users/${report.targetId}/suspend`,'POST',{reason}))}>Suspend</button> : <button className="danger" disabled={busyId} onClick={() => moderate(report.targetType,report.targetId,report.targetOwnerId,'Remove')}>Remove</button>}<button disabled={busyId} onClick={() => reportDecision(report,false)}>Review</button><button className="danger" disabled={busyId} onClick={() => reportDecision(report,true)}>Dismiss</button></td></tr>)}</tbody></table></div>{pageData && <Pager pageData={pageData} page={page} setPage={setPage} />}</>}
      {path === 'activity' && <div className="homie-admin-table-wrap"><table><thead><tr><th>Time</th><th>Admin</th><th>Action</th><th>Target</th><th>Reason</th></tr></thead><tbody>{(pageData?.content || []).map(row => <tr key={row.id}><td>{new Date(row.createdAt).toLocaleString()}</td><td>{row.adminEmail} · #{row.adminId}</td><td>{row.actionType}</td><td>{row.targetType} #{row.targetId} {row.targetLabel}</td><td>{row.reason || '—'}</td></tr>)}</tbody></table></div>}
    </main>
    {dialog && <div className="homie-admin-dialog-backdrop" role="presentation" onMouseDown={event => { if (event.target === event.currentTarget) setDialog(null) }}><section className="homie-admin-dialog" role="dialog" aria-modal="true" aria-labelledby="homie-admin-dialog-title"><h2 id="homie-admin-dialog-title">{dialog.title}</h2><p>{dialog.description}</p><label>Reason / decision<textarea maxLength={1000} required value={dialogReason} onChange={event => setDialogReason(event.target.value)} autoFocus /></label><div><button onClick={() => setDialog(null)}>Cancel</button><button className="danger" disabled={!dialogReason.trim()} onClick={completeDialog}>Confirm</button></div></section></div>}
  </div>
}

function Pager({ pageData, page, setPage }) { return <div className="homie-admin-pager"><span>{pageData.totalElements} records</span><div><button disabled={page <= 0} onClick={() => setPage(page-1)}>Previous</button><span>Page {page+1} of {Math.max(1,pageData.totalPages)}</span><button disabled={page+1 >= pageData.totalPages} onClick={() => setPage(page+1)}>Next</button></div></div> }

export default function Admin() {
  const location = useLocation()
  const [token, setToken] = useState(() => localStorage.getItem('adminToken'))
  useEffect(() => {
    const syncAdminSession = () => setToken(localStorage.getItem('adminToken'))
    window.addEventListener('homie:admin-auth-changed', syncAdminSession)
    window.addEventListener('storage', syncAdminSession)
    return () => {
      window.removeEventListener('homie:admin-auth-changed', syncAdminSession)
      window.removeEventListener('storage', syncAdminSession)
    }
  }, [])
  const loginPage = location.pathname === '/admin' || location.pathname === '/admin/'
  return token && !loginPage ? <AdminPanel key={token} token={token} /> : <AdminLogin />
}
