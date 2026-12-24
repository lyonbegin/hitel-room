import { createRequire } from 'node:module';
import { execSync, spawn } from 'node:child_process';
import http from 'node:http';
const { chromium } = createRequire(process.env.PW)('playwright-core');
const sleep = (ms) => new Promise((r) => setTimeout(r, ms)), log = () => execSync('adb logcat -d -s LinkTest:I').toString();
http.createServer((q, r) => { q.resume(); r.end('{}'); }).listen(4801);
const up = (file, env) => spawn('bun', [file], { env: { ...process.env, ...env }, stdio: 'inherit' });
const relay2 = up('relay.tsx', { PORT: 4799, SSAI_SERVER: 'http://localhost:4800', SSAI_PUSH_URL: 'http://localhost:4801' });
const relay = up('server.tsx', { PORT: 4800, SSAI_RELAY: 'http://localhost:4799', SSAI_DATABASE_URL: 'postgres://postgres@127.0.0.1:5544/postgres' });
let bad = 0; const check = (n, ok, x = '') => { if (!ok) bad++; console.log(ok ? 'OK  ' : 'FAIL', n, x); };
const until = async (s, n = 240) => { for (let i = 0; i < n; i++) { if (log().includes(s)) return log(); await sleep(500); } throw new Error('폰이 ' + s + ' 까지 가지 못함'); };
const b = await chromium.launch({ executablePath: '/usr/bin/google-chrome', args: ['--no-sandbox', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist', '--use-fake-device-for-media-stream', '--use-fake-ui-for-media-stream', '--use-file-for-fake-video-capture=' + process.env.FACE, '--autoplay-policy=no-user-gesture-required', '--disable-features=WebRtcHideLocalIpsWithMdns'] });
const p = await (await b.newContext({ locale: 'ko-KR', viewport: { width: 390, height: 780 } })).newPage();
p.on('console', (m) => /^[WI]\d{4}|^INFO|^Graph/.test(m.text()) || console.log('  손님:', m.text().slice(0, 300))); p.on('pageerror', (e) => { bad++; console.log('FAIL', e.message); });
const step = (s, t = 60000) => p.waitForFunction((s) => __ssai.step === s, s, { timeout: t });
const flow = () => p.evaluate(async () => { const v = document.querySelector('#big'), n = () => v.getVideoPlaybackQuality().totalVideoFrames, a = n(); await new Promise((r) => setTimeout(r, 4000)); let s = 0; (await __ssai.pc.getStats()).forEach((x) => { if (x.type === 'inbound-rtp' && x.kind === 'audio') s = x.packetsReceived; }); return { w: v.videoWidth, h: v.videoHeight, fps: (n() - a) / 4, sound: s }; });
try {
  const code = (await until('CODE ')).match(/CODE (\w{8})/)[1];
  await p.goto('http://localhost:4800/v/' + code); await p.click('#call'); await step('live');
  await until('LIVE'); await p.waitForFunction(() => document.querySelector('#wait').hidden, null, { timeout: 40000 });
  let m = await flow(); check('폰 얼굴과 소리가 크롬에 나옴', m.w > 100 && m.h > m.w && m.fps > 3 && m.sound > 50, JSON.stringify(m)); await p.screenshot({ path: 'chrome-live.png' });
  await p.click('#cam'); await p.click('#mask'); await p.waitForFunction(() => !document.querySelector('#me').hidden || /가면을 쓸 수 없/.test(document.querySelector('#say').innerText), null, { timeout: 60000 });
  await sleep(4000); const on = await p.locator('#me').isVisible(); check('손님 가면', on); await p.screenshot({ path: 'chrome-mask.png' }); if (!on) { await p.click('#cam'); await p.click('#face'); }
  await sleep(18000); await p.click('#cam');
  await until('BEHIND'); await sleep(4000); m = await flow(); check('SSAI 가 가려져도 통화 유지', m.fps > 3, JSON.stringify(m));
  await step('over'); check('폰이 끊으면 끝남', true);
  await sleep(5000); await p.click('#again'); await step('miss'); await p.fill('#contact', '010-1234-5678'); await p.fill('#text', '내일 커트 예약하고 싶어요'); await p.click('#send'); await step('sent'); check('거절하면 메모를 남김', true);
  await until('DONE');
} catch (e) { check('시험 중단', false, e.message.slice(0, 300)); await p.screenshot({ path: 'chrome-fail.png' }); }
await b.close(); relay.kill(); relay2.kill(); process.exit(bad ? 1 : 0);
