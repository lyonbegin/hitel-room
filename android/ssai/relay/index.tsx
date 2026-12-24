// 폰과 브라우저를 처음 한 번 이어 주는 서버. 영상, API, 방 신호는 지나가지 않는다.
import { createHash, createSign, randomUUID } from "node:crypto";
import { gunzipSync, gzipSync } from "node:zlib";

const env = Bun.env;
const MAX_SDP = 64 * 1024;
const STUN = (env.STUN_URLS ?? "stun:stun.cloudflare.com:3478,stun:stun.l.google.com:19302").split(",").map((s) => s.trim()).filter(Boolean);
const phones = new Map<string, any>();
const waiting = new Map<string, { resolve: (v: any) => void; code: string }>();

const page = (raw: string, type: string) => ({ type, raw, gz: gzipSync(raw), etag: '"' + createHash("sha256").update(raw).digest("hex").slice(0, 16) + '"' });
const html = "text/html; charset=utf-8", js = "text/javascript; charset=utf-8";
const HOME = page(`<!doctype html>
<html lang="ko"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><link rel="icon" href="data:,"><title>하이텔 방</title>
<style>body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;font:16px/1.6 system-ui,sans-serif;background:#f5f6fb;color:#1d2440}main{max-width:360px;padding:24px}input,button{width:100%;box-sizing:border-box;padding:12px;font:inherit;border-radius:10px;border:1px solid #c4cbe2;margin-top:10px}button{background:#3f5fe0;color:#fff;border:0}</style></head>
<body><main><h1>하이텔 방</h1><p>폰 서버 앱에 표시된 주소로 접속하거나, 주소 끝의 12자리 코드를 입력해 주세요.</p>
<form id="f"><label for="c">폰 코드</label><input id="c" required pattern="[a-z2-7]{12}" maxlength="12" autocapitalize="none" autocomplete="off"><button>접속하기</button></form></main>
<script>document.getElementById('f').onsubmit=function(e){e.preventDefault();location.href='/s/'+document.getElementById('c').value.trim().toLowerCase()}</script></body></html>`, html);
const BOOT = page(`<!doctype html>
<html lang="ko"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><link rel="icon" href="data:,"><title>하이텔 방</title>
<style id="hitel-boot-style">html,body{margin:0;height:100%}#hitel-boot{min-height:100%;display:flex;flex-direction:column;align-items:center;justify-content:center;font:16px/1.6 system-ui,sans-serif;background:#f5f6fb;color:#1d2440;text-align:center;padding:24px;box-sizing:border-box}#hitel-boot button{margin-top:16px;padding:12px 20px;border:0;border-radius:10px;background:#3f5fe0;color:#fff;font:inherit}#hitel-boot p{margin:4px 0;color:#56607f}</style>
</head><body><div id="hitel-boot"><strong id="hitel-title">폰 서버에 연결하고 있습니다</strong><p id="hitel-msg">잠시만 기다려 주세요.</p><button id="hitel-retry" hidden>다시 시도</button></div>
<script src="/__hitel/boot.js"></script></body></html>`, html);
const BOOTJS = page(`(() => {
  const code = location.pathname.split('/')[2];
  const T = { reqHead: 1, reqBody: 2, reqEnd: 3, resHead: 4, resBody: 5, resEnd: 6, abort: 7, wsOpen: 8, wsOpened: 9, wsText: 10, wsClose: 11 };
  const enc = new TextEncoder(), dec = new TextDecoder();
  const $ = (id) => document.getElementById(id);
  const show = (title, msg, retry) => { if (!$('hitel-boot')) return; $('hitel-title').textContent = title; $('hitel-msg').textContent = msg; $('hitel-retry').hidden = !retry; };
  const keyName = 'hitel-client-' + code;
  let clientKey = null;
  try { clientKey = localStorage.getItem(keyName); } catch {}
  if (!clientKey) {
    clientKey = [...crypto.getRandomValues(new Uint8Array(24))].map((b) => b.toString(16).padStart(2, '0')).join('');
    try { localStorage.setItem(keyName, clientKey); } catch {}
  }
  let link = null; // 현재 직접 연결
  let linking = null;
  let seq = 0;
  class Link {
    constructor() { this.calls = new Map(); this.sockets = new Map(); this.dead = false; }
    async open() {
      const ice = await (await fetch('/__hitel/ice', { cache: 'no-store' })).json();
      const pc = this.pc = new RTCPeerConnection({ iceServers: ice.iceServers });
      this.http = pc.createDataChannel('http');
      this.ws = pc.createDataChannel('ws');
      for (const dc of [this.http, this.ws]) { dc.binaryType = 'arraybuffer'; dc.onmessage = (e) => this.frame(e.data); dc.onclose = () => this.kill(); }
      const opened = Promise.all([this.http, this.ws].map((dc) => new Promise((r) => { dc.onopen = r; })));
      pc.onconnectionstatechange = () => {
        clearTimeout(this.timer);
        if (pc.connectionState === 'failed' || pc.connectionState === 'closed') this.kill();
        if (pc.connectionState === 'disconnected') this.timer = setTimeout(() => this.kill(), 7000);
      };
      const turn = ice.iceServers.some((s) => [].concat(s.urls).some((u) => u.startsWith('turn')));
      const want = turn ? 'relay' : 'srflx';
      await pc.setLocalDescription(await pc.createOffer());
      await Promise.race([
        new Promise((r) => { const f = () => pc.iceGatheringState === 'complete' && r(); pc.addEventListener('icegatheringstatechange', f); f(); }),
        new Promise((r) => pc.addEventListener('icecandidate', (e) => { if (e.candidate?.type === want) setTimeout(r, 200); })),
        new Promise((r) => setTimeout(r, turn ? 7000 : 2000)),
      ]);
      const res = await fetch('/__hitel/connect', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ code, sdp: pc.localDescription.sdp }) });
      const ans = await res.json().catch(() => ({}));
      if (!res.ok) { this.kill(); throw Object.assign(new Error(ans.error || 'failed'), { stage: 'relay', reason: ans.error }); }
      await pc.setRemoteDescription({ type: 'answer', sdp: ans.sdp });
      await Promise.race([opened, new Promise((_, no) => setTimeout(() => no(Object.assign(new Error('direct'), { stage: 'direct' })), 20000))]).catch((e) => { this.kill(); throw e; });
      if (this.dead) throw Object.assign(new Error('direct'), { stage: 'direct' });
      return this;
    }
    kill() {
      if (this.dead) return;
      this.dead = true;
      try { this.pc?.close(); } catch {}
      for (const c of this.calls.values()) c.fail('폰과의 연결이 끊겼습니다. 다시 연결하고 있습니다.');
      for (const s of this.sockets.values()) s.ended();
      this.calls.clear(); this.sockets.clear();
      if (link === this) { link = null; if (started) ensure(); }
    }
    post(dc, id, type, payload = new Uint8Array(0)) {
      const b = new Uint8Array(5 + payload.length);
      new DataView(b.buffer).setUint32(0, id); b[4] = type; b.set(payload, 5);
      try { dc.send(b); } catch { this.kill(); }
    }
    frame(buf) {
      const id = new DataView(buf).getUint32(0), type = new Uint8Array(buf, 4, 1)[0], data = new Uint8Array(buf, 5);
      const call = this.calls.get(id), sock = this.sockets.get(id);
      if (type === T.resHead) call?.head(JSON.parse(dec.decode(data)));
      else if (type === T.resBody) call?.body(data);
      else if (type === T.resEnd) { this.calls.delete(id); call?.end(); }
      else if (type === T.abort) { this.calls.delete(id); call?.fail(dec.decode(data)); }
      else if (type === T.wsOpened) sock?.opened();
      else if (type === T.wsText) sock?.onmessage?.({ data: dec.decode(data) });
      else if (type === T.wsClose) { this.sockets.delete(id); sock?.ended(); }
    }
    request({ method, url, headers, body }, handlers) {
      const id = ++seq;
      this.calls.set(id, handlers);
      this.post(this.http, id, T.reqHead, enc.encode(JSON.stringify({ method, url, headers: { ...headers, 'x-hitel-client': clientKey } })));
      const b = body ? new Uint8Array(body) : null;
      for (let i = 0; b && i < b.length; i += 16384) this.post(this.http, id, T.reqBody, b.subarray(i, i + 16384));
      this.post(this.http, id, T.reqEnd);
      return () => { this.calls.delete(id); this.post(this.http, id, T.abort); };
    }
  }
  class DirectSocket {
    constructor(query) {
      this.binaryType = 'arraybuffer';
      this.link = link; this.id = ++seq; this.closed = false;
      if (!link) { setTimeout(() => this.ended(), 0); return; }
      link.sockets.set(this.id, this);
      link.post(link.ws, this.id, T.wsOpen, enc.encode(query));
    }
    opened() { this.onopen?.({}); }
    ended() { if (!this.closed) { this.closed = true; this.onclose?.({ code: 1006, reason: 'closed' }); } }
    send(text) {
      const b = enc.encode(text);
      if (this.closed) return;
      this.link.post(this.link.ws, this.id, T.wsText, b);
    }
    close() { if (this.closed) return; this.link.sockets.delete(this.id); this.link.post(this.link.ws, this.id, T.wsClose); this.ended(); }
  }
  let started = false;
  function ensure() {
    if (link) return Promise.resolve(link);
    linking ??= (async () => {
      for (let wait = 500; ; wait = Math.min(wait * 2, 15000)) {
        try { link = await new Link().open(); return link; }
        catch (e) { if (!started) throw e; await new Promise((r) => setTimeout(r, wait)); }
      }
    })().finally(() => { linking = null; });
    return linking;
  }
  navigator.serviceWorker?.addEventListener('message', async (e) => {
    if (e.data?.type !== 'hitel-fetch') return;
    const port = e.ports[0];
    const h = {
      head: (head) => port.postMessage({ head }),
      body: (d) => { const c = d.slice().buffer; port.postMessage({ body: c }, [c]); },
      end: () => port.postMessage({ end: true }),
      fail: (error) => port.postMessage({ error }),
    };
    if (!link) {
      const up = await Promise.race([ensure().catch(() => null), new Promise((r) => setTimeout(() => r(null), 15000))]);
      if (!up) return h.fail('폰과 연결되어 있지 않습니다.');
    }
    const abort = link.request(e.data, h);
    port.onmessage = () => abort();
  });
  async function controlled() {
    if (!navigator.serviceWorker) throw Object.assign(new Error('sw'), { stage: 'browser' });
    const reg = await navigator.serviceWorker.register('/sw.js', { scope: '/' });
    await navigator.serviceWorker.ready;
    if (navigator.serviceWorker.controller) return;
    await new Promise((r, no) => {
      navigator.serviceWorker.addEventListener('controllerchange', r, { once: true });
      reg.active?.postMessage('claim');
      setTimeout(() => (navigator.serviceWorker.controller ? r() : no(Object.assign(new Error('sw'), { stage: 'browser' }))), 5000);
    });
  }
  async function start() {
    show('폰 서버에 연결하고 있습니다', '잠시만 기다려 주세요.');
    try {
      await Promise.all([controlled(), ensure()]);
      started = true;
      if (!link) await ensure();
      const html = await (await fetch('/index.html')).text();
      const doc = new DOMParser().parseFromString(html, 'text/html');
      if (!doc.querySelector('script[src]')) throw new Error('index');
      $('hitel-boot-style').remove();
      document.title = doc.title || document.title;
      for (const el of doc.head.querySelectorAll('link,style,meta[name]')) document.head.append(document.importNode(el, true));
      document.body.innerHTML = '';
      for (const el of [...doc.body.children]) if (el.tagName !== 'SCRIPT') document.body.append(document.importNode(el, true));
      for (const old of doc.querySelectorAll('script')) {
        const s = document.createElement('script');
        for (const a of old.attributes) s.setAttribute(a.name, a.value);
        s.textContent = old.textContent;
        document.body.append(s);
      }
    } catch (e) {
      started = false;
      const why = {
        offline: ['폰 서버가 꺼져 있습니다', '폰에서 서버 앱이 켜져 있는지, 주소가 맞는지 확인해 주세요.'],
        busy: ['접속이 몰려 있습니다', '잠시 후 다시 시도해 주세요.'],
        'bad offer': ['폰 서버가 접속을 처리하지 못했습니다', '폰 앱에서 문제 기록 복사를 눌러 확인해 주세요.'],
        timeout: ['폰이 응답하지 않습니다', '폰의 인터넷 연결을 확인해 주세요.'],
      }[e.reason] ?? { direct: ['폰과 직접 연결하지 못했습니다', '이 네트워크에서는 직접 연결이 막혀 있습니다. 다른 Wi-Fi나 휴대폰 데이터로 바꿔 보세요.'], browser: ['이 브라우저에서는 열 수 없습니다', '크롬이나 사파리에서 이 주소를 열어 주세요.'] }[e.stage] ?? ['연결하지 못했습니다', '인터넷 연결을 확인하고 다시 시도해 주세요.'];
      show(...why, true);
      console.warn('[hitel]', e);
    }
  }
  window.__hitel = { openSocket: (query) => new DirectSocket(query), get connected() { return !!link; }, stats: () => link?.pc.getStats() };
  $('hitel-retry').onclick = start;
  start();
})();`, js);
const SW = page(`self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (e) => e.waitUntil(self.clients.claim()));
self.addEventListener('message', (e) => { if (e.data === 'claim') e.waitUntil(self.clients.claim()); });
self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url);
  if (url.origin !== location.origin || event.request.mode === 'navigate') return;
  if (url.pathname.startsWith('/s/') || url.pathname.startsWith('/__hitel/') || url.pathname === '/sw.js') return;
  event.respondWith(tunnel(event, url));
});
async function owner(id) {
  const c = id && await self.clients.get(id);
  if (c && c.type === 'window') return c;
  const all = await self.clients.matchAll({ type: 'window' });
  return all.find((w) => new URL(w.url).pathname.startsWith('/s/') && w.focused) || all.find((w) => new URL(w.url).pathname.startsWith('/s/'));
}
async function tunnel(event, url) {
  const page = await owner(event.clientId);
  if (!page) return new Response('no page', { status: 503 });
  const req = event.request;
  const body = req.method === 'GET' || req.method === 'HEAD' ? null : await req.arrayBuffer();
  const { port1, port2 } = new MessageChannel();
  return new Promise((resolve) => {
    let out;
    const stream = new ReadableStream({ start(c) { out = c; }, cancel() { port1.postMessage('abort'); } });
    port1.onmessage = ({ data: m }) => {
      if (m.head) {
        const empty = [101, 204, 205, 304].includes(m.head.status);
        resolve(new Response(empty ? null : stream, { status: m.head.status, headers: m.head.headers }));
      } else if (m.body) { try { out.enqueue(new Uint8Array(m.body)); } catch {} }
      else if (m.end) { try { out.close(); } catch {} port1.close(); }
      else if (m.error) { resolve(new Response(JSON.stringify({ message: m.error }), { status: 503, headers: { 'content-type': 'application/json' } })); try { out.error(new Error(m.error)); } catch {} port1.close(); }
    };
    page.postMessage({ type: 'hitel-fetch', method: req.method, url: url.pathname + url.search, headers: Object.fromEntries(req.headers), body }, [port2]);
  });
}`, js);

