// Creates one synthetic fan only if a second innings becomes available.
import { randomUUID, randomBytes } from 'node:crypto';
const base=(process.env.API_URL||'http://localhost:8080').replace(/\/$/,'');
let match; const deadline=Date.now()+240000;
while(Date.now()<deadline){
  const response=await fetch(base+'/api/matches'); if(!response.ok)throw Error(`Matches ${response.status}`);
  match=(await response.json()).find(m=>m.id==='demo'); if(match?.currentInnings===2)break;
  await new Promise(resolve=>setTimeout(resolve,5000));
}
if(match?.currentInnings!==2)throw Error('No second innings observed within four minutes');
const email=`innings-${randomUUID()}@example.test`, password=randomBytes(18).toString('base64url');
const signup=await fetch(base+'/api/auth/signup',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({name:'Innings Test Fan',email,password})});
if(signup.status!==201)throw Error(`Signup ${signup.status}`);
const auth=await signup.json();
const answer=await fetch(base+'/api/matches/demo/ask',{method:'POST',headers:{'Content-Type':'application/json',Authorization:`Bearer ${auth.token}`},body:JSON.stringify({question:'What is the current score?'})});
if(!answer.ok)throw Error(`Ask ${answer.status}`);
const data=await answer.json();
if(!data.answer.startsWith(match.teamB+' are '))throw Error('Answer did not name the second-innings batting team');
console.log(JSON.stringify({secondInnings:true,battingTeamCorrect:true,answer:data.answer,records:'One synthetic fan retained'},null,2));
