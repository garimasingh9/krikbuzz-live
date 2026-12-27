// @vitest-environment jsdom
import React, { act } from "react";
import { createRoot, type Root } from "react-dom/client";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { AuthApp } from "./AuthApp";
import { Dashboard } from "./Dashboard";

const fan = { id: "fan-1", name: "Test Fan", email: "fan@example.test", role: "fan" };
const token = (expiry: number) => `x.${btoa(JSON.stringify({ exp: expiry })).replace(/=/g, "")}.x`;
const validToken = () => token(Math.floor(Date.now() / 1000) + 3600);
let root: Root;
let container: HTMLDivElement;
let sockets: FakeSocket[];
let calls: string[];
let rejectSession: boolean;
let failSession: boolean;
let authMode: string;
let authStatus: number;

class FakeSocket {
  onopen: (() => void) | null = null;
  onclose: (() => void) | null = null;
  onmessage: ((event: MessageEvent) => void) | null = null;
  closed = false;
  constructor() { sockets.push(this); }
  close() { this.closed = true; this.onclose?.(); }
}
const response = (body: unknown, status = 200) => ({ ok: status >= 200 && status < 300, status, json: async () => body });
async function settle() { await act(async () => { await new Promise(resolve => setTimeout(resolve, 0)); }); }
async function mount() { await act(async () => { root.render(<AuthApp Dashboard={Dashboard} />); }); await settle(); }
async function click(text: string) {
  const element = [...container.querySelectorAll("a,button")].find(item => item.textContent?.trim().includes(text)) as HTMLElement;
  expect(element, text).toBeTruthy();
  await act(async () => { element.click(); }); await settle();
}
function setInput(id: string, value: string) {
  const input = container.querySelector(`#${id}`) as HTMLInputElement;
  expect(input).toBeTruthy();
  Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, "value")!.set!.call(input, value);
  input.dispatchEvent(new Event("input", { bubbles: true }));
}
async function submitAuth(signup = false) {
  await act(async () => {
    if (signup) setInput("auth-name", "Test Fan");
    setInput("auth-email", "fan@example.test"); setInput("auth-password", "password123");
    if (signup) setInput("auth-confirm", "password123");
  });
  await act(async () => { container.querySelector("form")!.dispatchEvent(new Event("submit", { bubbles: true, cancelable: true })); });
  await settle();
}

