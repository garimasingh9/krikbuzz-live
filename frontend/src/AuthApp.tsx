import React, { useCallback, useEffect, useRef, useState } from "react";
import { ArrowRight, CircleDot, Radio, ShieldCheck, Sparkles, Eye, EyeOff } from "lucide-react";
import { waitForServer } from "./features/serverAvailability";

export type Fan = { id: string; name: string; email: string; role: string };
type Session = { token: string; fan: Fan };
type DashboardProps = { token: string; fan: Fan; onLogout: () => void; onExpired: () => void };
const API = (import.meta.env.VITE_API_URL || "").replace(/\/$/, "");

function expiry(token: string): number {
  try {
    const part = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const value = JSON.parse(atob(part.padEnd(Math.ceil(part.length / 4) * 4, "="))).exp;
    return typeof value === "number" ? value * 1000 : 0;
  } catch { return 0; }
}
function readSession(): Session | null {
  try {
    const token = sessionStorage.getItem("kb-token") || "";
    const fan = JSON.parse(sessionStorage.getItem("kb-fan") || "null");
    if (expiry(token) > Date.now() && fan && typeof fan.name === "string") return { token, fan };
  } catch { /* Invalid stored session. */ }
  sessionStorage.removeItem("kb-token"); sessionStorage.removeItem("kb-fan");
  return null;
}

