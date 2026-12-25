// SSAI 서버: 내 링크, 전화 울리기, 기록. build.py 가 만든다.
import { createHash } from "node:crypto";
import { gunzipSync, gzipSync } from "node:zlib";

const env = Bun.env;
const page = (raw: string, type: string) => ({ type, raw, gz: gzipSync(raw), etag: '"' + createHash("sha256").update(raw).digest("hex").slice(0, 16) + '"' });
const html = "text/html; charset=utf-8";
const LINK_HTML = @@HTML;
const LINK_JS = page(@@JS, "text/javascript; charset=utf-8");
function send(req: Request, p: any) {
  const headers: Record<string, string> = { "content-type": p.type, etag: p.etag, "cache-control": "no-cache", "x-content-type-options": "nosniff", "referrer-policy": "no-referrer", vary: "accept-encoding" };
  if (req.headers.get("if-none-match") === p.etag) return new Response(null, { status: 304, headers });
  if (!(req.headers.get("accept-encoding") ?? "").includes("gzip")) return new Response(p.raw, { headers });
  return new Response(p.gz, { headers: { ...headers, "content-encoding": "gzip" } });
}
const json = (body: any, status = 200) => Response.json(body, { status, headers: { "cache-control": "no-store" } });

// @@SSAI
const server = Bun.serve({
  port: Number(env.PORT ?? 3000),
  hostname: "0.0.0.0",
  idleTimeout: 60,
  maxRequestBodySize: 2_100_000,
  async fetch(req, server) {
    const path = new URL(req.url).pathname.replace(/(.)\/+$/, "$1");
    if (path === "/health") return json({ ok: true, ssai: await ssai.state() });
    if (path === "/") return new Response(null, { status: 302, headers: { location: "/admin" } });
    if (ssaiManage.pages[path] && req.method === "GET") return ssaiManage.show(req, path);
    if (path.startsWith("/admin/api/") || path.startsWith("/ssai/") || path.startsWith("/v/")) return ssai.fetch(req, path, server);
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
setInterval(() => ssai.tidy(), 6 * 3600_000);
