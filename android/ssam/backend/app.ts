import {village,lessonAI,allowance} from "./villages";
// 앱이 쓰는 주소들: /v1/...
import { sql, reply, Stop, bad, sha, token, js, text, slow, calm, body, setting, passRule, loginRule, today } from "./kit";
import { shelf } from "./store";
import { coverUrl } from "./covers";
import { appFile } from "./files";
import { app as exams } from "./exams";

type Me = { id: string; login: string; name: string; hash: string };
const DAYS = 90;
const device = (req: Request) => text(req.headers.get("x-ssam-device"), 64);
const code = (req: Request) => Math.max(0, Math.min(1e6, Number(req.headers.get("x-ssam-app")) || 0));

async function me(req: Request): Promise<Me> {
  const t = (req.headers.get("authorization") ?? "").replace(/^Bearer /, "");
  if (!t) throw new Stop(401, "로그인이 필요해요");
  const hash = sha(t);
  const r = (await sql`select a.id,a.login,a.name,a.status,s.last_at<now()-interval '5 minutes' old from ssam.login_sessions s join ssam.accounts a on a.id=s.account_id where s.hash=${hash} and s.expires_at>now()`)[0];
  if (!r) throw new Stop(401, "다시 로그인해 주세요");
  if (r.status !== "active") throw new Stop(403, "이용이 멈춘 계정이에요. 문의해 주세요", { blocked: true });
  if (r.old) {
    await sql`update ssam.login_sessions set last_at=now(),expires_at=now()+make_interval(days=>${DAYS}) where hash=${hash}`;
    await sql`update ssam.accounts set last_at=now() where id=${r.id}`;
    await sql`update ssam.devices set last_at=now(),app_code=${code(req)} where id=${device(req)}`;
  }
  return { id: r.id, login: r.login, name: r.name, hash };
}
async function enter(req: Request, id: string, b: any) {
  const t = token(), d = device(req);
  if (!d) throw bad("기기 번호가 없어요");
  await sql`insert into ssam.devices(id,account_id,model,android,app_code,app_name) values(${d},${id},${text(b.model, 80)},${text(b.android, 20)},${code(req)},${text(b.app, 40)})
    on conflict(id) do update set account_id=excluded.account_id,model=excluded.model,android=excluded.android,app_code=excluded.app_code,app_name=excluded.app_name,last_at=now()`;
  await sql`delete from ssam.login_sessions where (account_id=${id} and device_id=${d}) or expires_at<now()`;
  await sql`insert into ssam.login_sessions(hash,account_id,device_id,expires_at) values(${sha(t)},${id},${d},now()+make_interval(days=>${DAYS}))`;
  await sql`update ssam.accounts set last_at=now() where id=${id}`;
  const a = (await sql`select id,login,name from ssam.accounts where id=${id}`)[0];
  return reply({ token: t, account: a });
}
async function usage(id: string) { return (await sql`select coalesce(sum(calls),0)::int n from ssam.ai_usage where account_id=${id} and day=${today()}::date and provider='base'`)[0].n as number; }
async function limit(id: string, all: number) { return ((await sql`select ai_limit from ssam.accounts where id=${id}`)[0]?.ai_limit ?? all) as number; }

