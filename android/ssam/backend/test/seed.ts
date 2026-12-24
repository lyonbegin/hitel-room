// 앱 연동 시험에 쓸 자료를 시험용 서버에 넣는다
import { sample } from "./fake";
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
const shelf = await Bun.file(import.meta.dir + "/../../app/src/main/assets/shelf.json").json(), docs = (await bulk("plan", { docs: shelf.items.slice(0, 9).map((i: any) => i[0]) })).docs.slice(0, 1);
for (const f of (await bulk("sign", { docs })).files) await fetch(f.url, { method: "PUT", body: Bun.file(import.meta.dir + "/cover.jpg") });
if ((await bulk("done", { docs })).n !== 1) throw Error("cover");
await adm("PUT", "/store/text", { key: "name", value: "연동 책방" });
await adm("POST", "/notices", { title: "연동 공지", body: "서버에서 온 글이에요" });
await adm("PUT", "/app", { closed: false, flags: { signup: true, store: true, together: false, mission: true, makebook: true } });
console.log("시험 자료를 넣었어요");
