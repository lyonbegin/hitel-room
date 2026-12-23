import { chromium } from 'playwright-core';
import { readFileSync } from 'fs';
import { execSync } from 'child_process';
const sh=(c)=>execSync(c,{stdio:'pipe'}).toString();
const url = readFileSync('/tmp/hnat/engine.log','utf8').match(/"url":"([^"]+)"/)[1];
const b = await chromium.launch({ executablePath: '/usr/bin/google-chrome', args: ['--use-fake-ui-for-media-stream','--use-fake-device-for-media-stream','--no-sandbox','--no-proxy-server','--unsafely-treat-insecure-origin-as-secure=http://203.0.113.1:3000'] });
const ps=[];
for (const n of ['kim','lee']) {
  const ctx = await b.newContext({ permissions: ['camera','microphone'] }); await ctx.addInitScript(()=>{ const O=RTCPeerConnection; window.pcs=[]; window.RTCPeerConnection=new Proxy(O,{construct(t,a){const p=new t(...a);window.pcs.push(p);return p;}}); });
  const p = await ctx.newPage(); ps.push(p); await p.goto(url); await p.getByLabel('사용자 ID').fill(n,{timeout:30000}); await p.getByLabel('표시 이름').fill(n); await p.getByRole('button',{name:/대화방 입장하기/}).click();
  if (n==='kim') { await p.getByRole('button',{name:/공개방 만들기/}).click(); await p.getByRole('button',{name:/방을 만들고 입장/}).click(); } else await p.getByRole('button',{name:/새 영상 대화방/}).click();
  await p.getByRole('button',{name:'마이크 끄기'}).waitFor({timeout:25000});
}
const snap=(p)=>p.evaluate(async()=>{const o={};for(const pc of pcs)for(const s of (await pc.getStats()).values()){ if(s.type==='outbound-rtp'&&s.kind==='video')o.out={sent:s.packetsSent,rtx:s.retransmittedPacketsSent,nack:s.nackCount,pli:s.pliCount,frames:s.framesEncoded,key:s.keyFramesEncoded,target:Math.round((s.targetBitrate||0)/1000),lim:s.qualityLimitationReason,h:s.frameHeight}; if(s.type==='inbound-rtp'&&s.kind==='video')o.in={recv:s.packetsReceived,lost:s.packetsLost,rtx:s.retransmittedPacketsReceived,nack:s.nackCount,pli:s.pliCount,frames:s.framesDecoded,drop:s.framesDropped,freeze:s.freezeCount}; } return o;});
const run=async(label,sec)=>{ const a=await Promise.all(ps.map(snap)); await ps[0].waitForTimeout(sec*1000); const c=await Promise.all(ps.map(snap)); console.log(label); c.forEach((x,i)=>{ const d={}; for(const k of ['out','in']){d[k]={};for(const f in (x[k]||{}))d[k][f]=typeof x[k][f]==='number'&&!['target','h'].includes(f)?x[k][f]-a[i][k][f]:x[k][f];} d.fps=(d.in.frames/sec).toFixed(1); console.log(' ',JSON.stringify(d)); }); };
await ps[0].waitForTimeout(5000); await run('정상',6);
for (const pr of (process.env.RATES||'0.05').split(',')) { sh(`nsenter --net=/run/netns/natp iptables -I FORWARD -m statistic --mode random --probability ${pr} -j DROP`); await run(`손실 ${pr*100}%`,12); sh('nsenter --net=/run/netns/natp iptables -D FORWARD 1'); }
await b.close();
