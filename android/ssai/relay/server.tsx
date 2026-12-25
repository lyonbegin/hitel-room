// SSAI 서버: 내 링크, 전화 울리기, 기록. build.py 가 만든다.
import { createHash } from "node:crypto";
import { gunzipSync, gzipSync } from "node:zlib";

const env = Bun.env;
const page = (raw: string, type: string) => ({ type, raw, gz: gzipSync(raw), etag: '"' + createHash("sha256").update(raw).digest("hex").slice(0, 16) + '"' });
const html = "text/html; charset=utf-8";
const LINK_HTML = gunzipSync(Buffer.from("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", "base64")).toString();
const LINK_JS = page(gunzipSync(Buffer.from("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", "base64")).toString(), "text/javascript; charset=utf-8");
function send(req: Request, p: any) {
  const headers: Record<string, string> = { "content-type": p.type, etag: p.etag, "cache-control": "no-cache", "x-content-type-options": "nosniff", "referrer-policy": "no-referrer", vary: "accept-encoding" };
  if (req.headers.get("if-none-match") === p.etag) return new Response(null, { status: 304, headers });
  if (!(req.headers.get("accept-encoding") ?? "").includes("gzip")) return new Response(p.raw, { headers });
  return new Response(p.gz, { headers: { ...headers, "content-encoding": "gzip" } });
}
const json = (body: any, status = 200) => Response.json(body, { status, headers: { "cache-control": "no-store" } });

// ---- 홈: 무엇을 어떤 모양으로 몇 번째에 보일지, 누르면 어떤 스킬로 이어질지, 그 스킬이 공유되어 있는지를 DB가 정한다. ----
// 앱은 GET /ssai/home 으로 받아 그대로 그린다. 첫 내용은 앱에 예비로 든 것과 같은 home.json 이고, 표가 비어 있을 때만 넣는다.
const SEED: any = JSON.parse(gunzipSync(Buffer.from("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", "base64")).toString());
const ssaiHome = (() => {
  let kept: { until: number; page: any } | null = null;
  const parse = (v: any) => (typeof v === "string" ? JSON.parse(v) : v);
  async function tables(db: any) {
    await db`create table if not exists ssai_apps (id text primary key, name text not null, package text not null default '')`;
    // shared: none 아직 없음, shared 공유됨(file 을 내려준다), stopped 문제가 있어 멈춤
    await db`create table if not exists ssai_skills (id text primary key, place int not null default 0, category text not null, app text not null references ssai_apps(id), title text not null, goal text not null, answer boolean not null default true, shared text not null default 'none' check (shared in ('none', 'shared', 'stopped')), file text not null default '', edited timestamptz not null default now())`;
    await db`create table if not exists ssai_home (id text primary key, place int not null, kind text not null, shown boolean not null default true, starts date, ends date, body jsonb not null, edited timestamptz not null default now())`;
    await db.begin(async (t: any) => {
      await t`lock table ssai_home in exclusive mode`;
      if (Number((await t`select count(*) as n from ssai_home`)[0].n)) return;
      for (const a of SEED.apps) await t`insert into ssai_apps (id, name, package) values (${a.id}, ${a.name}, ${a.package}) on conflict (id) do nothing`;
      for (const [i, s] of SEED.skills.entries()) await t`insert into ssai_skills (id, place, category, app, title, goal, answer) values (${s.id}, ${(i + 1) * 10}, ${s.category}, ${s.app}, ${s.title}, ${s.goal}, ${s.answer}) on conflict (id) do nothing`;
      for (const [i, s] of SEED.sections.entries()) { const { id, kind, ...body } = s; await t`insert into ssai_home (id, place, kind, body) values (${id}, ${(i + 1) * 10}, ${kind}, ${JSON.stringify(body)}::text::jsonb)`; }
    });
  }
  async function make(db: any) {
    if (kept && kept.until > Date.now()) return kept.page;
    const apps = await db`select id, name, package from ssai_apps order by id`;
    const skills = await db`select id, category, app, title, goal, answer, shared, extract(epoch from edited)::bigint as edited from ssai_skills order by place, id`;
    const rows = await db`select id, kind, body from ssai_home where shown and (starts is null or starts <= (now() at time zone 'Asia/Seoul')::date) and (ends is null or ends >= (now() at time zone 'Asia/Seoul')::date) order by place, id`;
    const doc = { apps: apps.map((a: any) => ({ ...a })), skills: skills.map((s: any) => ({ ...s, edited: Number(s.edited) })), sections: rows.map((r: any) => ({ id: r.id, kind: r.kind, ...parse(r.body) })) };
    const p = page(JSON.stringify(doc), "application/json; charset=utf-8");
    kept = { until: Date.now() + Number(env.SSAI_HOME_KEEP_MS ?? 20_000), page: p };
    return p;
  }
  async function file(db: any, id: string) {
    const r = (await db`select file from ssai_skills where id = ${id} and shared = 'shared' and file <> ''`)[0];
    return r ? new Response(r.file, { headers: { "content-type": "text/markdown; charset=utf-8", "cache-control": "no-cache", "x-content-type-options": "nosniff" } }) : json({ error: "not shared" }, 404);
  }
  return { tables, make, file };
})();

