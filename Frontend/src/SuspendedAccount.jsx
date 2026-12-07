import React from 'react'
import { Link } from 'react-router-dom'
import './admin.css'

export default function SuspendedAccount() {
  let details = {}
  try { details = JSON.parse(sessionStorage.getItem('homie:suspension') || '{}') } catch { details = {} }
  const support = details.supportEmail?.trim() || ""
  return <main className="homie-admin-login"><section className="homie-admin-login-card" role="status">
    <Link to="/" className="homie-admin-brand">Homie</Link><h1>Your HOMIE account has been suspended</h1>
    <p>Your account has been suspended due to violations of our community guidelines. If you believe this decision was made by mistake, please contact HOMIE.</p>
    {details.reason && <p><strong>Reason:</strong> {details.reason}</p>}
    {support ? <p>Contact: <a href={`mailto:${support}`}>{support}</a></p> : <p>Support contact is not configured currently. Please try again later.</p>}<Link className="homie-admin-back" to="/">Return to login</Link>
  </section></main>
}
