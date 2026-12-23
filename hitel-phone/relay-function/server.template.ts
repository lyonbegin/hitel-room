// 폰과 브라우저를 처음 한 번 이어 주는 서버. 영상, API, 방 신호는 지나가지 않는다.
import { createHash, randomUUID } from "node:crypto";
import { gzipSync } from "node:zlib";

const env = Bun.env;
const MAX_SDP = 64 * 1024;
const STUN = (env.STUN_URLS ?? "stun:stun.cloudflare.com:3478,stun:stun.l.google.com:19302").split(",").map((s) => s.trim()).filter(Boolean);
const phones = new Map<string, any>();
const waiting = new Map<string, { resolve: (v: any) => void; code: string }>();

const page = (raw: string, type: string) => ({ type, raw, gz: gzipSync(raw), etag: '"' + createHash("sha256").update(raw).digest("hex").slice(0, 16) + '"' });
const html = "text/html; charset=utf-8", js = "text/javascript; charset=utf-8";
const HOME = page(`@@HOME`, html);
const BOOT = page(`@@BOOT`, html);
const BOOTJS = page(`@@JS`, js);
const SW = page(`@@SW`, js);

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

const server = Bun.serve({
  port: Number(env.PORT ?? 3000),
  hostname: "0.0.0.0",
  idleTimeout: 60,
  maxRequestBodySize: 128 * 1024,
  async fetch(req, server) {
    const path = new URL(req.url).pathname;
    if (path === "/health") return json({ ok: true, phones: phones.size });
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
