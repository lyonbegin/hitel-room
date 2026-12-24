// 터미널에서 돌리는 대량 올리기: 프로그램(bulk.py)을 내려주고, 하루짜리 열쇠를 가진 프로그램과만 이야기한다
import { sql, env, reply, Stop, sha, body, slow } from "./kit";
import { wanted, covers, covered } from "./covers";
import { plan, arrived, catalog, think } from "./files";
import { findBook, newBook, newBookDone } from "./newbooks";

export const origin = (req: Request) => env.PUBLIC_URL ?? (env.RAILWAY_PUBLIC_DOMAIN ? "https://" + env.RAILWAY_PUBLIC_DOMAIN : new URL(req.url).origin);
export async function bulk(req: Request, path: string) {
  if (path === "/bulk.py") {
    const rules = (await Bun.file(import.meta.dir + "/bulk/build_shelf.py").text()).split("if __name__=='__main__':")[0];
    const run = (await Bun.file(import.meta.dir + "/bulk/bulk.py").text()).replace("__BASE__", origin(req));
    const make = await Bun.file(import.meta.dir + "/bulk/newbook.py").text();
    return new Response(rules + "\n" + make + "\n" + run, { headers: { "content-type": "text/plain; charset=utf-8", "cache-control": "no-cache" } });
  }
  const t = (req.headers.get("authorization") ?? "").replace(/^Bearer /, "");
  const who = t ? (await sql`select t.admin from ssam.upload_tokens t join ssam.admins a on a.login=t.admin and a.role<>'viewer' where t.hash=${sha(t)} and t.expires_at>now()`)[0] : null;
  if (!who) { slow("bulk:" + (req.headers.get("x-real-ip") ?? ""), 60, 10); throw new Stop(401, "명령어가 만료됐어요. 관리자 화면에서 새로 복사해 주세요."); }
  if (req.method !== "POST") throw new Stop(404, "없는 주소예요");
  if (path === "/v1/bulk/sign") { const b = await body(req); return reply({ files: await plan(Array.isArray(b.files) ? b.files : [], "bulk", who.admin) }); }
  if (path === "/v1/bulk/done") { const r = await arrived(Number((await body(req)).id) || 0); if (r.status === "wait") think(); return reply(r); }
  if (path === "/v1/bulk/covers/plan") return reply(await wanted((await body(req, 3_000_000)).docs));
  if (path === "/v1/bulk/covers/sign") return reply({ files: await covers((await body(req)).docs) });
  if (path === "/v1/bulk/covers/done") return reply({ n: await covered((await body(req)).docs) });
  if (path === "/v1/bulk/new/find") return reply({ rows: await findBook((await body(req)).q) });
  if (path === "/v1/bulk/new/sign") return reply(await newBook(await body(req), who.admin));
  if (path === "/v1/bulk/new/done") return reply(await newBookDone((await body(req)).id, who.admin));
  if (path === "/v1/bulk/catalog") { const r = await catalog(await body(req, 8_000_000)); await sql`insert into ssam.audit_logs(admin,action,target) values(${who.admin},'분류표 넣기',${`책 ${r.books}권, 문서 ${r.items}개`})`; return reply(r); }
  throw new Stop(404, "없는 주소예요");
}
