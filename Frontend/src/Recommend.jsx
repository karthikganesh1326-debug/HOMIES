import React, { useCallback, useEffect, useMemo, useState } from 'react'
import Suggestitemplate from './Suggestitemplate'
import { getUserSuggestions } from './services/api'

const PAGE_SIZE = 8

function Recommend({ following = [], setfollowing }) {
  const [suggestions, setSuggestions] = useState([])
  const [page, setPage] = useState(0)
  const [hasMore, setHasMore] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const loadPage = useCallback(async (pageIndex, append = false) => {
    setLoading(true)
    setError('')
    try {
      const result = await getUserSuggestions(pageIndex, PAGE_SIZE)
      const incoming = result.content || []
      setSuggestions(current => {
        const combined = append ? [...current, ...incoming] : incoming
        return Array.from(new Map(combined.map(user => [user.id, user])).values())
      })
      setPage(pageIndex)
      setHasMore(!result.last && incoming.length > 0)
    } catch (requestError) {
      setError(requestError.message || 'Could not load suggestions.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadPage(0)
  }, [loadPage])

  useEffect(() => {
    const refresh = () => loadPage(0)
    window.addEventListener('homie:follow-changed', refresh)
    return () => window.removeEventListener('homie:follow-changed', refresh)
  }, [loadPage])

  const followedIds = useMemo(() => new Set(following.map(Number)), [following])
  const eligibleSuggestions = suggestions.filter(user => !followedIds.has(Number(user.id)))

  return (
    <div className="homie-recommendations">
      <div className="d-flex justify-content-between align-items-center mx-4 my-2">
        <span>You may know them</span>
        <button type="button" className="btn btn text-info p-0" onClick={() => loadPage(0)} disabled={loading}>
          Refresh
        </button>
      </div>
      {eligibleSuggestions.map(suggest => (
        <Suggestitemplate key={suggest.id} suggest={suggest} following={following} setfollowing={setfollowing} />
      ))}
      {loading && <div className="small text-secondary mx-4 my-3">Loading suggestions…</div>}
      {error && <div className="small text-danger mx-4 my-3" role="alert">{error}</div>}
      {!loading && !error && eligibleSuggestions.length === 0 && (
        <div className="small text-secondary mx-4 my-3">No more eligible people to suggest.</div>
      )}
      {!loading && hasMore && (
        <button type="button" className="btn btn-link text-info mx-4 my-2 p-0" onClick={() => loadPage(page + 1, true)}>
          Load more
        </button>
      )}
    </div>
  )
}

export default Recommend
