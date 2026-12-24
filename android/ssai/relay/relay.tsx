// 폰과 브라우저를 처음 한 번 이어 주는 서버. 영상, API, 방 신호는 지나가지 않는다.
import { createHash, createSign, randomUUID } from "node:crypto";
import { gzipSync } from "node:zlib";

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

// ---- SSAI 푸시: Firebase 열쇠는 여기에만 있다. SSAI 서버가 서명한 부탁만 들어준다. ----
const twice = (url: string, o: any) => fetch(url, o).catch((e) => { if (e.name === "TimeoutError") throw e; return fetch(url, o); });
const push = (() => {
  const SSAI = env.SSAI_SERVER ?? "https://ssai-production.up.railway.app";
  let account: any = null;
  try { account = env.FIREBASE_SERVICE_ACCOUNT ? JSON.parse(env.FIREBASE_SERVICE_ACCOUNT) : null; } catch { console.error("FIREBASE_SERVICE_ACCOUNT 형식이 올바르지 않습니다"); }
  let pass = { until: 0, token: "" };
  async function google() {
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
  // SSAI 서버의 공개 열쇠. 맞지 않으면 바뀌었을 수 있으니 다시 받되 자주 묻지는 않는다.
  let known: CryptoKey | null = null, asked = 0;
  async function server(again: boolean) {
    if ((!known || again) && Date.now() - asked > (known ? 30_000 : 1000)) {
      asked = Date.now();
      const o: any = await (await fetch(SSAI + "/ssai/key", { signal: AbortSignal.timeout(6000) })).json();
      known = await crypto.subtle.importKey("spki", Buffer.from(o.key, "base64"), "Ed25519", false, ["verify"]);
    }
    return known;
  }
  async function signed(raw: string, sign: string) {
    for (const again of [false, true]) {
      const k = await server(again).catch(() => null);
      if (k && (await crypto.subtle.verify("Ed25519", k, Buffer.from(sign, "base64"), Buffer.from(raw)).catch(() => false))) return true;
    }
    return false;
  }
  return {
    ready: async () => { if (env.SSAI_PUSH_URL) return true; if (!account) return false; try { await google(); return true; } catch (e: any) { console.error("푸시 준비 실패:", e.message); return false; } },
    async take(req: Request) {
      const raw = await req.text();
      if (raw.length > 8192) return json({ error: "too large" }, 413);
      if (!(await signed(raw, req.headers.get("x-ssai-sign") ?? ""))) return json({ error: "sign" }, 401);
      const m = JSON.parse(raw);
      if (Math.abs(Date.now() - m.at) > 120_000) return json({ error: "old" }, 401);
      const body = JSON.stringify({ message: { token: m.token, data: m.data, android: { priority: "HIGH", ttl: m.seconds + "s" } } });
      try {
        if (env.SSAI_PUSH_URL) return json({ ok: (await twice(env.SSAI_PUSH_URL, { method: "POST", body })).ok }); // 시험용
        if (!account) return json({ error: "no account" }, 503);
        const res = await twice("https://fcm.googleapis.com/v1/projects/" + account.project_id + "/messages:send", { method: "POST", headers: { authorization: "Bearer " + (await google()), "content-type": "application/json" }, body, signal: AbortSignal.timeout(8000) });
        if (res.ok) return json({ ok: true });
        const why = await res.text(), code = why.match(/"errorCode":\s*"(\w+)"/)?.[1] ?? "";
        console.error("푸시 실패 HTTP", res.status, code);
        return json({ error: "HTTP " + res.status + " " + code, gone: code === "UNREGISTERED" }, 502);
      } catch (e: any) { console.error("푸시 실패:", e.message); return json({ error: "failed" }, 502); }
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
    if (path === "/health") return json({ ok: true, phones: phones.size, push: await push.ready() });
    if (path === "/ssai/push" && req.method === "POST") return push.take(req);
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
    open(ws: any) { ws.data.timer = setTimeout(() => { if (!ws.data.code) ws.terminate(); }, 10_000); },
    async message(ws: any, raw: any) {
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
      clearTimeout(ws.data.timer);
      if (ws.data.code && phones.get(ws.data.code) === ws) { phones.delete(ws.data.code); console.log("폰 끊김", ws.data.code); }
    },
  },
});
console.log("연결 서버 시작 :" + server.port);