// 폰의 비밀값에서 주소를 계산하므로 다른 폰이 같은 주소를 가로챌 수 없다. (engine/main.go 의 code 와 동일)
function codeOf(secret: string) {
  const abc = "abcdefghijklmnopqrstuvwxyz234567";
  let bits = 0, value = 0, out = "";
  for (const b of createHash("sha256").update("hitel-phone:" + secret).digest()) {
    value = (value << 8) | b; bits += 8;
    while (bits >= 5 && out.length < 12) { out += abc[(value >>> (bits - 5)) & 31]; bits -= 5; }
    value &= (1 << bits) - 1;
  }
  return out;
}

// 직접 연결이 안 되는 망을 위한 TURN(선택). 설정하지 않으면 STUN 만 쓴다.
let turn: { until: number; servers: any[] } = { until: 0, servers: [] };
async function iceServers() {
  const base: any[] = [{ urls: STUN }];
  if (env.TURN_URL) base.push({ urls: env.TURN_URL.split(",").map((s) => s.trim()), username: env.TURN_USERNAME ?? "", credential: env.TURN_CREDENTIAL ?? "" });
  const id = env.CLOUDFLARE_TURN_KEY_ID, token = env.CLOUDFLARE_TURN_API_TOKEN;
  if (id && token) {
    if (Date.now() > turn.until) {
      try {
        const res = await fetch("https://rtc.live.cloudflare.com/v1/turn/keys/" + id + "/credentials/generate-ice-servers", {
          method: "POST", headers: { authorization: "Bearer " + token, "content-type": "application/json" },
          body: JSON.stringify({ ttl: 86400 }), signal: AbortSignal.timeout(5000),
        });
        if (!res.ok) throw new Error("HTTP " + res.status);
        const list = [((await res.json()) as any).iceServers ?? []].flat()
          .map((s: any) => ({ ...s, urls: [s.urls].flat().filter((u: string) => u.startsWith("turn") && !u.includes(":53?") && !u.endsWith(":53")) }))
          .filter((s: any) => s.urls.length);
        turn = { until: Date.now() + 12 * 3600_000, servers: list };
      } catch (e: any) {
        console.error("TURN 발급 실패:", e.message);
        turn = { until: Date.now() + 60_000, servers: turn.servers };
      }
    }
    base.push(...turn.servers);
  }
  return base;
}

