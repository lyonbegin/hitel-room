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
      await ssaiManage.tables(db);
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
    ready, tidy: () => { if (made) ssaiManage.tidy(db).catch(() => {}); }, state: async () => ({ db: await ready(), push: await pushReady(), calls: calls.size }),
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
        const ip = req.headers.get("x-real-ip") ?? server.requestIP(req)?.address ?? "";
        if (path.startsWith("/admin/api/")) return many(req, server, "a", 300) ? json({ error: "잠시 후 다시 시도해 주세요" }, 429) : await ssaiManage.admin(db, req, new URL(req.url), ip, push, ssaiHome.fresh);
        if (ssaiManage.mine.has(path)) {
          const id = ownerId((req.headers.get("authorization") ?? "").replace(/^Bearer /, ""));
          if (!id) return json({ error: "auth" }, 401);
          return many(req, server, "p", 120) ? json({ error: "잠시 후 다시 시도해 주세요" }, 429) : await ssaiManage.app(db, req, path, id, ip);
        }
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
