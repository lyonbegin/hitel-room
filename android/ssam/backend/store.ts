// 책방: 앱에 한 벌로 내려주기, 관리자가 자료 넣기
import { sql, js, bad } from "./kit";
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
    'books',(select json_agg(json_build_array(id,title,series,subject,course,mood,edition,detail,line,buy_url) order by id) from ssam.books where visible),
    'items',(select json_agg(json_build_array(i.document_id,i.book_id,i.title,i.part,i.source_no) order by i.book_id,i.source_no) from ssam.items i join ssam.books b on b.id=i.book_id where b.visible)
  )::text body`)[0];
  if (!row.n) return null;
  const tag = '"' + new Bun.CryptoHasher("sha256").update(row.body).digest("hex").slice(0, 20) + '"';
  return cached = { at: Date.now(), body: row.body, gz: Bun.gzipSync(new TextEncoder().encode(row.body)), tag };
}
/** 자료 한 벌(shelf.json)로 책방 전체를 바꾼다 */
export async function fill(d: any) {
  for (const k of ["levels", "subjects", "courses", "moods", "sections", "books", "items"]) if (!Array.isArray(d[k]) || !d[k].length) throw bad(`${k} 자료가 없어요. shelf.json 파일인지 확인해 주세요`);
  await sql.begin(async (tx) => {
    await tx`select pg_advisory_xact_lock(72117)`;
    await tx`truncate ssam.items,ssam.books,ssam.sections,ssam.moods,ssam.courses,ssam.subjects,ssam.levels,ssam.texts restart identity cascade`;
    const put = (q: string, rows: unknown) => tx.unsafe(q, [js(rows)]);
    const from = "from json_array_elements($1::text::json) with ordinality as r(v,n)";
    await put(`insert into ssam.texts select v->>0,v->>1 ${from}`, Object.entries(d.texts ?? {}));
    await put(`insert into ssam.levels select v->>0,v->>1,n ${from}`, d.levels);
    await put(`insert into ssam.subjects select v->>0,v->>1,v->>2,v->>3,v->>4,v->>5,n ${from}`, d.subjects);
    await put(`insert into ssam.courses select v->>0,v->>1,v->>2,v->>3,v->>4,v->>5,v->>6,n ${from}`, d.courses);
    await put(`insert into ssam.moods select v->>0,v->>1,v->>2,v->>3,v->>4,n ${from}`, d.moods);
    await put(`insert into ssam.sections(kind,title,note,opts,level,sort) select v->>0,v->>1,v->>2,(v->3)::jsonb,v->>4,n*10 ${from}`, d.sections);
    await put(`insert into ssam.books(id,title,series,subject,course,mood,edition,detail,line,buy_url) select (v->>0)::int,v->>1,v->>2,v->>3,v->>4,v->>5,v->>6,v->>7,coalesce(v->>8,''),coalesce(v->>9,'') ${from}`, d.books);
    await put(`insert into ssam.items select v->>0,(v->>1)::int,v->>2,v->>3,(v->>4)::int ${from}`, d.items);
    await tx`select setval('ssam.books_id_seq',(select max(id) from ssam.books))`;
  });
  forget();
  return { books: d.books.length, items: d.items.length };
}
