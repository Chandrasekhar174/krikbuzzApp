import { useEffect, useState } from 'react'
import { api, backendUrl } from './api'

const byId = (a, b) => [...new Map([...a, ...b].map(m => [m.id, m])).values()]
  .sort((x, y) => x.id - y.id).slice(-50)

export function useMatchFeed(id) {
  const [balls, setBalls] = useState([])
  const [chat, setChat] = useState([])
  const [board, setBoard] = useState([])
  const [summary, setSummary] = useState(null)
  const [status, setStatus] = useState('Connecting…')

  useEffect(() => {
    let ws, timer, stopped = false, last = null

    function refresh() {
      api(`/matches/${id}/chat`).then(d => setChat(c => byId(c, d.messages))).catch(() => {})
      api(`/matches/${id}/leaderboard`).then(d => setBoard(d.leaderboard)).catch(() => {})
      api(`/matches/${id}/summary`).then(d => setSummary(d.summaries[0] ?? null)).catch(() => {})
    }
    async function connect() {
      try {
        if (last === null) {
          const list = await api('/matches')
          last = Math.max(0, list.find(m => m.id === id).lastSeq - 30)
        }
        if (stopped) return
        const endpoint = new URL(backendUrl || location.origin, location.origin)
        endpoint.protocol = endpoint.protocol === 'https:' ? 'wss:' : 'ws:'
        endpoint.pathname = '/ws'
        endpoint.search = new URLSearchParams({ matchId: id, since: String(last) }).toString()
        ws = new WebSocket(endpoint)
        ws.onopen = () => { setStatus('Live'); refresh() }
        ws.onclose = retry
        ws.onmessage = e => {
          const m = JSON.parse(e.data)
          if (m.type === 'ball' && m.seq > last) { last = m.seq; setBalls(p => [m, ...p].slice(0, 30)) }
          if (m.type === 'commentary') setBalls(p => p.map(b => b.seq === m.seq ? { ...b, commentary: m.text } : b))
          if (m.type === 'chat') setChat(c => byId(c, [m]))
          if (m.type === 'leaderboard') setBoard(m.leaderboard)
          if (m.type === 'summary') setSummary(m)
        }
      } catch { retry() }
    }
    function retry() {
      if (stopped) return
      setStatus('Offline. Reconnecting…')
      timer = setTimeout(connect, 2000)
    }
    connect()
    return () => { stopped = true; clearTimeout(timer); ws?.close() }
  }, [id])

  return { balls, chat, board, summary, status }
}