let hits = new Map<string, number>(), hitsAt = Date.now();
function limited(req: Request, server: any) {
  if (Date.now() - hitsAt > 60_000) { hits = new Map(); hitsAt = Date.now(); }
  const ip = req.headers.get("x-real-ip") ?? server.requestIP(req)?.address ?? "?";
  const n = (hits.get(ip) ?? 0) + 1;
  hits.set(ip, n);
  return n > 60;
}

function send(req: Request, p: any) {
  const headers: Record<string, string> = { "content-type": p.type, etag: p.etag, "cache-control": "no-cache", "x-content-type-options": "nosniff", "referrer-policy": "no-referrer", vary: "accept-encoding" };
  if (req.headers.get("if-none-match") === p.etag) return new Response(null, { status: 304, headers });
  if (!(req.headers.get("accept-encoding") ?? "").includes("gzip")) return new Response(p.raw, { headers });
  return new Response(p.gz, { headers: { ...headers, "content-encoding": "gzip" } });
}
const json = (body: any, status = 200) => Response.json(body, { status, headers: { "cache-control": "no-store" } });

async function connect(req: Request) {
  if (Number(req.headers.get("content-length") ?? 0) > MAX_SDP) return json({ error: "too large" }, 413);
  const raw = await req.text();
  if (raw.length > MAX_SDP) return json({ error: "too large" }, 413);
  let body: any;
  try { body = JSON.parse(raw); } catch { return json({ error: "bad request" }, 400); }
  const phone = phones.get(body?.code);
  if (!phone) return json({ error: "offline" }, 404);
  if (typeof body.sdp !== "string") return json({ error: "bad request" }, 400);
  const id = randomUUID(), servers = await iceServers();
  let timer: any;
  const reply = await new Promise<any>((resolve) => {
    waiting.set(id, { resolve, code: body.code });
    timer = setTimeout(() => resolve({ error: "timeout" }), 15_000);
    phone.send(JSON.stringify({ type: "offer", id, sdp: body.sdp, iceServers: servers }));
  });
  clearTimeout(timer);
  waiting.delete(id);
  return reply.sdp ? json({ sdp: reply.sdp }) : json({ error: reply.error ?? "failed" }, 504);
}