beforeEach(() => {
  (globalThis as typeof globalThis & { IS_REACT_ACT_ENVIRONMENT: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
  sessionStorage.clear(); history.replaceState({}, "", "/"); sockets = []; calls = []; rejectSession = false; failSession = false; authMode = ""; authStatus=200;
  vi.stubGlobal("WebSocket", FakeSocket);
  vi.stubGlobal("fetch", vi.fn(async (input: string, init?: RequestInit) => {
    calls.push(input);
    if (input.endsWith("/api/health")) return response({status:"ok"});
    if (input.includes("/api/auth/")) { authMode = input.endsWith("signup") ? "signup" : "login"; return authStatus===200?response({ token: validToken(), user: fan }):response({error:"Invalid credentials"},authStatus); }
    if (input.endsWith("/predictions")) { if (failSession) throw new Error("Offline"); return rejectSession ? response({}, 401) : response({ predictions: [] }); }
    if (input.endsWith("/api/matches")) return response([{ id: "demo", teamA: "Hawks", teamB: "Meteors", totalRuns: 42, wickets: 1, legalBalls: 30, status: "LIVE", currentInnings: 1, currentSequence: 0 }]);
    if (input.endsWith("/chat")) return response({ messages: [] });
    if (input.endsWith("/leaderboard")) return response({ leaderboard: [] });
    if (input.endsWith("/innings-summary")) return response({ innings: [] });
    if (input.includes("/scorecard?")) return response({ unattributedDeliveries: 2, currentStriker: "Arin Shah", nonStriker: "Kabir Sen", currentBowler: "Omar Qureshi", batting: [{name:"Arin Shah",runs:4,balls:2,fours:1,sixes:0,strikeRate:200,dismissed:false}], bowling: [{name:"Omar Qureshi",overs:"0.2",runs:4,wickets:0,economy:12}] });
    throw new Error(`Unexpected request ${input} ${init?.method}`);
  }));
  container = document.createElement("div"); document.body.appendChild(container); root = createRoot(container);
});
afterEach(async () => { await act(async () => root.unmount()); container.remove(); vi.unstubAllGlobals(); });

describe("public and protected authentication flow", () => {
  it("does not replay an ambiguous authentication request and preserves inputs",async()=>{
    history.replaceState({},"","/login");authStatus=503;await mount();await submitAuth();
    expect(container.textContent).toContain("temporarily unavailable");
    expect((container.querySelector("#auth-email") as HTMLInputElement).value).toBe("fan@example.test");
    expect((container.querySelector("#auth-password") as HTMLInputElement).value).toBe("password123");
    expect(calls.filter(x=>x.endsWith("/api/auth/login"))).toHaveLength(1);
    await click("Retry connection");
    expect(calls.filter(x=>x.endsWith("/api/auth/login"))).toHaveLength(1);
  });
  it("shows invalid credentials separately from an unavailable server",async()=>{
    history.replaceState({},"","/login");authStatus=401;await mount();await submitAuth();
    expect(container.textContent).toContain("Invalid credentials");expect(container.textContent).not.toContain("Retry connection");
  });
  it("shows a public landing page without fetching match data or connecting a socket", async () => {
    await mount();
    expect(container.textContent).toContain("Every ball has");
    expect(container.textContent).not.toContain("Leaderboard");
    expect(calls).toEqual([]); expect(sockets).toHaveLength(0);
  });
  it.each(["/login", "/signup"])("keeps match data and sockets off the public %s route", async path => {
    history.replaceState({}, "", path); await mount();
    expect(container.textContent).not.toContain("Leaderboard");
    expect(container.textContent).not.toContain("Ball by ball");
    expect(calls).toEqual([]); expect(sockets).toHaveLength(0);
  });
  it.each([false, true])("authenticates through the %s signup path and closes the socket on logout", async signup => {
    await mount(); await click(signup ? "Get Started" : "Login"); await submitAuth(signup);
    expect(authMode).toBe(signup ? "signup" : "login");
    expect(location.pathname).toBe("/dashboard"); expect(container.textContent).toContain("Test Fan");
    expect(container.textContent).toContain(signup ? "Welcome to the arena, Test!" : "Welcome back, Test!");
    await click("Skip animation");
    expect(container.textContent).toContain("42/1"); expect(sockets).toHaveLength(1);
    await click("Log out"); expect(location.pathname).toBe("/"); expect(sockets[0].closed).toBe(true);
    expect(sessionStorage.getItem("kb-token")).toBeNull(); expect(container.textContent).not.toContain("Leaderboard");
  });
  it("validates confirmation and keeps it out of the signup request", async () => {
    history.replaceState({}, "", "/signup"); await mount();
    await act(async () => { setInput("auth-name", "Test Fan"); setInput("auth-email", "fan@example.test"); setInput("auth-password", "password123"); setInput("auth-confirm", "wrong"); });
    expect(container.textContent).toContain("Passwords do not match");
    await act(async () => { container.querySelector("form")!.dispatchEvent(new Event("submit", { bubbles:true, cancelable:true })); });
    expect(calls).toEqual([]);
    await act(async () => { (container.querySelector('[aria-label="Show confirm password"]') as HTMLButtonElement).click(); });
    expect((container.querySelector("#auth-confirm") as HTMLInputElement).type).toBe("text");
    expect((container.querySelector("#auth-password") as HTMLInputElement).type).toBe("password");
    await act(async () => { setInput("auth-confirm", "password123"); });
    expect(container.textContent).toContain("Passwords match");
    await act(async () => { container.querySelector("form")!.dispatchEvent(new Event("submit", { bubbles:true, cancelable:true })); }); await settle();
    const authCall = vi.mocked(fetch).mock.calls.find(([url]) => String(url).endsWith("/signup"));
    expect(JSON.parse(String(authCall?.[1]?.body))).toEqual({name:"Test Fan",email:"fan@example.test",password:"password123"});
  });
  it("redirects direct dashboard access to login without a session", async () => {
    history.replaceState({}, "", "/dashboard"); await mount();
    expect(location.pathname).toBe("/login"); expect(container.textContent).toContain("Welcome back");
    expect(sockets).toHaveLength(0); expect(calls).toEqual([]);
  });
  it("restores a valid session on refresh after server validation", async () => {
    sessionStorage.setItem("kb-token", validToken()); sessionStorage.setItem("kb-fan", JSON.stringify(fan));
    history.replaceState({}, "", "/dashboard"); await mount();
    expect(calls[0]).toContain("/predictions"); expect(container.textContent).toContain("42/1"); expect(sockets).toHaveLength(1);
  });
  it("shows recorded batting and bowling data and discloses missing historical attribution", async () => {
    sessionStorage.setItem("kb-token", validToken()); sessionStorage.setItem("kb-fan", JSON.stringify(fan));
    history.replaceState({}, "", "/dashboard"); await mount();
    await click("Scorecard");
    expect(container.textContent).toContain("Arin Shah"); expect(container.textContent).toContain("2 earlier deliveries");
    await click("Bowling"); expect(container.textContent).toContain("Omar Qureshi"); expect(container.textContent).toContain("12.00");
    await click("Innings 2"); expect(calls.some(path => path.endsWith("/scorecard?innings=2"))).toBe(true);
    await click("Live Match"); await click("Scorecard"); expect(container.querySelector('button[aria-pressed="true"]')?.textContent).toContain("Scorecard");
    expect(sockets).toHaveLength(1); expect(sockets[0].closed).toBe(false);
  });
  it("rejects expired and server-rejected sessions before connecting", async () => {
    sessionStorage.setItem("kb-token", token(Math.floor(Date.now()/1000)-1)); sessionStorage.setItem("kb-fan", JSON.stringify(fan));
    history.replaceState({}, "", "/dashboard"); await mount();
    expect(location.pathname).toBe("/login"); expect(sockets).toHaveLength(0); expect(calls).toEqual([]);
    await act(async () => root.unmount()); root = createRoot(container);
    sessionStorage.setItem("kb-token", validToken()); sessionStorage.setItem("kb-fan", JSON.stringify(fan)); rejectSession = true;
    history.replaceState({}, "", "/dashboard"); await mount();
    expect(location.pathname).toBe("/login"); expect(container.textContent).toContain("session has expired"); expect(sockets).toHaveLength(0);
  });
  it("offers retry when session verification is offline without opening the dashboard", async () => {
    sessionStorage.setItem("kb-token", validToken()); sessionStorage.setItem("kb-fan", JSON.stringify(fan));
    failSession = true; history.replaceState({}, "", "/dashboard"); await mount();
    expect(container.textContent).toContain("Could not verify your session"); expect(sockets).toHaveLength(0);
    failSession = false; await click("Retry");
    expect(container.textContent).toContain("42/1"); expect(sockets).toHaveLength(1);
  });
});
