// 시험용 버킷(S3)과 OpenAI. 진짜로 보내지 않는다. 버킷 주소: /b/<열쇠>, AI 주소: /v1/chat/completions
export const store = new Map<string, Uint8Array>();
export const seen = { cors: "", titles: [] as string[], body: null as any, sizes: [] as number[], jwks: { keys: [] as any[] }, looked: [] as string[] };
export function fake(port: number) {
  const cors = { "access-control-allow-origin": "*", "access-control-allow-methods": "PUT,GET", "access-control-allow-headers": "*", "access-control-expose-headers": "ETag" };
  return Bun.serve({ port, hostname: "127.0.0.1", maxRequestBodySize: 2e9, idleTimeout: 60, async fetch(req) {
    const u = new URL(req.url);
    if (req.method === "OPTIONS") return new Response(null, { headers: cors });
    if (u.pathname === "/v1/chat/completions") {
      const b: any = await req.json();
      if (Array.isArray(b.messages[1].content)) { const [t, p] = b.messages[1].content, q = JSON.parse(t.text), img = await fetch(p.image_url.url); seen.looked.push(q.책이름); const ok = img.ok && (await img.arrayBuffer()).byteLength > 500; return Response.json({ choices: [{ message: { content: JSON.stringify({ cover: ok, same: !/끝판왕/.test(q.책이름), seen: q.책이름 }) } }] }); }
      seen.body = b; const list = JSON.parse(b.messages[1].content); seen.titles.push(...list.map((x: any) => x.title));
      const rows = list.map((x: any) => { const t = x.title as string, math = /쎈|수학|대수|라벨/.test(t), eng = /영어/.test(t); return { no: x.no, title: t.replace(/ 정답$/, ""), series: /쎈/.test(t) ? "쎈" : /개념원리/.test(t) ? "개념원리" : "", subject: math ? "math" : eng ? "eng" : "box", course: /공통수학1/.test(t) ? "hm1" : /대수/.test(t) ? "halg" : /2-1/.test(t) ? "m21" : eng ? "heng" : "xbox", mood: /쎈/.test(t) ? "type" : /라벨/.test(t) ? "top" : "concept", part: /정답/.test(t) ? "정답·해설" : "본책", edition: "22개정", book: x.books[0] && /같은책/.test(t) ? x.books[0].id : 0, sure: math }; });
      return Response.json({ choices: [{ message: { content: JSON.stringify({ rows }) } }] });
    }
    if (u.pathname === "/jwks") return Response.json(seen.jwks);
    if (u.pathname.startsWith("/v1/models/")) return Response.json({});
    if (!u.pathname.startsWith("/b/")) return new Response("no", { status: 404 });
    if (u.searchParams.has("cors")) { seen.cors = await req.text(); return new Response("", { headers: cors }); }
    if (!u.searchParams.get("X-Amz-Signature")) return new Response("no sign", { status: 403, headers: cors });
    const k = decodeURIComponent(u.pathname.slice(3));
    if (req.method === "PUT") { const d = new Uint8Array(await req.arrayBuffer()); store.set(k, d); return new Response("", { headers: { ...cors, etag: `"${Bun.hash(d)}"` } }); }
    const d = store.get(k); if (!d) return new Response("none", { status: 404, headers: cors });
    if (req.method === "DELETE") { store.delete(k); return new Response(null, { status: 204 }); }
    return new Response(req.method === "HEAD" ? null : d, { headers: { ...cors, "content-length": String(d.length), etag: `"${Bun.hash(d)}"` } });
  } });
}
/** 견본 책방을 분류표처럼 넣는다 */
export async function sample(base: string, token: string) {
  const s = await Bun.file(import.meta.dir + "/../../app/src/main/assets/shelf.json").json();
  const r = await fetch(base + "/v1/bulk/catalog", { method: "POST", headers: { authorization: "Bearer " + token }, body: JSON.stringify({ books: s.books, items: s.items }) });
  if (!r.ok) throw Error("sample " + r.status + (await r.text()));
  return { shelf: s, got: (await r.json()) as any };
}
if (import.meta.main) { fake(Number(Bun.argv[2] ?? 3950)); console.log("fake bucket and AI"); }
