import { useState } from 'react'
import { api } from './api'

// Runs a request and tracks its loading and error state
function useAction() {
  const [busy, setBusy] = useState(false)
  const [note, setNote] = useState('')
  async function run(fn) {
    setBusy(true); setNote('')
    try { await fn(setNote) } catch (e) { setNote(e.message) }
    setBusy(false)
  }
  return { busy, note, run }
}

export function Auth({ onAuth }) {
  const [signup, setSignup] = useState(false)
  const { busy, note, run } = useAction()
  function submit(e) {
    e.preventDefault()
    const body = Object.fromEntries(new FormData(e.target))
    run(async () => onAuth((await api(`/auth/${signup ? 'signup' : 'login'}`, body)).token))
  }
  return (
    <form onSubmit={submit}>
      <h2>{signup ? 'Sign up' : 'Log in'} to play and chat</h2>
      {signup && <label>Name<input name="name" required maxLength="40" autoComplete="name" /></label>}
      <label>Email<input name="email" type="email" required autoComplete="email" /></label>
      <label>Password<input name="password" type="password" required minLength="6" /></label>
      <button disabled={busy}>{busy ? 'Please wait…' : signup ? 'Sign up' : 'Log in'}</button>
      <button type="button" onClick={() => setSignup(!signup)}>
        {signup ? 'I have an account' : 'Create an account'}
      </button>
      <p role="alert">{note}</p>
    </form>
  )
}

function nextOver(b) {
  if (!b || (b.inningsEnd && b.innings === 2)) return { innings: 1, over: 1 }
  if (b.inningsEnd || b.overNo >= 20) return b.innings === 1 ? { innings: 2, over: 1 } : null
  return { innings: b.innings, over: b.overNo + 1 }
}

export function Predict({ ball, board, token }) {
  const { busy, note, run } = useAction()
  const next = nextOver(ball)
  return (
    <>
      <h2>{next ? `Runs in over ${next.over}, innings ${next.innings}?` : 'Predictions reopen next game'}</h2>
      {next && ['0-5', '6-10', '11+'].map(bucket => (
        <button key={bucket} disabled={busy} onClick={() => run(async say => {
          await api('/matches/demo/predictions', { ...next, bucket }, token)
          say(`Saved ${bucket} for over ${next.over}`)
        })}>{bucket}</button>
      ))}
      <p role="status">{note}</p>
      <h2>Leaderboard</h2>
      {board.length === 0 ? <p>No points yet.</p> :
        <ol>{board.map(r => <li key={r.userId}>{r.name}: {r.points}</li>)}</ol>}
    </>
  )
}

export function Chat({ chat, token }) {
  const [text, setText] = useState('')
  const { busy, note, run } = useAction()
  function send(e) {
    e.preventDefault()
    run(async () => { await api('/matches/demo/chat', { text }, token); setText('') })
  }
  return (
    <>
      <ul aria-label="Fan chat" aria-live="polite">
        {chat.length === 0 && <li>No messages yet. Say hello.</li>}
        {chat.map(m => <li key={m.id}><strong>{m.name}:</strong> {m.text}</li>)}
      </ul>
      <form onSubmit={send}>
        <label>Message<input value={text} onChange={e => setText(e.target.value)} required maxLength="300" /></label>
        <button disabled={busy}>Send</button>
        <p role="alert">{note}</p>
      </form>
    </>
  )
}

export function Ask() {
  const [answer, setAnswer] = useState('')
  const { busy, note, run } = useAction()
  function submit(e) {
    e.preventDefault()
    const question = new FormData(e.target).get('q')
    setAnswer('')
    run(async () => setAnswer((await api('/matches/demo/ask', { question })).answer))
  }
  return (
    <form onSubmit={submit}>
      <label>Ask the match<input name="q" required maxLength="200" placeholder="Who is the top scorer?" /></label>
      <button disabled={busy}>{busy ? 'Thinking…' : 'Ask'}</button>
      <p role="status">{answer || note}</p>
    </form>
  )
}
