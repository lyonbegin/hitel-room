// 터미널에서 돌리는 대량 올리기: 프로그램(bulk.py)을 내려주고, 하루짜리 열쇠를 가진 프로그램과만 이야기한다
import { sql, env, reply, Stop, sha, body, slow, keep } from "./kit";
import * as exams from "./exams";
import { plan, arrived, catalog, think } from "./files";

export const origin = (req: Request) => env.PUBLIC_URL ?? (env.RAILWAY_PUBLIC_DOMAIN ? "https://" + env.RAILWAY_PUBLIC_DOMAIN : new URL(req.url).origin);
export async function bulk(req: Request, path: string) {
  if (path === "/exams.py") {
    const tools = (await Bun.file(import.meta.dir + "/bulk/bulk.py").text()).split("def table(files):")[0].replace("__BASE__", origin(req));
    return new Response("import csv,json,re,sys,unicodedata\n" + tools + "\n" + await Bun.file(import.meta.dir + "/bulk/exams.py").text(), { headers: { "content-type": "text/plain; charset=utf-8", "cache-control": "no-cache" } });
  }
  if (path === "/bulk.py") {
    const rules = (await Bun.file(import.meta.dir + "/bulk/build_shelf.py").text()).split("if __name__=='__main__':")[0];
    const run = (await Bun.file(import.meta.dir + "/bulk/bulk.py").text()).replace("__BASE__", origin(req));
    return new Response(rules + "\n" + run, { headers: { "content-type": "text/plain; charset=utf-8", "cache-control": "no-cache" } });
  }
  const t = (req.headers.get("authorization") ?? "").replace(/^Bearer /, "");
  const who = t ? (await sql`select t.admin from ssam.upload_tokens t join ssam.admins a on a.login=t.admin and a.role<>'viewer' where t.hash=${sha(t)} and t.expires_at>now()`)[0] : null;
  if (!who) { slow("bulk:" + (req.headers.get("x-real-ip") ?? ""), 60, 10); throw new Stop(401, "명령어가 만료됐어요. 관리자 화면에서 새로 복사해 주세요."); }
  if (req.method !== "POST") throw new Stop(404, "없는 주소예요");
  if (path === "/v1/bulk/sign") { const b = await body(req); return reply({ files: await plan(Array.isArray(b.files) ? b.files : [], "bulk", who.admin) }); }
  if (path === "/v1/bulk/done") { const r = await arrived(Number((await body(req)).id) || 0); if (r.status === "wait") think(); return reply(r); }
  if (path === "/v1/bulk/exams/sign") return reply({ files: await exams.plan((await body(req, 1_000_000)).files, "bulk") });
  if (path === "/v1/bulk/exams/done") return reply(await exams.arrivedAll((await body(req)).nos));
  if (path === "/v1/bulk/exams/pc") {
    const b = await body(req), n = (x: unknown) => Math.max(0, Math.floor(Number(x) || 0)), skip = Object.fromEntries(Object.entries(b.skip ?? {}).slice(0, 10).map(([k, v]) => [k.slice(0, 40), n(v)]));
    await keep("exam_pc", { exams: n(b.exams), pdfs: n(b.pdfs), ready: n(b.ready), bytes: n(b.bytes), skip, at: new Date().toISOString() }); return reply({ ok: true });
  }
  if (path === "/v1/bulk/catalog") { const r = await catalog(await body(req, 8_000_000)); await sql`insert into ssam.audit_logs(admin,action,target) values(${who.admin},'분류표 넣기',${`책 ${r.books}권, 문서 ${r.items}개`})`; return reply(r); }
  throw new Stop(404, "없는 주소예요");
}
