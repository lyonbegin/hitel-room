// The administrator, while DeskTest holds the phone: does each thing as soon as the phone has done its part.
import { spawn } from 'node:child_process';
const U = 'http://localhost:4802', code = 'desk-test-setup-code', sleep = (n) => new Promise((r) => setTimeout(r, n));
import { createSign, generateKeyPairSync } from 'node:crypto'; import http from 'node:http';
const kp = generateKeyPairSync('rsa', { modulusLength: 2048 }), enc = (x) => Buffer.from(JSON.stringify(x)).toString('base64url');
http.createServer((q, r) => { const u = new URL(q.url, 'http://x'); if (u.pathname !== '/token') return r.end(JSON.stringify({ keys: [{ ...kp.publicKey.export({ format: 'jwk' }), kid: 'k1' }] })); const now = Math.floor(Date.now() / 1000), t = enc({ alg: 'RS256', kid: 'k1' }) + '.' + enc({ iss: 'https://accounts.google.com', aud: '852479918652-web.apps.googleusercontent.com', sub: '1234567890', email: 'sajang@gmail.com', email_verified: true, name: '김사장', iat: now, exp: now + 3600, nonce: u.searchParams.get('nonce') }); r.end(t + '.' + createSign('RSA-SHA256').update(t).sign(kp.privateKey, 'base64url')); }).listen(4803);
const p = spawn('bun', ['server.tsx'], { env: { ...process.env, PORT: 4802, SSAI_SETUP_CODE: code, SSAI_INSECURE_COOKIE: '1', SSAI_RELAY: 'http://localhost:1', SSAI_HOME_KEEP_MS: '0', SSAI_GOOGLE_KEYS: 'http://localhost:4803', SSAI_DATABASE_URL: 'postgres://postgres@127.0.0.1:5544/postgres' }, stdio: 'inherit' });
let jar = ''; const api = async (m, path, b) => { const r = await fetch(U + '/admin/api' + path, { method: m, headers: { cookie: jar, 'x-ssai-admin': '1' }, body: b && JSON.stringify(b) }), c = r.headers.get('set-cookie'); if (c) jar = c.split(';')[0]; const o = await r.json(); if (!r.ok) throw Error(path + ' ' + r.status + ' ' + o.error); return o; };
const until = async (what, f) => { for (let i = 0; i < 500; i++) { const x = await f().catch(() => null); if (x) { console.log('OK  ', what); return x; } await sleep(300); } throw Error('기다리다 끝남: ' + what); };
try {
  await until('서버', async () => (await fetch(U + '/health')).ok); await api('POST', '/enter', { code });
  await api('POST', '/versions', { code: 9999, name: '9.9.9', url: 'https://example.com/ssai.apk', note: '택시 부르기를 고쳤습니다.' }); await api('POST', '/notices', { title: '연말 안내', body: '12월 31일에는 점검이 있습니다.' });
  const t = await until('폰에서 온 문의', async () => (await api('GET', '/tickets')).rows[0]); await api('PUT', '/tickets/' + t.id, { reply: '고쳤습니다. 다시 해 보세요.' });
  const acc = (await api('GET', '/accounts')).rows[0]; if (acc.email !== 'sajang@gmail.com' || !acc.google || acc.devices !== 1) throw Error('계정이 다름'); const dev = (await api('GET', '/devices')).rows[0]; await api('POST', '/admins', { account: acc.id, role: 'owner' }); console.log('OK   기기', dev.model, dev.android, dev.app_name, dev.app_code);
  const s = await until('폰에서 온 공유 신청', async () => (await api('GET', '/shares')).rows.find((r) => r.status === 'wait')); if (s.file.includes('마곡역')) throw Error('말한 문장이 올라옴'); console.log('OK   공개', (await api('POST', '/shares/' + s.id, { ok: true })).skill);
  const run = await until('성공 기록', async () => (await api('GET', '/skills/taxi')).runs[0]); if (run.good !== 1 || run.failed !== 0) throw Error('동의하기 전 기록이 섞임');
  const me = (await api('GET', '/admins')).rows.find((r) => r.linked && r.role === 'owner'); await until('폰이 관리 서버를 엶', async () => (await api('GET', '/admins')).rows.find((r) => r.id === me.id).last); await api('DELETE', '/admins/' + me.id);
  await api('POST', '/skills/taxi/share', { shared: 'stopped' }); await sleep(4000); await api('PATCH', '/accounts/' + acc.id, { status: 'blocked' });
  await api('POST', '/versions', { code: 9999, name: '9.9.9', url: 'https://example.com/ssai.apk', required: true }); await api('PUT', '/app', { closed: true, closed_note: '점검 중입니다. 전화 응대는 그대로 됩니다.', flags: { signup: true, share: true, ask: true } });
  console.log('ALL OK'); await sleep(60000); p.kill(); process.exit(0);
} catch (e) { console.log('FAIL', e.message); p.kill(); process.exit(1); }