const KINDS = new Set(["session", "class", "profile", "hub", "kept", "school", "likes", "phrase"]);
export async function app(req: Request, path: string, ip: string): Promise<Response> {
  const at = req.method + " " + path;
  switch (at) {
    case "GET /v1/app": {
      const [ai, set, rows, notices] = await Promise.all([setting("ai"), setting("app"),
        sql`select code,name,url,note,required from ssam.app_versions where visible and code>${code(req)} order by code desc`,
        sql`select id,title,body,created_at from ssam.notices where visible order by id desc limit 20`]);
      return reply({ closed: set.closed, closed_note: set.closed_note, flags: set.flags, providers: ai.providers, notices,
        update: rows[0] ? { ...rows[0], required: rows.some((r: any) => r.required) } : null });
    }
    case "POST /v1/signup": {
      if (!(await setting("app")).flags.signup) throw new Stop(403, "지금은 새로 가입할 수 없어요");
      slow("signup:" + ip, 10, 60);
      const b = await body(req), login = loginRule(b.login), pass = passRule(b.password), name = text(b.name, 30);
      if (!name) throw bad("이름을 적어 주세요");
      const row = (await sql`insert into ssam.accounts(login,pass,name) values(${login},${await Bun.password.hash(pass)},${name}) on conflict(login) do nothing returning id`)[0];
      if (!row) throw new Stop(409, "이미 있는 아이디예요");
      return enter(req, row.id, b);
    }
    case "POST /v1/login": {
      const b = await body(req), login = String(b.login ?? "").trim().toLowerCase().slice(0, 60), k = "login:" + login + ":" + ip;
      slow(k, 8, 10); slow("login:" + ip, 60, 10);
      const a = (await sql`select id,pass,status from ssam.accounts where login=${login}`)[0];
      const ok = await Bun.password.verify(String(b.password ?? ""), a?.pass ?? await fake);
      if (!a || !ok) throw new Stop(401, "아이디나 비밀번호가 맞지 않아요");
      if (a.status !== "active") throw new Stop(403, "이용이 멈춘 계정이에요. 문의해 주세요", { blocked: true });
      calm(k);
      return enter(req, a.id, b);
    }
    case "POST /v1/errors": {
      slow("err:" + ip, 30, 10);
      const b = await body(req, 60_000), t = (req.headers.get("authorization") ?? "").replace(/^Bearer /, "");
      const who = t ? (await sql`select account_id from ssam.login_sessions where hash=${sha(t)}`)[0]?.account_id ?? null : null;
      await sql`insert into ssam.error_logs(device_id,account_id,app_name,phone,message,stack) values(${device(req)},${who},${text(b.app, 40)},${text(b.phone, 100)},${text(b.message, 500) || "알 수 없음"},${text(b.stack, 8000)})`;
      return reply({ ok: true });
    }
    // 책방은 누구나 본다: 목록, 표지, 받기를 허용한 책 파일은 로그인을 묻지 않는다
    case "GET /v1/cover": { const u = await coverUrl(new URL(req.url).searchParams.get("key") ?? ""); if (!u) throw new Stop(404, "없는 표지예요"); return reply({ url: u }); }
    case "GET /v1/file": {
      if (!(await setting("app")).flags.store) throw new Stop(403, "책방이 잠시 쉬고 있어요");
      slow("file:" + ip, 60, 60);
      return reply(await appFile(text(new URL(req.url).searchParams.get("doc"), 100)));
    }
    case "GET /v1/exams/schools": case "GET /v1/exams": case "GET /v1/exams/file": case "GET /v1/exams/cover": return reply(await exams(at, new URL(req.url).searchParams, ip));
    case "GET /v1/shelf": {
      if (!(await setting("app")).flags.store) throw new Stop(403, "책방이 잠시 쉬고 있어요");
      const s = await shelf();
      if (!s) return reply({ empty: true }, 409);
      const h: Record<string, string> = { etag: s.tag, "cache-control": "no-cache", "content-type": "application/json; charset=utf-8", vary: "accept-encoding" };
      if (req.headers.get("if-none-match") === s.tag) return new Response(null, { status: 304, headers: h });
      if ((req.headers.get("accept-encoding") ?? "").includes("gzip")) return new Response(s.gz, { headers: { ...h, "content-encoding": "gzip" } });
      return new Response(s.body, { headers: h });
    }
  }
  const a = await me(req);
  if(at==="POST /v1/village")return reply(await village(a.id,await body(req,2_000_000)));
  if(at==="POST /v1/allowance")return reply(await allowance(a.id,await body(req)));
  if(at==="POST /v1/lesson-ai"){
    const ai=await setting("ai");
    return reply(await lessonAI(a.id,await body(req,8_000_000),await limit(a.id,ai.daily_limit)));
  }
  switch (at) {
    case "GET /v1/me": return reply({ account: { id: a.id, login: a.login, name: a.name } });
    case "POST /v1/logout": await sql`delete from ssam.login_sessions where hash=${a.hash}`; return reply({ ok: true });
    case "POST /v1/password": {
      slow("pass:" + a.id, 8, 10);
      const b = await body(req), now = (await sql`select pass from ssam.accounts where id=${a.id}`)[0].pass;
      if (!await Bun.password.verify(String(b.old ?? ""), now)) throw new Stop(403, "지금 비밀번호가 맞지 않아요");
      await sql`update ssam.accounts set pass=${await Bun.password.hash(passRule(b.password))} where id=${a.id}`;
      await sql`delete from ssam.login_sessions where account_id=${a.id} and hash<>${a.hash}`;
      return reply({ ok: true });
    }
    case "DELETE /v1/me": {
      slow("pass:" + a.id, 8, 10);
      const b = await body(req), now = (await sql`select pass from ssam.accounts where id=${a.id}`)[0].pass;
      if (!await Bun.password.verify(String(b.password ?? ""), now)) throw new Stop(403, "비밀번호가 맞지 않아요");
      await sql`delete from ssam.accounts where id=${a.id}`;
      return reply({ ok: true });
    }
    // 앱에서 아무 AI도 고르지 않았을 때만 부른다
    case "GET /v1/ai/default": {
      const ai = await setting("ai");
      if (!ai.default_on) throw new Stop(403, "지금은 기본 AI를 쓸 수 없어요. AI 설정에서 내 키를 넣어 주세요.");
      const max = await limit(a.id, ai.daily_limit), used = await usage(a.id);
      if (max > 0 && used >= max) throw new Stop(429, `오늘 쓸 수 있는 ${max}번을 모두 썼어요. 내일 다시 쓰거나 AI 설정에서 내 키를 넣어 주세요.`, { limit: max, used });
      const k = (await sql`select sealed from ssam.ai_default_keys where provider='openai'`)[0];
      if (!k) throw new Stop(503, "기본 AI 키가 아직 등록되지 않았어요. AI 설정에서 내 키를 넣어 주세요.");
      return reply({ provider: "openai", model: ai.model, limit: max, used });
    }
    case "POST /v1/ai/usage": {
      const b = await body(req), p = ["base", "openai", "claude", "gemini", "gemma"].includes(b.provider) ? b.provider : "base", bad = b.ok === false ? 1 : 0;
      await sql`insert into ssam.ai_usage values(${a.id},${today()}::date,${p},1,${bad}) on conflict(account_id,day,provider) do update set calls=ssam.ai_usage.calls+1,failed=ssam.ai_usage.failed+${bad}`;
      return reply({ used: await usage(a.id) });
    }
    // 바뀐 것만 올리고, 다른 기기에서 바뀐 것만 받는다. 같은 것을 두 곳에서 고치면 나중에 올린 쪽이 남는다
    case "POST /v1/sync": {
      const b = await body(req, 8_000_000), since = Math.max(0, Number(b.since) || 0), items = Array.isArray(b.items) ? b.items : [];
      if (items.length > 2000) throw new Stop(413, "한 번에 보낼 수 있는 양을 넘었어요");
      const up = items.map((i: any) => { const kind = String(i?.kind), id = text(i?.id, 200); if (!KINDS.has(kind) || !id) throw bad("모르는 기록이 들어 있어요"); return [kind, id, i.deleted ? null : i.data ?? null, !!i.deleted]; });
      const profile = up.find((i: any) => i[0] === "profile" && i[2]);
      const out = await sql.begin(async (tx) => {
        await tx`select 1 from ssam.accounts where id=${a.id} for update`;
        const got = await tx`select kind,id,data,deleted from ssam.sync_items where account_id=${a.id} and rev>${since} order by rev`;
        if (up.length) await tx.unsafe(`insert into ssam.sync_items(account_id,kind,id,data,deleted,rev) select $1::uuid,v->>0,v->>1,case when (v->>3)::boolean then null else (v->2)::jsonb end,(v->>3)::boolean,nextval('ssam.rev_seq') from json_array_elements($2::text::json) v
          on conflict(account_id,kind,id) do update set data=excluded.data,deleted=excluded.deleted,rev=excluded.rev,updated_at=now()`, [a.id, js([...new Map(up.map((u: any) => [u[0] + "\n" + u[1], u])).values()])]);
        if (profile) await tx`update ssam.accounts set school=${text(profile[2].school, 60)},grade=${text(profile[2].grade, 20)} where id=${a.id}`;
        const rev = Number((await tx`select coalesce(max(rev),0) r from ssam.sync_items where account_id=${a.id}`)[0].r);
        const mine = new Set(up.map((u: any) => u[0] + "\n" + u[1]));
        return { rev, items: got.filter((g: any) => !mine.has(g.kind + "\n" + g.id)) };
      });
      return reply(out);
    }
    // 책 이름표는 모두의 책방을 바꾸므로 제안만 받고 관리자가 확인한다
    case "POST /v1/label": {
      slow("label:" + a.id, 60, 60);
      const b = await body(req), title = text(b.title, 80), doc = text(b.document_id, 100);
      if (!title || !doc) throw bad("이름과 자료 번호가 필요해요");
      const ok = (await sql`select (select count(*) from ssam.items where document_id=${doc}) i,(select count(*) from ssam.courses where code=${String(b.course)}) c,(select count(*) from ssam.subjects where code=${String(b.subject)} and code<>'box') s`)[0];
      if (!Number(ok.i) || !Number(ok.c) || !Number(ok.s)) throw new Stop(409, "없는 자료나 분류예요");
      await sql`insert into ssam.label_requests(account_id,document_id,title,subject,course) values(${a.id},${doc},${title},${b.subject},${b.course})`;
      return reply({ ok: true, waiting: true });
    }
    case "GET /v1/tickets": return reply({ tickets: await sql`select id,body,reply,status,created_at,replied_at from ssam.tickets where account_id=${a.id} order by id desc limit 50` });
    case "POST /v1/tickets": {
      slow("ticket:" + a.id, 10, 60);
      const b = await body(req), t = text(b.body, 2000);
      if (!t) throw bad("내용을 적어 주세요");
      await sql`insert into ssam.tickets(account_id,body,app_name) values(${a.id},${t},${text(b.app, 40)})`;
      return reply({ ok: true });
    }
  }
  throw new Stop(404, "없는 주소예요");
}
const fake = Bun.password.hash("없는 계정일 때도 같은 시간이 걸리게 한다");
