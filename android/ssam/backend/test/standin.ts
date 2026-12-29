// 가상 폰 시험용: 가짜 AI를 켜 두고 시험 서버에 관리자와 가짜 키를 넣는다. BASE, SETUP_CODE가 필요하다
import { fake } from "./fake";
fake(3950);
const r = await fetch(Bun.env.BASE + "/admin/api/setup", { method: "POST", headers: { "content-type": "application/json", "x-ssam-admin": "1" }, body: JSON.stringify({ code: Bun.env.SETUP_CODE, login: "boss", password: "test-pass-1" }) });
const cookie = (r.headers.get("set-cookie") ?? "").split(";")[0];
const k = await fetch(Bun.env.BASE + "/admin/api/ai/key", { method: "PUT", headers: { "content-type": "application/json", "x-ssam-admin": "1", cookie }, body: JSON.stringify({ key: "sk-test-key-for-check-only-0001" }) });
console.log("standin", r.status, k.status); if (!k.ok) process.exit(1);
