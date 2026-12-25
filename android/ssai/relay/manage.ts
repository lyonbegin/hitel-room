// ---- 관리: 계정, 기기, 앱 버전, 공지, 문의, 오류, 스킬 심사와 성공률, 크루, 홈을 관리자가 고친다. ----
// 앱은 폰마다 만든 비밀값(links와 같은 것)으로 자기 기기를 알리고, 로그인하면 그 기기가 계정에 붙는다.
const ADMIN: Record<string, any> = { "/admin": page(@@ADMIN_HTML, "text/html; charset=utf-8"), "/admin/app.js": page(@@ADMIN_JS, "text/javascript; charset=utf-8"), "/admin/style.css": page(@@ADMIN_CSS, "text/css; charset=utf-8") };
const SECTORS: any = JSON.parse(@@CATALOG).sectors;
class Stop extends Error { constructor(public status: number, message: string) { super(message); } }
const ssaiManage = (() => {
  const bad = (m: string) => new Stop(400, m), sha = (s: string) => createHash("sha256").update(s).digest("hex");
  const token = () => Buffer.from(crypto.getRandomValues(new Uint8Array(32))).toString("base64url");
  const text = (x: any, max: number) => String(x ?? "").trim().slice(0, max), js = (x: any) => JSON.stringify(x ?? null);
  const parse = (v: any) => (typeof v === "string" ? JSON.parse(v) : v);
  const num = (x: any, lo: number, hi: number) => { const n = Math.floor(Number(x)); if (!Number.isFinite(n) || n < lo || n > hi) throw bad("숫자를 확인해 주세요"); return n; };
  const link = (x: any) => { const s = text(x, 500); if (s && (!/^https:\/\//.test(s) || !URL.canParse(s))) throw bad("주소는 https://로 시작해야 해요"); return s; };
  const passRule = (p: any) => { if (typeof p !== "string" || p.length < 8 || p.length > 100) throw bad("비밀번호는 8자 이상이어야 해요"); return p; };
  const loginRule = (s: any) => { const v = String(s ?? "").trim().toLowerCase(); if (!/^[a-z0-9][a-z0-9._@+-]{3,59}$/.test(v)) throw bad("아이디는 영문 소문자와 숫자로 4자 이상이어야 해요"); return v; };
  const day = (x: any) => { const s = text(x, 10); if (!s) return null; if (!/^\d{4}-\d\d-\d\d$/.test(s) || isNaN(+new Date(s))) throw bad("날짜를 확인해 주세요"); return s; };
  const slots = (goal: string) => [...goal.matchAll(/\{([^{}]+)\}/g)].map((m) => m[1]);
  const squash = (s: string) => s.toLowerCase().replace(/[\s\p{P}]+/gu, "");
  async function body(req: Request, max = 200_000): Promise<any> {
    if (Number(req.headers.get("content-length") ?? 0) > max) throw new Stop(413, "보낸 자료가 너무 커요");
    const raw = await req.text(); if (raw.length > max) throw new Stop(413, "보낸 자료가 너무 커요");
    try { const o = JSON.parse(raw); if (o && typeof o === "object") return o; } catch {}
    throw bad("형식이 맞지 않아요");
  }
  const hits = new Map<string, { n: number; until: number }>();
  function slow(key: string, max: number, minutes: number) {
    const now = Date.now(), h = hits.get(key);
    if (hits.size > 20000) for (const [k, v] of hits) if (v.until < now) hits.delete(k);
    if (!h || h.until < now) { hits.set(key, { n: 1, until: now + minutes * 60000 }); return; }
    if (++h.n > max) throw new Stop(429, "잠시 후 다시 시도해 주세요");
  }
  const FLAGS: Record<string, string> = { signup: "회원가입", share: "스킬 공유 신청", ask: "문의 보내기" };
  /** 구글이 준 신분증을 구글의 공개 열쇠로 확인한다. 우리 Firebase 프로젝트의 앱이 받은 것만 통하고, 폰 번호가 적혀 있으면 그 폰이어야 한다. */
  const PROJECT = env.SSAI_GOOGLE_PROJECT ?? "852479918652", KEYS = env.SSAI_GOOGLE_KEYS ?? "https://www.googleapis.com/oauth2/v3/certs";
  let certs: { until: number; keys: any[] } = { until: 0, keys: [] };
  async function google(raw: any, owner: string) {
    const no = new Stop(401, "구글 로그인을 확인하지 못했어요. 다시 해 주세요"), [h, p, s] = String(raw ?? "").split(".");
    if (!s || String(raw).length > 5000) throw no;
    let head: any, o: any; try { head = JSON.parse(Buffer.from(h, "base64url").toString()); o = JSON.parse(Buffer.from(p, "base64url").toString()); } catch { throw no; }
    if (head.alg !== "RS256") throw no;
    let jwk = certs.keys.find((k) => k.kid === head.kid);
    if (!jwk || Date.now() > certs.until) {
      slow("google-keys", 30, 1);
      const r = await fetch(KEYS, { signal: AbortSignal.timeout(8000) }).catch(() => null); if (!r?.ok) throw new Stop(503, "구글에 연결하지 못했어요. 잠시 후 다시 해 주세요");
      certs = { until: Date.now() + 3600_000, keys: ((await r.json()) as any).keys }; jwk = certs.keys.find((k) => k.kid === head.kid);
    }
    if (!jwk) throw no;
    const key = await crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
    if (!(await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, Buffer.from(s, "base64url"), Buffer.from(h + "." + p)))) throw no;
    const now = Date.now() / 1000;
    if (!["https://accounts.google.com", "accounts.google.com"].includes(o.iss) || typeof o.aud !== "string" || !o.aud.startsWith(PROJECT + "-") || !(o.exp > now - 60) || !(o.iat < now + 300) || (o.nonce !== undefined && o.nonce !== owner) || !/^\d{5,30}$/.test(o.sub ?? "")) throw no;
    return { sub: o.sub as string, email: o.email_verified === true ? text(o.email, 100).toLowerCase() : "", name: text(o.name, 30) || "구글 사용자" };
  }
  let blank: Promise<string> | null = null;
  const fake = () => (blank ??= Bun.password.hash("없는 계정일 때도 같은 시간이 걸리게 한다"));

  async function tables(db: any) {
    await db`create table if not exists ssai_accounts (id uuid primary key default gen_random_uuid(), login text not null unique, pass text not null, name text not null default '', status text not null default 'active', memo text not null default '', created timestamptz not null default now(), last timestamptz)`;
    await db`alter table ssai_accounts add column if not exists google text unique`;
    await db`alter table ssai_accounts add column if not exists email text not null default ''`;
    await db`alter table ssai_owners add column if not exists account uuid references ssai_accounts(id) on delete set null`;
    for (const c of ["model", "android", "app_name"]) await db.unsafe(`alter table ssai_owners add column if not exists ${c} text not null default ''`);
    await db`alter table ssai_owners add column if not exists app_code int not null default 0`;
    await db`create index if not exists ssai_owners_account on ssai_owners(account)`;
    await db`create table if not exists ssai_backups (account uuid primary key references ssai_accounts(id) on delete cascade, data jsonb not null, phone text not null default '', at timestamptz not null default now())`;
    await db`create table if not exists ssai_settings (key text primary key, value jsonb not null)`;
    await db`create table if not exists ssai_versions (code int primary key, name text not null, url text not null default '', note text not null default '', required boolean not null default false, shown boolean not null default true, created timestamptz not null default now())`;
    await db`create table if not exists ssai_notices (id serial primary key, title text not null, body text not null default '', shown boolean not null default true, created timestamptz not null default now())`;
    await db`create table if not exists ssai_tickets (id serial primary key, owner text not null references ssai_owners(id) on delete cascade, account uuid references ssai_accounts(id) on delete cascade, body text not null, reply text not null default '', app_name text not null default '', created timestamptz not null default now(), replied timestamptz)`;
    await db`create table if not exists ssai_errors (id bigserial primary key, owner text not null default '', app_name text not null default '', phone text not null default '', message text not null, stack text not null default '', created timestamptz not null default now())`;
    // 고객이 공유하겠다고 올린 스킬. 관리자가 확인하고 공개해야 다른 사람에게 내려간다.
    await db`create table if not exists ssai_shares (id serial primary key, account uuid references ssai_accounts(id) on delete set null, app text not null, package text not null, goal text not null, file text not null, app_version text not null default '', phone text not null default '', status text not null default 'wait', note text not null default '', skill text, created timestamptz not null default now())`;
    await db`create table if not exists ssai_runs (skill text not null references ssai_skills(id) on delete cascade, app_version text not null, phone text not null, good int not null default 0, failed int not null default 0, stuck text not null default '', at timestamptz not null default now(), primary key (skill, app_version, phone))`;
    await db`create table if not exists ssai_admins (id serial primary key, login text not null unique, pass text not null, role text not null default 'viewer', created timestamptz not null default now(), last timestamptz)`;
    await db`create table if not exists ssai_admin_sessions (hash text primary key, admin int not null references ssai_admins(id) on delete cascade, until timestamptz not null)`;
    await db`create table if not exists ssai_audit (id bigserial primary key, admin text not null, action text not null, target text not null default '', detail jsonb not null default '{}', at timestamptz not null default now())`;
    await db`alter table ssai_admins add column if not exists account uuid unique references ssai_accounts(id) on delete cascade`;
    await db`create table if not exists ssai_admin_keys (hash text primary key, admin int not null references ssai_admins(id) on delete cascade, until timestamptz not null)`;
    await setup(db);
  }
  /** 들어와 있는 관리자가 아무도 없을 때만, 누르면 바로 열리는 주소를 로그에 적는다. 하루 동안 다섯 번까지. 아이디와 비밀번호는 없다. */
  let first = { hash: "", until: 0, left: 0 };
  async function setup(db: any) {
    if (Number((await db`select (select count(*) from ssai_admin_sessions where until > now()) + (select count(*) from ssai_admins where role = 'owner' and account is not null) as n`)[0].n)) return;
    const code = env.SSAI_SETUP_CODE || token().slice(0, 32);
    first = { hash: sha(code), until: Date.now() + 86400_000, left: 5 };
    if (!env.SSAI_SETUP_CODE) console.log("관리 화면 열기: /admin#in=" + code);
  }
  /** 한 번 쓰고 버리는 열쇠. 관리자의 앱이나 이미 열린 관리 화면이 다른 기기를 열 때 만든다. */
  async function pass(db: any, admin: number, minutes: number) { const t = token(); await db`delete from ssai_admin_keys where until < now()`; await db`insert into ssai_admin_keys values (${sha(t)}, ${admin}, now() + ${minutes} * interval '1 minute')`; return "/admin#in=" + t; }
  const settings = async (db: any) => { const v = parse((await db`select value from ssai_settings where key = 'app'`)[0]?.value) ?? {}; return { closed: !!v.closed, closed_note: v.closed_note ?? "", flags: Object.fromEntries(Object.keys(FLAGS).map((k) => [k, v.flags?.[k] !== false])) as Record<string, boolean> }; };

  // ---- 앱 ----
  const mine = new Set(["/ssai/hello", "/ssai/signup", "/ssai/login", "/ssai/google", "/ssai/logout", "/ssai/password", "/ssai/leave", "/ssai/backup", "/ssai/desk", "/ssai/tickets", "/ssai/errors", "/ssai/skills/share", "/ssai/skills/result", "/ssai/skills/mine"]);
  const kinds = new Set(["open", "link", "search", "shortcut", "tap", "hold", "type", "enter", "scroll", "back", "home"]);
  /** 올린 스킬을 기계가 먼저 본다. 개인정보로 보이는 것과 돈을 다루는 앱은 받지 않는다. */
  function inspect(file: string) {
    const part = file.split("```ssai-steps")[1]?.split("\n```")[0], pkg = file.match(/^\s*package:\s*([\w.]+)\s*$/m)?.[1] ?? "";
    let o: any; try { o = JSON.parse(part ?? ""); } catch { throw bad("앱 조작 순서가 들어 있는 스킬이 아니에요"); }
    const goal = text(o.goal, 300), app = text(o.app, 60);
    if (!app || !goal || !/^[A-Za-z]\w*(\.\w+)+$/.test(pkg) || !Array.isArray(o.steps) || !o.steps.length || o.steps.length > 40 || !o.steps.every((s: any) => kinds.has(s?.kind))) throw bad("스킬 내용이 맞지 않아요");
    if (/bank|card|wallet|securities|toss|kakaopay|payco|authenticator|\bpass\b|은행|증권|카드|페이$/i.test(pkg + " " + app)) throw bad("은행, 결제, 인증 앱의 스킬은 공유할 수 없어요");
    if (/(\+?82[- ]?|0)1[016789][- .]?\d{3,4}[- .]?\d{4}|[\w.+-]+@[\w-]+\.[a-z]{2,}|\d{6}-?[1-4]\d{6}/i.test(part!)) throw bad("전화번호나 이메일처럼 보이는 글이 들어 있어요. 빈칸으로 바꾼 뒤 공유해 주세요");
    return { app, pkg, goal, answer: o.answer === true, steps: o.steps };
  }
  /** 앱에 보이는 계정. 구글 계정은 아이디 대신 이메일을 보여 준다. */
  const card = (a: any) => ({ login: a.google && a.email ? a.email : a.login, name: a.name, google: !!a.google, admin: !!a.admin });
  async function app(db: any, req: Request, path: string, owner: string, ip: string): Promise<Response> {
    const at = req.method + " " + path, seen = async () => (await db`select o.account, a.login, a.name, a.status, a.google, a.email, exists(select 1 from ssai_admins d where d.account = a.id) as admin, o.app_name, o.model from ssai_owners o left join ssai_accounts a on a.id = o.account where o.id = ${owner}`)[0];
    if (at === "POST /ssai/errors") {
      slow("err:" + ip, 30, 10); const b = await body(req, 60_000);
      await db`insert into ssai_errors (owner, app_name, phone, message, stack) values (${owner}, ${text(b.app, 40)}, ${text(b.phone, 100)}, ${text(b.message, 300) || "알 수 없음"}, ${text(b.stack, 6000)})`;
      return json({ ok: true });
    }
    if (at === "POST /ssai/hello") {
      const b = await body(req, 4000), code = Math.max(0, Math.min(1e6, Number(b.code) || 0));
      await db`insert into ssai_owners (id, model, android, app_code, app_name) values (${owner}, ${text(b.model, 80)}, ${text(b.android, 20)}, ${code}, ${text(b.app, 40)}) on conflict (id) do update set model = excluded.model, android = excluded.android, app_code = excluded.app_code, app_name = excluded.app_name, seen = now()`;
      const me = await seen(), set = await settings(db);
      if (me.account) await db`update ssai_accounts set last = now() where id = ${me.account}`;
      const rows = await db`select code, name, url, note, required from ssai_versions where shown and code > ${code} order by code desc`;
      const notices = await db`select id, title, body, extract(epoch from created)::bigint as at from ssai_notices where shown order by id desc limit 20`;
      const replies = await db`select id, body, reply, extract(epoch from replied)::bigint as at from ssai_tickets where replied is not null and (owner = ${owner} or account = ${me.account ?? null}) order by id desc limit 20`;
      return json({ ...set, account: me.account ? card(me) : null, notices: notices.map((n: any) => ({ ...n, at: Number(n.at) })), replies: replies.map((n: any) => ({ ...n, at: Number(n.at) })), update: rows[0] ? { ...rows[0], required: rows.some((r: any) => r.required) } : null });
    }
    const me = await seen();
    if (!me) throw new Stop(409, "앱을 다시 열어 주세요");
    const enter = async (id: string) => { await db`update ssai_owners set account = ${id}, seen = now() where id = ${owner}`; await db`update ssai_accounts set last = now() where id = ${id}`; return json({ account: card((await db`select login, name, google, email, exists(select 1 from ssai_admins d where d.account = ssai_accounts.id) as admin from ssai_accounts where id = ${id}`)[0]) }); };
    if (at === "POST /ssai/signup") {
      if (!(await settings(db)).flags.signup) throw new Stop(403, "지금은 새로 가입할 수 없어요");
      slow("signup:" + ip, 10, 60);
      const b = await body(req, 4000), login = loginRule(b.login), pass = passRule(b.password), name = text(b.name, 30); if (!name) throw bad("이름을 적어 주세요");
      const r = (await db`insert into ssai_accounts (login, pass, name) values (${login}, ${await Bun.password.hash(pass)}, ${name}) on conflict (login) do nothing returning id`)[0];
      if (!r) throw new Stop(409, "이미 있는 아이디예요");
      return enter(r.id);
    }
    if (at === "POST /ssai/login") {
      const b = await body(req, 4000), login = String(b.login ?? "").trim().toLowerCase().slice(0, 60), k = "login:" + login + ":" + ip; slow(k, 8, 10); slow("login:" + ip, 60, 10);
      const a = (await db`select id, pass, status from ssai_accounts where login = ${login}`)[0], ok = await Bun.password.verify(String(b.password ?? ""), a?.pass ?? (await fake()));
      if (!a || !ok) throw new Stop(401, "아이디나 비밀번호가 맞지 않아요");
      if (a.status !== "active") throw new Stop(403, "이용이 멈춘 계정이에요. 문의해 주세요");
      hits.delete(k); return enter(a.id);
    }
    if (at === "POST /ssai/google") {
      slow("google:" + ip, 30, 10); const g = await google((await body(req, 8000)).token, owner), has = (await db`select id, status from ssai_accounts where google = ${g.sub}`)[0];
      if (has) { if (has.status !== "active") throw new Stop(403, "이용이 멈춘 계정이에요. 문의해 주세요"); await db`update ssai_accounts set email = ${g.email} where id = ${has.id}`; return enter(has.id); }
      // 아이디로 로그인해 둔 폰이면 그 계정에 구글을 잇는다. 이메일이 같다는 이유만으로 남의 계정에 잇지 않는다.
      if (me.account && me.status === "active" && !me.google) { await db`update ssai_accounts set google = ${g.sub}, email = ${g.email} where id = ${me.account} and google is null`; return enter(me.account); }
      if (!(await settings(db)).flags.signup) throw new Stop(403, "지금은 새로 가입할 수 없어요");
      const r = (await db`insert into ssai_accounts (login, pass, name, google, email) values (${"g-" + g.sub}, ${await Bun.password.hash(token())}, ${g.name}, ${g.sub}, ${g.email}) on conflict do nothing returning id`)[0] ?? (await db`select id from ssai_accounts where google = ${g.sub}`)[0];
      return enter(r.id);
    }
    if (at === "GET /ssai/tickets") { const rows = await db`select id, body, reply, extract(epoch from created)::bigint as at from ssai_tickets where owner = ${owner} or account = ${me.account ?? null} order by id desc limit 30`; return json({ rows: rows.map((r: any) => ({ ...r, at: Number(r.at) })) }); }
    if (at === "POST /ssai/tickets") {
      if (!(await settings(db)).flags.ask) throw new Stop(403, "지금은 문의를 받을 수 없어요");
      slow("ask:" + owner, 5, 60); const b = await body(req, 10_000), t = text(b.body, 2000); if (!t) throw bad("내용을 적어 주세요");
      await db`insert into ssai_tickets (owner, account, body, app_name) values (${owner}, ${me.account ?? null}, ${t}, ${me.app_name})`; return json({ ok: true });
    }
    // 동의한 폰만 보낸다: 스킬 번호, 성공 여부, 막힌 단계의 번호, 앱 버전, 기종
    if (at === "POST /ssai/skills/result") {
      slow("run:" + owner, 60, 10); const b = await body(req, 2000), id = text(b.skill, 40), good = b.ok === true ? 1 : 0;
      if (!(await db`select 1 from ssai_skills where id = ${id}`)[0]) throw new Stop(404, "없는 스킬이에요");
      await db`insert into ssai_runs (skill, app_version, phone, good, failed, stuck) values (${id}, ${text(b.version, 40)}, ${me.model}, ${good}, ${1 - good}, ${good ? "" : text(b.step, 40)}) on conflict (skill, app_version, phone) do update set good = ssai_runs.good + ${good}, failed = ssai_runs.failed + ${1 - good}, stuck = case when ${good} = 1 then ssai_runs.stuck else excluded.stuck end, at = now()`;
      return json({ ok: true });
    }
    if (!me.account || me.status !== "active") throw new Stop(401, "로그인이 필요해요");
    if (at === "POST /ssai/logout") { await db`update ssai_owners set account = null where id = ${owner}`; return json({ ok: true }); }
    const check = async (p: any) => { slow("pass:" + me.account, 8, 10); if (!(await Bun.password.verify(String(p ?? ""), (await db`select pass from ssai_accounts where id = ${me.account}`)[0].pass))) throw new Stop(403, "지금 비밀번호가 맞지 않아요"); };
    if (at === "POST /ssai/password") {
      const b = await body(req, 4000); await check(b.old);
      await db`update ssai_accounts set pass = ${await Bun.password.hash(passRule(b.password))} where id = ${me.account}`;
      await db`update ssai_owners set account = null where account = ${me.account} and id <> ${owner}`; return json({ ok: true });
    }
    if (at === "POST /ssai/leave") { const b = await body(req, 8000); if (b.google && me.google) { if ((await google(b.google, owner)).sub !== me.google) throw new Stop(403, "지금 로그인한 구글 계정이 아니에요"); } else await check(b.password); await db`delete from ssai_accounts where id = ${me.account}`; return json({ ok: true }); }
    if (at === "POST /ssai/desk") { slow("desk:" + owner, 20, 10); const d = (await db`select id from ssai_admins where account = ${me.account}`)[0]; if (!d) throw new Stop(403, "관리자 계정이 아니에요"); return json({ url: await pass(db, d.id, 5) }); }
    if (at === "GET /ssai/backup") { const r = (await db`select data, phone, extract(epoch from at)::bigint as at from ssai_backups where account = ${me.account}`)[0]; return json(r ? { data: parse(r.data), phone: r.phone, at: Number(r.at) } : { data: null }); }
    if (at === "POST /ssai/backup") {
      slow("back:" + me.account, 20, 60); const b = await body(req, 2_000_000); if (!b.data || typeof b.data !== "object") throw bad("형식이 맞지 않아요");
      await db`insert into ssai_backups (account, data, phone) values (${me.account}, ${js(b.data)}::text::jsonb, ${me.model}) on conflict (account) do update set data = excluded.data, phone = excluded.phone, at = now()`; return json({ ok: true });
    }
    if (at === "GET /ssai/skills/mine") return json({ rows: (await db`select id, app, goal, status, note from ssai_shares where account = ${me.account} order by id desc limit 50`).map((r: any) => ({ ...r })) });
    if (at === "POST /ssai/skills/share") {
      if (!(await settings(db)).flags.share) throw new Stop(403, "지금은 공유 신청을 받지 않아요");
      slow("share:" + me.account, 20, 60); const b = await body(req, 150_000), file = String(b.file ?? "").slice(0, 100_000), s = inspect(file);
      await db`delete from ssai_shares where account = ${me.account} and status = 'wait' and package = ${s.pkg} and goal = ${s.goal}`;
      await db`insert into ssai_shares (account, app, package, goal, file, app_version, phone) values (${me.account}, ${s.app}, ${s.pkg}, ${s.goal}, ${file}, ${text(b.version, 40)}, ${me.model})`; return json({ ok: true });
    }
    throw new Stop(404, "없는 주소예요");
  }

  // ---- 관리자 ----
  const RANK: Record<string, number> = { viewer: 0, editor: 1, owner: 2 };
  const cookie = (v: string, age: number) => `ssai_admin=${v}; Path=/admin; HttpOnly; SameSite=Strict; Max-Age=${age}${env.SSAI_INSECURE_COOKIE ? "" : "; Secure"}`;
  const done = (x: any = {}, h: Record<string, string> = {}) => Response.json({ ok: true, ...x }, { headers: { "cache-control": "no-store", ...h } });
  async function enter(db: any, id: number) {
    const t = token(); await db`delete from ssai_admin_sessions where until < now()`;
    await db`insert into ssai_admin_sessions values (${sha(t)}, ${id}, now() + interval '365 days')`; await db`update ssai_admins set last = now() where id = ${id}`;
    return done({}, { "set-cookie": cookie(t, 365 * 86400) });
  }
  const KINDS = ["topics", "shortcuts", "recent", "shared", "photos", "compare", "heading", "hero", "rows", "people", "near", "snaps", "tiles", "watch", "mine", "directory"];
  /** 홈 칸 하나를 저장하기 전에, 없는 스킬이나 빈칸이 안 맞는 카드가 없는지 본다. */
  async function section(db: any, kind: string, b: any) {
    if (!KINDS.includes(kind)) throw bad("없는 모양이에요");
    if (!b || typeof b !== "object" || Array.isArray(b) || js(b).length > 100_000) throw bad("칸 내용을 확인해 주세요");
    delete b.id; delete b.kind;
    const skills = new Map((await db`select id, goal, title from ssai_skills`).map((s: any) => [s.id, s]));
    const walk = (v: any) => {
      if (Array.isArray(v)) return v.forEach(walk);
      if (!v || typeof v !== "object") return;
      if (typeof v.photo === "string" && v.photo && !/^[a-z0-9-]{1,40}$/.test(v.photo)) link(v.photo);
      if (Array.isArray(v.use)) for (const u of v.use) {
        const s: any = skills.get(u?.skill); if (!s) throw bad("없는 스킬이 연결돼 있어요: " + u?.skill);
        const want = slots(s.goal), got = Object.keys(u.values ?? {});
        if (want.length !== got.length || want.some((k) => !text(u.values[k], 200))) throw bad(`‘${s.title}’ 스킬의 빈칸을 모두 채워 주세요: ${want.join(", ")}`);
      }
      Object.values(v).forEach(walk);
    };
    walk(b); return b;
  }
  /** 이 스킬을 쓰는 홈 칸들 */
  const usedBy = async (db: any, id: string) => (await db`select id, body from ssai_home`).filter((r: any) => js(parse(r.body)).includes(`"skill":${js(id)}`)).map((r: any) => r.id);

  async function admin(db: any, req: Request, url: URL, ip: string, push: (owner: string, token: string | null, data: Record<string, string>, seconds: number) => Promise<boolean>, changed: () => void): Promise<Response> {
    const path = url.pathname.slice("/admin/api".length).replace(/\/+$/, ""), m = req.method;
    if (m !== "GET" && req.headers.get("x-ssai-admin") !== "1") throw new Stop(403, "허용되지 않은 요청이에요");
    const key = (req.headers.get("cookie") ?? "").match(/ssai_admin=([\w-]+)/)?.[1];
    const a = key ? (await db`select a.id, a.login, a.role, a.account from ssai_admin_sessions s join ssai_admins a on a.id = s.admin where s.hash = ${sha(key)} and s.until > now()`)[0] : null;
    if (path === "/state") return done({ admin: a && { login: a.login, role: a.role, linked: !!a.account }, flags: FLAGS });
    if (path === "/enter" && m === "POST") {
      slow("enter:" + ip, 20, 10); const h = sha(String((await body(req, 4000)).code ?? "").trim());
      const k = (await db`delete from ssai_admin_keys where hash = ${h} and until > now() returning admin`)[0]; if (k) return enter(db, k.admin);
      if (!first.hash || h !== first.hash || first.left < 1 || Date.now() > first.until) throw new Stop(403, "지났거나 이미 쓴 주소예요"); first.left--;
      const id = await db.begin(async (t: any) => { await t`lock table ssai_admins in exclusive mode`; return ((await t`select id from ssai_admins where role = 'owner' order by id limit 1`)[0] ?? (await t`insert into ssai_admins (login, pass, role) values ('사장님', '', 'owner') returning id`)[0]).id; });
      return enter(db, id);
    }
    if (!a) throw new Stop(401, "로그인이 필요해요");
    const need = (r: string) => { if (RANK[a.role] < RANK[r]) throw new Stop(403, r === "owner" ? "소유자만 할 수 있어요" : "보기만 할 수 있는 계정이에요"); };
    const log = (action: string, target: any = "", detail: any = {}) => db`insert into ssai_audit (admin, action, target, detail) values (${a.login}, ${action}, ${String(target)}, ${js(detail)}::text::jsonb)`;
    if (m !== "GET" && path !== "/logout" && path !== "/pass") need("editor");
    const id = decodeURIComponent(path.split("/")[2] ?? ""), at = m + " " + path.replace(/^(\/(?:accounts|notices|tickets|versions|admins|shares|skills|apps|home|sectors))\/[^/]+/, "$1/*");
    const uuid = () => { if (!/^[0-9a-f-]{36}$/.test(id)) throw new Stop(404, "없는 계정이에요"); return id; };
    const slug = (x: any) => { const s = text(x, 40); if (!/^[a-z0-9][a-z0-9-]{0,39}$/.test(s)) throw bad("번호는 영문 소문자, 숫자, -로 적어 주세요"); return s; };
    const p = Math.max(1, Number(url.searchParams.get("page")) || 1), off = (p - 1) * 30, q = "%" + (url.searchParams.get("q") ?? "").trim().replace(/[\\%_]/g, "\\$&") + "%";
    const paged = (rows: any) => done({ rows: rows.map((r: any) => ({ ...r })), page: p, total: Number(rows[0]?.total ?? 0) }), all = (rows: any) => rows.map((r: any) => ({ ...r }));
    switch (at) {
      case "POST /logout": await db`delete from ssai_admin_sessions where hash = ${sha(key!)}`; return done({}, { "set-cookie": cookie("", 0) });
      case "POST /pass": slow("pass:" + a.id, 20, 10); await log("다른 기기 열기"); return done({ url: await pass(db, a.id, 10) });
      case "GET /overview": {
        const n = (await db`select (select count(*) from ssai_accounts)::int accounts, (select count(*) from ssai_accounts where created > now() - interval '7 days')::int fresh, (select count(*) from ssai_owners)::int devices, (select count(*) from ssai_owners where seen > now() - interval '24 hours')::int active,
          (select count(*) from ssai_shares where status = 'wait')::int shares, (select count(*) from ssai_tickets where replied is null)::int tickets, (select count(*) from ssai_errors where created > now() - interval '24 hours')::int errors, (select count(*) from ssai_skills)::int skills, (select count(*) from ssai_skills where shared = 'shared')::int shared,
          (select count(*) from ssai_links where not removed)::int links, (select count(*) from ssai_calls)::int calls, (select count(*) from ssai_versions)::int versions, pg_database_size(current_database())::float8 bytes`)[0];
        const days = await db`select to_char(d, 'MM-DD') as day, count(c.id)::int calls from generate_series((now() at time zone 'Asia/Seoul')::date - 13, (now() at time zone 'Asia/Seoul')::date, interval '1 day') d left join ssai_calls c on (c.began at time zone 'Asia/Seoul')::date = d::date group by d order by d`;
        const broken = await db`select s.id, s.title, sum(r.good)::int good, sum(r.failed)::int failed from ssai_runs r join ssai_skills s on s.id = r.skill where s.shared <> 'stopped' group by s.id having sum(r.failed) >= 3 and sum(r.failed) > sum(r.good)`;
        return done({ ...n, days: all(days), broken: all(broken) });
      }
      case "GET /accounts": return paged(await db`select a.id, a.login, a.name, a.status, a.email, a.google is not null as google, a.created, a.last, (select count(*) from ssai_owners o where o.account = a.id)::int devices, count(*) over() total from ssai_accounts a where a.login ilike ${q} or a.name ilike ${q} or a.email ilike ${q} order by a.created desc limit 30 offset ${off}`);
      case "GET /accounts/*": {
        const r = (await db`select id, login, name, status, memo, email, google is not null as google, created, last from ssai_accounts where id = ${uuid()}`)[0]; if (!r) throw new Stop(404, "없는 계정이에요");
        // 통화 내용은 서버에 없고, 관리자에게는 개수만 보인다.
        return done({ ...r, devices: all(await db`select left(id, 8) as id, model, android, app_name, seen, (select count(*) from ssai_links l where l.owner = o.id and not l.removed)::int links, (select count(*) from ssai_calls c where c.owner = o.id)::int calls from ssai_owners o where account = ${id} order by seen desc`), shares: all(await db`select id, app, goal, status, created from ssai_shares where account = ${id} order by id desc limit 20`), tickets: all(await db`select id, body, reply, created from ssai_tickets where account = ${id} order by id desc limit 10`), backup: (await db`select at, phone from ssai_backups where account = ${id}`)[0] ?? null });
      }
      case "PATCH /accounts/*": {
        const b = await body(req), old = (await db`select name, status, memo from ssai_accounts where id = ${uuid()}`)[0]; if (!old) throw new Stop(404, "없는 계정이에요");
        const v: any = { name: "name" in b ? text(b.name, 30) : old.name, status: "status" in b ? (b.status === "blocked" ? "blocked" : "active") : old.status, memo: "memo" in b ? text(b.memo, 1000) : old.memo };
        if (v.status === "blocked") { if ((await db`select 1 from ssai_admins where account = ${id}`)[0]) throw bad("관리자 계정이에요. 먼저 관리자에서 빼 주세요"); await db`update ssai_owners set account = null where account = ${id}`; }
        await db`update ssai_accounts set name = ${v.name}, status = ${v.status}, memo = ${v.memo} where id = ${id}`;
        await log("계정 수정", id, Object.fromEntries(Object.entries(v).filter(([k, x]) => x !== old[k]))); return done();
      }
      case "POST /accounts/*/password": { const b = await body(req), r = await db`update ssai_accounts set pass = ${await Bun.password.hash(passRule(b.password))} where id = ${uuid()} returning id`; if (!r[0]) throw new Stop(404, "없는 계정이에요"); await db`update ssai_owners set account = null where account = ${id}`; await log("고객 비밀번호 재설정", id); return done(); }
      case "POST /accounts/*/signout": await db`update ssai_owners set account = null where account = ${uuid()}`; await log("모든 기기 로그아웃", id); return done();
      case "DELETE /accounts/*": { need("owner"); const r = (await db`delete from ssai_accounts where id = ${uuid()} returning login`)[0]; if (!r) throw new Stop(404, "없는 계정이에요"); await log("계정 삭제", r.login); return done(); }
      case "GET /devices": return paged(await db`select left(o.id, 8) as id, o.name as shop, o.model, o.android, o.app_name, o.app_code, o.created, o.seen, o.token is not null as push, coalesce(nullif(a.email, ''), a.login) as login, a.id as account, count(*) over() total from ssai_owners o left join ssai_accounts a on a.id = o.account where o.model ilike ${q} or a.login ilike ${q} or a.email ilike ${q} or o.app_name ilike ${q} or o.name ilike ${q} order by o.seen desc limit 30 offset ${off}`);
      case "GET /app": return done({ set: await settings(db), versions: all(await db`select v.*, (select count(*) from ssai_owners o where o.app_code = v.code)::int devices from ssai_versions v order by code desc`) });
      case "PUT /app": { const b = await body(req), v = { closed: !!b.closed, closed_note: text(b.closed_note, 300), flags: Object.fromEntries(Object.keys(FLAGS).map((k) => [k, !!b.flags?.[k]])) }; await db`insert into ssai_settings values ('app', ${js(v)}::text::jsonb) on conflict (key) do update set value = excluded.value`; await log("앱 설정 변경", "", v); return done(); }
      case "POST /versions": {
        const b = await body(req), c = num(b.code, 1, 1e6), name = text(b.name, 40), u = link(b.url); if (!name) throw bad("버전 이름을 적어 주세요"); if (b.required && !u) throw bad("꼭 해야 하는 업데이트에는 받을 주소가 필요해요");
        await db`insert into ssai_versions (code, name, url, note, required, shown) values (${c}, ${name}, ${u}, ${text(b.note, 1000)}, ${!!b.required}, ${b.shown !== false}) on conflict (code) do update set name = excluded.name, url = excluded.url, note = excluded.note, required = excluded.required, shown = excluded.shown`; await log("앱 버전 저장", c, { name, required: !!b.required }); return done();
      }
      case "DELETE /versions/*": await db`delete from ssai_versions where code = ${num(id, 1, 1e6)}`; await log("앱 버전 삭제", id); return done();
      case "GET /notices": return done({ rows: all(await db`select * from ssai_notices order by id desc limit 100`) });
      case "POST /notices": case "PUT /notices/*": {
        const b = await body(req), t = text(b.title, 100), s = text(b.body, 3000), shown = b.shown !== false; if (!t) throw bad("제목을 적어 주세요");
        if (m === "POST") await db`insert into ssai_notices (title, body, shown) values (${t}, ${s}, ${shown})`; else await db`update ssai_notices set title = ${t}, body = ${s}, shown = ${shown} where id = ${num(id, 1, 1e9)}`;
        await log(m === "POST" ? "공지 등록" : "공지 수정", t);
        let sent = 0;
        if (b.push && shown) { need("owner"); slow("push", 5, 60); const to = await db`select id, token from ssai_owners where token is not null and app_code >= 20`; for (let i = 0; i < to.length; i += 20) sent += (await Promise.all(to.slice(i, i + 20).map((o: any) => push(o.id, o.token, { type: "notice", title: t.slice(0, 100), text: s.slice(0, 300) }, 86400)))).filter(Boolean).length; await log("공지 알림 보냄", t, { sent }); }
        return done({ sent });
      }
      case "DELETE /notices/*": await db`delete from ssai_notices where id = ${num(id, 1, 1e9)}`; await log("공지 삭제", id); return done();
      case "GET /tickets": return done({ rows: all(await db`select t.id, t.body, t.reply, t.app_name, t.created, t.replied, t.account, coalesce(nullif(a.email, ''), a.login) as login, a.name, o.model from ssai_tickets t join ssai_owners o on o.id = t.owner left join ssai_accounts a on a.id = t.account order by (t.replied is null) desc, t.id desc limit 100`) });
      case "PUT /tickets/*": { const t = text((await body(req)).reply, 2000); if (!t) throw bad("답변을 적어 주세요"); await db`update ssai_tickets set reply = ${t}, replied = now() where id = ${num(id, 1, 1e9)}`; await log("문의 답변", id); return done(); }
      case "GET /errors": return paged(await db`select id, app_name, phone, message, stack, created, count(*) over() total from ssai_errors where message ilike ${q} or app_name ilike ${q} or phone ilike ${q} order by id desc limit 30 offset ${off}`);
      // 스킬
      case "GET /skills": return done({ apps: all(await db`select p.*, (select count(*) from ssai_skills s where s.app = p.id)::int skills from ssai_apps p order by name`), rows: all(await db`select s.id, s.place, s.category, s.app, p.name as app_name, p.package, s.title, s.goal, s.answer, s.shared, s.file <> '' as has, s.edited, coalesce(sum(r.good), 0)::int good, coalesce(sum(r.failed), 0)::int failed from ssai_skills s join ssai_apps p on p.id = s.app left join ssai_runs r on r.skill = s.id group by s.id, p.id order by s.place, s.id`) });
      case "GET /skills/*": { const s = (await db`select * from ssai_skills where id = ${id}`)[0]; if (!s) throw new Stop(404, "없는 스킬이에요"); return done({ ...s, used: await usedBy(db, id), runs: all(await db`select app_version, phone, good, failed, stuck, at from ssai_runs where skill = ${id} order by at desc limit 50`) }); }
      case "POST /skills": case "PUT /skills/*": {
        const b = await body(req), sid = m === "POST" ? slug(b.id) : id, old = (await db`select goal, app, shared, file from ssai_skills where id = ${sid}`)[0];
        if (m === "POST" ? old : !old) throw new Stop(m === "POST" ? 409 : 404, m === "POST" ? "이미 있는 번호예요" : "없는 스킬이에요");
        const v = { category: text(b.category, 20), app: text(b.app, 40), title: text(b.title, 60), goal: text(b.goal, 300), answer: !!b.answer, place: num(b.place ?? 1000, 0, 1e6) };
        if (!v.category || !v.title || !v.goal) throw bad("분류, 이름, 할 일을 적어 주세요");
        if (!(await db`select 1 from ssai_apps where id = ${v.app}`)[0]) throw bad("앱을 골라 주세요");
        if (new Set(slots(v.goal)).size !== slots(v.goal).length) throw bad("같은 빈칸을 두 번 쓸 수 없어요");
        if (old && slots(old.goal).sort().join() !== slots(v.goal).sort().join()) { const u = await usedBy(db, sid); if (u.length) throw bad("홈에서 쓰는 스킬이라 빈칸 이름을 바꿀 수 없어요. 먼저 홈의 카드에서 빼 주세요: " + u.join(", ")); }
        // 할 일이나 앱이 달라지면 배운 순서가 맞지 않으므로 공유를 거둔다.
        const same = old && squash(old.goal) === squash(v.goal) && old.app === v.app;
        await db`insert into ssai_skills (id, place, category, app, title, goal, answer) values (${sid}, ${v.place}, ${v.category}, ${v.app}, ${v.title}, ${v.goal}, ${v.answer}) on conflict (id) do update set place = excluded.place, category = excluded.category, app = excluded.app, title = excluded.title, goal = excluded.goal, answer = excluded.answer, edited = now()`;
        if (old && !same) await db`update ssai_skills set shared = 'none', file = '' where id = ${sid}`;
        await log("스킬 저장", sid, v); changed(); return done({ unshared: !!old && !same && old.shared === "shared" });
      }
      case "POST /skills/*/share": {
        const to = text((await body(req)).shared, 10), s = (await db`select file from ssai_skills where id = ${id}`)[0]; if (!s) throw new Stop(404, "없는 스킬이에요");
        if (!["none", "shared", "stopped"].includes(to)) throw bad("상태를 확인해 주세요"); if (to === "shared" && !s.file) throw bad("아직 배운 순서가 없어요. 고객이 올린 스킬을 심사에서 공개하면 공유돼요");
        await db`update ssai_skills set shared = ${to}, edited = now() where id = ${id}`; await log({ none: "스킬 공유 끄기", shared: "스킬 공유", stopped: "스킬 중지" }[to]!, id); changed(); return done();
      }
      case "DELETE /skills/*": { const u = await usedBy(db, id); if (u.length) throw bad("홈에서 쓰는 스킬이에요. 먼저 홈의 카드에서 빼 주세요: " + u.join(", ")); await db`delete from ssai_skills where id = ${id}`; await log("스킬 삭제", id); changed(); return done(); }
      case "GET /shares": return done({ rows: all(await db`select s.id, s.app, s.package, s.goal, s.file, s.app_version, s.phone, s.status, s.note, s.skill, s.created, coalesce(nullif(a.email, ''), a.login) as login from ssai_shares s left join ssai_accounts a on a.id = s.account order by (s.status = 'wait') desc, s.id desc limit 100`) });
      case "POST /shares/*": {
        const b = await body(req), s = (await db`select * from ssai_shares where id = ${num(id, 1, 1e9)}`)[0]; if (!s) throw new Stop(404, "없는 신청이에요"); if (s.status !== "wait") throw new Stop(409, "이미 처리했어요");
        if (!b.ok) { const why = text(b.note, 300); if (!why) throw bad("돌려보내는 까닭을 적어 주세요"); await db`update ssai_shares set status = 'no', note = ${why} where id = ${s.id}`; await log("스킬 돌려보냄", s.id, { why }); return done(); }
        inspect(s.file);
        // 같은 앱의 같은 일은 하나로 합친다.
        const sid = await db.begin(async (t: any) => {
          const rows = await t`select s.id, s.goal, p.id as app, p.name, p.package from ssai_skills s join ssai_apps p on p.id = s.app`;
          let k = rows.find((r: any) => squash(r.goal) === squash(s.goal) && (r.package ? r.package === s.package : squash(r.name) === squash(s.app))), pid = k?.app, one = k?.id;
          if (k && !k.package) await t`update ssai_apps set package = ${s.package} where id = ${pid}`;
          if (!k) {
            pid = (await t`select id from ssai_apps where package = ${s.package}`)[0]?.id;
            if (!pid) { pid = "app-" + sha(s.package).slice(0, 10); await t`insert into ssai_apps values (${pid}, ${s.app}, ${s.package}) on conflict (id) do nothing`; }
            one = "s-" + s.id; await t`insert into ssai_skills (id, place, category, app, title, goal, answer) values (${one}, 1000, ${text(b.category, 20) || "그 밖"}, ${pid}, ${text(b.title, 60) || s.goal.slice(0, 60)}, ${s.goal}, ${JSON.parse(s.file.split("```ssai-steps")[1].split("\n```")[0]).answer === true})`;
          }
          await t`update ssai_skills set file = ${s.file}, shared = 'shared', edited = now() where id = ${one}`; await t`delete from ssai_runs where skill = ${one}`;
          await t`update ssai_shares set status = 'yes', skill = ${one} where id = ${s.id}`; return one;
        });
        await log("스킬 공개", sid, { share: s.id }); changed(); return done({ skill: sid });
      }
      case "POST /apps": case "PUT /apps/*": {
        const b = await body(req), pid = m === "POST" ? slug(b.id) : id, name = text(b.name, 40), pkg = text(b.package, 120); if (!name) throw bad("앱 이름을 적어 주세요"); if (pkg && !/^[A-Za-z]\w*(\.\w+)+$/.test(pkg)) throw bad("패키지 이름을 확인해 주세요");
        const has = (await db`select package from ssai_apps where id = ${pid}`)[0]; if (m === "POST" ? has : !has) throw new Stop(409, m === "POST" ? "이미 있는 번호예요" : "없는 앱이에요");
        await db`insert into ssai_apps values (${pid}, ${name}, ${pkg}) on conflict (id) do update set name = excluded.name, package = excluded.package`; await log("앱 저장", pid, { name, package: pkg }); changed(); return done();
      }
      case "DELETE /apps/*": { if ((await db`select 1 from ssai_skills where app = ${id} limit 1`)[0]) throw bad("이 앱을 쓰는 스킬이 있어요"); await db`delete from ssai_apps where id = ${id}`; await log("앱 삭제", id); changed(); return done(); }
      // 홈
      case "GET /home": return done({ rows: (await db`select id, place, kind, shown, to_char(starts, 'YYYY-MM-DD') as starts, to_char(ends, 'YYYY-MM-DD') as ends, body, edited from ssai_home order by place, id`).map((r: any) => ({ ...r, body: parse(r.body) })), skills: all(await db`select s.id, s.title, s.goal, p.name as app from ssai_skills s join ssai_apps p on p.id = s.app order by s.place, s.id`) });
      case "POST /home/*": {
        const ids = (await body(req)).ids; if (!Array.isArray(ids)) throw bad("순서를 확인해 주세요"); const now = (await db`select id from ssai_home`).map((r: any) => r.id);
        if (ids.length !== now.length || new Set(ids).size !== ids.length || ids.some((x: any) => !now.includes(x))) throw new Stop(409, "다른 사람이 홈을 고쳤어요. 다시 불러와 주세요");
        await db.begin(async (t: any) => { for (const [i, x] of ids.entries()) await t`update ssai_home set place = ${(i + 1) * 10} where id = ${x}`; }); await log("홈 순서 변경"); changed(); return done();
      }
      case "POST /home": case "PUT /home/*": {
        const b = await body(req), hid = m === "POST" ? slug(b.id) : id, old = (await db`select kind from ssai_home where id = ${hid}`)[0]; if (m === "POST" ? old : !old) throw new Stop(409, m === "POST" ? "이미 있는 번호예요" : "없는 칸이에요");
        const kind = old?.kind ?? text(b.kind, 20), v = await section(db, kind, b.body), s = day(b.starts), e = day(b.ends); if (s && e && s > e) throw bad("끝나는 날이 시작하는 날보다 빨라요");
        if (m === "POST") await db`insert into ssai_home (id, place, kind, shown, starts, ends, body) values (${hid}, ${num(b.place ?? 5, 0, 1e6)}, ${kind}, ${b.shown !== false}, ${s}::date, ${e}::date, ${js(v)}::text::jsonb)`;
        else await db`update ssai_home set shown = ${b.shown !== false}, starts = ${s}::date, ends = ${e}::date, body = ${js(v)}::text::jsonb, edited = now() where id = ${hid}`;
        await log(m === "POST" ? "홈 칸 추가" : "홈 칸 수정", hid); changed(); return done();
      }
      case "DELETE /home/*": { if ((await db`select kind from ssai_home where id = ${id}`)[0]?.kind === "topics") throw bad("분야 칸은 지울 수 없어요. 숨기기를 써 주세요"); await db`delete from ssai_home where id = ${id}`; await log("홈 칸 삭제", id); changed(); return done(); }
      // 채용 화면의 추천 크루
      case "GET /sectors": return done({ rows: (await db`select * from ssai_sectors order by place, id`).map((r: any) => ({ ...r, crews: parse(r.crews) })) });
      case "POST /sectors": case "PUT /sectors/*": {
        const b = await body(req), name = text(b.name, 30); if (!name) throw bad("업종 이름을 적어 주세요"); const crews = (Array.isArray(b.crews) ? b.crews : []).map((c: any) => [text(c[0], 40), text(c[1], 200), text(c[2], 200)]); if (!crews.length || crews.length > 20 || crews.some((c: any) => !c[0] || !c[1])) throw bad("크루의 이름과 하는 일을 적어 주세요");
        const v = { photo: text(b.photo, 40) || "shop", kind: text(b.kind, 20) || "매장", shown: b.shown !== false, place: num(b.place ?? 1000, 0, 1e6) }; if (!/^[a-z0-9-]+$/.test(v.photo)) throw bad("사진을 골라 주세요");
        if (m === "POST") await db`insert into ssai_sectors (place, name, photo, kind, shown, crews) values (${v.place}, ${name}, ${v.photo}, ${v.kind}, ${v.shown}, ${js(crews)}::text::jsonb)`; else await db`update ssai_sectors set place = ${v.place}, name = ${name}, photo = ${v.photo}, kind = ${v.kind}, shown = ${v.shown}, crews = ${js(crews)}::text::jsonb where id = ${num(id, 1, 1e9)}`;
        await log("추천 크루 저장", name); changed(); return done();
      }
      case "DELETE /sectors/*": await db`delete from ssai_sectors where id = ${num(id, 1, 1e9)}`; await log("추천 크루 삭제", id); changed(); return done();
      case "GET /admins": return done({ me: a.id, rows: all(await db`select d.id, coalesce(nullif(c.email, ''), c.login, d.login) as login, c.name, d.role, d.account is not null as linked, d.created, d.last from ssai_admins d left join ssai_accounts c on c.id = d.account order by d.id`), accounts: all(await db`select id, coalesce(nullif(email, ''), login) as login, name from ssai_accounts where status = 'active' and id not in (select account from ssai_admins where account is not null) order by last desc nulls last limit 200`) });
      // 관리자는 앱에 로그인한 계정으로 정한다. 그 사람의 앱 메뉴에 ‘관리 서버’가 생긴다.
      case "POST /admins": {
        need("owner"); const b = await body(req), acc = text(b.account, 40), c = /^[0-9a-f-]{36}$/.test(acc) ? (await db`select id, coalesce(nullif(email, ''), login) as login from ssai_accounts where id = ${acc} and status = 'active'`)[0] : null; if (!c) throw bad("계정을 골라 주세요");
        if ((await db`select 1 from ssai_admins where account = ${acc}`)[0]) throw new Stop(409, "이미 관리자예요");
        if (b.me) { await db`update ssai_admins set account = ${acc} where id = ${a.id}`; await log("내 앱 계정 연결", c.login); return done(); }
        const role = b.role in RANK ? b.role : "viewer"; await db`insert into ssai_admins (login, pass, role, account) values (${"a-" + acc}, '', ${role}, ${acc})`; await log("관리자 추가", c.login, { role }); return done();
      }
      case "DELETE /admins/*": { need("owner"); const n = num(id, 1, 1e9); if (n === a.id) throw bad("내 계정은 지울 수 없어요"); const r = (await db`delete from ssai_admins where id = ${n} returning login`)[0]; await log("관리자 삭제", r?.login ?? id); return done(); }
      case "GET /audit": return paged(await db`select *, count(*) over() total from ssai_audit where admin ilike ${q} or action ilike ${q} or target ilike ${q} order by id desc limit 30 offset ${off}`);
    }
    throw new Stop(404, "없는 주소예요");
  }
  const guard = { "content-security-policy": "default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self'; img-src 'self' data: https:; form-action 'self'; frame-ancestors 'none'; base-uri 'none'", "x-frame-options": "DENY" };
  function show(req: Request, path: string) { const r = send(req, ADMIN[path]); for (const [k, v] of Object.entries(guard)) r.headers.set(k, v); return r; }
  /** 약속한 거절은 이유와 함께, 나머지 오류는 이유를 숨기고 알린다. */
  const safe = async (run: () => Promise<Response>) => { try { return await run(); } catch (e: any) { if (e instanceof Stop) return json({ error: e.message }, e.status); console.error("관리 오류:", e.message); return json({ error: "잠깐 문제가 생겼어요" }, 500); } };
  return { tables, mine, app: (...x: Parameters<typeof app>) => safe(() => app(...x)), admin: (...x: Parameters<typeof admin>) => safe(() => admin(...x)), pages: ADMIN, show, tidy: (db: any) => db`delete from ssai_errors where created < now() - interval '90 days'` };
})();

