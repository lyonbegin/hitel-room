// 쌤 책방 서버: 책방의 책·코너 이름·문구·화면 순서를 모두 SQL(ssam 스키마)에서 읽어 앱에 준다.
// Railway Function(Bun). 필요한 값: DATABASE_URL, SSAM_KEY_HASH(앱 열쇠의 SHA-256).
// 책 자료는 비어 있을 때 한 번만, 열쇠를 가진 앱이 /v1/import로 넣는다. 그 뒤로는 SQL이 원본이다
const { sql } = Bun;
const env = Bun.env;

const TABLES = `
create schema if not exists ssam;
create table if not exists ssam.meta(key text primary key, value text not null);
create table if not exists ssam.texts(key text primary key, value text not null);
create table if not exists ssam.levels(code text primary key, name text not null, sort int not null);
create table if not exists ssam.subjects(code text primary key, name text not null, nick text not null, line text not null default '', color text not null, art text not null default '', sort int not null);
create table if not exists ssam.courses(code text primary key, level text not null references ssam.levels, short text not null, name text not null, nick text not null, line text not null default '', color text not null, sort int not null);
create table if not exists ssam.moods(code text primary key, name text not null, nick text not null, line text not null default '', color text not null, sort int not null);
create table if not exists ssam.sections(id serial primary key, kind text not null, title text not null default '', note text not null default '', opts jsonb not null default '{}', level text not null default '', sort int not null, visible boolean not null default true);
create table if not exists ssam.books(id serial primary key, title text not null, series text not null default '', subject text not null references ssam.subjects, course text not null references ssam.courses, mood text not null references ssam.moods, edition text not null default '', detail text not null default '', line text not null default '', buy_url text not null default '', visible boolean not null default true);
create table if not exists ssam.items(document_id text primary key, book_id int not null references ssam.books, title text not null, part text not null, source_no int not null);
create index if not exists items_book on ssam.items(book_id);
create index if not exists books_place on ssam.books(course, subject, mood);
create table if not exists ssam.labels(id serial primary key, document_id text not null, title text not null, subject text not null, course text not null, at timestamptz not null default now());
`;

async function setup() {
  await sql.begin(async (tx) => {
    await tx`select pg_advisory_xact_lock(72117)`;
    const count = async () => (await tx`select count(*)::int n from information_schema.tables where table_schema not in ('ssam','pg_catalog','information_schema')`)[0].n;
    const before = await count();
    await tx.unsafe(TABLES);
    const n = (await tx`select (select count(*) from ssam.books)::int books,(select count(*) from ssam.items)::int items,(select count(*) from ssam.sections)::int sections,(select count(distinct course) from ssam.books)::int courses`)[0];
    console.log(`ready books=${n.books} items=${n.items} sections=${n.sections} courses=${n.courses} other_tables=${before}->${await count()}`);
  });
}

// ---- 책방 한 벌. 1분 동안은 만들어 둔 것을 쓴다
let cached: { at: number; body: string; gz: Uint8Array; tag: string } | null = null;
async function shelf() {
  if (cached && Date.now() - cached.at < 60_000) return cached;
  const row = (await sql`select json_build_object(
    'texts',(select json_object_agg(key,value order by key) from ssam.texts),
    'levels',(select json_agg(json_build_array(code,name) order by sort) from ssam.levels),
    'subjects',(select json_agg(json_build_array(code,name,nick,line,color,art) order by sort) from ssam.subjects),
    'courses',(select json_agg(json_build_array(code,level,short,name,nick,line,color) order by sort) from ssam.courses),
    'moods',(select json_agg(json_build_array(code,name,nick,line,color) order by sort) from ssam.moods),
    'sections',(select json_agg(json_build_array(kind,title,note,opts,level) order by sort,id) from ssam.sections where visible),
    'books',(select json_agg(json_build_array(id,title,series,subject,course,mood,edition,detail,line,buy_url) order by id) from ssam.books where visible),
    'items',(select json_agg(json_build_array(i.document_id,i.book_id,i.title,i.part,i.source_no) order by i.book_id,i.source_no) from ssam.items i join ssam.books b on b.id=i.book_id where b.visible)
  )::text body`)[0];
  const tag = '"' + new Bun.CryptoHasher("sha256").update(row.body).digest("hex").slice(0, 20) + '"';
  cached = { at: Date.now(), body: row.body, gz: Bun.gzipSync(new TextEncoder().encode(row.body)), tag };
  return cached;
}

