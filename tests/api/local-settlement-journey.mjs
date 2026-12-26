// Creates one synthetic fan and prediction; the records remain in the development database.
import { randomUUID, randomBytes } from 'node:crypto';
const base = (process.env.API_URL || 'http://localhost:8080').replace(/\/$/, '');
const request = async (path, token, body) => {
  const response = await fetch(base + path, { method: body ? 'POST' : 'GET', headers: { ...(body ? {'Content-Type':'application/json'} : {}), ...(token ? {Authorization:`Bearer ${token}`} : {}) }, ...(body ? {body:JSON.stringify(body)} : {}) });
  return {status:response.status, data:await response.json().catch(() => ({}))};
};
const suffix = randomUUID(), password = randomBytes(18).toString('base64url');
const signup = await request('/api/auth/signup', null, {name:'Settlement Test Fan',email:`settlement-${suffix}@example.test`,password});
if (signup.status !== 201) throw Error(`Signup returned ${signup.status}`);
const token = signup.data.token;
let match = (await request('/api/matches')).data.find(m => m.id === 'demo');
let over = Math.floor(match.legalBalls / 6) + 1;
if (over >= 20) { console.log('No future over available; created synthetic fan but no prediction.'); process.exit(2); }
const socketUrl = new URL(base); socketUrl.protocol = socketUrl.protocol === 'https:' ? 'wss:' : 'ws:';
const socket = new WebSocket(`${socketUrl.origin}/ws?matchId=demo&since=${match.currentSequence}`);
let leaderboardEvents = 0;
socket.addEventListener('message', event => { const data = JSON.parse(String(event.data)); if (data.type === 'leaderboard') leaderboardEvents++; });
await new Promise((resolve,reject) => { socket.addEventListener('open',resolve,{once:true}); socket.addEventListener('error',()=>reject(Error('Socket failed')),{once:true}); });
try {
  const created = await request('/api/matches/demo/predictions',token,{innings:match.currentInnings,over,bucket:'0-5'});
  if(created.status !== 200) throw Error(`Prediction returned ${created.status}`);
  console.log(`Synthetic prediction ${created.data.id} recorded; waiting up to 100 seconds for settlement.`);
  let settled; const deadline=Date.now()+100000;
  while(Date.now()<deadline) {
    await new Promise(resolve=>setTimeout(resolve,2500));
    const history=await request('/api/matches/demo/predictions',token);
    settled=history.data.predictions?.find(p=>p.id===created.data.id);
    if(settled?.status==='SETTLED') break;
  }
  if(settled?.status!=='SETTLED') throw Error('Prediction did not settle within 100 seconds');
  const end=Date.now()+5000; while(!leaderboardEvents && Date.now()<end) await new Promise(resolve=>setTimeout(resolve,100));
  const ranks=await request('/api/matches/demo/leaderboard');
  const row=ranks.data.leaderboard?.find(r=>r.userId===signup.data.user.id);
  if(!row || row.totalPoints!==settled.points) throw Error('Leaderboard does not match settled prediction');
  if(!leaderboardEvents) throw Error('No leaderboard event observed');
  console.log(JSON.stringify({settled:true,actualRuns:settled.actualRuns,points:settled.points,leaderboardEventObserved:true,leaderboardMatches:true,records:'Synthetic fan and prediction retained'},null,2));
} finally {socket.close();}
