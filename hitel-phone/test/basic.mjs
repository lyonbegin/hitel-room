import { chromium } from 'playwright-core';
import { readFileSync } from 'fs';
const url = readFileSync('/tmp/hstack/engine.log','utf8').match(/"url":"([^"]+)"/)[1];
console.log(url);
const b = await chromium.launch({ executablePath: '/usr/bin/google-chrome', args: ['--use-fake-ui-for-media-stream','--use-fake-device-for-media-stream','--no-sandbox','--autoplay-policy=no-user-gesture-required'] });
export async function user(name) {
  const ctx = await b.newContext({ permissions: ['camera','microphone'], viewport: { width: 1100, height: 760 } });
  const p = await ctx.newPage(); p.reqs = [];
  p.on('console', m => { if (['error','warning'].includes(m.type())) console.log(`[${name}]`, m.text().slice(0,220)); });
  p.on('pageerror', e => console.log(`[${name}] PAGEERROR`, e.message.slice(0,300)));
  await p.goto(url);
  await p.getByLabel('사용자 ID').fill(name, { timeout: 20000 });
  await p.getByLabel('표시 이름').fill(name + '님');
  await p.getByRole('button', { name: /대화방 입장하기/ }).click();
  await p.getByRole('heading', { name: '공개 영상 대화방' }).waitFor({ timeout: 10000 });
  return p;
}
export const media = (p) => p.evaluate(async () => { const v=[...document.querySelectorAll('video')]; const f=v.map(x=>x.getVideoPlaybackQuality().totalVideoFrames); await new Promise(r=>setTimeout(r,2000)); return v.map((x,i)=>({muted:x.muted,w:x.videoWidth,h:x.videoHeight,fps:(x.getVideoPlaybackQuality().totalVideoFrames-f[i])/2,audio:x.srcObject?.getAudioTracks().length})); });
try {
  const a = await user('kim'); console.log('kim 로그인');
  await a.getByRole('button', { name: /공개방 만들기/ }).click();
  await a.getByLabel('방 이름').fill('시험방');
  await a.getByRole('button', { name: /방을 만들고 입장/ }).click();
  await a.getByRole('heading', { name: '시험방' }).waitFor({ timeout: 20000 }); console.log('kim 방 개설+입장');
  const c = await user('lee');
  await c.getByRole('button', { name: /시험방/ }).click({ timeout: 10000 });
  await c.getByRole('heading', { name: '시험방' }).waitFor({ timeout: 20000 }); console.log('lee 입장');
  await a.waitForTimeout(6000);
  console.log('kim', JSON.stringify(await media(a))); console.log('lee', JSON.stringify(await media(c)));
  await a.screenshot({ path: '/tmp/a.png' });
} catch (e) { console.log('FAIL', e.message.slice(0,600)); for (const [i,x] of b.contexts().entries()) await x.pages()[0].screenshot({ path: `/tmp/f${i}.png` }); }
await b.close();
