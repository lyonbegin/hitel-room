// 폰과 브라우저를 처음 한 번 이어 주는 서버. 영상, API, 방 신호는 지나가지 않는다.
import { createServer } from 'node:http';
import { createHash, randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { gzipSync } from 'node:zlib';
import { WebSocketServer } from 'ws';

const PORT = Number(process.env.PORT ?? 3000);
const MAX_SDP = 64 * 1024;
const STUN = (process.env.STUN_URLS ?? 'stun:stun.cloudflare.com:3478,stun:stun.l.google.com:19302').split(',').map((s) => s.trim()).filter(Boolean);

const phones = new Map(); // code -> ws
const waiting = new Map(); // id -> { resolve, code }

const file = (name, type) => {
  const raw = readFileSync(new URL(`./public/${name}`, import.meta.url));
  return { type, raw, gz: gzipSync(raw), etag: `"${createHash('sha256').update(raw).digest('hex').slice(0, 16)}"` };
};
const pages = {
  home: file('home.html', 'text/html; charset=utf-8'),
  boot: file('boot.html', 'text/html; charset=utf-8'),
  js: file('boot.js', 'text/javascript; charset=utf-8'),
  sw: file('sw.js', 'text/javascript; charset=utf-8'),
};

// 폰의 비밀값에서 주소를 계산하므로 다른 폰이 같은 주소를 가로챌 수 없다. (engine/main.go 의 code 와 동일)
function codeOf(secret) {
  const bytes = createHash('sha256').update(`hitel-phone:${secret}`).digest();
  const abc = 'abcdefghijklmnopqrstuvwxyz234567';
  let bits = 0, value = 0, out = '';
  for (const b of bytes) {
    value = (value << 8) | b; bits += 8;
    while (bits >= 5 && out.length < 12) { out += abc[(value >>> (bits - 5)) & 31]; bits -= 5; }
    value &= (1 << bits) - 1;
    if (out.length === 12) break;
  }
  return out;
}

// 직접 연결이 안 되는 망을 위한 TURN(선택). 설정하지 않으면 STUN 만 쓴다.
let turn = { until: 0, servers: [] };
async function iceServers() {
  const base = [{ urls: STUN }];
  if (process.env.TURN_URL) {
    base.push({ urls: process.env.TURN_URL.split(',').map((s) => s.trim()), username: process.env.TURN_USERNAME ?? '', credential: process.env.TURN_CREDENTIAL ?? '' });
  }
  const { CLOUDFLARE_TURN_KEY_ID: id, CLOUDFLARE_TURN_API_TOKEN: token } = process.env;
  if (id && token) {
    if (Date.now() > turn.until) {
      try {
        const res = await fetch(`https://rtc.live.cloudflare.com/v1/turn/keys/${id}/credentials/generate-ice-servers`, {
          method: 'POST', headers: { authorization: `Bearer ${token}`, 'content-type': 'application/json' },
          body: JSON.stringify({ ttl: 86400 }), signal: AbortSignal.timeout(5000),
        });
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const list = [].concat((await res.json()).iceServers ?? []).map((s) => ({ ...s, urls: [].concat(s.urls).filter((u) => /^turns?:/.test(u) && !/:53(\?|$)/.test(u)) })).filter((s) => s.urls.length);
        turn = { until: Date.now() + 12 * 3600_000, servers: list };
      } catch (e) {
        console.error('TURN 발급 실패:', e.message);
        turn = { until: Date.now() + 60_000, servers: turn.servers };
      }
    }
    base.push(...turn.servers);
  }
  return base;
}

const hits = new Map();
setInterval(() => hits.clear(), 60_000).unref();
function limited(req) {
  const ip = req.headers['x-real-ip'] ?? req.socket.remoteAddress;
  const n = (hits.get(ip) ?? 0) + 1;
  hits.set(ip, n);
  return n > 60;
}

function sendPage(req, res, p, extra = {}) {
  const h = { 'content-type': p.type, etag: p.etag, 'cache-control': 'no-cache', 'x-content-type-options': 'nosniff', 'referrer-policy': 'no-referrer', vary: 'accept-encoding', ...extra };
  if (req.headers['if-none-match'] === p.etag) return res.writeHead(304, h).end();
  const gz = /\bgzip\b/.test(req.headers['accept-encoding'] ?? '');
  if (gz) h['content-encoding'] = 'gzip';
  res.writeHead(200, h).end(gz ? p.gz : p.raw);
}
const json = (res, status, body) => res.writeHead(status, { 'content-type': 'application/json', 'cache-control': 'no-store' }).end(JSON.stringify(body));

const server = createServer(async (req, res) => {
  try {
    const path = new URL(req.url, 'http://x').pathname;
    if (path === '/health') return json(res, 200, { ok: true, phones: phones.size });
    if (path === '/__hitel/ice') return limited(req) ? json(res, 429, { error: 'busy' }) : json(res, 200, { iceServers: await iceServers() });
    if (path === '/__hitel/boot.js') return sendPage(req, res, pages.js);
    if (path === '/sw.js') return sendPage(req, res, pages.sw, { 'service-worker-allowed': '/' });
    if (path === '/__hitel/connect' && req.method === 'POST') return await connect(req, res);
    if (/^\/s\/[a-z2-7]{12}\/?$/.test(path)) return sendPage(req, res, pages.boot);
    if (path === '/') return sendPage(req, res, pages.home);
    json(res, 404, { error: 'not found' });
  } catch (e) {
    console.error(e);
    if (!res.headersSent) json(res, 500, { error: 'server error' });
  }
});

async function connect(req, res) {
  if (limited(req)) return json(res, 429, { error: 'busy' });
  let raw = '';
  for await (const c of req) {
    raw += c;
    if (raw.length > MAX_SDP) return json(res, 413, { error: 'too large' });
  }
  let body;
  try { body = JSON.parse(raw); } catch { return json(res, 400, { error: 'bad request' }); }
  const phone = phones.get(body?.code);
  if (!phone) return json(res, 404, { error: 'offline' });
  if (typeof body.sdp !== 'string') return json(res, 400, { error: 'bad request' });
  const id = randomUUID();
  const servers = await iceServers();
  const reply = await new Promise((resolve) => {
    waiting.set(id, { resolve, code: body.code });
    setTimeout(() => resolve({ error: 'timeout' }), 15_000);
    phone.send(JSON.stringify({ type: 'offer', id, sdp: body.sdp, iceServers: servers }));
  });
  waiting.delete(id);
  if (reply.sdp) return json(res, 200, { sdp: reply.sdp });
  json(res, 504, { error: reply.error ?? 'failed' });
}

const wss = new WebSocketServer({ server, path: '/__hitel/phone', maxPayload: MAX_SDP * 2 });
wss.on('connection', (ws) => {
  let code = null;
  ws.alive = true;
  ws.on('ping', () => { ws.alive = true; });
  ws.on('pong', () => { ws.alive = true; });
  ws.on('error', () => undefined);
  const hello = setTimeout(() => { if (!code) ws.terminate(); }, 10_000);
  ws.on('message', async (raw) => {
    let m;
    try { m = JSON.parse(raw); } catch { return ws.terminate(); }
    if (!code) {
      if (m.type !== 'hello' || typeof m.secret !== 'string' || m.secret.length < 32) return ws.terminate();
      clearTimeout(hello);
      code = codeOf(m.secret);
      phones.get(code)?.terminate();
      phones.set(code, ws);
      console.log('폰 연결', code);
      ws.send(JSON.stringify({ type: 'ready', iceServers: await iceServers() }));
    } else if (m.type === 'answer') {
      const w = waiting.get(m.id);
      if (w?.code === code) w.resolve({ sdp: m.sdp, error: m.error });
    }
  });
  ws.on('close', () => {
    clearTimeout(hello);
    if (code && phones.get(code) === ws) { phones.delete(code); console.log('폰 끊김', code); }
  });
});
setInterval(() => {
  for (const ws of wss.clients) {
    if (!ws.alive) { ws.terminate(); continue; }
    ws.alive = false;
  }
}, 65_000).unref();

server.listen(PORT, '0.0.0.0', () => console.log(`연결 서버 시작 :${PORT}`));