const LINK_HTML = gunzipSync(Buffer.from("H4sIAAAAAAAC/81ZzY/jSBW/919R69ZK0xAnLjtOp50PzSBWArFwgNEICXGo2OW4ph2X164k3RPlsOKwB84sHFbcuCD2tggEByT+k5XQCMHwP/Belb+S9Mf0cmGmk9jlV++9eu/3Pqo8/SCSobrNOUnUKp2fTfGHpCxbzqxrac2nCWfRfLriipEwYUXJ1cxaq9geW9VoxlZ8Zm0E3+ayUBYJZaZ4BlRbEalkFvGNCLmtb3oiE0qw1C5DlvIZ7dWz7FioWSg3vLBABSVUyufPn7/8/suPP5oOzK0Rlhcy54W6nVlyGegHHYHVDOsu2oiXYSFyJWTWmfHuN5+++8WnBD7//uVX5O9/Iq9ExCUB7VLgkorsmhQ8nVkixGlJweOZFTHFgh7qWapbUOzsW7uFvLFL8UZky2Ahi4gXNozsf5aIKOLZz3eRKPOU3QaZzPgHYoULZpnan6GpewsZ3e5WrFiKLHAmCRfLRAXUcT6cLFh4vSzkOouCc4dT3x1NQpnKIjiP43gSwxoCepnfDGjfJ+VtqfjKXouezfI85bYZ6Fk/kkqSn7CsJD/4sdUr4cIueSHiib3li2uhbMVvFCrPbRa9XpdG9v5Mq5XLUqDFgljc8GgiMvA+KIl+ilO5DcwCgXitlMx6JU95qMDJ+Vr1kC8rONtpRUWWgFRVLaC6qyfujNGAc7guSnieSwEOKlodWW4nYJgUjWMbHqqAteQgAS3Zz9mSt+qyRSnTteKNxrUH4pTfTPDLjkQBuiIxsFuvsgkD5pktwGhlEHItPmdRhD4FOITP6Di/Id8mPNs8K1kM1oK12Zq/rWR+cUHcIRBoUs+5l3QhYcGri4uJNruWWUtrrMrWSnadX7AIY2aJv0D6jLrOh+QSPkwRH36c3rk78sZ+3KtgcrE/O8cI3pk1gVtivXKbZ9EBqmL9j8aTxgEVfFHUugxcWEhjhStYFIU1auRpxATUz2/2WhSROrR2FUAppeCUmIV8pwM/oNSFmTW69c2hKP8I8F40cmO/cdyyENEEriCTHLio1WU4qlXbGimXjjOp4gotShyil4OG0JEIChawLmLUZJlYMY2HBQe70v6oJCKLMWHx/fNrfhsXkOdKgk93zocm5BMWgb8cYv6fj+JxFMfj8R5D6JTCQwRVRI6zh/inu1Z/F0J5AhmH27WV+l6tP86GyQ1E7G3B8oBlt1uII77Pdx06NEPlhXAYcj4EJjcm/QbukK9g2cChmoHQNXirvKwHXJRV+Q0T0TeLniWoiHhBO6NPKySMhy0Q9PUpDh5zehcnNGaev9gbEaTcLCsxaOxajL6ORZpqxKM+PNp1mUSRF3n+Hsc1C51bYlmsgkIqpvgz6vkRX0Jc9UOW77ooG/lOJysDAYhvQI/Ga63vjRB/K7B6pZd/unyK7jsK0Zo/HbnUY5Mj6XstsY/I2d0R22FXO00agHnZIgUTyJyFQt0GfX9/tsHC1wtZtmFlU7AWqQyvIZksxPKB5NpZbLd8ycVrwAhW9kBX9sN6FlLXdYD1lgn1Hon7faBgeB6CHySs7ioMhdETHYCI12l7NHw4wzcL7SCYDtGnp0t92Kl04V4OvUkLM90P/fSZTRFiIOwOjVMeo0GM4o7W2jmqUI/oT1AP4qH2BxGtAxWXcUcQd7RGhLGiLUPnjuOwHn47Fyeg1KsgUJ+xdyhKKNqJSKOdTr70uIEwxbAZ5Gkq8lKUk20CutjAJOSQsTHngTtLdnufdbQ7O541xbY2jvtNinLVidh8A/dlVTdQB7JookRkOm3rYDkEpOMsjqEwfKSiXh1VsRFUscOqMIRo7S9Y8ThGqvUftT/Y5In41q6a4G66dt2OdohsgrgwTY37HvZ7BC2ORsviwuhP6uavnYTmbeTXiWU8PrTQCX6fVJFGp1W2UkdUWdvvVA59/XCjYvKs5z2WqvZGSKdEuaNWkL7uligk7ssMtDoStm8faV5mkqkN1TNo847m1QWuefxIlcO+5aF++gjlV4cO6Zq+6Tvvhp2Wxbm6u2IOx86j5fCoY8UcqL+gF2qgZEafBOX3QFidN+s1kLxuf31/RC9Z1b1VPAOA0r4iTNx2x9fpAGmHVxUcT+wW3KthzBfH28SDbqHLvq+28gAnnMdua2HD7WiKjOOTkD1Y9v4MMfVQC/QE23ZTMma3SadvxR3ZPmULnu4OtySn1ehoS3qgW8PP7yQ/6p0au7V/AJ4iEBIiInX837mxGh5oMoSmv1Gh41jQA+sW1/pDEVQCULo/C2IZrkt7I0oB3dpOrhXmrcBrRY9jNgZvVU9s8AxGp4t7spitU7VrcBBeLcb7s+crDjtJ8iyHcwxelDa0u+uQR/ZKatOb24vd3dsiXfpaHujTGpjoVJjW2e5ddnZ7+rp1kKebYIP+sY5THUN6U9LdhOAeEeRNB+aUZTowB1F4LgFHL5HYkDBlZTmzcOtvERFVV/OpOYbQI7g1tQgrBLM1UGbWxzCyNnRmy0o2LF1zc9j1n1998a8/fvnu86+mA/PwmIhn1vyjbJmKMrmPZCOs+Uvx9V/+BjZ8Jb7+62fqPsrXzJq//fXv3n7xh3/+/rf3Eb1JrPk//vzl288/aykGZoWHZkDrGzOAca+rRZv+amapYo0rHgA9nOhRTYbndjiW0Pk0N9YCFNXWEhsQngPOlCbKa5pMHg1opFmkkHCgZ0EXC0eA+vHZFNOAUYivJJyeaV3gVA0dAV6C3tBIpTgBb+dTHad6FMsEC4ExAC3l2RJOEi0IFBDEP1kL3KjhtjWUKzjsUiBZcTyxG1TMT2S4rYw6BPUDvDmW0RECk2rylrlJhLXdcUtl7F5CmUMx5jlcoAEOnQQgt+5nAIFc6pvaVA2r0xnEOAunsSUT2VMnbQv07Mmks6NZOp+ZGfpQtJkADQTB09vvyJuZhecO7hD+YHE5UwkB8h+O+iMI7f6YUZ/AnzkDwUH4pG7fteHDKKF6HH7tvuuHtA8N2SVx+17fvyRefwQ/XSJCX7lOO2DD1Qt6SeDPEHhkeMCTJsDIcQ5ZhPALwpy+C4KG8KtF+ZddxvCc0DfWAGGzWXas2vEmnAXUpsmb6Op8G9drmLH0urWd3mvrcdhYWxrIWA8JfpVmNwEcNNW8YYEb5UZIy2HF72ZAVtCvRa1/DbcDMMIkqxMj20S2QdKMKmGyhBk20muVYBt0T7poV1/JgsazBb7We60pxfsgibqwTWIeOLc6SLO9V357b4+Isxl1nxPvzcq3PeYTv8YJ/HzPZ5fksgYiwPDKcV65NHE3tteHuH/RPqVXhB54XxiTtIY4jhcDg9VTluSyIRlqTOIixsTcmf/jNyuYFYJinmOe0j4caMKvv6EJHW1sQLF5ag/1E98e2/6TVcaUVfvIpC/xv8a242B0g0b6+64Id5wqxp0q9Eb64v8jzu8z22lgV2bTe6UqE5edKD8ggQa6rpF4mC/rrmQlI5ZW9bnTp8Dp3ALeWzEsjYlreOsymbh13WVuVYa7QYUKnFYAU6axPagjfyvvIYMDwBAqaU0ILaV1nwnM+zSC7w5BG3jpBG0r9ieD1yW+LENu+KrMghd5333x8gXYU0+Y1xPLIpxZg7JkYoAv2vqvS51nKqKBbvRgwfqt5H8BfVMVnqYcAAA=", "base64")).toString();
const LINK_JS = page(gunzipSync(Buffer.from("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", "base64")).toString(), js);
// ---- SSAI: 내 링크로 걸려 오는 영상 상담 ----
// 링크와 통화 기록만 DB(ssai_ 표)에 둔다. 영상과 소리는 손님과 폰 사이에서만 오가고 여기를 지나가지 않는다.
const SQLClient = (Bun as any).SQL;
const ssai = (() => {
  const RING = Number(env.SSAI_RING_MS ?? 40_000), ABC = "abcdefghijklmnopqrstuvwxyz234567";
  const LANGS = ["auto", "ko", "en", "vi", "ja", "zh"], CAMERAS = ["face", "mask", "back"];
  const client = (tls: any) => new SQLClient(env.SSAI_DATABASE_URL, { max: 4, idleTimeout: 60, connectionTimeout: 10, tls });
  let db: any = env.SSAI_DATABASE_URL ? client(env.SSAI_DATABASE_TLS === "off" ? false : { rejectUnauthorized: false }) : null;
  /** 암호화 접속을 먼저 쓰고, 서버가 지원하지 않을 때만 그냥 접속한다. */
  async function meet() {
    try { await db`select 1`; } catch (e: any) {
      if (env.SSAI_DATABASE_TLS || !/TLS|SSL/i.test(e.code + " " + e.message)) throw e;
      console.log("DB가 암호화 접속을 지원하지 않아 그냥 접속합니다");
      db.close?.().catch(() => {}); db = client(false); await db`select 1`;
    }
  }
  const sha = (s: string) => createHash("sha256").update(s).digest("hex");
  const word = (n: number) => [...crypto.getRandomValues(new Uint8Array(n))].map((b) => ABC[b & 31]).join("");
  const cut = (v: any, n: number) => (typeof v === "string" ? v.trim().slice(0, n) : "");

  // 표는 처음 쓸 때 한 번 만든다. 이미 있으면 그대로 둔다.
  let made: Promise<boolean> | null = null;
  const ready = () => {
    if (!db) return Promise.resolve(false);
    return (made ??= (async () => {
      await meet();
      await db`create table if not exists ssai_owners (id text primary key, name text not null default '', token text, created timestamptz not null default now(), seen timestamptz not null default now())`;
      await db`create table if not exists ssai_links (code text primary key, owner text not null references ssai_owners(id) on delete cascade, title text not null, camera text not null default 'face', lang text not null default 'auto', hours jsonb, say text not null default '', active boolean not null default true, removed boolean not null default false, created timestamptz not null default now(), edited timestamptz not null default now())`;
      await db`create index if not exists ssai_links_owner on ssai_links(owner)`;
      await db`create table if not exists ssai_calls (id text primary key, link text not null references ssai_links(code) on delete cascade, owner text not null references ssai_owners(id) on delete cascade, key text not null, lang text not null default 'ko', state text not null default 'ringing', contact text not null default '', message text not null default '', began timestamptz not null default now(), answered timestamptz, ended timestamptz, edited timestamptz not null default now())`;
      await db`create index if not exists ssai_calls_owner on ssai_calls(owner, edited)`;
      // 서버가 다시 시작되면 울리던 전화는 끝난 것이다.
      await db`update ssai_calls set state = case state when 'ringing' then 'missed' else 'ended' end, ended = now(), edited = now() where state in ('ringing', 'answered')`;
      return true;
    })().catch((e: any) => { console.error("SSAI 표 준비 실패:", e.message); made = null; return false; }));
  };

  // ---- 푸시 ----
  let account: any = null;
  try { account = env.FIREBASE_SERVICE_ACCOUNT ? JSON.parse(env.FIREBASE_SERVICE_ACCOUNT) : null; } catch { console.error("FIREBASE_SERVICE_ACCOUNT 형식이 올바르지 않습니다"); }
  let pass = { until: 0, token: "" };
  async function pushPass() {
    if (Date.now() < pass.until) return pass.token;
    const now = Math.floor(Date.now() / 1000), b = (o: any) => Buffer.from(JSON.stringify(o)).toString("base64url");
    const claim = b({ alg: "RS256", typ: "JWT" }) + "." + b({ iss: account.client_email, scope: "https://www.googleapis.com/auth/firebase.messaging", aud: "https://oauth2.googleapis.com/token", iat: now, exp: now + 3600 });
    const jwt = claim + "." + createSign("RSA-SHA256").update(claim).sign(account.private_key, "base64url");
    const res = await fetch("https://oauth2.googleapis.com/token", { method: "POST", body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion: jwt }), signal: AbortSignal.timeout(8000) });
    if (!res.ok) throw new Error("Google 인증 HTTP " + res.status);
    const o: any = await res.json();
    pass = { until: Date.now() + (o.expires_in - 600) * 1000, token: o.access_token };
    return pass.token;
  }
  /** 폰에 알린다. 보내지 못하면 false. 토큰이 죽었으면 지운다. */
  async function push(owner: string, token: string | null, data: Record<string, string>, seconds: number) {
    if (!token) return false;
    try {
      const body = JSON.stringify({ message: { token, data, android: { priority: "HIGH", ttl: seconds + "s" } } });
      if (env.SSAI_PUSH_URL) return (await fetch(env.SSAI_PUSH_URL, { method: "POST", body })).ok; // 시험용
      if (!account) return false;
      const res = await fetch("https://fcm.googleapis.com/v1/projects/" + account.project_id + "/messages:send", { method: "POST", headers: { authorization: "Bearer " + (await pushPass()), "content-type": "application/json" }, body, signal: AbortSignal.timeout(8000) });
      if (res.ok) return true;
      const why = await res.text();
      console.error("푸시 실패 HTTP", res.status, why.match(/"errorCode":\s*"(\w+)"/)?.[1] ?? "");
      if (res.status === 404 || why.includes("UNREGISTERED")) await db`update ssai_owners set token = null where id = ${owner} and token = ${token}`;
    } catch (e: any) { console.error("푸시 실패:", e.message); }
    return false;
  }
  let pushOk = !!env.SSAI_PUSH_URL;
  if (account && !pushOk) pushPass().then(() => { pushOk = true; }, (e) => console.error("푸시 준비 실패:", e.message));

  // ---- 지금 이어지는 전화 ----
  type Call = { id: string; owner: string; link: any; key: string; lang: string; state: string; guest: any; phone: any; ring?: any; leave: Record<string, any>; token: string | null };
  const calls = new Map<string, Call>();
  const live = (owner: string) => [...calls.values()].find((c) => c.owner === owner);
  const tell = (ws: any, o: any) => { try { ws?.send(JSON.stringify(o)); } catch {} };
  async function mark(id: string, state: string) {
    const done = state !== "answered";
    try {
      if (done) await db`update ssai_calls set state = ${state}, ended = now(), edited = now() where id = ${id} and ended is null`;
      else await db`update ssai_calls set state = 'answered', answered = now(), edited = now() where id = ${id}`;
    } catch (e: any) { console.error("기록 실패:", e.message); }
  }
  /** 전화를 끝낸다. state: missed, declined, cancelled, ended */
  function finish(c: Call, state: string) {
    if (calls.get(c.id) !== c) return;
    calls.delete(c.id);
    clearTimeout(c.ring); Object.values(c.leave).forEach(clearTimeout);
    const rang = c.state === "ringing";
    c.state = state;
    mark(c.id, state);
    tell(c.guest, { type: "over", state }); tell(c.phone, { type: "over", state });
    // 폰이 아직 이어지지 않았어도 벨을 멈춘다.
    if (rang && state !== "declined") push(c.owner, c.token, { type: "gone", call: c.id, state, link: c.link.code, title: c.link.title, lang: c.lang }, 600);
    setTimeout(() => { c.guest?.close(); c.phone?.close(); }, 500);
  }

  const seoul = (d = new Date()) => { const t = new Date(d.getTime() + 9 * 3600_000); return { day: t.getUTCDay(), at: t.toISOString().slice(11, 16) }; };
  function open(l: any) {
    const h = typeof l.hours === "string" ? JSON.parse(l.hours) : l.hours;
    if (!h) return true;
    const { day, at } = seoul(), over = h.from > h.to;
    if (!over) return h.days.includes(day) && at >= h.from && at < h.to;
    return (h.days.includes(day) && at >= h.from) || (h.days.includes((day + 6) % 7) && at < h.to);
  }
  const find = async (code: string) => (await db`select l.*, o.name, o.token from ssai_links l join ssai_owners o on o.id = l.owner where l.code = ${code} and not l.removed`)[0];
  const shown = (l: any) => ({ code: l.code, title: l.title, camera: l.camera, lang: l.lang, hours: typeof l.hours === "string" ? JSON.parse(l.hours) : l.hours, say: l.say, on: l.active, calls: Number(l.calls ?? 0) });

  let tries = new Map<string, number>(), triesAt = Date.now();
  function many(req: Request, server: any, kind: string, most: number) {
    if (Date.now() - triesAt > 60_000) { tries = new Map(); triesAt = Date.now(); }
    const k = kind + (req.headers.get("x-real-ip") ?? server.requestIP(req)?.address ?? "?"), n = (tries.get(k) ?? 0) + 1;
    tries.set(k, n);
    return n > most;
  }
  async function read(req: Request) {
    const raw = await req.text();
    if (raw.length > 8192) return null;
    try { const o = JSON.parse(raw); return o && typeof o === "object" ? o : null; } catch { return null; }
  }
  const ownerId = (secret: any) => (typeof secret === "string" && secret.length >= 32 && secret.length <= 200 ? sha("ssai-owner:" + secret) : "");

  // ---- 주인(폰) ----
  async function own(req: Request, path: string) {
    const id = ownerId((req.headers.get("authorization") ?? "").replace(/^Bearer /, ""));
    if (!id) return json({ error: "auth" }, 401);
    const body: any = req.method === "POST" ? await read(req) : {};
    if (!body) return json({ error: "bad request" }, 400);
    if (path === "/ssai/owner" && req.method === "POST") {
      const token = cut(body.token, 1000) || null;
      if (token) await db`update ssai_owners set token = null where token = ${token} and id <> ${id}`;
      await db`insert into ssai_owners (id, name, token) values (${id}, ${cut(body.name, 40)}, ${token}) on conflict (id) do update set name = excluded.name, token = coalesce(excluded.token, ssai_owners.token), seen = now()`;
      return json({ ok: true, push: pushOk });
    }
    const me = (await db`select * from ssai_owners where id = ${id}`)[0];
    if (!me) return json({ error: "unknown" }, 404);
    if (path === "/ssai/links" && req.method === "GET") {
      const rows = await db`select l.*, (select count(*) from ssai_calls c where c.link = l.code) as calls from ssai_links l where l.owner = ${id} and not l.removed order by l.created`;
      return json({ links: rows.map(shown) });
    }
    if (path === "/ssai/links" && req.method === "POST") {
      const title = cut(body.title, 40), camera = CAMERAS.includes(body.camera) ? body.camera : "face", lang = LANGS.includes(body.lang) ? body.lang : "auto";
      if (!title) return json({ error: "title" }, 400);
      let hours: any = null;
      if (body.hours) {
        const h = body.hours, t = /^([01]\d|2[0-3]):[0-5]\d$/, days = Array.isArray(h.days) ? h.days.filter((d: any) => Number.isInteger(d) && d >= 0 && d < 7) : [];
        if (!t.test(h.from) || !t.test(h.to) || h.from === h.to || !days.length) return json({ error: "hours" }, 400);
        hours = { days, from: h.from, to: h.to };
      }
      const say = cut(body.say, 200), on = body.on !== false;
      let code = cut(body.code, 8);
      if (code) {
        const r = await db`update ssai_links set title = ${title}, camera = ${camera}, lang = ${lang}, hours = ${hours}::jsonb, say = ${say}, active = ${on}, edited = now() where code = ${code} and owner = ${id} and not removed returning *`;
        return r[0] ? json({ link: shown(r[0]) }) : json({ error: "not found" }, 404);
      }
      if (Number((await db`select count(*) as n from ssai_links where owner = ${id} and not removed`)[0].n) >= 50) return json({ error: "too many" }, 409);
      code = word(8);
      const r = await db`insert into ssai_links (code, owner, title, camera, lang, hours, say, active) values (${code}, ${id}, ${title}, ${camera}, ${lang}, ${hours}::jsonb, ${say}, ${on}) returning *`;
      return json({ link: shown(r[0]) });
    }
    const gone = path.match(/^\/ssai\/links\/([a-z2-7]{8})$/);
    if (gone && req.method === "DELETE") {
      await db`update ssai_links set removed = true, active = false, edited = now() where code = ${gone[1]} and owner = ${id}`;
      return json({ ok: true });
    }
    if (path === "/ssai/calls" && req.method === "GET") {
      const since = new Date(Number(new URL(req.url).searchParams.get("since")) || 0);
      const rows = await db`select c.*, l.title from ssai_calls c join ssai_links l on l.code = c.link where c.owner = ${id} and c.edited > ${since} order by c.edited limit 200`;
      const t = (d: any) => (d ? new Date(d).getTime() : 0);
      return json({ calls: rows.map((c: any) => ({ id: c.id, link: c.link, title: c.title, lang: c.lang, state: c.state, contact: c.contact, message: c.message, began: t(c.began), answered: t(c.answered), ended: t(c.ended), edited: t(c.edited) })) });
    }
    if (path === "/ssai/test" && req.method === "POST") {
      const wait = Math.min(Math.max(Number(body.seconds) || 0, 0), 20);
      setTimeout(() => push(id, me.token, { type: "test", call: "test-" + word(8), title: "연습", lang: "ko" }, 30), wait * 1000);
      return json({ ok: !!me.token && pushOk });
    }
    return json({ error: "not found" }, 404);
  }

  // ---- 손님 ----
  const esc = (s: string) => s.replace(/[&<>"']/g, (c) => "&#" + c.charCodeAt(0) + ";");
  async function show(req: Request, code: string) {
    const l = await find(code);
    const d = l ? { code, name: l.name || "영상 상담", lang: l.lang, say: l.say, open: l.active && open(l), on: l.active } : { code, on: false, gone: true, name: "SSAI", lang: "auto", say: "" };
    const body = LINK_HTML.replace("@@TITLE", () => esc(d.name)).replace("@@TITLE", () => esc(d.name)).replace("@@DATA", () => JSON.stringify(d).replace(/</g, "\\u003c"));
    return new Response(body, { status: l ? 200 : 404, headers: { "content-type": html, "cache-control": "no-store", "x-content-type-options": "nosniff", "referrer-policy": "no-referrer" } });
  }
  async function dial(body: any) {
    const l = await find(cut(body.code, 8));
    if (!l) return json({ error: "gone" }, 404);
    if (!l.active || !open(l)) return json({ error: "closed" }, 409);
    if (live(l.owner)) return json({ error: "busy" }, 409);
    const lang = /^[a-z]{2}$/.test(body.lang) ? body.lang : "ko", id = word(16), key = word(32);
    const c: Call = { id, owner: l.owner, link: { code: l.code, title: l.title, camera: l.camera }, key, lang, state: "ringing", guest: null, phone: null, leave: {}, token: l.token };
    calls.set(id, c);
    try { await db`insert into ssai_calls (id, link, owner, key, lang) values (${id}, ${l.code}, ${l.owner}, ${sha(key)}, ${lang})`; }
    catch (e) { calls.delete(id); throw e; }
    c.ring = setTimeout(() => finish(c, "missed"), RING);
    c.leave.guest = setTimeout(() => { if (!c.guest) finish(c, "cancelled"); }, 10_000);
    const sent = await push(l.owner, l.token, { type: "call", call: id, link: l.code, title: l.title, camera: l.camera, lang }, 35);
    // 폰에 알리지 못했으면 기다리게 하지 않는다.
    if (!sent) finish(c, "missed");
    return json({ call: id, key, ringing: sent, seconds: RING / 1000 });
  }
  async function leave(body: any) {
    const contact = cut(body.contact, 100), text = cut(body.text, 1000);
    if (!contact || !text) return json({ error: "empty" }, 400);
    const l = await find(cut(body.code, 8));
    if (!l) return json({ error: "gone" }, 404);
    const lang = /^[a-z]{2}$/.test(body.lang) ? body.lang : "ko";
    let id = cut(body.call, 16);
    const r = id ? await db`update ssai_calls set contact = ${contact}, message = ${text}, edited = now() where id = ${id} and key = ${sha(cut(body.key, 32))} and link = ${l.code} returning id` : [];
    if (!r[0]) { id = word(16); await db`insert into ssai_calls (id, link, owner, key, lang, state, contact, message, ended) values (${id}, ${l.code}, ${l.owner}, ${sha(word(32))}, ${lang}, 'message', ${contact}, ${text}, now())`; }
    push(l.owner, l.token, { type: "message", call: id, title: l.title }, 86400);
    return json({ ok: true });
  }

  return {
    ready, state: async () => ({ db: await ready(), push: pushOk, calls: calls.size }),
    async fetch(req: Request, path: string, server: any): Promise<Response | undefined> {
      if (path === "/ssai/ws") return server.upgrade(req, { data: { code: "", ssai: true } as any }) ? undefined : new Response("websocket only", { status: 426 });
      if (path === "/ssai/link.js") return send(req, LINK_JS);
      if (!(await ready())) return json({ error: "not ready" }, 503);
      try {
        const m = path.match(/^\/v\/([a-z2-7]{8})\/?$/);
        if (m) return many(req, server, "v", 60) ? json({ error: "busy" }, 429) : await show(req, m[1]);
        if (path === "/ssai/call" && req.method === "POST") { if (many(req, server, "c", 6)) return json({ error: "wait" }, 429); const b = await read(req); return b ? await dial(b) : json({ error: "bad request" }, 400); }
        if (path === "/ssai/message" && req.method === "POST") { if (many(req, server, "m", 5)) return json({ error: "wait" }, 429); const b = await read(req); return b ? await leave(b) : json({ error: "bad request" }, 400); }
        if (many(req, server, "o", 120)) return json({ error: "wait" }, 429);
        return await own(req, path);
      } catch (e: any) { console.error("SSAI 오류:", e.message); return json({ error: "server" }, 500); }
    },
    open(ws: any) { ws.data.timer = setTimeout(() => { if (!ws.data.call) ws.terminate(); }, 10_000); },
    async message(ws: any, raw: any) {
      let m: any;
      try { m = JSON.parse(String(raw)); } catch { return ws.terminate(); }
      let c: Call | undefined = ws.data.call;
      if (!c) {
        if (m.type !== "join") return ws.terminate();
        c = calls.get(m.call);
        const role = m.role === "phone" ? "phone" : "guest";
        if (!c || (role === "phone" ? ownerId(m.secret) !== c.owner : m.key !== c.key)) { tell(ws, { type: "over", state: "gone" }); return ws.close(); }
        clearTimeout(ws.data.timer);
        const old = (c as any)[role];
        ws.data.call = c; ws.data.role = role; (c as any)[role] = ws;
        clearTimeout(c.leave[role]);
        if (old) { old.data.call = null; old.close(); }
        // 다시 들어온 쪽에는 지금 상태를 알려 준다. ice 는 서로 이어질 때만 준다.
        tell(ws, { type: "call", state: c.state, lang: c.lang, title: c.link.title, camera: c.link.camera, back: !!old || c.state === "answered", iceServers: c.state === "answered" ? await iceServers() : undefined });
        if (role === "phone" && c.state === "ringing") tell(c.guest, { type: "ringing" });
        return;
      }
      const role = ws.data.role;
      if (calls.get(c.id) !== c || (c as any)[role] !== ws) return;
      if (role === "phone" && c.state === "ringing") {
        if (m.type === "accept") {
          clearTimeout(c.ring); c.state = "answered"; mark(c.id, "answered");
          const ice = await iceServers();
          tell(c.guest, { type: "accepted", iceServers: ice }); tell(c.phone, { type: "accepted", iceServers: ice });
        } else if (m.type === "decline" || m.type === "hang") finish(c, "declined");
        return;
      }
      if (m.type === "hang") return finish(c, c.state === "ringing" ? "cancelled" : "ended");
      if (c.state === "answered" && ["signal", "caption", "camera", "again"].includes(m.type)) tell(role === "phone" ? c.guest : c.phone, m);
    },
    close(ws: any) {
      clearTimeout(ws.data.timer);
      const c: Call | null = ws.data.call, role = ws.data.role;
      if (!c || calls.get(c.id) !== c || (c as any)[role] !== ws) return;
      (c as any)[role] = null;
      // 손님이 울리는 중에 창을 닫으면 곧 끝낸다. 통화 중에는 망이 바뀌는 동안을 기다린다.
      if (role === "guest" && c.state === "ringing") c.leave.guest = setTimeout(() => finish(c, "cancelled"), 4000);
      else if (c.state === "answered") c.leave[role] = setTimeout(() => finish(c, "ended"), 20_000);
    },
  };
})();

