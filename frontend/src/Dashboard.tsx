import React, { useEffect, useRef, useState } from "react";
import { Mic, Send, Radio } from "lucide-react";
import type { Fan } from "./AuthApp";
import "./styles/index.css";
import { applyCommentary } from "./features/liveFeed";
const API = (import.meta.env.VITE_API_URL || (import.meta.env.DEV ? "" : "http://localhost:8080")).replace(/\/$/, "");
const WS_BASE = new URL(API || window.location.origin, window.location.origin).origin.replace(/^http/, "ws");
type Ball = {
  seq: number;
  over: number;
  ballNumber: number;
  runs: number;
  isWicket: boolean;
  commentary: string;
  commentarySource?: string;
  innings: number;
  matchCycle: number;
  striker?: string | null;
  bowler?: string | null;
  score: { runs: number; wickets: number; overs: string; runRate: number };
};
type Match = {
  id: string;
  title: string;
  teamA: string;
  teamB: string;
  totalRuns: number;
  wickets: number;
  legalBalls: number;
  status: string;
  currentInnings: number;
  currentSequence: number;
  matchCycle: number;
  target: number | null;
};
type ChatMessage = { id: number; displayName: string; text: string; createdAt: string };
type Rank = { rank: number; name: string; totalPoints: number; correctPredictions: number; totalPredictions: number };
type Prediction = {id: number; matchCycle: number; innings: number; over: number; bucket: string; status: string; actualRuns: number | null; points: number | null};
type InningsSummary = { innings: number; runs: number; wickets: number; overs: string; deliveries: number; fourRunDeliveries: number; sixRunDeliveries: number };
type Scorecard = { unattributedDeliveries: number; currentStriker:string|null; nonStriker:string|null; currentBowler:string|null; batting: {name:string; runs:number; balls:number; fours:number; sixes:number; strikeRate:number; dismissed:boolean}[]; bowling: {name:string; overs:string; runs:number; wickets:number; economy:number}[] };
export function Dashboard({ token, fan, onLogout, onExpired }: { token: string; fan: Fan; onLogout: () => void; onExpired: () => void }) {
  const [m, setM] = useState<Match | null>(null),
    [balls, setBalls] = useState<Ball[]>([]),
    [online, setOnline] = useState(false),
    [question, setQuestion] = useState(""),
    [answer, setAnswer] = useState(""),
    [chat, setChat] = useState(""),
    [notice, setNotice] = useState(""),
    [busy, setBusy] = useState(false), [messages, setMessages] = useState<ChatMessage[]>([]),
    [leaders, setLeaders] = useState<Rank[]>([]), [history, setHistory] = useState<Prediction[]>([]),
    [matchState, setMatchState] = useState<"loading" | "ready" | "error">("loading"),
    [retry, setRetry] = useState(0), [auxError, setAuxError] = useState(""),
    [innings, setInnings] = useState<InningsSummary[] | null>(null), [inningsError, setInningsError] = useState(""),
    [card, setCard] = useState<Scorecard | null>(null), [cardError, setCardError] = useState(""),
    [cardInnings, setCardInnings] = useState(1), [cardTab, setCardTab] = useState<"batting"|"bowling">("batting"), [liveVersion,setLiveVersion]=useState(0);
  // A cursor is only safe to restore alongside its corresponding cached state.
  const cursor = useRef(0);
  const cardRequest = useRef(0);
  useEffect(() => {
    let active = true;
    let ws: WebSocket;
    let timer: number;
    let snapshotSequence = 0;
    setMatchState("loading");
    fetch(API + "/api/matches")
      .then((r) => { if (!r.ok) throw new Error(); return r.json(); })
      .then((x: Match[]) => { const match = x.find((y) => y.id === "demo"); if (!match) throw new Error(); if (!active) return; snapshotSequence = match.currentSequence; setM(match); setCardInnings(match.currentInnings); setMatchState("ready"); connect(); })
      .catch(() => { if (active) setMatchState("error"); });
    setAuxError("");
    fetch(API + "/api/matches/demo/chat").then(r => r.ok ? r.json() : Promise.reject()).then(data => { if (active) setMessages(data.messages); }).catch(() => { if (active) setAuxError("Chat or leaderboard could not be loaded."); });
    fetch(API + "/api/matches/demo/leaderboard").then(r => r.ok ? r.json() : Promise.reject()).then(data => { if (active) setLeaders(data.leaderboard); }).catch(() => { if (active) setAuxError("Chat or leaderboard could not be loaded."); });
    const connect = () => {
      ws = new WebSocket(
        WS_BASE + "/ws?matchId=demo&since=" + cursor.current,
      );
      ws.onopen = () => setOnline(true);
      ws.onclose = () => {
        setOnline(false);
        if (active) timer = window.setTimeout(connect, 1200 + Math.random() * 900);
      };
      ws.onmessage = (e) => {
        const x = JSON.parse(e.data);
        if (x.type === "chat") {
          setMessages(current => current.some(message => message.id === x.id) ? current : [...current, {id:x.id,displayName:x.name,text:x.text,createdAt:x.timestamp}].slice(-50));
          return;
        }
        if (x.type === "leaderboard") {
          fetch(API + "/api/matches/demo/leaderboard").then(r => r.json()).then(data => setLeaders(data.leaderboard)).catch(() => {});
          return;
        }
        if (x.type === "commentary" && typeof x.seq === "number") {
          setBalls((current) => applyCommentary(current, x));
          return;
        }
        if (x.type === "ball" && x.seq > cursor.current) {
          if (x.seq !== cursor.current + 1) { ws.close(); return; }
          cursor.current = x.seq;
          setBalls((a) => [x, ...a].slice(0, 30));
          if (x.seq > snapshotSequence) { setLiveVersion(x.seq); setM((old) =>
            old
              ? {
                  ...old,
                  currentInnings: x.innings,
                  matchCycle: x.matchCycle,
                  target: x.matchCycle !== old.matchCycle ? null : x.innings === 2 && old.currentInnings === 1 ? old.totalRuns + 1 : old.target,
                  totalRuns: x.score.runs,
                  wickets: x.score.wickets,
                  legalBalls:
                    Math.floor(Number(x.score.overs)) * 6 +
                    Number(String(x.score.overs).split(".")[1] || 0),
                }
              : old,
          ); }
        }
      };
    };
    return () => {
      active = false;
      clearTimeout(timer);
      ws?.close();
    };
  }, [retry]);
  const refreshHistory = async (credential: string) => {
    if (!credential) { setHistory([]); return; }
    const response = await fetch(API + "/api/matches/demo/predictions", {headers:{Authorization:`Bearer ${credential}`}});
    if (response.status === 401) { onExpired(); return; }
    if (!response.ok) throw new Error("Prediction history unavailable.");
    setHistory((await response.json()).predictions);
  };
  useEffect(() => { refreshHistory(token).catch(() => setNotice("Prediction history unavailable.")); }, [token]);
  const refreshInnings = async () => {
    setInningsError("");
    try {
      const response = await fetch(API + "/api/matches/demo/innings-summary");
      if (!response.ok) throw new Error();
      const result = await response.json(); setInnings(result.innings);
    } catch { setInningsError("Innings summary unavailable."); }
  };
  useEffect(() => { void refreshInnings(); }, []);
  const refreshCard = async (inning: number) => {
    const requestId=++cardRequest.current; setCardError("");
    try { const response = await fetch(API + `/api/matches/demo/scorecard?innings=${inning}`); if (!response.ok) throw new Error(); const data=await response.json(); if(requestId===cardRequest.current)setCard(data); }
    catch { if(requestId===cardRequest.current){setCard(null); setCardError("Scorecard unavailable.");} }
  };
  useEffect(() => { if (m) void refreshCard(cardInnings); }, [cardInnings, m?.id, m?.matchCycle, liveVersion]);
  useEffect(() => { if (liveVersion) void refreshInnings(); }, [liveVersion]);
  const request = async (path: string, body: object) => {
    const response = await fetch(API + path, { method:"POST", headers:{"Content-Type":"application/json", ...(token ? {Authorization:`Bearer ${token}`} : {})}, body:JSON.stringify(body) });
    const data = await response.json().catch(() => ({}));
    if (response.status === 401) { onExpired(); throw new Error("Your session has expired. Please log in again."); }
    if (!response.ok) throw new Error(data.error || `Request failed (${response.status}).`);
    return data;
  };
  const predict = async (bucket: string) => {
    if (!m) return;
    setBusy(true);try { const over=Math.floor(m.legalBalls/6)+1; await request("/api/matches/demo/predictions",{innings:m.currentInnings,over,bucket});setNotice(`Prediction saved for over ${over+1}.`);await refreshHistory(token); }
    catch(error){setNotice(error instanceof Error ? error.message : "Prediction failed.");}finally{setBusy(false);}
  };
  const sendChat = async () => {
    if(!chat.trim())return;
    setBusy(true); try {await request("/api/matches/demo/chat",{text:chat});setChat("");}
    catch(error){setNotice(error instanceof Error ? error.message : "Chat failed.");}finally{setBusy(false);}
  };
  const ask = async () => {
    if (!question.trim()) return;
    setBusy(true);try {setAnswer((await request("/api/matches/demo/ask",{question})).answer);}
    catch(error){setNotice(error instanceof Error ? error.message : "Question failed.");}finally{setBusy(false);}
  };
  const voice = () => {
    const S =
      (window as any).webkitSpeechRecognition ||
      (window as any).SpeechRecognition;
    if (!S) {
      setNotice("Voice input is not supported in this browser.");
      return;
    }
    let r = new S();
    r.onresult = (e: any) => setQuestion(e.results[0][0].transcript);
    r.start();
  };
  return (
    <main className="dashboard-shell">
      <nav>
        <div className="brand">
          <Radio aria-hidden="true" /> Krikbuzz <i>LIVE</i>
        </div>
        <span className={online ? "connected" : "offline"}>
          {online ? "● LIVE CONNECTED" : "● RECONNECTING"}
        </span>
        <div className="account-nav"><span>{fan.name}</span><button onClick={onLogout}>Log out</button></div>
      </nav>
      {matchState === "loading" && <section className="panel" role="status">Loading the live match…</section>}
      {matchState === "error" && <section className="panel" role="alert"><p>Match data is unavailable. Check the backend connection and try again.</p><button onClick={() => setRetry(n => n + 1)}>Retry</button></section>}
      {matchState === "ready" && auxError && <section className="panel" role="alert">{auxError} <button onClick={() => setRetry(n => n + 1)}>Retry</button></section>}
      {m && (
        <>
          <section className="score hero">
            <div>
              <small>SIMULATED DEMO T20 · {m.status}</small>
              <h1>
                {m.teamA} <em>vs</em> {m.teamB}
              </h1>
            </div>
            <div className="total">
              <b>
                {m.totalRuns}/{m.wickets}
              </b>
              <span>
                {Math.floor(m.legalBalls / 6)}.{m.legalBalls % 6} overs
              </span>
            </div>
            <div>
              <strong>
                CRR{" "}
                {m.legalBalls
                  ? ((m.totalRuns * 6) / m.legalBalls).toFixed(2)
                  : "0.00"}
              </strong>
              <p>{m.currentInnings === 1 ? m.teamA : m.teamB} batting</p>
              {m.target != null && <p>Target {m.target} · {Math.max(0, m.target - m.totalRuns)} needed from {Math.max(0, 120 - m.legalBalls)} balls{m.legalBalls < 120 && m.totalRuns < m.target ? ` · RRR ${((m.target - m.totalRuns) * 6 / (120 - m.legalBalls)).toFixed(2)}` : ""}</p>}
            </div>
          </section>
          <div className="grid">
            <section className="panel feed">
              <h2>
                Ball by ball <span>LIVE</span>
              </h2>
              {balls.length ? (
                balls.map((b) => (
                  <article className={b.isWicket ? "wicket" : ""} key={b.seq}>
                    <mark>
                      {b.over}.{b.ballNumber}
                    </mark>
                    <b>
                      {b.isWicket
                        ? "WICKET"
                        : b.runs === 4
                          ? "FOUR"
                          : b.runs === 6
                            ? "SIX"
                            : b.runs + " run" + (b.runs === 1 ? "" : "s")}
                    </b>
                    <p>{b.commentary}</p>
                    {b.commentarySource === "gemini" && <small>Gemini commentary</small>}
                  </article>
                ))
              ) : (
                <p className="muted">Waiting for the opening delivery…</p>
              )}
            </section>
            <section className="center">
              <div className="panel">
                <h2>Match pulse</h2>
                <div className="stats">
                  <div>
                    <b>{m.totalRuns}</b>
                    <span>Runs</span>
                  </div>
                  <div>
                    <b>{m.wickets}</b>
                    <span>Wickets</span>
                  </div>
                  <div>
                    <b>
                      {balls.filter((x) => x.runs === 4 || x.runs === 6).length}
                    </b>
                    <span>Recent boundaries</span>
                  </div>
                </div>
              </div>
              <div className="panel"><h2>Recent deliveries</h2>{balls.length ? <div className="recent-balls" aria-label="Recent deliveries, newest first">{balls.slice(0, 6).map(b => <span key={b.seq} className={b.isWicket ? "recent-wicket" : ""} title={b.commentary}>{b.isWicket ? "W" : b.runs}</span>)}</div> : <p className="muted">No recent deliveries yet.</p>}</div>
              <div className="panel prediction">
                <h2>Predict next over</h2>
                <p>Predict over {Math.floor(m.legalBalls/6)+2} before it begins.</p>
                <div>
                  {["0-5", "6-10", "11+"].map((x) => (
                    <button
                      onClick={() => predict(x)} disabled={busy || Math.floor(m.legalBalls/6)+1 >= 20}
                      key={x}
                    >
                      {x}
                    </button>
                  ))}
                </div>
              </div>
              <div className="panel"><h2>Innings summary</h2>{inningsError ? <p role="status">{inningsError}</p> : innings === null ? <p className="muted">Loading innings summary…</p> : innings.length ? innings.map(item => <p key={item.innings}>Innings {item.innings}: <strong>{item.runs}/{item.wickets}</strong> in {item.overs} overs · {item.fourRunDeliveries} four-run and {item.sixRunDeliveries} six-run deliveries</p>) : <p className="muted">No recorded deliveries in this match cycle yet.</p>}<button onClick={() => void refreshInnings()}>Refresh summary</button></div>
              <div className="panel scorecard"><h2>Scorecard</h2><div className="scorecard-controls"><button aria-pressed={cardInnings===1} onClick={()=>setCardInnings(1)}>Innings 1</button><button aria-pressed={cardInnings===2} onClick={()=>setCardInnings(2)}>Innings 2</button><button aria-pressed={cardTab==="batting"} onClick={()=>setCardTab("batting")}>Batting</button><button aria-pressed={cardTab==="bowling"} onClick={()=>setCardTab("bowling")}>Bowling</button></div>{cardError ? <p role="status">{cardError}</p> : !card ? <p className="muted">Loading scorecard…</p> : <>{card.currentStriker && <p className="muted">On strike: {card.currentStriker} · Non-striker: {card.nonStriker} · Bowling: {card.currentBowler}</p>}{card.unattributedDeliveries>0 && <p className="muted">Player details were not recorded for {card.unattributedDeliveries} earlier deliveries.</p>}{cardTab==="batting" ? card.batting.length ? <div className="table-wrap"><table><thead><tr><th>Batter</th><th>R</th><th>B</th><th>4s</th><th>6s</th><th>SR</th></tr></thead><tbody>{card.batting.map(p=><tr key={p.name}><th scope="row">{p.name}{p.dismissed ? "" : " *"}</th><td>{p.runs}</td><td>{p.balls}</td><td>{p.fours}</td><td>{p.sixes}</td><td>{p.strikeRate.toFixed(2)}</td></tr>)}</tbody></table></div> : <p className="muted">No player-attributed deliveries recorded.</p> : card.bowling.length ? <div className="table-wrap"><table><thead><tr><th>Bowler</th><th>O</th><th>R</th><th>W</th><th>Econ</th></tr></thead><tbody>{card.bowling.map(p=><tr key={p.name}><th scope="row">{p.name}</th><td>{p.overs}</td><td>{p.runs}</td><td>{p.wickets}</td><td>{p.economy.toFixed(2)}</td></tr>)}</tbody></table></div> : <p className="muted">No player-attributed deliveries recorded.</p>}</>}<button onClick={()=>void refreshCard(cardInnings)}>Refresh scorecard</button></div>
              <div className="panel"><h2>Leaderboard</h2>{leaders.length ? <ol>{leaders.map(row=><li key={row.rank}>{row.name} — {row.totalPoints} points ({row.correctPredictions}/{row.totalPredictions})</li>)}</ol> : <p className="muted">No predictions yet.</p>}</div>
              {fan && <div className="panel"><h2>Your predictions</h2>{history.length ? <ul>{history.map(p=><li key={p.id}>Cycle {p.matchCycle}, innings {p.innings}, over {p.over+1}: {p.bucket} — {p.status === "SETTLED" ? `${p.actualRuns} runs, ${p.points} points` : "awaiting result"}</li>)}</ul> : <p className="muted">No predictions yet.</p>}<button onClick={()=>refreshHistory(token).catch(()=>setNotice("Prediction history unavailable."))}>Refresh results</button></div>}
            </section>
            <aside>
              <section className="panel ask">
                <h2>
                  Ask the Match <small>grounded data</small>
                </h2>
                <div className="chips">
                  {[
                    "What is the score?",
                    "What is the run rate?",
                    "How many wickets?",
                  ].map((q) => (
                    <button key={q} onClick={() => setQuestion(q)}>
                      {q}
                    </button>
                  ))}
                </div>
                <label>
                  Question
                  <input
                    value={question}
                    onChange={(e) => setQuestion(e.target.value)}
                    placeholder="Ask about this match"
                  />
                </label>
                <div className="actions">
                  <button onClick={voice} aria-label="Ask by voice">
                    <Mic />
                  </button>
                  <button onClick={ask} disabled={busy}>
                    <Send /> Ask
                  </button>
                </div>
                {answer && <p className="answer">{answer}</p>}
              </section>
              <section className="panel">
                <h2>Fan chat</h2>
                <div className="chat">
                  {messages.length ? messages.map(message => <p key={message.id}><b>{message.displayName}</b> {message.text} <small>{new Date(message.createdAt).toLocaleTimeString()}</small></p>) : <p className="muted">No messages yet.</p>}
                </div>
                <div className="actions">
                  <input
                    value={chat}
                    aria-label="Chat message"
                    maxLength={500}
                    onChange={(e) => setChat(e.target.value)}
                    placeholder="Message fans"
                  />
                  <button
                    onClick={sendChat} disabled={busy || !chat.trim()}
                    aria-label="Send chat"
                  >
                    <Send />
                  </button>
                </div>
              </section>
            </aside>
          </div>
        </>
      )}
      {notice && (
        <div role="status" className="toast">
          {notice}
        </div>
      )}
    </main>
  );
}