// ---- SSAI: 내 링크로 걸려 오는 영상 상담 ----
// 링크와 통화 기록만 DB(ssai_ 표)에 둔다. 영상과 소리는 손님과 폰 사이에서만 오가고 여기를 지나가지 않는다.
const SQLClient = (Bun as any).SQL;
/** 쉬던 연결이 하필 그때 끊기면 한 번 더 보낸다. 같은 알림이 두 번 가도 폰은 한 번만 울린다. */
const twice = (url: string, o: any) => fetch(url, o).catch((e) => { if (e.name === "TimeoutError") throw e; return fetch(url, o); });
const ssai = (() => {
  const RELAY = env.SSAI_RELAY ?? "https://hitel-relay-production.up.railway.app";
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
      await db`create table if not exists ssai_server (id int primary key, secret text not null, public text not null)`;
      await ssaiHome.tables(db);
      await own_key();
      // 서버가 다시 시작되면 울리던 전화는 끝난 것이다.
      await db`update ssai_calls set state = case state when 'ringing' then 'missed' else 'ended' end, ended = now(), edited = now() where state in ('ringing', 'answered')`;
      return true;
    })().catch((e: any) => { console.error("SSAI 표 준비 실패:", e.message); made = null; return false; }));
  };

  // ---- 푸시와 TURN: 열쇠는 hitel-relay 에만 있다. 여기서는 서명한 부탁만 보낸다. ----
  let signer: { key: CryptoKey; pub: string } | null = null;
  /** 이 서버의 서명 열쇠. 처음 한 번 만들어 DB에 두고, 공개 쪽만 /ssai/key 로 보여 준다. */
  async function own_key() {
    if (signer) return signer;
    const pair: any = await crypto.subtle.generateKey("Ed25519", true, ["sign", "verify"]), b64 = async (f: "pkcs8" | "spki", k: CryptoKey) => Buffer.from(await crypto.subtle.exportKey(f, k)).toString("base64");
    await db`insert into ssai_server (id, secret, public) values (1, ${await b64("pkcs8", pair.privateKey)}, ${await b64("spki", pair.publicKey)}) on conflict (id) do nothing`;
    const row = (await db`select secret, public from ssai_server where id = 1`)[0];
    return (signer = { key: await crypto.subtle.importKey("pkcs8", Buffer.from(row.secret, "base64"), "Ed25519", false, ["sign"]), pub: row.public });
  }
  /** 폰에 알린다. 보내지 못하면 false. 토큰이 죽었으면 지운다. */
  async function push(owner: string, token: string | null, data: Record<string, string>, seconds: number) {
    if (!token) return false;
    try {
      const body = JSON.stringify({ at: Date.now(), token, data, seconds });
      const sign = Buffer.from(await crypto.subtle.sign("Ed25519", (await own_key()).key, Buffer.from(body))).toString("base64");
      const res = await twice(RELAY + "/ssai/push", { method: "POST", headers: { "content-type": "application/json", "x-ssai-sign": sign }, body, signal: AbortSignal.timeout(12_000) });
      const o: any = await res.json().catch(() => ({}));
      if (res.ok && o.ok) return true;
      console.error("푸시 실패 HTTP", res.status, o.error ?? "");
      if (o.gone) await db`update ssai_owners set token = null where id = ${owner} and token = ${token}`;
    } catch (e: any) { console.error("푸시 실패:", e.message); }
    return false;
  }
  let seen = { until: 0, ok: false };
  async function pushReady() {
    if (Date.now() < seen.until) return seen.ok;
    try { const o: any = await (await fetch(RELAY + "/health", { signal: AbortSignal.timeout(6000) })).json(); seen = { until: Date.now() + (o.push ? 300_000 : 5000), ok: o.push === true }; }
    catch { seen = { until: Date.now() + 5000, ok: false }; }
    return seen.ok;
  }
  let ice: { until: number; list: any[] } = { until: 0, list: [] };
  async function iceServers() {
    if (Date.now() < ice.until) return ice.list;
    try { const o: any = await (await fetch(RELAY + "/__hitel/ice", { signal: AbortSignal.timeout(6000) })).json(); if (o.iceServers?.length) ice = { until: Date.now() + 600_000, list: o.iceServers }; }
    catch (e: any) { console.error("TURN 정보를 받지 못함:", e.message); }
    return ice.list.length ? ice.list : [{ urls: ["stun:stun.cloudflare.com:3478", "stun:stun.l.google.com:19302"] }];
  }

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
      return json({ ok: true, push: await pushReady() });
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
      return json({ ok: !!me.token && (await pushReady()) });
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
    ready, state: async () => ({ db: await ready(), push: await pushReady(), calls: calls.size }),
    async fetch(req: Request, path: string, server: any): Promise<Response | undefined> {
      if (path === "/ssai/ws") return server.upgrade(req, { data: { code: "", ssai: true } as any }) ? undefined : new Response("websocket only", { status: 426 });
      if (path === "/ssai/link.js") return send(req, LINK_JS);
      if (!(await ready())) return json({ error: "not ready" }, 503);
      if (path === "/ssai/key") return json({ key: signer!.pub });
      try {
        const m = path.match(/^\/v\/([a-z2-7]{8})\/?$/);
        if (m) return many(req, server, "v", 60) ? json({ error: "busy" }, 429) : await show(req, m[1]);
        if (path === "/ssai/call" && req.method === "POST") { if (many(req, server, "c", 6)) return json({ error: "wait" }, 429); const b = await read(req); return b ? await dial(b) : json({ error: "bad request" }, 400); }
        if (path === "/ssai/message" && req.method === "POST") { if (many(req, server, "m", 5)) return json({ error: "wait" }, 429); const b = await read(req); return b ? await leave(b) : json({ error: "bad request" }, 400); }
        if (path === "/ssai/home" && req.method === "GET") return many(req, server, "h", 60) ? json({ error: "wait" }, 429) : send(req, await ssaiHome.make(db));
        const skill = path.match(/^\/ssai\/skills\/([a-z0-9-]{1,40})$/);
        if (skill && req.method === "GET") return many(req, server, "h", 60) ? json({ error: "wait" }, 429) : await ssaiHome.file(db, skill[1]);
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
    if (path === "/health") return json({ ok: true, ssai: await ssai.state() });
    if (path.startsWith("/ssai/") || path.startsWith("/v/")) return ssai.fetch(req, path, server);
    return json({ error: "not found" }, 404);
  },
  websocket: {
    maxPayloadLength: 128 * 1024,
    idleTimeout: 70,
    open: (ws: any) => ssai.open(ws),
    message: (ws: any, raw: any) => ssai.message(ws, raw),
    close: (ws: any) => ssai.close(ws),
  },
});
console.log("SSAI 서버 시작 :" + server.port);
ssai.ready();