const server = Bun.serve({
  port: Number(env.PORT ?? 3000),
  hostname: "0.0.0.0",
  idleTimeout: 60,
  maxRequestBodySize: 128 * 1024,
  async fetch(req, server) {
    const path = new URL(req.url).pathname;
    if (path === "/health") return json({ ok: true, phones: phones.size, ssai: await ssai.state() });
    if (path.startsWith("/ssai/") || path.startsWith("/v/")) return ssai.fetch(req, path, server);
    if (path === "/__hitel/phone") return server.upgrade(req, { data: { code: "" } as any }) ? undefined : new Response("websocket only", { status: 426 });
    if (path === "/__hitel/boot.js") return send(req, BOOTJS);
    if (path === "/sw.js") return send(req, SW);
    if (path === "/__hitel/ice") return limited(req, server) ? json({ error: "busy" }, 429) : json({ iceServers: await iceServers() });
    if (path === "/__hitel/connect" && req.method === "POST") return limited(req, server) ? json({ error: "busy" }, 429) : connect(req);
    if (/^[/]s[/][a-z2-7]{12}[/]?$/.test(path)) return send(req, BOOT);
    if (path === "/") return send(req, HOME);
    return json({ error: "not found" }, 404);
  },
  websocket: {
    maxPayloadLength: MAX_SDP * 2,
    idleTimeout: 70,
    open(ws: any) { if (ws.data.ssai) return ssai.open(ws); ws.data.timer = setTimeout(() => { if (!ws.data.code) ws.terminate(); }, 10_000); },
    async message(ws: any, raw: any) {
      if (ws.data.ssai) return ssai.message(ws, raw);
      let m: any;
      try { m = JSON.parse(String(raw)); } catch { return ws.terminate(); }
      if (!ws.data.code) {
        if (m.type !== "hello" || typeof m.secret !== "string" || m.secret.length < 32) return ws.terminate();
        clearTimeout(ws.data.timer);
        const code = (ws.data.code = codeOf(m.secret));
        const old = phones.get(code);
        phones.set(code, ws);
        old?.terminate();
        console.log("폰 연결", code);
        ws.send(JSON.stringify({ type: "ready", iceServers: await iceServers() }));
      } else if (m.type === "answer") {
        const w = waiting.get(m.id);
        if (w?.code === ws.data.code) w.resolve({ sdp: m.sdp, error: m.error });
      }
    },
    close(ws: any) {
      if (ws.data.ssai) return ssai.close(ws);
      clearTimeout(ws.data.timer);
      if (ws.data.code && phones.get(ws.data.code) === ws) { phones.delete(ws.data.code); console.log("폰 끊김", ws.data.code); }
    },
  },
});
console.log("연결 서버 시작 :" + server.port);
ssai.ready();
