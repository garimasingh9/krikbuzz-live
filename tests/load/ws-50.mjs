// Read-only single-instance load probe. Requires Node 22+ and a running match.
import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';
const base = (process.env.API_URL || 'http://localhost:8080').replace(/\/$/, '');
const matchId = process.env.MATCH_ID || 'demo';
const clients = 50;
const durationMs = 120_000;
const matches = await fetch(`${base}/api/matches`).then(r => { if (!r.ok) throw Error(`Match API: ${r.status}`); return r.json(); });
const match = matches.find(m => m.id === matchId);
if (!match || !Number.isSafeInteger(match.currentSequence)) throw Error('Match or sequence unavailable');
const startSeq = match.currentSequence;
const wsBase = new URL(base); wsBase.protocol = wsBase.protocol === 'https:' ? 'wss:' : 'ws:';
const sockets = []; const stats = []; const latency = [];
let opened = 0, failed = 0, measuring = false, finishing = false;
let resolveOpen, rejectOpen;
const allOpen = new Promise((resolve, reject) => { resolveOpen = resolve; rejectOpen = reject; });
const openTimeout = setTimeout(() => rejectOpen(Error(`Only ${opened}/${clients} clients connected within 30 seconds`)), 30_000);
try {
  for (let i = 0; i < clients; i++) {
    const data = { last: startSeq, count: 0, gaps: 0, duplicates: 0, outOfOrder: 0, closed: false, received: new Set() };
    stats.push(data);
    const socket = new WebSocket(`${wsBase.origin}/ws?matchId=${encodeURIComponent(matchId)}&since=${startSeq}`);
    sockets.push(socket);
    socket.addEventListener('open', () => { opened++; if (opened === clients) resolveOpen(); });
    socket.addEventListener('error', () => { failed++; if (!measuring) rejectOpen(Error('WebSocket connection failed')); });
    socket.addEventListener('close', () => { data.closed = true; if (!finishing && !measuring) rejectOpen(Error('WebSocket closed during connection')); });
    socket.addEventListener('message', ({ data: raw }) => {
      let event; try { event = JSON.parse(String(raw)); } catch { failed++; return; }
      if (event.type !== 'ball') return;
      if (!Number.isSafeInteger(event.seq)) { failed++; return; }
      data.received.add(event.seq);
      if (event.seq === data.last) data.duplicates++;
      else if (event.seq < data.last) data.outOfOrder++;
      else { if (event.seq > data.last + 1) data.gaps += event.seq - data.last - 1; data.last = event.seq; data.count++; }
      const sentAt = Date.parse(event.timestamp);
      if (Number.isFinite(sentAt)) latency.push(Date.now() - sentAt);
    });
  }
  await allOpen; clearTimeout(openTimeout); measuring = true;
  console.log(`Connected ${opened} clients at sequence ${startSeq}; observing for 120 seconds.`);
  const reconnect = new Promise(resolve => setTimeout(resolve, 30_000)).then(() => new Promise((resolve, reject) => {
    const child = spawn(process.execPath, [fileURLToPath(new URL('./ws-reconnect.mjs', import.meta.url))], { env: process.env, stdio: ['ignore','pipe','pipe'] });
    let output='', errors=''; child.stdout.on('data', chunk => output+=chunk); child.stderr.on('data', chunk => errors+=chunk);
    child.on('error', reject); child.on('close', code => code===0 ? resolve(JSON.parse(output)) : reject(Error(`Reconnect probe failed: ${errors}`)));
  })).then(value => ({value}), error => ({error}));
  await new Promise(resolve => setTimeout(resolve, durationMs));
  const reconnectOutcome = await reconnect; if (reconnectOutcome.error) throw reconnectOutcome.error;
  const reconnectResult = reconnectOutcome.value;
  const endMatches = await fetch(`${base}/api/matches`).then(r => { if (!r.ok) throw Error(`Final match API: ${r.status}`); return r.json(); });
  const endSeq = endMatches.find(m => m.id === matchId)?.currentSequence;
  if (!Number.isSafeInteger(endSeq) || endSeq < startSeq) throw Error('Invalid final committed sequence');
  const history = await fetch(`${base}/api/matches/${encodeURIComponent(matchId)}/balls?since=${startSeq}`).then(r => { if (!r.ok) throw Error(`History API: ${r.status}`); return r.json(); });
  const committed = history.balls.map(b => b.seq).filter(seq => seq <= endSeq);
  const expected = endSeq - startSeq;
  if (committed.length !== expected || committed.some((seq, i) => seq !== startSeq + i + 1)) throw Error('Committed sequence range is incomplete or unordered');
  // Allow committed events at the measurement boundary to drain before checking completeness.
  await new Promise(resolve => setTimeout(resolve, 3000));
  finishing = true;
  latency.sort((a,b) => a-b);
  const percentile = p => latency.length ? latency[Math.min(latency.length - 1, Math.ceil(latency.length * p) - 1)] : null;
  const missing = stats.reduce((total, s) => total + committed.filter(seq => !s.received.has(seq)).length, 0);
  const result = { durationSeconds: 120, clients, opened, startSeq, endSeq, independentlyReadCommittedEvents: committed.length, missing, reconnectWhile50Connected: reconnectResult, deliveries: stats.reduce((n,s) => n+s.count,0), gaps: stats.reduce((n,s) => n+s.gaps,0), duplicates: stats.reduce((n,s) => n+s.duplicates,0), outOfOrder: stats.reduce((n,s) => n+s.outOfOrder,0), closedBeforeFinish: stats.filter(s => s.closed).length, errors: failed, lastSequenceMin: Math.min(...stats.map(s => s.last)), lastSequenceMax: Math.max(...stats.map(s => s.last)), eventTimestampToReceiptMs: { samples: latency.length, p50: percentile(.5), p95: percentile(.95), p99: percentile(.99), max: latency.at(-1) ?? null } };
  console.log(JSON.stringify(result, null, 2));
  console.log('Latency is from the event timestamp, not database commit. Reconnect is measured by one additional client.');
  if (missing || result.gaps || result.duplicates || result.outOfOrder || result.closedBeforeFinish || failed || !result.deliveries || !committed.length) process.exitCode = 1;
} finally { clearTimeout(openTimeout); finishing = true; for (const socket of sockets) socket.close(); }
