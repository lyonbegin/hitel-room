// 책방: 앱에 한 벌로 내려주기
import { sql, js } from "./kit";
let cached: { at: number; body: string; gz: Uint8Array; tag: string } | null = null;
export const forget = () => { cached = null; };
export async function shelf() {
  if (cached && Date.now() - cached.at < 60_000) return cached;
  const row = (await sql`select (select count(*) from ssam.books)::int n, json_build_object(
    'texts',(select json_object_agg(key,value order by key) from ssam.texts),
    'levels',(select json_agg(json_build_array(code,name) order by sort) from ssam.levels),
    'subjects',(select json_agg(json_build_array(code,name,nick,line,color,art) order by sort) from ssam.subjects),
    'courses',(select json_agg(json_build_array(code,level,short,name,nick,line,color) order by sort) from ssam.courses),
    'moods',(select json_agg(json_build_array(code,name,nick,line,color) order by sort) from ssam.moods),
    'sections',(select json_agg(json_build_array(kind,title,note,opts,level) order by sort,id) from ssam.sections where visible),
    'books',(select json_agg(json_build_array(id,title,series,subject,course,mood,edition,detail,line,buy_url,coalesce((select c.key from ssam.covers c where c.book_id=books.id and c.status='ok' order by c.rank,c.doc limit 1),'')) order by id) from ssam.books where visible),
    'items',(select json_agg(json_build_array(i.document_id,i.book_id,i.title,i.part,i.source_no) order by i.book_id,i.source_no) from ssam.items i join ssam.books b on b.id=i.book_id where b.visible)
  )::text body`)[0];
  if (!row.n) return null;
  const tag = '"' + new Bun.CryptoHasher("sha256").update(row.body).digest("hex").slice(0, 20) + '"';
  return cached = { at: Date.now(), body: row.body, gz: Bun.gzipSync(new TextEncoder().encode(row.body)), tag };
}
/** 처음 켠 서버에 분류, 코너, 문구를 넣는다. 책은 넣지 않는다 */
export async function plant() {
  const d = await Bun.file(import.meta.dir + "/base.json").json();
  await sql.begin(async (tx) => {
    await tx`select pg_advisory_xact_lock(72117)`;
    if ((await tx`select 1 from ssam.levels limit 1`).length) return;
    const put = (q: string, rows: unknown) => tx.unsafe(q, [js(rows)]);
    const from = "from json_array_elements($1::text::json) with ordinality as r(v,n) on conflict do nothing";
    await put(`insert into ssam.texts select v->>0,v->>1 ${from}`, Object.entries(d.texts));
    await put(`insert into ssam.levels select v->>0,v->>1,n ${from}`, d.levels);
    await put(`insert into ssam.subjects select v->>0,v->>1,v->>2,v->>3,v->>4,v->>5,n ${from}`, d.subjects);
    await put(`insert into ssam.courses select v->>0,v->>1,v->>2,v->>3,v->>4,v->>5,v->>6,n ${from}`, d.courses);
    await put(`insert into ssam.moods select v->>0,v->>1,v->>2,v->>3,v->>4,n ${from}`, d.moods);
    await put(`insert into ssam.sections(kind,title,note,opts,level,sort) select v->>0,v->>1,v->>2,(v->3)::jsonb,v->>4,n*10 ${from}`, d.sections);
  });
}
