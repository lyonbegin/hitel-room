// 책 표지: 버킷에 올라온 PDF에서 첫 페이지를 그대로 떼어 쓴다. 지어낸 그림은 쓰지 않는다. 첫 페이지가 없으면 표지도 없다
import { rm } from "node:fs/promises";
import { sql, token } from "./kit";
import { forget } from "./store";
import { signed, erase, bucketOn } from "./bucket";

/** 책 b에 붙은 표지. 그 문서의 파일이 지금도 연결되어 있을 때만 */
export const COVER = (b: string) => `(select c.key from ssam.covers c join ssam.items ci on ci.document_id=c.doc and ci.book_id=${b} and ci.file_key is not null where c.book_id=${b} and c.status='ok' order by c.rank,c.doc limit 1)`;
const RANK = "case i.part when '본책' then 0 when '교사용' then 1 else 9 end";
// 표지가 아직 없고, 관리자가 빼지 않았고, 못 연 적 없는 PDF가 있는 책
const TODO = `from ssam.items i join ssam.books b on b.id=i.book_id where i.file_key is not null and i.file_name ~* '[.]pdf$'
  and ${COVER("b.id")} is null and not exists(select 1 from ssam.covers x where x.book_id=b.id and x.status='off') and not exists(select 1 from ssam.covers x where x.doc=i.document_id and x.status='no')`;
export class Broken extends Error {}
let busy = false, more = false;
/** 표지가 없는 책의 첫 페이지를 뽑는다. 파일이 연결될 때마다, 그리고 10분마다 부른다 */
export async function look() {
  if (!bucketOn()) return;
  if (busy) { more = true; return; }
  busy = true;
  try {
    for (;;) {
      more = false;
      const rows = await sql.unsafe(`select distinct on (b.id) i.document_id doc,b.id book,i.file_key file,${RANK} rank ${TODO} order by b.id,${RANK},i.source_no limit 2`);
      if (!rows.length) { if (more) continue; break; }
      await Promise.all(rows.map(async (r: any) => {
        const key = `covers/${r.doc}-${token().slice(0, 8)}.jpg`; let status = "ok", note = "";
        try {
          const up = await fetch(signed("PUT", key, 600), { method: "PUT", body: await page(r.file), signal: AbortSignal.timeout(60000) });
          if (!up.ok) throw Error("bucket " + up.status);
        } catch (e) { if (!(e instanceof Broken)) throw e; status = "no"; note = e.message.slice(0, 200); console.error("cover", r.doc, note); }
        await sql`insert into ssam.covers(doc,book_id,rank,key,status,note) values(${r.doc},${r.book},${r.rank},${status === "ok" ? key : ""},${status},${note})
          on conflict(doc) do update set book_id=excluded.book_id,rank=excluded.rank,key=excluded.key,status=excluded.status,note=excluded.note,at=now()`;
      }));
      forget();
    }
  } catch (e) { console.error("covers", (e as Error).message); } finally { busy = false; }
}
/** PDF 하나를 잠깐 받아 첫 페이지만 그림으로 바꾼다 */
export async function page(file: string) {
  const at = `/tmp/cover-${token().slice(0, 12)}`, pdf = at + ".pdf", jpg = at + ".jpg";
  try {
    const r = await fetch(signed("GET", file, 900), { signal: AbortSignal.timeout(600000) });
    if (r.status === 404) throw new Broken("버킷에 파일이 없어요");
    if (!r.ok || !r.body) throw Error("bucket " + r.status);
    const w = Bun.file(pdf).writer(); for await (const b of r.body as any) { w.write(b); await w.flush(); } await w.end();
    const p = Bun.spawn(["pdftoppm", "-f", "1", "-l", "1", "-singlefile", "-jpeg", "-scale-to-x", "600", "-scale-to-y", "-1", pdf, at], { stdout: "ignore", stderr: "pipe", timeout: 90000 });
    const why = await new Response(p.stderr).text(), code = await p.exited, out = Bun.file(jpg);
    if (code !== 0 || !await out.exists() || out.size < 200) throw new Broken("첫 페이지를 열지 못했어요: " + why.trim().slice(0, 120));
    return await out.arrayBuffer();
  } finally { await Promise.all([rm(pdf, { force: true }), rm(jpg, { force: true })]); }
}
export const coverUrl = async (key: string) => (await sql`select 1 from ssam.covers where key=${key} and status='ok'`).length ? signed("GET", key, 900) : null;
export const tally = async () => (await sql.unsafe(`select (select count(*) from ssam.books b where ${COVER("b.id")} is not null)::int ok,(select count(distinct b.id) ${TODO})::int checking`))[0];
/** 관리자가 뺀 책은 다시 붙이지 않는다 */
export async function uncover(book: number) { await sql`update ssam.covers set status='off' where book_id=${book} and status='ok'`; forget(); }
/** 안 쓰는 그림은 버킷에서 지운다. 파일이 없어진 문서의 기록도 치운다 */
export async function tidyCovers() {
  for (const r of await sql`select doc,key,status from ssam.covers c where (key<>'' and status in ('no','off')) or (status not in ('no','off') and not exists(select 1 from ssam.items i where i.document_id=c.doc and i.file_key is not null)) limit 500`) {
    await erase(r.key);
    if (r.status === "no" || r.status === "off") await sql`update ssam.covers set key='' where doc=${r.doc}`; else await sql`delete from ssam.covers where doc=${r.doc}`;
  }
}
