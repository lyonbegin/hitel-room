// 손님 역할: 실제 크롬으로 주소를 열어 영상이 나오는지 본다.
import { createRequire } from 'node:module';
import { readFileSync } from 'node:fs';
import { execSync } from 'node:child_process';
const require = createRequire(execSync('npm root -g').toString().trim() + '/');
const { chromium } = require('playwright');
const base = process.env.BASE ?? 'http://localhost:3000', log = process.env.APP_LOG ?? '/tmp/face-app.log';
const last = () => JSON.parse(readFileSync(log, 'utf8').match(/STATUS .*/g).at(-1).slice(7));
const b = await chromium.launch({ executablePath: '/usr/bin/google-chrome', args: ['--no-sandbox', ...(process.env.INSECURE ? ['--unsafely-treat-insecure-origin-as-secure=' + base] : [])] });
const open = async (lang = 'ko-KR') => { const c = await b.newContext({ locale: lang, viewport: { width: 390, height: 780 } }); const p = await c.newPage(); p.on('pageerror', (e) => console.log('PAGEERROR', e.message)); p.on('console', (m) => /face/.test(m.text()) && console.log('  console', m.text().slice(0, 160))); return p; };
const playing = (p, t = 40000) => p.waitForFunction(() => document.querySelector('video.on')?.videoWidth > 0 && document.querySelector('#box')?.hidden, null, { timeout: t });
const fps = (p) => p.evaluate(async () => { const n = () => window.__face.video.getVideoPlaybackQuality().totalVideoFrames; const a = n(); await new Promise((r) => setTimeout(r, 3000)); return { w: window.__face.video.videoWidth, h: window.__face.video.videoHeight, fps: ((n() - a) / 3).toFixed(1), relayed: await window.__face.relayed }; });
let bad = 0; const check = (name, ok, extra = '') => { if (!ok) bad++; console.log(ok ? 'OK  ' : 'FAIL', name, extra); };
try {
  const { code } = last(); const url = `${base}/s/${code}`;
  const p = await open(); const t0 = Date.now(); await p.goto(url); await playing(p);
  let m = await fps(p); check('영상이 나옴', m.fps > 8, JSON.stringify(m) + ' ' + (Date.now() - t0) + 'ms'); check('앱이 아는 경로', last().viewer, last().path);
  if (process.env.SHOT) await p.screenshot({ path: process.env.SHOT });
  if (process.env.FULL) {
    process.kill(Number(process.env.APP_PID), 'SIGUSR1'); await p.waitForTimeout(500);
    check('자막', (await p.locator('#sub').innerText()).includes('Hello')); await p.screenshot({ path: '/tmp/face-caption.png' });
    await p.selectOption('#lang', 'vi'); await p.fill('#text', '한국어 "따옴표"'); await p.click('#send'); await p.waitForTimeout(400);
    { const d = readFileSync(log, 'utf8'); check('언어와 글이 앱에 전달됨', d.includes('"lang":"vi"') && d.includes('"t":"say"') && (await p.locator('#sub .me').innerText()).includes('따옴표')); }
    const q = await open('en-US'); await q.goto(url); await q.waitForFunction(() => (document.querySelector('#title')?.textContent ?? '').includes('another device')); check('다른 사람은 볼 수 없음', true);
    await p.reload(); await playing(p); check('같은 손님 새로고침', true);
    const j = await p.evaluate(() => fetch('/api/anything').then((r) => r.status)); check('폰의 다른 기능은 열리지 않음', j === 404);
  }
  if (process.env.UPGRADE) { check('처음에는 TURN', m.relayed === true); execSync(process.env.UPGRADE); await p.waitForFunction(async () => window.__face.relayed && !(await window.__face.relayed), null, { timeout: 60000 }).catch(() => {}); m = await fps(p); check('직접 길로 옮김', m.relayed === false && m.fps > 8, JSON.stringify(m)); }
  if (process.env.KILL_RELAY) { process.kill(Number(process.env.KILL_RELAY)); await p.waitForTimeout(3000); m = await fps(p); check('연결 서버가 꺼져도 영상 유지', m.fps > 8, JSON.stringify(m)); }
  process.kill(Number(process.env.APP_PID), 'SIGTERM'); await p.waitForFunction((s) => (document.querySelector('#title')?.textContent ?? '') === s, '영상 상담이 끝났습니다', { timeout: 8000 }); check('끝나면 화면이 닫힘', !(await p.$('video')));
  if (process.env.FULL && !process.env.KILL_RELAY) { await p.waitForTimeout(500); const r = await open(); await r.goto(url); await r.waitForFunction(() => /꺼져 있습니다/.test(document.body.innerText), null, { timeout: 25000 }); check('끝난 주소는 못 씀', true); }
} catch (e) { check('시험 중단', false, e.message.slice(0, 300)); for (const c of b.contexts()) for (const p of c.pages()) await p.screenshot({ path: '/tmp/face-fail.png' }); }
await b.close(); process.exit(bad ? 1 : 0);
