// 시험용 버킷(S3)과 OpenAI. 진짜로 보내지 않는다. 버킷 주소: /b/<열쇠>, AI 주소: /v1/chat/completions
export const store = new Map<string, Uint8Array>();
export const seen = { cors: "", titles: [] as string[], body: null as any, auth: "", sizes: [] as number[], jwks: { keys: [] as any[] }, looked: [] as string[], tiers: [] as string[] };
export function fake(port: number) {
  const cors = { "access-control-allow-origin": "*", "access-control-allow-methods": "PUT,GET", "access-control-allow-headers": "*", "access-control-expose-headers": "ETag" };
  return Bun.serve({ port, hostname: "127.0.0.1", maxRequestBodySize: 2e9, idleTimeout: 60, async fetch(req) {
    const u = new URL(req.url);
    if (req.method === "OPTIONS") return new Response(null, { headers: cors });
    if (u.pathname === "/v1/chat/completions") {
      const b: any = await req.json();
      // 쌤 대화: 천천히 흘려보낸다. 12초를 쉬는 것은 오래 생각하는 쌤이다
      if (b.stream) {
        seen.body = b; seen.auth = req.headers.get("authorization") ?? ""; const last = JSON.stringify(b.messages.at(-1).content);
        if (last.includes("고장")) return new Response("{}", { status: 401 });
        const line = (x: unknown) => new TextEncoder().encode("data: " + (typeof x === "string" ? x : JSON.stringify(x)) + "\n\n");
        return new Response(new ReadableStream({ async start(c) {
          c.enqueue(line({ choices: [{ delta: { role: "assistant" } }] })); await Bun.sleep(last.includes("오래") ? 12000 : 50);
          for (const t of ["안녕! ", "로그인 없이도 ", "답해요."]) { c.enqueue(line({ choices: [{ delta: { content: t } }] })); await Bun.sleep(30); }
          c.enqueue(line({ choices: [{ delta: {}, finish_reason: "stop" }] })); c.enqueue(line("[DONE]")); c.close();
        } }), { headers: { "content-type": "text/event-stream" } });
      }
      if (Array.isArray(b.messages[1].content)) { const [t, p] = b.messages[1].content, q = JSON.parse(t.text), img = await fetch(p.image_url.url); seen.looked.push(q.책이름); const ok = img.ok && (await img.arrayBuffer()).byteLength > 500; return Response.json({ choices: [{ message: { content: JSON.stringify({ cover: ok, same: !/끝판왕/.test(q.책이름), seen: q.책이름 }) } }] }); }
      seen.body = b; const list = JSON.parse(b.messages[1].content); seen.titles.push(...list.map((x: any) => x.title));
      const rows = list.map((x: any) => { const t = x.title as string, math = /쎈|수학|대수|라벨/.test(t), eng = /영어/.test(t); return { no: x.no, title: t.replace(/ 정답$/, ""), series: /쎈/.test(t) ? "쎈" : /개념원리/.test(t) ? "개념원리" : "", subject: math ? "math" : eng ? "eng" : "box", course: /공통수학1/.test(t) ? "hm1" : /대수/.test(t) ? "halg" : /2-1/.test(t) ? "m21" : eng ? "heng" : "xbox", mood: /쎈/.test(t) ? "type" : /라벨/.test(t) ? "top" : "concept", part: /정답/.test(t) ? "정답·해설" : "본책", edition: "22개정", book: x.books[0] && /같은책/.test(t) ? x.books[0].id : 0, sure: math }; });
      return Response.json({ choices: [{ message: { content: JSON.stringify({ rows }) } }] });
    }
    // 긴 수업: Responses 모양으로 흘려보낸다
    if (u.pathname === "/v1/responses") {
      const b: any = await req.json(); seen.body = b; seen.tiers.push(b.service_tier ?? "보통"); const last = JSON.stringify(b.input.at(-1).content);
      if (last.includes("고장") || (last.includes("붐빔") && b.service_tier === "flex")) return Response.json({ error: { code: "flex_unavailable" } }, { status: 429 });
      const line = (x: any) => new TextEncoder().encode(`event: ${x.type}\ndata: ${JSON.stringify(x)}\n\n`);
      return new Response(new ReadableStream({ async start(c) {
        c.enqueue(line({ type: "response.created", response: {} }));
        for (const delta of ["root = ", "Col([])"]) { c.enqueue(line({ type: "response.output_text.delta", delta })); await Bun.sleep(20); }
        c.enqueue(line(last.includes("넘침") ? { type: "response.incomplete", response: { incomplete_details: { reason: "max_output_tokens" }, usage: { input_tokens: 9, output_tokens: 60000 } } } : { type: "response.completed", response: { service_tier: b.service_tier ?? "default", usage: { input_tokens: 9, output_tokens: 7 } } })); c.close();
      } }), { headers: { "content-type": "text/event-stream" } });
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
/** 글 한 줄이 든 한 쪽짜리 PDF */
export function tinyPdf(line = "1. x + 3 = 5") {
  const body = `BT /F1 16 Tf 40 300 Td (${line}) Tj ET`, objs = ["<</Type/Catalog/Pages 2 0 R>>", "<</Type/Pages/Kids[3 0 R]/Count 1>>", "<</Type/Page/Parent 2 0 R/MediaBox[0 0 300 400]/Resources<</Font<</F1 5 0 R>>>>/Contents 4 0 R>>", `<</Length ${body.length}>>stream\n${body}\nendstream`, "<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>"];
  let out = "%PDF-1.4\n"; const at = objs.map((o, i) => { const n = out.length; out += `${i + 1} 0 obj${o}endobj\n`; return n; }), x = out.length;
  out += `xref\n0 ${objs.length + 1}\n0000000000 65535 f \n` + at.map((n) => String(n).padStart(10, "0") + " 00000 n \n").join("") + `trailer<</Size ${objs.length + 1}/Root 1 0 R>>\nstartxref\n${x}\n%%EOF`;
  return new TextEncoder().encode(out);
}
/** 아는 문서에 PDF를 올려 잇는다 (대량 올리기 API) */
export async function give(base: string, token: string, docs: string[], data = tinyPdf()) {
  const ask = async (path: string, x: unknown) => { const r = await fetch(base + "/v1/bulk/" + path, { method: "POST", headers: { authorization: "Bearer " + token }, body: JSON.stringify(x) }); if (!r.ok) throw Error(path + " " + r.status + (await r.text())); return (await r.json()) as any; };
  for (let i = 0; i < docs.length; i += 100) {
    const part = docs.slice(i, i + 100);
    for (const f of (await ask("sign", { files: part.map((d) => ({ name: `자료_${d}.pdf`, size: data.length })) })).files) {
      if (f.state !== "put") throw Error("give " + JSON.stringify(f));
      await fetch(f.url, { method: "PUT", body: data });
      if ((await ask("done", { id: f.id })).status !== "done") throw Error("give done " + f.doc);
    }
  }
}
/** 견본 책방을 분류표처럼 넣는다 */
export async function sample(base: string, token: string) {
  const s = await Bun.file(import.meta.dir + "/../../app/src/androidTest/assets/sample-shelf.json").json();
  const r = await fetch(base + "/v1/bulk/catalog", { method: "POST", headers: { authorization: "Bearer " + token }, body: JSON.stringify({ books: s.books, items: s.items }) });
  if (!r.ok) throw Error("sample " + r.status + (await r.text()));
  return { shelf: s, got: (await r.json()) as any };
}
if (import.meta.main) { fake(Number(Bun.argv[2] ?? 3950)); console.log("fake bucket and AI"); }
