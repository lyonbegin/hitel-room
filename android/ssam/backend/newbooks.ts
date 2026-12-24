// 새 책: 관리자 컴퓨터의 Gemma가 쓴 책. 원본은 오지 않고 다 만든 PDF만 버킷의 newbooks/에 들어온다
import { sql, Stop, bad, text, token } from "./kit";
import { signed, head } from "./bucket";

const int = (x: any, max: number) => Math.max(0, Math.min(max, Math.floor(Number(x) || 0)));
export async function findBook(q: any) {
  const s = text(q, 60).replace(/[\\%_]/g, "\\$&"); if (!s) return [];
  return await sql`select b.id,b.title,k.name course from ssam.books b join ssam.courses k on k.code=b.course where b.title ilike ${"%" + s.split(/\s+/).join("%") + "%"} order by length(b.title),b.id limit 10`;
}
export async function newBook(b: any, admin: string) {
  const title = text(b.title, 120), size = int(b.size, 2e8), book = int(b.book, 2e9) || null;
  if (!title || size < 500) throw bad("새 책 파일이 비어 있어요");
  if (book && !(await sql`select 1 from ssam.books where id=${book}`).length) throw bad("없는 책이에요");
  const key = `newbooks/${token().slice(0, 16)}.pdf`;
  const r = (await sql`insert into ssam.new_books(title,base,book_id,key,size,units,problems,model,by_admin) values(${title},${text(b.base, 200)},${book},${key},${size},${int(b.units, 1e4)},${int(b.problems, 1e5)},${text(b.model, 60)},${admin}) returning id`)[0];
  return { id: Number(r.id), key, url: signed("PUT", key, 3600) };
}
export async function newBookDone(id: any, admin: string) {
  const r = (await sql`select id,key,size,title,status from ssam.new_books where id=${int(id, 1e15)}`)[0]; if (!r) throw new Stop(404, "없는 새 책이에요");
  if (r.status === "done") return { ok: true };
  const h = await head(r.key); if (!h || h.size !== Number(r.size)) throw new Stop(409, "아직 다 올라오지 않았어요");
  await sql`update ssam.new_books set status='done',at=now() where id=${r.id}`;
  await sql`insert into ssam.audit_logs(admin,action,target) values(${admin},'새 책 올리기',${r.title})`;
  return { ok: true };
}
