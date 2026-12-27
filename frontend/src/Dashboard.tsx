import React, { useEffect, useRef, useState } from "react";
import { DashboardView } from "./DashboardView";
import type { Fan } from "./AuthApp";
import "./styles/index.css";
import { applyCommentary } from "./features/liveFeed";
import { mergeMessages } from "./features/chat";
import { reconnectDelay } from "./features/reconnect";
const API = (import.meta.env.VITE_API_URL || "").replace(/\/$/, "");
const WS_BASE = new URL(API || window.location.origin, window.location.origin).origin.replace(/^http/, "ws");
export type Ball = {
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
export type Match = {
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
export type ChatMessage = { id: number; displayName: string; text: string; createdAt: string };
export type Rank = { rank: number; name: string; totalPoints: number; correctPredictions: number; totalPredictions: number; userId?:string };
export type Prediction = {id: number; matchCycle: number; innings: number; over: number; bucket: string; status: string; actualRuns: number | null; points: number | null};
export type InningsSummary = { innings: number; runs: number; wickets: number; overs: string; deliveries: number; fourRunDeliveries: number; sixRunDeliveries: number };
export type Scorecard = { unattributedDeliveries: number; currentStriker:string|null; nonStriker:string|null; currentBowler:string|null; batting: {name:string; runs:number; balls:number; fours:number; sixes:number; strikeRate:number; dismissed:boolean}[]; bowling: {name:string; overs:string; runs:number; wickets:number; economy:number}[] };
export function Dashboard({ token, fan, onLogout, onExpired }: { token: string; fan: Fan; onLogout: () => void; onExpired: () => void }) {
  const [m, setM] = useState<Match | null>(null),
    [balls, setBalls] = useState<Ball[]>([]),
    [online, setOnline] = useState(false),
    [question, setQuestion] = useState(""),
    [chat, setChat] = useState(""),
    [notice, setNotice] = useState(""),
    [busy, setBusy] = useState(false), [messages, setMessages] = useState<ChatMessage[]>([]), [messagesReady,setMessagesReady]=useState(false),
    [leaders, setLeaders] = useState<Rank[]>([]), [history, setHistory] = useState<Prediction[]>([]),
    [matchState, setMatchState] = useState<"loading" | "ready" | "error">("loading"),
    [retry, setRetry] = useState(0), [auxError, setAuxError] = useState(""),
    [innings, setInnings] = useState<InningsSummary[] | null>(null), [inningsError, setInningsError] = useState(""),
    [card, setCard] = useState<Scorecard | null>(null), [cardError, setCardError] = useState(""),
    [cardInnings, setCardInnings] = useState(1), [cardTab, setCardTab] = useState<"batting"|"bowling">("batting"), [liveVersion,setLiveVersion]=useState(0),
    [celebration,setCelebration]=useState<{seq:number;label:"FOUR"|"SIX"|"WICKET"}|null>(null);
  // A cursor is only safe to restore alongside its corresponding cached state.
  const cursor = useRef(0);
  const cardRequest = useRef(0);
  const inningsRequest = useRef(0);
  const historyRequest = useRef(0);
  useEffect(() => {
    let active = true;
    let ws: WebSocket;
    let timer: number;
    let stableTimer: number;
    let snapshotSequence = 0;
    let connections = 0;
    let reconnectAttempts = 0;
    setMatchState("loading");
    fetch(API + "/api/matches")
      .then((r) => { if (!r.ok) throw new Error(); return r.json(); })
      .then((x: Match[]) => { const match = x.find((y) => y.id === "demo"); if (!match) throw new Error(); if (!active) return; snapshotSequence = match.currentSequence; setM(match); setCardInnings(match.currentInnings); setMatchState("ready"); connect(); })
      .catch(() => { if (active) setMatchState("error"); });
    setAuxError("");
    fetch(API + "/api/matches/demo/chat").then(r => r.ok ? r.json() : Promise.reject()).then(data => { if (active) {setMessages(current=>mergeMessages(data.messages,current));setMessagesReady(true);} }).catch(() => { if (active) setAuxError("Chat or leaderboard could not be loaded."); });
    fetch(API + "/api/matches/demo/leaderboard").then(r => r.ok ? r.json() : Promise.reject()).then(data => { if (active) setLeaders(data.leaderboard); }).catch(() => { if (active) setAuxError("Chat or leaderboard could not be loaded."); });
    const connect = () => {
      ws = new WebSocket(
        WS_BASE + "/ws?matchId=demo&since=" + cursor.current,
      );
      ws.onopen = () => {
        setOnline(true);
        stableTimer=window.setTimeout(()=>{reconnectAttempts=0;},15000);
        if (connections++ > 0) {
          fetch(API + "/api/matches").then(r=>r.ok?r.json():Promise.reject()).then((list:Match[])=>{
            const latest=list.find(item=>item.id==="demo");
            if(active && latest && latest.currentSequence>=cursor.current){snapshotSequence=Math.max(snapshotSequence,latest.currentSequence);setM(latest);}
          }).catch(()=>{});
          fetch(API + "/api/matches/demo/chat").then(r=>r.ok?r.json():Promise.reject()).then(data=>{if(active)setMessages(current=>mergeMessages(data.messages,current));}).catch(()=>{});
          fetch(API + "/api/matches/demo/leaderboard").then(r=>r.ok?r.json():Promise.reject()).then(data=>{if(active)setLeaders(data.leaderboard);}).catch(()=>{});
          refreshHistory(token).catch(()=>{});
        }
      };
      ws.onclose = () => {
        clearTimeout(stableTimer);
        setOnline(false);
        if (active && reconnectAttempts<10) timer = window.setTimeout(connect, reconnectDelay(reconnectAttempts++));
        else if(active) setNotice("Live connection is offline. Use Retry live to reconnect.");
      };
      ws.onmessage = (e) => {
        const x = JSON.parse(e.data);
        if (x.type === "chat") {
          setMessages(current => mergeMessages(current, [{id:x.id,displayName:x.name,text:x.text,createdAt:x.timestamp}]));
          return;
        }
        if (x.type === "leaderboard") {
          fetch(API + "/api/matches/demo/leaderboard").then(r => r.json()).then(data => setLeaders(data.leaderboard)).catch(() => {});
          refreshHistory(token).catch(() => {});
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
          if (x.seq > snapshotSequence) { if(connections===1 && (x.isWicket || x.runs===4 || x.runs===6))setCelebration({seq:x.seq,label:x.isWicket?"WICKET":x.runs===4?"FOUR":"SIX"}); setLiveVersion(x.seq); setM((old) =>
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
      clearTimeout(stableTimer);
      ws?.close();
    };
  }, [retry]);
  useEffect(()=>{if(!celebration)return;const timer=window.setTimeout(()=>setCelebration(null),1800);return()=>clearTimeout(timer);},[celebration]);
  const refreshHistory = async (credential: string) => {
    const requestId = ++historyRequest.current;
    if (!credential) { setHistory([]); return; }
    const response = await fetch(API + "/api/matches/demo/predictions", {headers:{Authorization:`Bearer ${credential}`}});
    if (requestId !== historyRequest.current) return;
    if (response.status === 401) { onExpired(); return; }
    if (!response.ok) throw new Error("Prediction history unavailable.");
    const data=await response.json();
    if (requestId === historyRequest.current) setHistory(data.predictions);
  };
  useEffect(() => { refreshHistory(token).catch(() => setNotice("Prediction history unavailable.")); }, [token]);
  const refreshInnings = async () => {
    const requestId = ++inningsRequest.current;
    setInningsError("");
    try {
      const response = await fetch(API + "/api/matches/demo/innings-summary");
      if (!response.ok) throw new Error();
      const result = await response.json(); if (requestId === inningsRequest.current) setInnings(result.innings);
    } catch { if (requestId === inningsRequest.current) setInningsError("Innings summary unavailable."); }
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
    setBusy(true);try { const over=Math.floor(m.legalBalls/6)+1; await request("/api/matches/demo/predictions",{innings:m.currentInnings,over,bucket});setNotice(`Prediction saved for over ${over+1}.`);void refreshHistory(token).catch(()=>{}); }
    catch(error){setNotice(error instanceof Error ? error.message : "Prediction failed.");}finally{setBusy(false);}
  };
  const sendChat = async () => {
    if(!chat.trim())return;
    setBusy(true); try {await request("/api/matches/demo/chat",{text:chat});setChat("");}
    catch(error){setNotice(error instanceof Error ? error.message : "Chat failed.");}finally{setBusy(false);}
  };
  const ask = async () => {
    if (!question.trim()) return;
    setBusy(true);try {const text=(await request("/api/matches/demo/ask",{question})).answer;return text as string;}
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
  return <DashboardView m={m} balls={balls} online={online} fan={fan} onLogout={onLogout} matchState={matchState} retry={()=>setRetry(n=>n+1)} auxError={auxError} notice={notice} dismissNotice={()=>setNotice("")} card={card} cardError={cardError} cardInnings={cardInnings} setCardInnings={(n)=>{if(n!==cardInnings){cardRequest.current++;setCard(null);setCardError("");setCardInnings(n);}}} cardTab={cardTab} setCardTab={setCardTab} refreshCard={()=>void refreshCard(cardInnings)} innings={innings} inningsError={inningsError} refreshInnings={()=>void refreshInnings()} leaders={leaders} history={history} refreshHistory={()=>void refreshHistory(token).catch(()=>setNotice("Prediction history unavailable."))} predict={predict} busy={busy} messages={messages} messagesReady={messagesReady} chat={chat} setChat={setChat} sendChat={sendChat} question={question} setQuestion={setQuestion} ask={ask} voice={voice} celebration={celebration} />;
}
