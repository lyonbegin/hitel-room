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
// 표지 하나 (가짜 버킷과 가짜 AI가 켜져 있어야 한다)
const bulk = async (path: string, data: unknown) => (await fetch(BASE + "/v1/bulk/covers/" + path, { method: "POST", headers: { authorization: "Bearer " + token }, body: JSON.stringify(data) })).json() as any;
const shelf = await Bun.file(import.meta.dir + "/../../app/src/androidTest/assets/sample-shelf.json").json(), docs = (await bulk("plan", { docs: shelf.items.slice(0, 9).map((i: any) => i[0]) })).docs.slice(0, 1);
for (const f of (await bulk("sign", { docs })).files) await fetch(f.url, { method: "PUT", body: Bun.file(import.meta.dir + "/cover.jpg") });
if ((await bulk("done", { docs })).n !== 1) throw Error("cover");
// 표지 있는 책에는 파일을 잇고 받기를 허용한다. 다른 몇 권은 파일만 잇는다
const item = shelf.items.find((i: any) => i[0] === docs[0]), title = shelf.books.find((b: any) => b[0] === item[1])[1];
await give(BASE, token, [...new Set<string>([docs[0], ...shelf.items.slice(9, 200).map((i: any) => i[0])])].filter((d) => d === docs[0] || shelf.items.find((i: any) => i[0] === d)[1] !== item[1]), tinyPdf("1. x + 3 = 5"));
const found = await (await fetch(BASE + "/admin/api/books?q=" + encodeURIComponent(title), { headers: { cookie } })).json() as any;
const book = found.rows.find((b: any) => b.id === item[1]);
await adm("PUT", "/books/" + book.id, { ...book, share: true });
await adm("PUT", "/store/text", { key: "name", value: "연동 책방" });
await adm("POST", "/notices", { title: "연동 공지", body: "서버에서 온 글이에요" });
await adm("PUT", "/app", { closed: false, flags: { signup: true, store: true, together: false, mission: true, makebook: true } });
console.log("시험 자료를 넣었어요");
