import { createRequire } from 'node:module';
import { execSync } from 'node:child_process';
const { chromium } = createRequire(import.meta.url)('playwright-core');
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const log = () => execSync('adb logcat -d -s FaceTest:I').toString();
let url; for (let i = 0; i < 90 && !url; i++) { url = log().match(/URL http\S+(\/s\/\S+)/)?.[1]; await sleep(2000); }
if (!url) { console.log('FAIL 주소가 나오지 않음'); process.exit(1); }
const b = await chromium.launch({ executablePath: '/usr/bin/google-chrome', args: ['--no-sandbox', '--disable-features=WebRtcHideLocalIpsWithMdns'] });
const p = await (await b.newContext({ locale: 'ko-KR', viewport: { width: 390, height: 780 } })).newPage();
p.on('console', (m) => console.log('  ', m.text().slice(0, 200)));
const fps = () => p.evaluate(async () => { const v = window.__face.video, n = () => v.getVideoPlaybackQuality().totalVideoFrames, a = n(); await new Promise((r) => setTimeout(r, 4000)); return { w: v.videoWidth, h: v.videoHeight, fps: (n() - a) / 4 }; });
let bad = 0; const check = (n, ok, x = '') => { if (!ok) bad++; console.log(ok ? 'OK  ' : 'FAIL', n, x); };
try {
  await p.goto('http://localhost:3000' + url);
  await p.waitForFunction(() => document.querySelector('video.on')?.videoWidth > 0 && document.querySelector('#box')?.hidden, null, { timeout: 90000 });
  let m = await fps(); check('폰 카메라가 크롬에 나옴', m.w === 720 && m.h === 1280 && m.fps > 3, JSON.stringify(m)); await p.screenshot({ path: 'chrome-live.png' });
  await p.selectOption('#lang', 'en'); await p.fill('#text', 'Is it open today?'); await p.click('#send');
  await p.waitForFunction(() => /밤 열 시/.test(document.querySelector('#sub').innerText), null, { timeout: 60000 }); check('주인이 쓴 글이 손님 화면에 나옴', true); await p.screenshot({ path: 'chrome-talk.png' });
  while (!log().includes('BEHIND')) await sleep(500);
  await sleep(4000); m = await fps(); check('SSAI 가 가려져도 영상 유지', m.fps > 3, JSON.stringify(m)); await p.screenshot({ path: 'chrome-behind.png' });
  await p.waitForFunction(() => /끝났습니다/.test(document.querySelector('#title')?.textContent ?? ''), null, { timeout: 60000 }); check('끝내면 손님 화면도 끝남', true);
} catch (e) { check('시험 중단', false, e.message.slice(0, 300)); await p.screenshot({ path: 'chrome-fail.png' }); }
await b.close(); process.exit(bad ? 1 : 0);