/** 비어 있는 책방에 자료 한 벌을 넣는다. 이미 있으면 건드리지 않는다 */
async function fill(req: Request) {
  if (Number(req.headers.get("content-length") ?? 0) > 5_000_000) return Response.json({ error: "자료가 너무 커요" }, { status: 413 });
  const raw = new Uint8Array(await req.arrayBuffer());
  const d = JSON.parse(new TextDecoder().decode(raw[0] === 0x1f && raw[1] === 0x8b ? Bun.gunzipSync(raw) : raw));
  if (!d.books?.length || !d.items?.length || !d.sections?.length) return Response.json({ error: "빈 자료예요" }, { status: 400 });
  const done = await sql.begin(async (tx) => {
    await tx`select pg_advisory_xact_lock(72117)`;
    if ((await tx`select 1 from ssam.meta where key='seeded'`).length) return false;
    // 배열의 배열을 한 번에 넣는다. $1은 JSON 글자 그대로 넘긴다
    const put = (q: string, rows: unknown) => tx.unsafe(q, [JSON.stringify(rows)]);
    const from = "from json_array_elements($1::text::json) with ordinality as r(v,n)";
    await put(`insert into ssam.texts select v->>0,v->>1 ${from}`, Object.entries(d.texts));
    await put(`insert into ssam.levels select v->>0,v->>1,n ${from}`, d.levels);
    await put(`insert into ssam.subjects select v->>0,v->>1,v->>2,v->>3,v->>4,v->>5,n ${from}`, d.subjects);
    await put(`insert into ssam.courses select v->>0,v->>1,v->>2,v->>3,v->>4,v->>5,v->>6,n ${from}`, d.courses);
    await put(`insert into ssam.moods select v->>0,v->>1,v->>2,v->>3,v->>4,n ${from}`, d.moods);
    await put(`insert into ssam.sections(kind,title,note,opts,level,sort) select v->>0,v->>1,v->>2,(v->3)::jsonb,v->>4,n*10 ${from}`, d.sections);
    await put(`insert into ssam.books(id,title,series,subject,course,mood,edition,detail) select (v->>0)::int,v->>1,v->>2,v->>3,v->>4,v->>5,v->>6,v->>7 ${from}`, d.books);
    await put(`insert into ssam.items select v->>0,(v->>1)::int,v->>2,v->>3,(v->>4)::int ${from}`, d.items);
    await tx`select setval('ssam.books_id_seq',(select max(id) from ssam.books))`;
    await tx`insert into ssam.meta values('seeded',now()::text)`;
    return true;
  });
  cached = null;
  if (done) console.log(`imported books=${d.books.length} items=${d.items.length}`);
  return done ? Response.json({ ok: true }) : Response.json({ error: "이미 자료가 있어요" }, { status: 409 });
}

/** 정체불명 책에 이름표를 붙이면 그 과정으로 옮겨 간다 */
async function label(b: any) {
  const title = String(b.title ?? "").trim().slice(0, 80), id = String(b.document_id ?? "");
  if (!title || !id) return Response.json({ error: "이름과 자료 번호가 필요해요" }, { status: 400 });
  const ok = await sql.begin(async (tx) => {
    const it = (await tx`select i.book_id,b.subject from ssam.items i join ssam.books b on b.id=i.book_id where i.document_id=${id} for update of i`)[0];
    const place = (await tx`select (select code from ssam.courses where code=${String(b.course)}) course,(select code from ssam.subjects where code=${String(b.subject)}) subject`)[0];
    if (!it || it.subject !== "box" || !place.course || !place.subject || place.subject === "box") return false;
    await tx`update ssam.books set title=${title},subject=${place.subject},course=${place.course},mood='sheet' where id=${it.book_id}`;
    await tx`update ssam.items set title=${title} where document_id=${id}`;
    await tx`insert into ssam.labels(document_id,title,subject,course) values(${id},${title},${place.subject},${place.course})`;
    return true;
  });
  if (!ok) return Response.json({ error: "이미 이름표가 붙었거나 없는 자료예요" }, { status: 409 });
  cached = null;
  return Response.json({ ok: true });
}

const sha = (s: string) => new Bun.CryptoHasher("sha256").update(s).digest("hex");
const same = (a: string, b: string) => { const x = new TextEncoder().encode(a), y = new TextEncoder().encode(b); return x.length === y.length && crypto.timingSafeEqual(x, y); };
let ready = false;
Bun.serve({
  port: Number(env.PORT ?? 3000),
  async fetch(req) {
    const path = new URL(req.url).pathname;
    if (path === "/health") return Response.json({ ready }, { status: ready ? 200 : 503 });
    if (!env.SSAM_KEY_HASH || !same(sha(req.headers.get("x-ssam-key") ?? ""), env.SSAM_KEY_HASH)) return Response.json({ error: "열쇠가 맞지 않아요" }, { status: 401 });
    if (!ready) return Response.json({ error: "준비 중이에요" }, { status: 503 });
    try {
      if (path === "/v1/import" && req.method === "POST") return await fill(req);
      if (path === "/v1/shelf" && req.method === "GET") {
        if (!(await sql`select 1 from ssam.meta where key='seeded'`).length) return Response.json({ empty: true }, { status: 409 });
        const s = await shelf(), h: Record<string, string> = { etag: s.tag, "cache-control": "no-cache", "content-type": "application/json; charset=utf-8", vary: "accept-encoding" };
        if (req.headers.get("if-none-match") === s.tag) return new Response(null, { status: 304, headers: h });
        if ((req.headers.get("accept-encoding") ?? "").includes("gzip")) return new Response(s.gz, { headers: { ...h, "content-encoding": "gzip" } });
        return new Response(s.body, { headers: h });
      }
      if (path === "/v1/label" && req.method === "POST") return await label(await req.json());
    } catch (e) { console.error("request failed", path, (e as Error).message); return Response.json({ error: "잠깐 문제가 생겼어요" }, { status: 500 }); }
    return Response.json({ error: "없는 주소예요" }, { status: 404 });
  },
});
for (let i = 0; !ready; i++) {
  if (!env.DATABASE_URL) { console.log("waiting for DATABASE_URL"); break; }
  try { await setup(); ready = true; }
  catch (e) { console.error("setup failed", (e as Error).message); if (i > 8) break; await Bun.sleep(3000); }
}
