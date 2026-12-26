// Best-effort history scan; only categories, object locations and counts are printed.
import { execFileSync } from 'node:child_process';
const run=(...args)=>execFileSync('git',args,{encoding:'utf8',maxBuffer:64*1024*1024});
const entries=run('rev-list','--all','--objects').trim().split('\n').filter(Boolean).map(line=>{const space=line.indexOf(' ');return {oid:space<0?line:line.slice(0,space),path:space<0?'[commit/tree]':line.slice(space+1)}});
const rules=[
  ['Google API key',/AIza[0-9A-Za-z_-]{35}/g],
  ['GitHub token',/\b(?:gh[pousr]_[A-Za-z0-9_]{30,}|github_pat_[A-Za-z0-9_]{50,})\b/g],
  ['OpenAI-style key',/\bsk-(?:proj-)?[A-Za-z0-9_-]{30,}\b/g],
  ['AWS access key',/\b(?:AKIA|ASIA)[A-Z0-9]{16}\b/g],
  ['private key',/-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----/g],
  ['JWT token',/\beyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}\b/g],
  ['credential assignment',/(?:api[_-]?key|jwt[_-]?secret|password|secret[_-]?key)\s*[:=]\s*["']?([^\s"'`,;{}$<>]{12,})/gi],
];
const ignore=/^(?:none|null|false|true|localhost|postgres|local-test-only|change-me|replace[-_]|development[-_]|your[-_]|example|test[-_]|dummy|sample|placeholder|\*{3,}|\[)/i;
const findings=new Map();let blobs=0, commits=0, unreadable=0;
for(const {oid,path} of entries){
  let type;try{type=run('cat-file','-t',oid).trim()}catch{unreadable++;continue;}
  if(type!=='blob'&&type!=='commit')continue;
  if(type==='blob')blobs++;else commits++;
  let body;try{body=run('cat-file','-p',oid)}catch{unreadable++;continue;}
  for(const [category,pattern] of rules){pattern.lastIndex=0;for(const match of body.matchAll(pattern)){
    if(category==='credential assignment') {const value=match[1];if(ignore.test(value)||value.includes('${')||value.includes('(')||value.includes('/')||value.includes('"')||value.includes("'"))continue;}
    const key=`${category}\t${path}`;findings.set(key,(findings.get(key)||0)+1);
  }}
}
console.log(`Reachable history: ${commits} commits, ${blobs} blobs; unreadable objects: ${unreadable}.`);
for(const [key,count] of findings)console.log(`${key}\t${count} match(es)`);
console.log(`Candidate category/location pairs: ${findings.size}. Values were not printed.`);
if(unreadable)process.exitCode=2;
