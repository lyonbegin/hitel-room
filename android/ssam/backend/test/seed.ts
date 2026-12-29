// 앱 연동 시험에 쓸 자료를 시험용 서버에 넣는다
import { sample, give, tinyPdf } from "./fake";
const BASE = Bun.env.BASE ?? "http://127.0.0.1:3900";
if (!/^http:\/\/(127\.0\.0\.1|localhost)/.test(BASE)) throw Error("시험은 내 컴퓨터의 서버에서만 해요");
let cookie = "";
async function adm(method: string, path: string, data?: unknown) {
  const r = await fetch(BASE + "/admin/api" + path, { method, headers: { "content-type": "application/json", "x-ssam-admin": "1", cookie }, body: data ? JSON.stringify(data) : undefined });
  const c = r.headers.get("set-cookie"); if (c) cookie = c.split(";")[0];
  if (!r.ok) throw Error(path + " " + r.status + " " + await r.text());
}
await adm("POST", "/setup", { code: Bun.env.SETUP_CODE, login: "boss", password: "test-pass-1" });
await adm("PUT", "/ai/key", { key: "sk-test-key-for-check-only-0001" });
const { token } = await (await fetch(BASE + "/admin/api/files/command", { method: "POST", headers: { "content-type": "application/json", "x-ssam-admin": "1", cookie }, body: "{}" })).json() as any;
await sample(BASE, token);
const shelf = await Bun.file(import.meta.dir + "/../../app/src/androidTest/assets/sample-shelf.json").json(), docs = [shelf.items[0][0]];
// 첫 책에는 파일을 하나 잇고 받기를 켜 둔다. 다른 몇 권은 파일만 잇는다
const item = shelf.items.find((i: any) => i[0] === docs[0]), title = shelf.books.find((b: any) => b[0] === item[1])[1];
await give(BASE, token, [...new Set<string>([docs[0], ...shelf.items.slice(9, 200).map((i: any) => i[0])])].filter((d) => d === docs[0] || shelf.items.find((i: any) => i[0] === d)[1] !== item[1]), tinyPdf("1. x + 3 = 5"));
const found = await (await fetch(BASE + "/admin/api/books?q=" + encodeURIComponent(title), { headers: { cookie } })).json() as any;
const book = found.rows.find((b: any) => b.id === item[1]);
await adm("PUT", "/books/" + book.id, { ...book, share: true });
// 책은 처음부터 열려 있다. 앱 시험이 두 경우를 다 보도록 나머지 책은 끈다
const listed = new Set(shelf.items.slice(9, 200).map((i: any) => i[1]));
for (const b of shelf.books.filter((b: any) => listed.has(b[0]) && b[0] !== item[1])) {
  const r = (await (await fetch(BASE + "/admin/api/books?q=" + encodeURIComponent(b[1]), { headers: { cookie } })).json() as any).rows.find((x: any) => x.id === b[0]);
  if (r) await adm("PUT", "/books/" + r.id, { ...r, share: false });
}
// 학교 족보 몇 장
const exam = async (path: string, data: unknown) => (await fetch(BASE + "/v1/bulk/exams/" + path, { method: "POST", headers: { authorization: "Bearer " + token }, body: JSON.stringify(data) })).json() as any;
const papers = [[2025, "2", "기말", "수학", "2"], [2025, "1", "중간", "수학", "2"], [2024, "2", "기말", "수학", "2"], [2025, "1", "중간", "영어", "2"], [2025, "1", "기말", "국어", "3"]].map(([year, term, kind, subject, grade], i) => ({ no: String(15071500 + i), name: `${15071500 + i}.pdf`, size: tinyPdf().length, title: `한빛중 ${year} ${subject}`, school: "한빛중학교", region: "서울", level: "중학교", grade, term, kind, subject, year, questions: 25 }));
papers.push({ ...papers[0], no: "15071590", name: "15071590.pdf", school: "강서고등학교", level: "고등학교" });
for (const f of (await exam("sign", { files: papers })).files) await fetch(f.url, { method: "PUT", body: tinyPdf() });
if ((await exam("done", { nos: papers.map((p) => p.no) })).n !== 6) throw Error("exams");
await adm("PUT", "/store/text", { key: "name", value: "연동 책방" });
await adm("POST", "/notices", { title: "연동 공지", body: "서버에서 온 글이에요" });
await adm("PUT", "/app", { closed: false, flags: { signup: true, store: true, exam: true, together: false, mission: true, makebook: true } });
for (let i = 0; ; i++) { const o = await (await fetch(BASE + "/admin/api/store", { headers: { cookie } })).json() as any; if (o.covers.ok > 0 && !o.covers.checking) break; if (i > 300) throw Error("cover"); await Bun.sleep(200); }
console.log("시험 자료를 넣었어요");
