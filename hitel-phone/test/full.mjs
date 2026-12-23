import { chromium } from 'playwright-core';
import { readFileSync } from 'fs';
import { execSync } from 'child_process';
const url = readFileSync('/tmp/hstack/engine.log','utf8').match(/"url":"([^"]+)"/)[1];
const launch = () => chromium.launch({ executablePath: '/usr/bin/google-chrome', args: ['--use-fake-ui-for-media-stream','--use-fake-device-for-media-stream','--no-sandbox','--autoplay-policy=no-user-gesture-required'] });
const b = await launch();
let bad = 0; const ok = (n, v, x='') => { if (!v) bad++; console.log(v ? 'PASS' : 'FAIL', n, x); };
async function open(name) { const ctx = await b.newContext({ permissions: ['camera','microphone'], viewport: { width: 1100, height: 760 } }); const p = await ctx.newPage(); p.net=[]; p.on('response', r => { if (!r.fromServiceWorker()) p.net.push(r); }); p.on('pageerror', e => console.log(`[${name}] PAGEERROR`, e.message.slice(0,300))); p.on('console', m => { if (m.type()==='error') console.log(`[${name}]`, m.text().slice(0,160), m.location().url); }); await p.goto(url); return p; }
async function login(p, name) { await p.getByLabel('사용자 ID').fill(name, { timeout: 20000 }); await p.getByLabel('표시 이름').fill(name + '님'); await p.getByRole('button', { name: /대화방 입장하기/ }).click(); }
const lobby = (p) => p.getByRole('heading', { name: '공개 영상 대화방' }).waitFor({ timeout: 10000 });
const inroom = (p) => p.getByRole('button', { name: '마이크 끄기' }).waitFor({ timeout: 25000 });
const enter = async (p) => { await p.getByRole('button', { name: /시험방/ }).click({ timeout: 10000 }); await inroom(p); };
const media = (p, ms=2000) => p.evaluate(async (ms) => { const v=[...document.querySelectorAll('video')]; const f=v.map(x=>x.getVideoPlaybackQuality().totalVideoFrames); const ctx=new AudioContext(); const an=v.map(x=>{ try{const s=ctx.createMediaStreamSource(x.srcObject), a=ctx.createAnalyser(); s.connect(a); return a;}catch{return null} }); let peak=v.map(()=>0); const t=Date.now(); while(Date.now()-t<ms){ an.forEach((a,i)=>{ if(!a)return; const d=new Float32Array(a.fftSize); a.getFloatTimeDomainData(d); peak[i]=Math.max(peak[i],...d); }); await new Promise(r=>setTimeout(r,50)); } return v.map((x,i)=>({local:x.muted,fps:(x.getVideoPlaybackQuality().totalVideoFrames-f[i])/(ms/1000),w:x.videoWidth,audio:+peak[i].toFixed(2)})); }, ms);
const remotes = (m) => m.filter(x=>!x.local);
const good = (m, n) => remotes(m).length===n && remotes(m).every(x=>x.fps>8 && x.audio>0.01);
try {
  const a = await open('kim'); await login(a,'kim'); await lobby(a); ok('로그인', true);
  await a.getByRole('button', { name: /공개방 만들기/ }).click(); await a.getByLabel('방 이름').fill('시험방'); await a.getByRole('button', { name: /방을 만들고 입장/ }).click(); await inroom(a); ok('방 개설', true);
  const c = await open('lee'); await login(c,'kim'); await c.getByText('이미 다른 사람이 쓰고').waitFor({timeout:5000}); ok('남의 ID 로그인 차단', true);
  await login(c,'lee'); await lobby(c); await enter(c); await a.waitForTimeout(4000);
  let ma=await media(a), mc=await media(c); ok('양쪽 영상+음성', good(ma,1)&&good(mc,1), JSON.stringify([ma,mc]));
  await a.waitForTimeout(3000); ok('상대 이름 표시', await a.getByText('lee님').first().isVisible());
  await c.getByRole('button',{name:'마이크 끄기'}).click(); await a.waitForTimeout(1500); ma=await media(a); ok('마이크 끄기', remotes(ma)[0].audio<0.01, JSON.stringify(remotes(ma)));
  await c.getByRole('button',{name:'마이크 켜기'}).click(); await c.getByRole('button',{name:'카메라 끄기'}).click(); await a.waitForTimeout(1500); ma=await media(a); ok('카메라 끄기', remotes(ma)[0].fps<3 && remotes(ma)[0].audio>0.01, JSON.stringify(remotes(ma)));
  await c.getByRole('button',{name:'카메라 켜기'}).click(); await a.waitForTimeout(2500); ma=await media(a); ok('다시 켜기', good(ma,1), JSON.stringify(remotes(ma)));
  // 중계 서버 종료
  execSync('kill $(cat /tmp/hstack/relay.pid)'); await a.waitForTimeout(12000);
  ma=await media(a); mc=await media(c); ok('Railway 역할 서버를 꺼도 통화 유지', good(ma,1)&&good(mc,1));
  await c.getByRole('button',{name:/방 목록/}).click(); await lobby(c); await a.waitForTimeout(5500);
  ok('나가기', remotes(await media(a,300)).length===0); await enter(c); await a.waitForTimeout(3000); ma=await media(a); mc=await media(c); ok('중계 없이 재입장', good(ma,1)&&good(mc,1), JSON.stringify([ma,mc]));
  execSync('cd /home/claude/hitel-phone/relay && (PORT=3000 STUN_URLS=stun:127.0.0.1:3478 setsid node server.mjs >/tmp/hstack/relay.log 2>&1 & echo $! >/tmp/hstack/relay.pid)');
  await a.waitForTimeout(32000);
  const d = await open('park'); await login(d,'park'); await lobby(d); await enter(d); const e = await open('choi'); await login(e,'choi'); await lobby(e); await enter(e); await a.waitForTimeout(5000);
  const all = await Promise.all([a,c,d,e].map(p=>media(p,3000))); ok('4명 통화', all.every(m=>good(m,3)), JSON.stringify(all.map(m=>remotes(m).map(x=>[x.fps,x.w,x.audio]))));
  await a.screenshot({ path: '/tmp/four.png', fullPage: true });
  const f = await open('jung'); await login(f,'jung'); await lobby(f); await f.getByRole('button',{name:/시험방/}).click(); await f.getByRole('alert').waitFor({timeout:15000}); ok('정원 초과 차단', true, await f.getByRole('alert').innerText()); await f.close();
  // 새로고침한 사용자가 돌아오기
  await c.reload(); await lobby(c); await enter(c); await a.waitForTimeout(4000); mc=await media(c); ma=await media(a); ok('새로고침 후 재입장', good(mc,3)&&good(ma,3), JSON.stringify([remotes(ma),remotes(mc)].map(m=>m.map(x=>x.fps))));
  const bytes = async (p) => { let n=0; for (const r of p.net) { const s=await r.request().sizes().catch(()=>null); if(s&&r.url().startsWith('http://localhost:3000')) n+=s.responseBodySize+s.responseHeadersSize+s.requestBodySize+s.requestHeadersSize; } return n; };
  console.log('중계 서버 통과량(1명, 바이트)', await bytes(e), e.net.filter(r=>r.url().includes('localhost:3000')).map(r=>new URL(r.url()).pathname).join(' '));
  a.on('dialog', x=>x.accept()); await a.getByRole('button',{name:'대화방 종료'}).click(); await lobby(a); await lobby(c); await lobby(d); ok('방장이 방 종료하면 모두 나감', true);
  await a.waitForTimeout(4500); ok('목록에서 사라짐', await a.getByText('현재 공개된 방이 없습니다.').isVisible());
} catch (e) { bad++; console.log('FAIL', e.message.slice(0,500)); for (const [i,x] of b.contexts().entries()) await x.pages()[0]?.screenshot({ path: `/tmp/f${i}.png` }); }
await b.close(); console.log(bad ? `실패 ${bad}` : '모두 통과');
