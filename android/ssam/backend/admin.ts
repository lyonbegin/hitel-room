// 관리자 화면이 쓰는 주소들: /admin/api/...
import { sql, env, reply, Stop, bad, sha, token, same, js, text, slow, calm, body, setting, keep, passRule, loginRule, seal, unseal, today, FLAGS } from "./kit";
import { forget } from "./store";
import { plan, arrived, waiting, confirm, drop, again, bookFiles } from "./files";
import { origin } from "./bulk";
import { tally, uncover } from "./covers";
import * as exams from "./exams";
import { signed, bucketOn } from "./bucket";

type Admin = { id: number; login: string; role: "owner" | "editor" | "viewer"; hash: string };
const RANK = { viewer: 0, editor: 1, owner: 2 };
const COOKIE = "ssam_admin";
const cookie = (v: string, age: number) => `${COOKIE}=${v}; Path=/admin; HttpOnly; SameSite=Strict; Max-Age=${age}${env.INSECURE_COOKIE ? "" : "; Secure"}`;
async function who(req: Request): Promise<Admin | null> {
  const t = (req.headers.get("cookie") ?? "").match(new RegExp(COOKIE + "=([\\w-]+)"))?.[1];
  if (!t) return null;
  const r = (await sql`select a.id,a.login,a.role from ssam.admin_sessions s join ssam.admins a on a.id=s.admin_id where s.hash=${sha(t)} and s.expires_at>now()`)[0];
  return r ? { ...r, hash: sha(t) } : null;
}
async function enter(id: number, more: object = {}, days = 0.5) {
  const t = token();
  await sql`delete from ssam.admin_sessions where expires_at<now()`;
  await sql`insert into ssam.admin_sessions values(${sha(t)},${id},now()+${days}*interval '1 day')`;
  await sql`update ssam.admins set last_at=now() where id=${id}`;
  return reply({ ok: true, ...more }, 200, { "set-cookie": cookie(t, days * 86400) });
}
const page = (u: URL) => { const p = Math.max(1, Number(u.searchParams.get("page")) || 1); return { p, off: (p - 1) * 30 }; };
const like = (u: URL) => "%" + (u.searchParams.get("q") ?? "").trim().replace(/[\\%_]/g, "\\$&") + "%";
const num = (x: unknown, lo: number, hi: number) => { const n = Math.floor(Number(x)); if (!Number.isFinite(n) || n < lo || n > hi) throw bad("숫자를 확인해 주세요"); return n; };
const link = (x: unknown) => { const s = text(x, 500); if (s && (!/^https:\/\//.test(s) || !URL.canParse(s))) throw bad("주소는 https://로 시작해야 해요"); return s; };

export async function admin(req: Request, url: URL, ip: string): Promise<Response> {
  const path = url.pathname.slice("/admin/api".length), m = req.method;
  // 다른 사이트가 관리자 대신 누르지 못하게 한다
  if (m !== "GET" && req.headers.get("x-ssam-admin") !== "1") throw new Stop(403, "허용되지 않은 요청이에요");
  if (path === "/state") {
    const a = await who(req), n = (await sql`select count(*)::int n from ssam.admins`)[0].n;
    return reply({ fresh: n === 0, admin: a && { login: a.login, role: a.role }, flags: FLAGS });
  }
  // 주인만 아는 링크(/admin#in=ADMIN_LINK)로 들어오면 아이디와 비밀번호 없이 바로 연다
  if (path === "/enter" && m === "POST") {
    slow("enter:" + ip, 30, 10);
    if ((env.ADMIN_LINK ?? "").length < 32 || !same(String((await body(req)).code ?? ""), env.ADMIN_LINK!)) throw new Stop(403, "링크가 맞지 않아요");
    const pass = await Bun.password.hash(token());
    await sql`insert into ssam.admins(login,pass,role) select 'admin',${pass},'owner' where not exists(select 1 from ssam.admins where role='owner') on conflict(login) do nothing`;
    return enter((await sql`select id from ssam.admins where role='owner' order by id limit 1`)[0].id, {}, 365);
  }
  if (path === "/setup" && m === "POST") {
    slow("setup:" + ip, 10, 10);
    const b = await body(req);
    if (!env.SETUP_CODE || !same(String(b.code ?? "").trim(), env.SETUP_CODE)) throw new Stop(403, "설치 코드가 맞지 않아요");
    const login = loginRule(b.login), pass = await Bun.password.hash(passRule(b.password));
    const id = await sql.begin(async (tx) => {
      await tx`select pg_advisory_xact_lock(72118)`;
      if ((await tx`select 1 from ssam.admins limit 1`).length) throw new Stop(409, "이미 관리자가 있어요. 로그인해 주세요");
      return (await tx`insert into ssam.admins(login,pass,role) values(${login},${pass},'owner') returning id`)[0].id;
    });
    return enter(id);
  }
  if (path === "/login" && m === "POST") {
    const b = await body(req), login = String(b.login ?? "").trim().toLowerCase().slice(0, 60), k = "admin:" + login + ":" + ip;
    slow(k, 6, 15); slow("admin:" + ip, 30, 15);
    const a = (await sql`select id,pass from ssam.admins where login=${login}`)[0];
    const ok = await Bun.password.verify(String(b.password ?? ""), a?.pass ?? await fake);
    if (!a || !ok) throw new Stop(401, "아이디나 비밀번호가 맞지 않아요");
    calm(k);
    return enter(a.id);
  }
  const a = await who(req);
  if (!a) throw new Stop(401, "로그인이 필요해요");
  const need = (r: keyof typeof RANK) => { if (RANK[a.role] < RANK[r]) throw new Stop(403, r === "owner" ? "소유자만 할 수 있어요" : "보기만 할 수 있는 계정이에요"); };
  const log = (action: string, target: unknown = "", detail: object = {}) => sql`insert into ssam.audit_logs(admin,action,target,detail) values(${a.login},${action},${String(target)},${js(detail)}::text::jsonb)`;
  if (m !== "GET" && path !== "/logout" && path !== "/password") need("editor");
  const id = path.split("/")[2] ?? "";
  const uuid = () => { if (!/^[0-9a-f-]{36}$/.test(id)) throw new Stop(404, "없는 계정이에요"); return id; };
  const at = m + " " + path.replace(/^(\/(?:accounts|books|sections|labels|notices|tickets|versions|admins))\/[^/]+/, "$1/*").replace(/^\/exams\/no\/[^/]+/, "/exams/no/*"), examNo = decodeURIComponent(path.split("/")[3] ?? "");
  switch (at) {
    case "POST /logout": await sql`delete from ssam.admin_sessions where hash=${a.hash}`; return reply({ ok: true }, 200, { "set-cookie": cookie("", 0) });
    case "POST /password": {
      slow("apass:" + a.id, 8, 10);
      const b = await body(req), now = (await sql`select pass from ssam.admins where id=${a.id}`)[0].pass;
      if (!await Bun.password.verify(String(b.old ?? ""), now)) throw new Stop(403, "지금 비밀번호가 맞지 않아요");
      await sql`update ssam.admins set pass=${await Bun.password.hash(passRule(b.password))} where id=${a.id}`;
      await sql`delete from ssam.admin_sessions where admin_id=${a.id} and hash<>${a.hash}`;
      await log("내 비밀번호 변경"); return reply({ ok: true });
    }
    case "GET /overview": {
      const n = (await sql`select (select count(*) from ssam.accounts)::int accounts,(select count(*) from ssam.accounts where created_at>now()-interval '7 days')::int fresh,
        (select count(*) from ssam.accounts where last_at>now()-interval '24 hours')::int active,(select count(*) from ssam.devices)::int devices,
        (select coalesce(sum(calls),0) from ssam.ai_usage where day=${today()}::date)::int ai,(select coalesce(sum(calls),0) from ssam.ai_usage where day=${today()}::date and provider='base')::int base,
        (select count(*) from ssam.tickets where status='open')::int tickets,(select count(*) from ssam.label_requests where status='open')::int labels,
        (select count(*) from ssam.error_logs where created_at>now()-interval '24 hours')::int errors,(select count(*) from ssam.books)::int books,(select count(*) from ssam.uploads where status='wait')::int files,
        (select count(*) from ssam.ai_default_keys)::int keys,pg_database_size(current_database())::float8 bytes`)[0];
      const days = await sql`select to_char(d,'MM-DD') as day,coalesce(sum(u.calls),0)::int calls from generate_series(${today()}::date-13,${today()}::date,interval '1 day') d left join ssam.ai_usage u on u.day=d::date group by d order by d`;
      return reply({ ...n, days });
    }
    case "GET /accounts": {
      const { p, off } = page(url), q = like(url);
      const rows = await sql`select id,login,name,status,school,grade,created_at,last_at,count(*) over()::int total from ssam.accounts where login ilike ${q} or name ilike ${q} or school ilike ${q} order by created_at desc limit 30 offset ${off}`;
      return reply({ rows, page: p, total: rows[0]?.total ?? 0 });
    }
    case "GET /accounts/*": {
      const r = (await sql`select id,login,name,status,memo,school,grade,ai_limit,created_at,last_at from ssam.accounts where id=${uuid()}`)[0];
      if (!r) throw new Stop(404, "없는 계정이에요");
      const [devices, usage, counts, classes, tickets] = await Promise.all([
        sql`select d.id,d.model,d.android,d.app_name,d.last_at,exists(select 1 from ssam.login_sessions s where s.device_id=d.id and s.account_id=${id} and s.expires_at>now()) as on from ssam.devices d where d.account_id=${id} order by d.last_at desc`,
        sql`select to_char(day,'YYYY-MM-DD') as day,provider,calls,failed from ssam.ai_usage where account_id=${id} order by day desc,provider limit 30`,
        sql`select kind,count(*)::int n,max(updated_at) as at from ssam.sync_items where account_id=${id} and not deleted group by kind`,
        // 대화 내용은 보여 주지 않고, 어떤 수업을 어디까지 했는지만 본다
        sql`select data->'course'->>'name' as name,data->'course'->>'subject' as subject,data->'plan'->>'teacher' as teacher,(select count(*) from jsonb_array_elements(case jsonb_typeof(data->'days') when 'array' then data->'days' else '[]'::jsonb end) d where d->'report'->>'status'='met')::int done from ssam.sync_items where account_id=${id} and kind='class' and not deleted order by updated_at desc limit 50`,
        sql`select id,body,status,created_at from ssam.tickets where account_id=${id} order by id desc limit 10`]);
      return reply({ ...r, devices, usage, counts, classes, tickets });
    }
    case "PATCH /accounts/*": {
      const b = await body(req), old = (await sql`select name,status,memo,ai_limit from ssam.accounts where id=${uuid()}`)[0];
      if (!old) throw new Stop(404, "없는 계정이에요");
      const v = { name: "name" in b ? text(b.name, 30) : old.name, status: "status" in b ? (b.status === "blocked" ? "blocked" : "active") : old.status, memo: "memo" in b ? text(b.memo, 1000) : old.memo, ai_limit: "ai_limit" in b ? (b.ai_limit === null || b.ai_limit === "" ? null : num(b.ai_limit, 0, 100000)) : old.ai_limit };
      await sql`update ssam.accounts set name=${v.name},status=${v.status},memo=${v.memo},ai_limit=${v.ai_limit} where id=${id}`;
      if (v.status === "blocked") await sql`delete from ssam.login_sessions where account_id=${id}`;
      await log("계정 수정", id, Object.fromEntries(Object.entries(v).filter(([k, x]) => x !== old[k]))); return reply({ ok: true });
    }
    case "POST /accounts/*/password": {
      const b = await body(req);
      const r = await sql`update ssam.accounts set pass=${await Bun.password.hash(passRule(b.password))} where id=${uuid()} returning id`;
      if (!r.length) throw new Stop(404, "없는 계정이에요");
      await sql`delete from ssam.login_sessions where account_id=${id}`; await log("고객 비밀번호 재설정", id); return reply({ ok: true });
    }
    case "POST /accounts/*/signout": await sql`delete from ssam.login_sessions where account_id=${uuid()}`; await log("모든 기기 로그아웃", id); return reply({ ok: true });
    case "DELETE /accounts/*": { need("owner"); const r = (await sql`delete from ssam.accounts where id=${uuid()} returning login`)[0]; if (!r) throw new Stop(404, "없는 계정이에요"); await log("계정 삭제", r.login); return reply({ ok: true }); }
    case "GET /devices": {
      const { p, off } = page(url), q = like(url);
      const rows = await sql`select d.id,d.model,d.android,d.app_name,d.app_code,d.first_at,d.last_at,a.login,a.id account_id,count(*) over()::int total from ssam.devices d left join ssam.accounts a on a.id=d.account_id where d.model ilike ${q} or a.login ilike ${q} or d.app_name ilike ${q} order by d.last_at desc limit 30 offset ${off}`;
      return reply({ rows, page: p, total: rows[0]?.total ?? 0 });
    }
    case "GET /ai": {
      const [set, keys, usage] = await Promise.all([setting("ai"), sql`select provider,hint,updated_at from ssam.ai_default_keys`,
        sql`select to_char(day,'YYYY-MM-DD') as day,provider,sum(calls)::int calls,sum(failed)::int failed,count(distinct account_id)::int people from ssam.ai_usage where day>${today()}::date-14 group by day,provider order by day desc,provider`]);
      return reply({ set, keys, usage });
    }
    case "PUT /ai": {
      const b = await body(req), old = await setting("ai"), model = text(b.model, 80);
      if (!/^[\w.:-]+$/.test(model)) throw bad("모델 이름을 확인해 주세요");
      const v = { open: typeof b.open === "boolean" ? b.open : old.open, default_on: !!b.default_on, model, daily_limit: num(b.daily_limit, 0, 100000), providers: Object.fromEntries(Object.keys(old.providers).map((k) => [k, !!b.providers?.[k]])) };
      await keep("ai", v); await log("AI 설정 변경", "", v); return reply({ ok: true });
    }
    case "PUT /ai/key": {
      need("owner");
      const b = await body(req), key = String(b.key ?? "").replace(/\s/g, "");
      if (!/^sk-(?!ant-).{17,300}$/.test(key)) throw bad("sk-로 시작하는 OpenAI 키를 넣어 주세요");
      const hint = "…" + key.slice(-4);
      await sql`insert into ssam.ai_default_keys values('openai',${seal(key)},${hint},now()) on conflict(provider) do update set sealed=excluded.sealed,hint=excluded.hint,updated_at=now()`;
      await log("기본 AI 키 교체", "openai", { hint }); return reply({ ok: true, hint });
    }
    case "DELETE /ai/key": need("owner"); await sql`delete from ssam.ai_default_keys where provider='openai'`; await log("기본 AI 키 삭제", "openai"); return reply({ ok: true });
    case "POST /ai/check": {
      slow("aicheck:" + a.id, 20, 10);
      const k = (await sql`select sealed from ssam.ai_default_keys where provider='openai'`)[0];
      if (!k) throw bad("먼저 키를 저장해 주세요");
      const { model } = await setting("ai");
      // 모델 정보만 물어보므로 요금이 들지 않는다
      const r = await fetch("https://api.openai.com/v1/models/" + encodeURIComponent(model), { headers: { authorization: "Bearer " + unseal(k.sealed) }, signal: AbortSignal.timeout(15000) }).catch(() => null);
      return reply({ ok: r?.status === 200, note: !r ? "OpenAI에 연결하지 못했어요" : r.status === 200 ? `${model} 모델을 쓸 수 있어요` : r.status === 401 ? "키가 올바르지 않아요" : r.status === 404 ? `이 키로는 ${model} 모델을 쓸 수 없어요` : `OpenAI가 ${r.status}로 답했어요` });
    }
    case "GET /app": return reply({ set: await setting("app"), versions: await sql`select v.*,(select count(*) from ssam.devices d where d.app_code=v.code)::int devices from ssam.app_versions v order by code desc` });
    case "PUT /app": {
      const b = await body(req), v = { closed: !!b.closed, closed_note: text(b.closed_note, 300), flags: Object.fromEntries(Object.keys(FLAGS).map((k) => [k, !!b.flags?.[k]])) };
      await keep("app", v); await log("앱 설정 변경", "", v); return reply({ ok: true });
    }
    case "POST /versions": {
      const b = await body(req), c = num(b.code, 1, 1e6), name = text(b.name, 40), u = link(b.url);
      if (!name) throw bad("버전 이름을 적어 주세요");
      if (b.required && !u) throw bad("필수 업데이트에는 받을 주소가 필요해요");
      await sql`insert into ssam.app_versions(code,name,url,note,required,visible) values(${c},${name},${u},${text(b.note, 1000)},${!!b.required},${b.visible !== false}) on conflict(code) do update set name=excluded.name,url=excluded.url,note=excluded.note,required=excluded.required,visible=excluded.visible`;
      await log("앱 버전 저장", c, { name, required: !!b.required }); return reply({ ok: true });
    }
    case "DELETE /versions/*": await sql`delete from ssam.app_versions where code=${num(id, 1, 1e6)}`; await log("앱 버전 삭제", id); return reply({ ok: true });
    case "GET /notices": return reply({ rows: await sql`select * from ssam.notices order by id desc limit 100` });
    case "POST /notices": case "PUT /notices/*": {
      const b = await body(req), t = text(b.title, 100); if (!t) throw bad("제목을 적어 주세요");
      if (m === "POST") await sql`insert into ssam.notices(title,body,visible) values(${t},${text(b.body, 3000)},${b.visible !== false})`;
      else await sql`update ssam.notices set title=${t},body=${text(b.body, 3000)},visible=${!!b.visible} where id=${num(id, 1, 1e9)}`;
      await log(m === "POST" ? "공지 등록" : "공지 수정", t); return reply({ ok: true });
    }
    case "DELETE /notices/*": await sql`delete from ssam.notices where id=${num(id, 1, 1e9)}`; await log("공지 삭제", id); return reply({ ok: true });
    case "GET /tickets": return reply({ rows: await sql`select t.*,a.login,a.name from ssam.tickets t join ssam.accounts a on a.id=t.account_id order by (t.status='open') desc,t.id desc limit 100` });
    case "PUT /tickets/*": {
      const b = await body(req), t = text(b.reply, 2000); if (!t) throw bad("답변을 적어 주세요");
      await sql`update ssam.tickets set reply=${t},status='done',replied_at=now() where id=${num(id, 1, 1e9)}`; await log("문의 답변", id); return reply({ ok: true });
    }
    case "GET /errors": { const { p, off } = page(url), q = like(url); const rows = await sql`select e.*,a.login,count(*) over()::int total from ssam.error_logs e left join ssam.accounts a on a.id=e.account_id where e.message ilike ${q} or e.app_name ilike ${q} or e.phone ilike ${q} order by e.id desc limit 30 offset ${off}`; return reply({ rows, page: p, total: rows[0]?.total ?? 0 }); }
    case "GET /store": {
      const [levels, subjects, courses, moods, sections, texts, n] = await Promise.all([sql`select * from ssam.levels order by sort`, sql`select * from ssam.subjects order by sort`, sql`select * from ssam.courses order by sort`, sql`select * from ssam.moods order by sort`, sql`select * from ssam.sections order by sort,id`, sql`select * from ssam.texts order by key`,
        sql`select (select count(*) from ssam.books)::int books,(select count(*) from ssam.items)::int items`]);
      return reply({ levels, subjects, courses, moods, sections, texts, ...n[0], covers: await tally() });
    }
    // 책 파일. 파일 자체는 브라우저와 터미널에서 버킷으로 바로 간다
    case "GET /files": return reply(await waiting());
    case "POST /files/sign": { const b = await body(req); return reply({ files: await plan(Array.isArray(b.files) ? b.files : [], "web", a.login) }); }
    case "POST /files/done": return reply(await arrived(num((await body(req)).id, 1, 1e15)));
    case "POST /files/confirm": { const n = await confirm((await body(req, 1_000_000)).rows); await log("책 파일 확인", `${n}개`); return reply({ ok: true, n }); }
    case "POST /files/drop": { const b = await body(req), n = await drop(Array.isArray(b.ids) ? b.ids : []); await log("책 파일 빼기", `${n}개`); return reply({ ok: true, n }); }
    case "POST /files/again": { const b = await body(req); await again(Array.isArray(b.ids) ? b.ids : []); return reply({ ok: true }); }
    case "POST /files/command": {
      const t = token();
      await sql`delete from ssam.upload_tokens where expires_at<now()`;
      await sql`insert into ssam.upload_tokens values(${sha(t)},${a.login},now()+interval '1 day')`;
      await log("대량 올리기 명령 만들기");
      return reply({ token: t, url: origin(req) + "/bulk.py" });
    }
    // 학교 족보
    case "GET /exams": return reply(await exams.rows(url.searchParams));
    case "GET /exams/state": return reply({ ...await exams.state(), waiting: await exams.waiting() });
    case "POST /exams/sign": return reply({ files: await exams.plan((await body(req)).files, "web") });
    case "POST /exams/done": return reply(await exams.arrived(text((await body(req)).id, 40)));
    case "PUT /exams/no/*": { const b = await body(req); await exams.edit(examNo, b); await log("족보 수정", examNo, { school: b.school, title: b.title }); return reply({ ok: true }); }
    case "POST /exams/confirm": { const l = (await body(req, 1_000_000)).rows; if (!Array.isArray(l) || !l.length || l.length > 200) throw bad("확인할 시험지를 골라 주세요"); for (const r of l) await exams.edit(text(r.no, 40), r); await log("족보 확인", `${l.length}개`); return reply({ ok: true, n: l.length }); }
    case "POST /exams/drop": { const n = await exams.drop((await body(req)).nos); await log("족보 지우기", `${n}개`); return reply({ ok: true, n }); }
    case "POST /exams/show": { const b = await body(req), n = await exams.show(b.nos, !!b.on); await log(b.on ? "족보 보이기" : "족보 숨기기", `${n}개`); return reply({ ok: true, n }); }
    case "GET /books/*/files": return reply({ rows: await bookFiles(num(id, 1, 1e9)) });
    case "GET /books": {
      const { p, off } = page(url), q = like(url), c = url.searchParams.get("course") ?? "", s = url.searchParams.get("subject") ?? "", f = url.searchParams.get("file") ?? "", y = url.searchParams.get("buy") ?? "", v = url.searchParams.get("cover") ?? "";
      const rows = await sql`select b.*,(select c.key from ssam.covers c where c.book_id=b.id and c.status='ok' order by c.rank,c.doc limit 1) cover,(select count(*) from ssam.items i where i.book_id=b.id)::int items,(select count(*) from ssam.items i where i.book_id=b.id and i.file_key is not null)::int files,count(*) over()::int total from ssam.books b where (b.title ilike ${q} or b.series ilike ${q}) and (${c}='' or b.course=${c}) and (${s}='' or b.subject=${s}) and (${f}='' or (${f}='yes')=exists(select 1 from ssam.items i where i.book_id=b.id and i.file_key is not null)) and (${v}='' or (${v}='yes')=exists(select 1 from ssam.covers c where c.book_id=b.id and c.status='ok')) and (${y}='' or (${y}='yes')=(b.buy_url<>'')) order by b.id limit 30 offset ${off}`;
      if (bucketOn()) for (const r of rows) if (r.cover) r.cover = signed("GET", r.cover, 900);
      return reply({ rows, page: p, total: rows[0]?.total ?? 0 });
    }
    case "DELETE /books/*/cover": await uncover(num(id, 1, 1e9)); await log("표지 빼기", id); return reply({ ok: true });
    case "PUT /books/*": {
      const b = await body(req), t = text(b.title, 120); if (!t) throw bad("책 이름을 적어 주세요");
      const r = await sql`update ssam.books set title=${t},series=${text(b.series, 60)},line=${text(b.line, 200)},buy_url=${link(b.buy_url)},visible=${!!b.visible},share=coalesce(${typeof b.share === "boolean" ? b.share : null}::boolean,share),subject=${String(b.subject)},course=${String(b.course)},mood=${String(b.mood)} where id=${num(id, 1, 1e9)} and exists(select 1 from ssam.subjects where code=${String(b.subject)}) and exists(select 1 from ssam.courses where code=${String(b.course)}) and exists(select 1 from ssam.moods where code=${String(b.mood)}) returning id`;
      if (!r.length) throw bad("책이나 분류를 찾지 못했어요");
      forget(); await log("책 수정", id, { title: t, ...(typeof b.share === "boolean" ? { share: b.share } : {}) }); return reply({ ok: true });
    }
    case "PUT /sections/*": {
      const b = await body(req);
      await sql`update ssam.sections set title=${text(b.title, 100)},note=${text(b.note, 200)},visible=${!!b.visible},sort=${num(b.sort, -1e6, 1e6)} where id=${num(id, 1, 1e9)}`;
      forget(); await log("책방 코너 수정", id, { title: b.title, visible: !!b.visible, sort: b.sort }); return reply({ ok: true });
    }
    case "PUT /store/text": { const b = await body(req), r = await sql`update ssam.texts set value=${text(b.value, 300)} where key=${String(b.key)} returning key`; if (!r.length) throw bad("없는 문구예요"); forget(); await log("책방 문구 수정", b.key); return reply({ ok: true }); }
    case "GET /labels": return reply({ rows: await sql`select r.*,a.login,i.title as now_title,i.book_id,(select name from ssam.courses where code=r.course) course_name,(select name from ssam.subjects where code=r.subject) subject_name from ssam.label_requests r left join ssam.accounts a on a.id=r.account_id left join ssam.items i on i.document_id=r.document_id order by (r.status='open') desc,r.id desc limit 100` });
    case "PUT /labels/*": {
      const b = await body(req), yes = b.status === "done", n = num(id, 1, 1e9);
      await sql.begin(async (tx) => {
        const r = (await tx`select * from ssam.label_requests where id=${n} and status='open' for update`)[0]; if (!r) throw bad("이미 처리한 제안이에요");
        if (yes) {
          const it = (await tx`select book_id from ssam.items where document_id=${r.document_id}`)[0]; if (!it) throw bad("자료가 없어졌어요");
          await tx`update ssam.books set title=${r.title},subject=${r.subject},course=${r.course},mood=case when exists(select 1 from ssam.moods where code='sheet') then 'sheet' else mood end where id=${it.book_id}`;
          await tx`update ssam.items set title=${r.title} where document_id=${r.document_id}`;
        }
        await tx`update ssam.label_requests set status=${yes ? "done" : "no"} where id=${n}`;
      });
      forget(); await log(yes ? "이름표 승인" : "이름표 거절", id); return reply({ ok: true });
    }
    case "GET /admins": return reply({ rows: await sql`select id,login,role,created_at,last_at from ssam.admins order by id` });
    case "POST /admins": {
      need("owner"); const b = await body(req), login = loginRule(b.login), role = b.role in RANK ? b.role : "viewer";
      const r = await sql`insert into ssam.admins(login,pass,role) values(${login},${await Bun.password.hash(passRule(b.password))},${role}) on conflict(login) do nothing returning id`;
      if (!r.length) throw new Stop(409, "이미 있는 아이디예요"); await log("관리자 추가", login, { role }); return reply({ ok: true });
    }
    case "DELETE /admins/*": { need("owner"); const n = num(id, 1, 1e9); if (n === a.id) throw bad("내 계정은 지울 수 없어요"); const r = (await sql`delete from ssam.admins where id=${n} returning login`)[0]; await log("관리자 삭제", r?.login ?? id); return reply({ ok: true }); }
    case "GET /audit": { const { p, off } = page(url), q = like(url); const rows = await sql`select *,count(*) over()::int total from ssam.audit_logs where admin ilike ${q} or action ilike ${q} or target ilike ${q} order by id desc limit 30 offset ${off}`; return reply({ rows, page: p, total: rows[0]?.total ?? 0 }); }
  }
  throw new Stop(404, "없는 주소예요");
}
const fake = Bun.password.hash("없는 관리자일 때도 같은 시간이 걸리게 한다");
