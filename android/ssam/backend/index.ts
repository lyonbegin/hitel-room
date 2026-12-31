// 쌤 관리 서버: 앱이 쓰는 API(/v1), 관리자 화면(/admin). 필요한 값: DATABASE_URL, SSAM_SECRET, SETUP_CODE
import { sql, env, reply, Stop } from "./kit";
import { SCHEMA, FILES } from "./schema";
import { plant } from "./store";
import { bucketOrigin, bucketOn, allow } from "./bucket";
import { bulk } from "./bulk";
import { hand } from "./hand";
import { chat } from "./chat";
import { sweep, think } from "./files";
import { look, tidyCovers } from "./covers";
import { sweepExams } from "./exams";
import { app } from "./app";
import { admin } from "./admin";
import { TOWN, tidyTowns } from "./town";
import { MISSIONS } from "./missions";

let ready = false;
const files: Record<string, [string, string]> = { "/admin": ["index.html", "text/html; charset=utf-8"], "/admin/app.js": ["app.js", "text/javascript; charset=utf-8"], "/admin/style.css": ["style.css", "text/css; charset=utf-8"] };
const guard = { "content-security-policy": "default-src 'none'; script-src 'self'; style-src 'self'; connect-src 'self' " + bucketOrigin() + "; img-src 'self' data: " + bucketOrigin() + "; form-action 'self'; frame-ancestors 'none'; base-uri 'none'", "x-frame-options": "DENY", "x-content-type-options": "nosniff", "referrer-policy": "no-referrer", "cache-control": "no-cache" };

// 쌤 문답 튜닝 화면. 요청 글을 고쳐 가며 /v1/ai/chat을 손님으로 부른다. 열쇠도 학생 정보도 없다
const labGuard = { "x-frame-options": "DENY", "x-content-type-options": "nosniff", "referrer-policy": "no-referrer", "cache-control": "no-cache", "x-robots-tag": "noindex" };
async function lab(name: string) {
  const f = /^(?:(?:cmaps|standard_fonts)\/)?[\w-]+(?:\.[\w-]+)*$/.test(name) ? Bun.file(import.meta.dir + "/lab/" + name) : null;
  if (!f || !(await f.exists())) throw new Stop(404, "없는 주소예요");
  return new Response(f, { headers: { ...labGuard, "content-type": name.endsWith(".mjs") ? "text/javascript; charset=utf-8" : f.type } });
}

const server = Bun.serve({
  port: Number(env.PORT ?? 3000), hostname: "0.0.0.0", maxRequestBodySize: 9_000_000,
  async fetch(req, s) {
    const url = new URL(req.url), path = url.pathname.replace(/\/+$/, "") || "/";
    const ip = req.headers.get("x-real-ip") ?? s.requestIP(req)?.address ?? "";
    try {
      if (path === "/health") return reply({ ready }, ready ? 200 : 503);
      if (path === "/") return new Response(null, { status: 302, headers: { location: "/admin" } });
      if (files[path] && req.method === "GET") return new Response(Bun.file(import.meta.dir + "/admin/" + files[path][0]), { headers: { ...guard, "content-type": files[path][1] } });
      if (req.method === "GET" && url.pathname === "/lab") return new Response(null, { status: 302, headers: { location: "/lab/" } });
      if (req.method === "GET" && url.pathname.startsWith("/lab/")) return await lab(url.pathname.slice(5) || "index.html");
      if ((path === "/bulk.py" || path === "/exams.py") && req.method === "GET") return await bulk(req, path);
      if (!ready) throw new Stop(503, "준비 중이에요");
      url.pathname = path;
      // 쌤이 오래 생각해도 끊기지 않게 기다리는 시간을 없앤다
      if (path === "/v1/ai/chat") { s.timeout(req, 0); return await chat(req, ip); }
      if (path === "/v1/hand/ai-key") return await hand(req, ip);
      if (path.startsWith("/v1/bulk/")) return await bulk(req, path);
      if (path.startsWith("/v1/")) return await app(req, path, ip);
      if (path.startsWith("/admin/api/")) return await admin(req, url, ip);
      throw new Stop(404, "없는 주소예요");
    } catch (e) {
      if (e instanceof Stop) return reply({ error: e.message, ...e.more }, e.status);
      console.error("request failed", req.method, path, (e as Error).message);
      return reply({ error: "잠깐 문제가 생겼어요" }, 500);
    }
  },
});
console.log("listening", server.port);
for (let i = 0; !ready; i++) {
  if (!env.DATABASE_URL) { console.error("DATABASE_URL이 없어요"); break; }
  try { await sql.begin(async (tx) => { await tx`select pg_advisory_xact_lock(72116)`; await tx.unsafe(SCHEMA); await tx.unsafe(FILES); await tx.unsafe(TOWN); await tx.unsafe(MISSIONS); }); await plant(); ready = true; console.log("ready"); }
  catch (e) { console.error("setup failed", (e as Error).message); if (i > 20) process.exit(1); await Bun.sleep(3000); }
}
if (bucketOn()) {
  const site = env.PUBLIC_URL ?? (env.RAILWAY_PUBLIC_DOMAIN ? "https://" + env.RAILWAY_PUBLIC_DOMAIN : `http://127.0.0.1:${server.port}`);
  allow([site]).then(() => console.log("bucket ready for", site), (e) => console.error("bucket", e.message));
}
if (ready) { think(); look(); }
setInterval(() => { if (ready) { sweep().then(tidyCovers).then(sweepExams).then(tidyTowns).catch((e) => console.error("sweep", e.message)); look(); } }, 10 * 60_000);
// 오래된 오류 기록은 90일 뒤에 지운다
setInterval(() => { if (ready) sql`delete from ssam.error_logs where created_at<now()-interval '90 days'`.catch(() => {}); }, 6 * 3600_000);
