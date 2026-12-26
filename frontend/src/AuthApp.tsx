import React, { useCallback, useEffect, useState } from "react";
import { ArrowRight, CircleDot, Radio, ShieldCheck, Sparkles } from "lucide-react";

export type Fan = { id: string; name: string; email: string; role: string };
type Session = { token: string; fan: Fan };
type DashboardProps = { token: string; fan: Fan; onLogout: () => void; onExpired: () => void };
const API = (import.meta.env.VITE_API_URL || (import.meta.env.DEV ? "" : "http://localhost:8080")).replace(/\/$/, "");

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
  const [name, setName] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const navigate = useCallback((next: string, replace = false) => {
    if (window.location.pathname !== next) window.history[replace ? "replaceState" : "pushState"]({}, "", next);
    setPath(next);
  }, []);
  const clearSession = useCallback((destination: string) => {
    sessionStorage.removeItem("kb-token"); sessionStorage.removeItem("kb-fan");
    setSession(null); setVerified(false); setVerifyError(false); setPassword("");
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

  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); setBusy(true); setError("");
    try {
      const signup = path === "/signup";
      const response = await fetch(API + `/api/auth/${signup ? "signup" : "login"}`, {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify(signup ? { name, email, password } : { email, password }),
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(data.error || `Unable to ${signup ? "sign up" : "log in"}.`);
      if (typeof data.token !== "string" || expiry(data.token) <= Date.now() || !data.user || typeof data.user.name !== "string") throw new Error("Invalid session received. Please try again.");
      sessionStorage.setItem("kb-token", data.token); sessionStorage.setItem("kb-fan", JSON.stringify(data.user));
      setPassword(""); setSession({ token: data.token, fan: data.user }); navigate("/dashboard", true);
    } catch (err) { setError(err instanceof Error ? err.message : "Unable to connect. Please try again."); }
    finally { setBusy(false); }
  };
  const link = (event: React.MouseEvent<HTMLAnchorElement>, destination: string) => { if (!event.metaKey && !event.ctrlKey && !event.shiftKey && !event.altKey && event.button === 0) { event.preventDefault(); setError(""); navigate(destination); } };
  const brand = <a className="landing-brand" href="/" onClick={e => link(e, "/")}><Radio aria-hidden="true" /> Krikbuzz <span>LIVE</span></a>;

  if (path === "/dashboard") {
    if (!session) return <main><p role="status">Redirecting to login…</p></main>;
    if (!verified) return <main className="session-status"><div className="panel">{checking || !verifyError ? <p role="status">Checking your session…</p> : <div role="alert"><p>Could not verify your session. Check your connection and try again.</p><button onClick={() => setAttempt(n => n + 1)}>Retry</button> <button onClick={() => clearSession("/")}>Log out</button></div>}</div></main>;
    return <Dashboard token={session.token} fan={session.fan} onLogout={() => clearSession("/")} onExpired={expired} />;
  }
  if (path === "/login" || path === "/signup") {
    const signup = path === "/signup";
    return <main className="public-shell"><header className="public-nav">{brand}<a href="/" onClick={e => link(e, "/")}>Back to home</a></header><section className="auth-card" aria-labelledby="auth-title"><p className="eyebrow">YOUR CRICKET COMPANION</p><h1 id="auth-title">{signup ? "Join the action." : "Welcome back."}</h1><p className="auth-intro">{signup ? "Create your account and follow every moment." : "Log in to return to your match centre."}</p><form onSubmit={submit}>
      {signup && <label htmlFor="auth-name">Name<input id="auth-name" autoComplete="name" value={name} onChange={e => setName(e.target.value)} required maxLength={100} /></label>}
      <label htmlFor="auth-email">Email<input id="auth-email" type="email" autoComplete="email" value={email} onChange={e => setEmail(e.target.value)} required /></label>
      <label htmlFor="auth-password">Password<input id="auth-password" type="password" autoComplete={signup ? "new-password" : "current-password"} value={password} onChange={e => setPassword(e.target.value)} required minLength={8} /></label>
      {error && <p role="alert" className="form-error">{error}</p>}<button className="primary-action auth-submit" type="submit" disabled={busy}>{busy ? "Please wait…" : signup ? "Create account" : "Log in"}<ArrowRight aria-hidden="true" size={18}/></button>
    </form><p className="auth-switch">{signup ? "Already have an account? " : "New to Krikbuzz? "}<a href={signup ? "/login" : "/signup"} onClick={e => link(e, signup ? "/login" : "/signup")}>{signup ? "Log in" : "Get started"}</a></p></section></main>;
  }
  return <main className="public-shell"><header className="public-nav">{brand}<div className="nav-actions"><a href="/login" onClick={e => link(e, "/login")}>Login</a><a className="nav-cta" href="/signup" onClick={e => link(e, "/signup")}>Get Started</a></div></header><section className="welcome"><div className="welcome-copy"><p className="eyebrow"><span className="live-dot"/> THE GAME, CLOSER</p><h1>Every ball has<br/><em>a story.</em></h1><p>Stay close to the game with a match centre built for fans. Follow the action, make your calls and share the moment.</p><div className="welcome-actions"><a className="primary-action" href="/signup" onClick={e => link(e, "/signup")}>Get Started <ArrowRight aria-hidden="true" size={19}/></a><a className="secondary-action" href="/login" onClick={e => link(e, "/login")}>Login</a></div><div className="welcome-note"><ShieldCheck size={16} aria-hidden="true"/> Your match-day companion</div></div><div className="pitch-art" aria-hidden="true"><div className="pitch-ring ring-one"/><div className="pitch-ring ring-two"/><div className="pitch-line"/><div className="cricket-ball"><span/></div><div className="art-tag"><CircleDot size={16}/> FOR THE LOVE OF CRICKET</div><Sparkles className="art-spark" size={25}/></div></section><footer className="public-footer"><span>MADE FOR THE MOMENTS THAT MATTER</span><span>© Krikbuzz Live</span></footer></main>;
}
