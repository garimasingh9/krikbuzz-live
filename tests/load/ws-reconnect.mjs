// Read-only replay probe: disconnect while deliveries are committed, then reconnect from the last sequence.
const base = (process.env.API_URL || 'http://localhost:8080').replace(/\/$/, '');
const matchId = process.env.MATCH_ID || 'demo';
const api = async path => { const r = await fetch(base + path); if (!r.ok) throw Error(`${path}: HTTP ${r.status}`); return r.json(); };
const initial = (await api('/api/matches')).find(m => m.id === matchId);
if (!initial || !Number.isSafeInteger(initial.currentSequence)) throw Error('Match sequence unavailable');
const origin = new URL(base); origin.protocol = origin.protocol === 'https:' ? 'wss:' : 'ws:';
const connect = since => new WebSocket(`${origin.origin}/ws?matchId=${encodeURIComponent(matchId)}&since=${since}`);
const open = socket => new Promise((resolve, reject) => { socket.addEventListener('open', resolve, { once: true }); socket.addEventListener('error', () => reject(Error('WebSocket failed')), { once: true }); });
const first = connect(initial.currentSequence); await open(first); first.close();
await new Promise(resolve => setTimeout(resolve, 8000));
const final = (await api('/api/matches')).find(m => m.id === matchId);
const history = await api(`/api/matches/${encodeURIComponent(matchId)}/balls?since=${initial.currentSequence}`);
const expected = history.balls.map(ball => ball.seq).filter(seq => seq <= final.currentSequence);
if (!expected.length) throw Error('No committed deliveries occurred while disconnected');
if (expected.length !== final.currentSequence - initial.currentSequence || expected.some((seq, i) => seq !== initial.currentSequence + i + 1)) throw Error('Committed range is not contiguous');
const received = []; let liveSequence = null; const second = connect(initial.currentSequence);
const complete = new Promise((resolve, reject) => {
  const timer = setTimeout(() => reject(Error('Replay timed out')), 10000);
  second.addEventListener('message', event => {
    const message = JSON.parse(String(event.data));
    if (message.type !== 'ball') return;
    if (message.seq <= final.currentSequence) received.push(message.seq);
    else if (liveSequence === null) liveSequence=message.seq;
    if (received.length >= expected.length && liveSequence !== null) { clearTimeout(timer); resolve(); }
  });
  second.addEventListener('error', () => { clearTimeout(timer); reject(Error('Replay connection failed')); }, { once: true });
});
try {
  await complete;
  if (received.length !== expected.length || received.some((seq, i) => seq !== expected[i])) throw Error('Replay sequence differs from committed history');
  if (liveSequence !== final.currentSequence + 1) throw Error('Replay-to-live transition is not contiguous');
  console.log(JSON.stringify({ fromExclusive: initial.currentSequence, throughInclusive: final.currentSequence, committed: expected.length, replayed: received.length, firstLiveSequence: liveSequence, missing: 0, duplicates: 0, outOfOrder: 0 }, null, 2));
} finally { second.close(); }
