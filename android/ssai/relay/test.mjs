// The whole way of a call: a customer's Chrome, the relay with a real Postgres, and a stand-in for the owner's phone.
import { createRequire } from 'node:module';
import { spawn } from 'node:child_process';
import http from 'node:http';
const { chromium } = createRequire(process.env.PW ?? import.meta.url)('playwright-core');
const sleep = (ms) => new Promise((r) => setTimeout(r, ms)), OUT = process.env.OUT ?? '/tmp/ssai-shots';
(await import('node:fs')).mkdirSync(OUT, { recursive: true });
const pushes = []; http.createServer((q, r) => { let b = ''; q.on('data', (x) => (b += x)); q.on('end', () => { pushes.push(JSON.parse(b).message); r.end('{}'); }); }).listen(4801);
const PORT = 4800, URL0 = 'http://localhost:' + PORT, env = { ...process.env, PORT, SSAI_DATABASE_URL: process.env.DB ?? 'postgres://postgres@127.0.0.1:5544/postgres', SSAI_PUSH_URL: 'http://localhost:4801', SSAI_RING_MS: 6000, STUN_URLS: 'stun:127.0.0.1:3478' };
let relay; const boot = async () => { relay = spawn('bun', [new URL('index.tsx', import.meta.url).pathname], { env, stdio: ['ignore', 'inherit', 'inherit'] }); for (let i = 0; i < 50; i++) { try { if ((await fetch(URL0 + '/health')).ok) return; } catch {} await sleep(100); } };
await boot();
let bad = 0; const check = (n, ok, x = '') => { if (!ok) bad++; console.log(ok ? 'OK  ' : 'FAIL', n, x); };
const S = 'a'.repeat(40), S2 = 'b'.repeat(40);
const api = async (m, p, b, s = S, h = {}) => { const r = await fetch(URL0 + p, { method: m, headers: { authorization: 'Bearer ' + s, 'x-real-ip': String(Math.random()), ...h }, body: b && JSON.stringify(b) }); return { code: r.status, ...(await r.json()) }; };
const last = async (t, after) => { for (let i = 0; i < 100; i++) { const p = pushes.slice(after).find((x) => x.data.type === t); if (p) return p; await sleep(50); } };
const health = await api('GET', '/health'); check('DB와 푸시 준비', health.ssai.db && health.ssai.push, JSON.stringify(health));
check('등록 전에는 거절', (await api('GET', '/ssai/links')).code === 404 && (await api('GET', '/ssai/links', null, 'short')).code === 401);
await api('POST', '/ssai/owner', { name: '하늘미용실 <b>', token: 'tok1' }); await api('POST', '/ssai/owner', { name: '다른 가게', token: 'tok2' }, S2);
const a = (await api('POST', '/ssai/links', { title: '인스타그램', camera: 'mask' })).link; check('링크 만들기', /^[a-z2-7]{8}$/.test(a?.code) && a.camera === 'mask' && a.hours === null, JSON.stringify(a));
const e = (await api('POST', '/ssai/links', { code: a.code, title: '인스타', camera: 'face', hours: { days: [0,1,2,3,4,5,6], from: '00:00', to: '23:59' } })).link; check('고쳐도 주소는 그대로', e.code === a.code && e.title === '인스타' && e.hours.days.length === 7, JSON.stringify(e));
check('남의 링크는 못 고침', (await api('POST', '/ssai/links', { code: a.code, title: 'x' }, S2)).code === 404); await api('DELETE', '/ssai/links/' + a.code, null, S2);
check('남의 링크는 못 지움', (await api('GET', '/ssai/links')).links.length === 1 && (await api('GET', '/ssai/links', null, S2)).links.length === 0);
check('틀린 시간은 거절', (await api('POST', '/ssai/links', { title: 'x', hours: { days: [1], from: '9', to: '10:00' } })).code === 400);
const b = await chromium.launch({ executablePath: '/usr/bin/google-chrome', args: ['--no-sandbox', '--use-fake-device-for-media-stream', '--use-fake-ui-for-media-stream', '--autoplay-policy=no-user-gesture-required', '--disable-features=WebRtcHideLocalIpsWithMdns'] });
const guest = async (locale, path) => { const c = await b.newContext({ locale, viewport: { width: 390, height: 780 }, extraHTTPHeaders: { 'x-real-ip': String(Math.random()) } }); const p = await c.newPage(); p.on('console', (m) => m.type() !== 'log' && console.log('  손님:', m.text().slice(0, 200))); p.on('pageerror', (x) => { bad++; console.log('FAIL 손님 오류', x.message); }); await p.goto(URL0 + path); return p; };
/** The owner's phone, played by a second page. */
const phone = async (id) => { const p = await (await b.newContext()).newPage(); await p.goto(URL0 + '/health'); await p.evaluate(({ id, S }) => { window.got = []; window.open2 = () => { const w = (window.ws = new WebSocket(location.origin.replace('http', 'ws') + '/ssai/ws')); w.onopen = () => w.send(JSON.stringify({ type: 'join', role: 'phone', call: id, secret: S })); w.onmessage = async (e) => { const m = JSON.parse(e.data); got.push(m); if (m.type === 'accepted') { const pc = (window.pc = new RTCPeerConnection({ iceServers: m.iceServers })); const s = await navigator.mediaDevices?.getUserMedia({ audio: true, video: { width: 720, height: 1280 } }); s.getTracks().forEach((t) => pc.addTrack(t, s)); window.v = document.createElement('video'); v.muted = true; v.srcObject = new MediaStream(); pc.ontrack = (x) => { v.srcObject.addTrack(x.track); v.play(); }; pc.onicecandidate = (x) => x.candidate && window.ws.send(JSON.stringify({ type: 'signal', data: x.candidate.toJSON() })); } else if (m.type === 'signal') { if (m.data.sdp) { while (!window.v) await new Promise((r) => setTimeout(r, 30)); await pc.setRemoteDescription(m.data); await pc.setLocalDescription(await pc.createAnswer()); window.ws.send(JSON.stringify({ type: 'signal', data: { type: 'answer', sdp: pc.localDescription.sdp } })); } else await pc.addIceCandidate(m.data); } }; }; open2(); }, { id, S }); p.send = (o) => p.evaluate((o) => ws.send(JSON.stringify(o)), o); p.got = (t) => p.waitForFunction((t) => got.find((m) => m.type === t), t, { timeout: 8000 }).then((h) => h.jsonValue()); return p; };
const step = (p, s) => p.waitForFunction((s) => __ssai.step === s, s, { timeout: 15000 });
try {
  let g = await guest('ko-KR', '/v/' + a.code); check('첫 화면', (await g.title()) === '하늘미용실 <b>' && (await g.locator('#cap').innerText()) === '전화 걸기'); await g.screenshot({ path: OUT + '/1-start.png' });
  let n = pushes.length; await g.click('#call'); let p = await last('call', n); check('폰에 푸시', p?.token === 'tok1' && p.android.priority === 'HIGH' && p.data.title === '인스타' && p.data.lang === 'ko', JSON.stringify(p?.data));
  await step(g, 'ring'); await sleep(300); await g.screenshot({ path: OUT + '/2-ring.png' });
  const other = await guest('en-US', '/v/' + a.code); await other.click('#call'); await step(other, 'miss'); check('통화 중이면 바쁨 안내', (await other.locator('#line').innerText()) === 'On another call right now'); await other.screenshot({ path: OUT + '/3-busy.png' }); await other.close();
  let o = await phone(p.data.call); await o.got('call'); await o.send({ type: 'accept' }); await step(g, 'live');
  await g.waitForFunction(() => document.querySelector('#wait').hidden && document.querySelector('#big').videoWidth > 0, null, { timeout: 15000 });
  const m = await g.evaluate(async () => { const v = document.querySelector('#big'), n = () => v.getVideoPlaybackQuality().totalVideoFrames, a = n(); await new Promise((r) => setTimeout(r, 2000)); return { w: v.videoWidth, h: v.videoHeight, fps: (n() - a) / 2, audio: v.srcObject.getAudioTracks().length }; }); check('손님 화면에 얼굴과 소리', m.fps > 8 && m.audio === 1, JSON.stringify(m));
  const heard = async (pg) => pg.evaluate(async () => { const pc = window.__ssai?.pc ?? window.pc; let e = 0; (await pc.getStats()).forEach((s) => { if (s.type === 'inbound-rtp' && s.kind === 'audio') e = window.__ssai ? s.totalAudioEnergy : s.packetsReceived; }); return e; });
  await sleep(1500); const es = [await heard(g), await heard(o)]; check('양쪽 소리가 오감', es[0] > 0 && es[1] > 0, es.join()); check('손님 얼굴은 기본으로 안 나감', (await o.evaluate(() => v.videoWidth)) === 0 && (await g.locator('#me').isHidden()));
  await o.send({ type: 'caption', text: '안녕하세요, 하늘미용실입니다.' }); await g.waitForFunction(() => document.querySelector('#say').innerText.includes('안녕')); await g.screenshot({ path: OUT + '/4-live.png' });
  await g.click('#cam'); await g.screenshot({ path: OUT + '/5-ask.png' }); await g.click('#cancel'); check('취소하면 카메라를 안 켬', await g.locator('#me').isHidden());
  await g.click('#cam'); await g.click('#face'); await o.waitForFunction(() => v.videoWidth > 0, null, { timeout: 10000 }); check('확인하면 손님 얼굴이 폰에 나옴', (await o.got('camera')).on === true); await g.screenshot({ path: OUT + '/6-both.png' });
  await g.click('#cam'); await sleep(300); check('다시 끄기', await g.locator('#me').isHidden()); await g.click('#mute');
  await o.evaluate(() => { ws.onclose = null; ws.close(); }); await sleep(800); await o.evaluate(() => open2()); await sleep(800); check('신호가 잠깐 끊겨도 통화 유지', (await g.evaluate(() => __ssai.step + __ssai.pc.connectionState)) === 'liveconnected');
  await o.send({ type: 'hang' }); await step(g, 'over'); check('폰이 끊으면 손님도 끝남', true); await g.screenshot({ path: OUT + '/7-over.png' });
  // The customer hangs up while it rings, then nobody answers and a note is left.
  n = pushes.length; await g.click('#again'); p = await last('call', n); o = await phone(p.data.call); await o.got('call'); await step(g, 'ring'); await g.click('#call'); const over = await o.got('over'); check('손님이 그만두면 벨이 멈춤', over.state === 'cancelled' && !!(await last('gone', n)));
  n = pushes.length; g = await guest('vi-VN', '/v/' + a.code); check('베트남어', (await g.locator('#cap').innerText()) === 'Gọi'); await g.click('#call'); await step(g, 'miss'); check('안 받으면 메모 화면', await g.locator('#memo').isVisible()); const lost = await last('gone', n); check('폰에 부재중', lost?.data.state === 'missed', JSON.stringify(lost?.data) + pushes.length + '/' + n); await g.screenshot({ path: OUT + '/8-missed.png' });
  await g.fill('#contact', '010-1234-5678'); await g.fill('#text', 'Tôi muốn đặt lịch'); await g.click('#send'); await step(g, 'sent'); await g.screenshot({ path: OUT + '/9-sent.png' }); check('메모 푸시에는 내용이 없음', JSON.stringify((await last('message', n))?.data).includes('Tôi') === false);
  n = pushes.length; g = await guest('ja-JP', '/v/' + a.code); await g.click('#call'); p = await last('call', n); o = await phone(p.data.call); await o.got('call'); await o.send({ type: 'decline' }); await step(g, 'miss'); check('거절', true);
  const x = await phone(p.data.call); check('끝난 전화에는 못 들어감', (await x.got('over')).state === 'gone');
  const list = (await api('GET', '/ssai/calls?since=0')).calls; check('기록', list.map((c) => c.state).sort().join() === 'cancelled,declined,ended,missed' && list.find((c) => c.message)?.contact === '010-1234-5678', JSON.stringify(list.map((c) => [c.state, c.lang, c.answered > 0])));
  check('남의 기록은 안 보임', (await api('GET', '/ssai/calls?since=0', null, S2)).calls.length === 0);
  // 폰이 꺼져 있을 때(푸시 실패), 시간 밖, 끈 링크, 지운 링크
  await api('POST', '/ssai/links', { code: a.code, title: '인스타', on: false }); g = await guest('zh-CN', '/v/' + a.code); check('끈 링크는 메모만', (await g.locator('#line').innerText()) === '现在不是咨询时间' && (await g.locator('#call').isHidden()));
  await api('DELETE', '/ssai/links/' + a.code); g = await guest('en-US', '/v/' + a.code); check('지운 링크', (await g.locator('#line').innerText()) === 'This link is no longer in use');
  // The relay starts again in the middle: tables stay, a ringing call becomes missed.
  const c2 = (await api('POST', '/ssai/links', { title: '둘째', lang: 'en' })).link; g = await guest('ko-KR', '/v/' + c2.code); check('링크에 정한 언어', (await g.locator('#cap').innerText()) === 'Call');
  const r1 = await api('POST', '/ssai/call', { code: c2.code, lang: 'en' }); relay.kill('SIGKILL'); await sleep(300); await boot(); await api('GET', '/health'); check('다시 시작해도 링크와 기록이 남음', (await api('GET', '/ssai/links')).links.length === 1 && (await api('GET', '/ssai/calls?since=0')).calls.find((c) => c.id === r1.call)?.state === 'missed');
  let hits = []; for (let i = 0; i < 8; i++) hits.push((await api('POST', '/ssai/call', { code: 'aaaaaaaa' }, S, { 'x-real-ip': '9.9.9.9' })).code); check('연달아 걸면 막음', hits.at(-1) === 429, hits.join());
} catch (x) { check('시험 중단', false, x.stack.slice(0, 500)); }
await b.close(); relay.kill(); console.log(bad ? bad + ' failed' : 'ALL OK'); process.exit(bad ? 1 : 0);