export function AuthApp({ Dashboard }: { Dashboard: React.ComponentType<DashboardProps> }) {
  const [path, setPath] = useState(window.location.pathname);
  const [session, setSession] = useState<Session | null>(readSession);
  const [verified, setVerified] = useState(false);
  const [checking, setChecking] = useState(false);
  const [verifyError, setVerifyError] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);
  const [celebration, setCelebration] = useState<"signup" | "login" | null>(null);
  const [name, setName] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [connecting, setConnecting] = useState(false);
  const [serverUnavailable, setServerUnavailable] = useState(false);
  const connection = useRef<AbortController | null>(null);
  const submitting = useRef(false);
  useEffect(()=>()=>connection.current?.abort(),[]);
  useEffect(()=>{connection.current?.abort();},[path]);

  const checkServer = async () => {
    connection.current?.abort();
    const controller=new AbortController(); connection.current=controller;
    setConnecting(true);setServerUnavailable(false);setError("");
    try {await waitForServer(API,controller.signal);return true;}
    catch(error) {if(!(error instanceof DOMException && error.name==="AbortError")){setServerUnavailable(true);setError("The match server is unavailable. It may be waking up; please try again.");}return false;}
    finally {if(connection.current===controller){connection.current=null;setConnecting(false);}}
  };

  const navigate = useCallback((next: string, replace = false) => {
    if (window.location.pathname !== next) window.history[replace ? "replaceState" : "pushState"]({}, "", next);
    setPath(next);
  }, []);
  const clearSession = useCallback((destination: string) => {
    sessionStorage.removeItem("kb-token"); sessionStorage.removeItem("kb-fan");
    setCelebration(null); setConfirmPassword(""); setSession(null); setVerified(false); setVerifyError(false); setPassword("");
    navigate(destination, true);
  }, [navigate]);
  const expired = useCallback(() => { clearSession("/login"); setError("Your session has expired. Please log in again."); }, [clearSession]);
  useEffect(() => { const pop = () => setPath(window.location.pathname); window.addEventListener("popstate", pop); return () => window.removeEventListener("popstate", pop); }, []);
  useEffect(() => {
    if (!session) return;
    let active = true;
    setVerified(false); setVerifyError(false); setChecking(true);
    fetch(API + "/api/matches/demo/predictions", { headers: { Authorization: `Bearer ${session.token}` } })
      .then(response => {
        if (!active) return;
        if (response.status === 401 || response.status === 403) { expired(); return; }
        if (!response.ok) throw new Error("Session check failed");
        setVerified(true);
      }).catch(() => { if (active) setVerifyError(true); })
      .finally(() => { if (active) setChecking(false); });
    const timer = window.setTimeout(expired, Math.max(0, Math.min(expiry(session.token) - Date.now(), 2147483647)));
    return () => { active = false; clearTimeout(timer); };
  }, [session, attempt, expired]);
  useEffect(() => {
    if (path === "/dashboard" && !session) navigate("/login", true);
    else if (session && verified && (path === "/login" || path === "/signup")) navigate("/dashboard", true);
  }, [path, session, verified, navigate]);

  useEffect(() => {
    if (!celebration || !verified) return;
    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
    const timer = window.setTimeout(() => setCelebration(null), reduced ? 250 : celebration === "signup" ? 3000 : 2000);
    return () => window.clearTimeout(timer);
  }, [celebration, verified]);
  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (submitting.current) return;
    if (path === "/signup" && (!confirmPassword || password !== confirmPassword)) { setError("Passwords do not match."); return; }
    submitting.current=true; setBusy(true); setError("");
    try {
      const signup = path === "/signup";
      if(!await checkServer())return;
      const post=new AbortController();const deadline=window.setTimeout(()=>post.abort(),15000);
      let response: Response;
      try {response = await fetch(API + `/api/auth/${signup ? "signup" : "login"}`, {
        method: "POST", headers: { "Content-Type": "application/json" }, signal:post.signal,
        body: JSON.stringify(signup ? { name, email, password } : { email, password }),
      });} finally {window.clearTimeout(deadline);}
      const data = await response.json().catch(() => ({}));
      if ([502,503,504].includes(response.status)) {setServerUnavailable(true);throw new Error("The match server is temporarily unavailable. If you signed up, try logging in before submitting again.");}
      if (!response.ok) throw new Error(data.error || `Unable to ${signup ? "sign up" : "log in"}.`);
      if (typeof data.token !== "string" || expiry(data.token) <= Date.now() || !data.user || typeof data.user.name !== "string") throw new Error("Invalid session received. Please try again.");
      sessionStorage.setItem("kb-token", data.token); sessionStorage.setItem("kb-fan", JSON.stringify(data.user));
      setCelebration(signup ? "signup" : "login"); setConfirmPassword(""); setPassword(""); setSession({ token: data.token, fan: data.user }); navigate("/dashboard", true);
    } catch (err) { if(err instanceof TypeError || (err instanceof DOMException && err.name==="AbortError")){setServerUnavailable(true);setError("Connection lost. If you signed up, try logging in before submitting again.");}else setError(err instanceof Error ? err.message : "Unable to connect. Please try again."); }
    finally { submitting.current=false;setBusy(false); }
  };
  const link = (event: React.MouseEvent<HTMLAnchorElement>, destination: string) => { if (!event.metaKey && !event.ctrlKey && !event.shiftKey && !event.altKey && event.button === 0) { event.preventDefault(); setError(""); navigate(destination); } };
  const brand = <a className="landing-brand" href="/" onClick={e => link(e, "/")}><Radio aria-hidden="true" /> Krikbuzz <span>LIVE</span></a>;

  if (path === "/dashboard") {
    if (!session) return <main><p role="status">Redirecting to login…</p></main>;
    if (!verified) return <main className="session-status"><div className="panel">{checking || !verifyError ? <p role="status">Checking your session…</p> : <div role="alert"><p>Could not verify your session. Check your connection and try again.</p><button onClick={() => setAttempt(n => n + 1)}>Retry</button> <button onClick={() => clearSession("/")}>Log out</button></div>}</div></main>;
    return <><Dashboard token={session.token} fan={session.fan} onLogout={() => clearSession("/")} onExpired={expired} />{celebration && <div className={`auth-celebration ${celebration}`} role="status" aria-live="polite"><div className="stadium-lights" aria-hidden="true"/><div className="celebration-particles" aria-hidden="true">✦ · ✧ · ✦ · ✧</div><div className="celebration-content"><div className="celebration-ball" aria-hidden="true"><span/></div><div className="celebration-brand"><Radio size={20} aria-hidden="true"/> Krikbuzz <small>LIVE</small></div><p className="celebration-kicker">{celebration === "signup" ? "YOU'RE OFFICIALLY IN" : "MATCH DAY IS CALLING"}</p><h1>{celebration === "signup" ? "Welcome to the arena" : "Welcome back"}, {session.fan.name.trim().split(/\s+/)[0]}!</h1><p>{celebration === "signup" ? "Your cricket journey starts now." : "Every ball has a story."}</p><p className="entering">Entering live match centre</p><div className="celebration-progress" aria-hidden="true"><span/></div><button type="button" className="skip-celebration" onClick={() => setCelebration(null)}>Skip animation</button></div></div>}</>;
  }
  if (path === "/login" || path === "/signup") {
    const signup = path === "/signup";
    return <main className="public-shell"><header className="public-nav">{brand}<a href="/" onClick={e => link(e, "/")}>Back to home</a></header><section className="auth-card" aria-labelledby="auth-title"><p className="eyebrow">YOUR CRICKET COMPANION</p><h1 id="auth-title">{signup ? "Join the action." : "Welcome back."}</h1><p className="auth-intro">{signup ? "Create your account and follow every moment." : "Log in to return to your match centre."}</p><form onSubmit={submit}>
      {signup && <label htmlFor="auth-name">Name<input id="auth-name" autoComplete="name" value={name} onChange={e => setName(e.target.value)} required maxLength={100} /></label>}
      <label htmlFor="auth-email">Email<input id="auth-email" type="email" autoComplete="email" value={email} onChange={e => setEmail(e.target.value)} required /></label>
      <label htmlFor="auth-password">Password</label><div className="password-control"><input id="auth-password" type={showPassword ? "text" : "password"} autoComplete={signup ? "new-password" : "current-password"} value={password} onChange={e => setPassword(e.target.value)} required minLength={8} /><button type="button" aria-label={showPassword ? "Hide password" : "Show password"} aria-pressed={showPassword} onClick={() => setShowPassword(!showPassword)}>{showPassword ? <EyeOff size={19}/> : <Eye size={19}/>}</button></div>
      {signup && <><label htmlFor="auth-confirm">Confirm Password</label><div className="password-control"><input id="auth-confirm" type={showConfirm ? "text" : "password"} autoComplete="new-password" value={confirmPassword} onChange={e => setConfirmPassword(e.target.value)} required aria-describedby="password-match" aria-invalid={!!confirmPassword && confirmPassword !== password}/><button type="button" aria-label={showConfirm ? "Hide confirm password" : "Show confirm password"} aria-pressed={showConfirm} onClick={() => setShowConfirm(!showConfirm)}>{showConfirm ? <EyeOff size={19}/> : <Eye size={19}/>}</button></div><p id="password-match" className={confirmPassword === password ? "match-ok" : "form-error"} aria-live="polite">{confirmPassword ? confirmPassword === password ? "✓ Passwords match" : "✕ Passwords do not match" : ""}</p></>}
      {connecting&&<div role="status"><p>Connecting to the match server...</p><p>The server may be waking up.</p><button type="button" onClick={()=>connection.current?.abort()}>Cancel</button></div>}
      {error && <p role="alert" className="form-error">{error}</p>}{serverUnavailable&&!connecting&&<button type="button" onClick={()=>void checkServer()}>Retry connection</button>}<button className="primary-action auth-submit" type="submit" disabled={busy || connecting || (signup && (!confirmPassword || password !== confirmPassword))}>{busy ? "Please wait…" : signup ? "Create account" : "Log in"}<ArrowRight aria-hidden="true" size={18}/></button>
    </form><p className="auth-switch">{signup ? "Already have an account? " : "New to Krikbuzz? "}<a href={signup ? "/login" : "/signup"} onClick={e => link(e, signup ? "/login" : "/signup")}>{signup ? "Log in" : "Get started"}</a></p></section></main>;
  }
  return <main className="public-shell"><header className="public-nav">{brand}<div className="nav-actions"><a href="/login" onClick={e => link(e, "/login")}>Login</a><a className="nav-cta" href="/signup" onClick={e => link(e, "/signup")}>Get Started</a></div></header><section className="welcome"><div className="welcome-copy"><p className="eyebrow"><span className="live-dot"/> THE GAME, CLOSER</p><h1>Every ball has<br/><em>a story.</em></h1><p>Stay close to the game with a match centre built for fans. Follow the action, make your calls and share the moment.</p><div className="welcome-actions"><a className="primary-action" href="/signup" onClick={e => link(e, "/signup")}>Get Started <ArrowRight aria-hidden="true" size={19}/></a><a className="secondary-action" href="/login" onClick={e => link(e, "/login")}>Login</a></div><div className="welcome-note"><ShieldCheck size={16} aria-hidden="true"/> Your match-day companion</div></div><div className="pitch-art" aria-hidden="true"><div className="pitch-ring ring-one"/><div className="pitch-ring ring-two"/><div className="pitch-line"/><div className="cricket-ball"><span/></div><div className="art-tag"><CircleDot size={16}/> FOR THE LOVE OF CRICKET</div><Sparkles className="art-spark" size={25}/></div></section><footer className="public-footer"><span>MADE FOR THE MOMENTS THAT MATTER</span><span>© Krikbuzz Live</span></footer></main>;
}
