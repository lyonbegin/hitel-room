import { chromium } from 'playwright-core';
import { readFileSync } from 'fs';
import { execSync } from 'child_process';
const url = readFileSync('/tmp/hnat/engine.log','utf8').match(/"url":"([^"]+)"/)[1];
const b = await chromium.launch({ executablePath: '/usr/bin/google-chrome', args: ['--use-fake-ui-for-media-stream','--use-fake-device-for-media-stream','--no-sandbox','--no-proxy-server','--unsafely-treat-insecure-origin-as-secure=http://203.0.113.1:3000','--user-data-dir=/tmp/hnat/ud'].slice(0,-1) });
const media = (p) => p.evaluate(async () => { const v=[...document.querySelectorAll('video')].filter(x=>!x.muted); const f=v.map(x=>x.getVideoPlaybackQuality().totalVideoFrames); await new Promise(r=>setTimeout(r,5000)); return v.map((x,i)=>Math.round((x.getVideoPlaybackQuality().totalVideoFrames-f[i])/5)); });
let step='';
try {
  const ps=[];
  for (const n of ['kim','lee']) {
    const ctx = await b.newContext({ permissions: ['camera','microphone'] }); const p = await ctx.newPage(); ps.push(p);
    step=n+' 접속'; const t=Date.now(); await p.goto(url); await Promise.race([p.getByLabel('사용자 ID').waitFor({ timeout: 40000 }), p.locator('#hitel-retry:visible').waitFor({timeout:40000}).then(async()=>{throw new Error(await p.locator('#hitel-title').innerText())})]);
    console.log(n, '화면 열림', Date.now()-t, 'ms');
    await p.getByLabel('사용자 ID').fill(n); await p.getByLabel('표시 이름').fill(n); await p.getByRole('button',{name:/대화방 입장하기/}).click();
    step=n+' 방';
    if (n==='kim') { await p.getByRole('button',{name:/공개방 만들기/}).click(); await p.getByRole('button',{name:/방을 만들고 입장/}).click(); } else await p.getByRole('button',{name:/새 영상 대화방/}).click();
    const t2=Date.now(); await p.getByRole('button',{name:'마이크 끄기'}).waitFor({timeout:25000}); console.log(n,'방 입장', Date.now()-t2,'ms');
  }
  await ps[0].waitForTimeout(3000);
  console.log('상대 영상 fps', JSON.stringify([await media(ps[0]), await media(ps[1])]));
  const sh=(c)=>execSync(c,{stdio:'pipe'}).toString();
  if (process.env.EXTRA) {
    step='손실'; sh('nsenter --net=/run/netns/natp iptables -I FORWARD -m statistic --mode random --probability 0.05 -j DROP'); await ps[0].waitForTimeout(8000); console.log('양방향 5% 손실 fps', JSON.stringify([await media(ps[0]), await media(ps[1])])); sh('nsenter --net=/run/netns/natp iptables -D FORWARD 1');
    step='끊김 복구'; sh('nsenter --net=/run/netns/natp iptables -I FORWARD -j DROP'); await ps[0].waitForTimeout(20000); console.log('20초 끊긴 동안 fps', JSON.stringify([await media(ps[0]), await media(ps[1])]));
    sh('nsenter --net=/run/netns/natp iptables -D FORWARD -j DROP'); const t=Date.now(); let ok=false; while(Date.now()-t<60000){ const m=[await media(ps[0]), await media(ps[1])]; if(m.every(x=>x.length===1&&x[0]>8)){ok=true;console.log('복구됨', JSON.stringify(m), Math.round((Date.now()-t)/1000)+'초 이내');break;} } if(!ok) console.log('복구 안 됨', await ps[0].locator('body').innerText().then(x=>x.slice(0,300)));
  }
} catch (e) { console.log('안 됨:', step, e.message.split('\n')[0]); }
await b.close();
