// Creates two synthetic fans and test records. Run only against an authorized development database.
import { randomUUID, randomBytes } from 'node:crypto';
const base = (process.env.API_URL || 'http://localhost:8080').replace(/\/$/, '');
const suffix = randomUUID();
const password = randomBytes(18).toString('base64url');
const request = async (path, { token, body } = {}) => {
  const response = await fetch(base + path, { method: body ? 'POST' : 'GET', headers: { ...(body ? { 'Content-Type': 'application/json' } : {}), ...(token ? { Authorization: `Bearer ${token}` } : {}) }, ...(body ? { body: JSON.stringify(body) } : {}) });
  return { status: response.status, data: await response.json().catch(() => ({})) };
};
const requireStatus = (label, actual, expected) => { if (actual !== expected) throw Error(`${label}: expected ${expected}, got ${actual}`); };
const fans = [];
for (let i = 0; i < 2; i++) {
  const email = `journey-${suffix}-${i}@example.test`;
  const signup = await request('/api/auth/signup', { body: { name: `Test Fan ${i+1}`, email, password } });
  requireStatus('signup', signup.status, 201);
  const login = await request('/api/auth/login', { body: { email, password } });
  requireStatus('login', login.status, 200); fans.push(login.data.token);
}
const anonymous = await request('/api/matches/demo/predictions'); requireStatus('anonymous history', anonymous.status, 401);
const match = (await request('/api/matches')).data.find(m => m.id === 'demo');
if (!match) throw Error('Demo match unavailable');
const wsBase = new URL(base); wsBase.protocol = wsBase.protocol === 'https:' ? 'wss:' : 'ws:';
const seen = [new Set(), new Set()];
const sockets = fans.map((_, i) => {
  const socket = new WebSocket(`${wsBase.origin}/ws?matchId=demo&since=${match.currentSequence}`);
  socket.addEventListener('message', e => { const x = JSON.parse(String(e.data)); if (x.type === 'chat') seen[i].add(x.id); });
  return socket;
});
try {
  await Promise.all(sockets.map(socket => new Promise((resolve, reject) => { socket.addEventListener('open', resolve, { once: true }); socket.addEventListener('error', () => reject(Error('Socket failed')), { once: true }); })));
  const chats = [];
  for (let i = 0; i < fans.length; i++) {
    const result = await request('/api/matches/demo/chat', { token: fans[i], body: { text: `Synthetic journey check ${suffix} fan ${i+1}` } });
    requireStatus('chat', result.status, 200); chats.push(result.data.id);
  }
  const deadline = Date.now() + 8000;
  while (Date.now() < deadline && !seen.every(set => chats.every(id => set.has(id)))) await new Promise(resolve => setTimeout(resolve, 100));
  if (!seen.every(set => chats.every(id => set.has(id)))) throw Error('Both clients did not receive both chat events');
  const ask = await request('/api/matches/demo/ask', { token: fans[0], body: { question: 'What is the score?' } });
  requireStatus('ask', ask.status, 200); if (typeof ask.data.answer !== 'string' || !ask.data.answer) throw Error('Ask returned no answer');
  let rateLimited = false;
  for (let i = 0; i < 6; i++) {
    const result = await request('/api/matches/demo/chat', { token: fans[0], body: { text: `Synthetic rate check ${i+1}` } });
    if (result.status === 429) { rateLimited = true; break; }
    requireStatus('rate check', result.status, 200);
  }
  if (!rateLimited) throw Error('Rate limit did not return 429');
  const freshMatch = (await request('/api/matches')).data.find(m => m.id === 'demo');
  const over = Math.floor(freshMatch.legalBalls / 6) + 1;
  let prediction = 'skipped: no future over';
  if (over < 20) {
    const body = { innings: freshMatch.currentInnings, over, bucket: '0-5' };
    const first = await request('/api/matches/demo/predictions', { token: fans[0], body });
    requireStatus('prediction', first.status, 200);
    const duplicate = await request('/api/matches/demo/predictions', { token: fans[0], body });
    if (duplicate.status < 400 || duplicate.status >= 500) throw Error(`Duplicate prediction status ${duplicate.status}`);
    const history = await request('/api/matches/demo/predictions', { token: fans[0] });
    requireStatus('history', history.status, 200);
    if (!history.data.predictions.some(p => p.id === first.data.id)) throw Error('Prediction missing from history');
    const other = await request('/api/matches/demo/predictions', { token: fans[1] });
    if (other.data.predictions.some(p => p.id === first.data.id)) throw Error('Prediction leaked across users');
    prediction = `accepted; duplicate rejected ${duplicate.status}; owner isolation verified`;
  }
  console.log(JSON.stringify({ signup: '2 successful', login: '2 successful', anonymousHistory: anonymous.status, chat: 'two synthetic messages received by both clients', rateLimit: 429, ask: 'nonempty response', prediction, records: 'two synthetic fans, chat messages and possibly a prediction retained in development database' }, null, 2));
} finally { sockets.forEach(socket => socket.close()); }
