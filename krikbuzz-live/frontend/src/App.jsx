import { useState } from 'react'
import { useMatchFeed } from './useMatchFeed'
import { Auth, Predict, Chat, Ask } from './forms'

const TABS = ['Feed', 'Predict', 'Chat', 'Ask']
const result = b => b.wicket ? 'W' : b.extra ?? b.runs

export default function App() {
  const { balls, chat, board, summary, status } = useMatchFeed('demo')
  const [tab, setTab] = useState('Feed')
  const [token, setToken] = useState(localStorage.getItem('token'))
  const s = balls[0]
  const login = t => { t ? localStorage.setItem('token', t) : localStorage.removeItem('token'); setToken(t) }
  const needsLogin = !token && (tab === 'Predict' || tab === 'Chat')

  return (
    <main className="app-shell">
      <header className="topbar">
        <a className="brand" href="#top" aria-label="Krikbuzz Live home"><span className="brand-mark">K</span><span>KRIK<span className="brand-light">BUZZ</span><small>THE LIVE GAME</small></span></a>
        <div className="topbar-right"><span className={`connection ${status === 'Live' ? 'is-live' : ''}`}><i />{status}</span>{token && <button className="quiet-button" onClick={() => login(null)}>Log out</button>}</div>
      </header>

      <div className="page-content" id="top">
        <section className="match-heading"><div><p className="eyebrow">INTERNATIONAL · T20</p><h1>Match centre</h1><p className="match-subtitle">India <span>vs</span> Australia <b>·</b> 1st innings</p></div><span className="live-pill"><i /> LIVE</span></section>

        {!s ? <section className="score-hero waiting"><div><span className="eyebrow">MATCH SCORE</span><h2>Waiting for play</h2><p>The live feed will appear here as soon as the first ball is bowled.</p></div><span className="scoreball">●</span></section> : (
          <section className="score-hero" aria-label="Scoreboard">
            <div className="score-main"><div className="score-team"><span className="team-badge">IND</span><span>India batting</span></div><h2>{s.totalRuns}<span>/{s.totalWickets}</span></h2><p className="score-meta">Overs <strong>{s.overs}</strong><span>·</span> Run rate <strong>{s.runRate}</strong></p></div>
            <div className="score-divider" />
            <div className="score-side"><span className="eyebrow">CURRENT INNINGS</span><strong>{s.innings}<sup>ST</sup></strong><span className="innings-label">INDIA VS AUSTRALIA</span><div className="score-update">{s.wicket ? `Wicket! ${s.batter} is out.` : `At the crease · ${s.batter}`}</div></div>
          </section>
        )}

        <nav className="section-nav" aria-label="Sections">
          {TABS.map((t, i) => <button className="nav-item" key={t} aria-pressed={tab === t} onClick={() => setTab(t)}><span className="nav-icon">{['◷', '↗', '◌', '?'][i]}</span>{t}{t === 'Chat' && chat.length > 0 && <span className="nav-count">{chat.length}</span>}</button>)}
        </nav>

        <div className="content-panel">
          {tab === 'Feed' && <div className="feed-layout">
            <section className="feed-main"><div className="section-title"><div><p className="eyebrow">BALL BY BALL</p><h2>Live commentary</h2></div><span className="feed-count">{balls.length} recent</span></div>
              {balls.length === 0 ? <div className="empty-state"><span>◷</span><h3>Waiting for the first ball</h3><p>Live commentary will show up here.</p></div> : <ol className="ball-list" aria-label="Ball by ball">{balls.map(b => <li key={b.seq} className="ball-card"><span className={`ball-result ${b.wicket ? 'wicket' : Number(b.runs) === 4 || Number(b.runs) === 6 ? 'boundary' : ''}`}>{result(b)}</span><div className="ball-copy"><div className="ball-heading"><strong>{b.overNo - 1}.{b.ballNo} over</strong><span>{b.bowler} to {b.batter}</span></div><p>{b.commentary ?? 'Commentary coming up…'}</p></div><span className="ball-chevron">›</span></li>)}</ol>}
            </section>
            <aside className="feed-aside">{summary ? <section className="summary-card"><span className="summary-icon">✦</span><p className="eyebrow">INNINGS {summary.innings}</p><h3>Match summary</h3><p className="summary-text">{summary.text}</p><ul>{summary.highlights.map(h => <li key={h}>{h}</li>)}</ul></section> : <section className="summary-card summary-placeholder"><span className="summary-icon">✦</span><p className="eyebrow">MATCH INSIGHT</p><h3>Stay in the moment</h3><p>Key innings highlights and match context will appear here.</p></section>}<div className="aside-note"><span>●</span> Scores and commentary update live</div></aside>
          </div>}
          {needsLogin && <Auth onAuth={login} />}
          {tab === 'Predict' && token && <div className="tool-panel"><div className="section-title"><div><p className="eyebrow">PLAY ALONG</p><h2>Make your prediction</h2></div><span className="tool-symbol">↗</span></div><p className="tool-intro">Call the runs for the next over and climb the leaderboard.</p><Predict ball={s} board={board} token={token} /></div>}
          {tab === 'Chat' && token && <div className="tool-panel"><div className="section-title"><div><p className="eyebrow">THE CROWD</p><h2>Fan chat</h2></div><span className="tool-symbol">◌</span></div><Chat chat={chat} token={token} /></div>}
          {tab === 'Ask' && <div className="tool-panel"><div className="section-title"><div><p className="eyebrow">MATCH ASSISTANT</p><h2>Ask about the game</h2></div><span className="tool-symbol">?</span></div><p className="tool-intro">Get a quick answer about the score, players, or what’s happening.</p><Ask /></div>}
        </div>
        <footer className="page-footer"><span>KRIKBUZZ LIVE</span><span>Every ball. Every moment.</span></footer>
      </div>
    </main>
  )
}
