// 빈 DB(DATABASE_URL)와 서버(BASE)를 상대로 앱과 관리자가 하는 일을 처음부터 끝까지 해 본다. 실제 서비스에는 돌리지 않는다
import { fake, store, seen, sample, give as link, tinyPdf } from "./fake";
import { signed, allow } from "../bucket";
const BASE = Bun.env.BASE ?? "http://127.0.0.1:3900", SETUP = Bun.env.SETUP_CODE ?? "";
if (!/^http:\/\/(127\.0\.0\.1|localhost)/.test(BASE)) throw Error("시험은 내 컴퓨터의 서버에서만 해요");
let done = 0;
const eq = (a: unknown, b: unknown, what: string) => { if (JSON.stringify(a) !== JSON.stringify(b)) throw Error(`${what}: ${JSON.stringify(a)} ≠ ${JSON.stringify(b)}`); done++; };
let cookie = "";
async function call(method: string, path: string, data?: unknown, headers: Record<string, string> = {}) {
  const r = await fetch(BASE + path, { method, headers: { "content-type": "application/json", ...headers }, body: data === undefined ? undefined : JSON.stringify(data) });
  const c = r.headers.get("set-cookie"); if (c) cookie = c.split(";")[0];
  return { s: r.status, o: await r.json().catch(() => null) as any, r };
}
const adm = (m: string, p: string, d?: unknown) => call(m, "/admin/api" + p, d, { cookie, "x-ssam-admin": "1" });
const faked = fake(3950);
const phone = (device: string, token = "", app = "19") => (m: string, p: string, d?: unknown) => call(m, p, d, { "x-ssam-device": device, "x-ssam-app": app, ...(token ? { authorization: "Bearer " + token } : {}) });

eq((await call("GET", "/health")).o, { ready: true }, "준비");
// 관리자
eq((await adm("GET", "/overview")).s, 401, "로그인 전");
eq((await adm("POST", "/setup", { code: "wrong", login: "boss", password: "test-pass-1" })).s, 403, "틀린 설치 코드");
eq((await adm("POST", "/setup", { code: SETUP, login: "boss", password: "test-pass-1" })).s, 200, "소유자 만들기");
eq((await adm("POST", "/setup", { code: SETUP, login: "boss2", password: "test-pass-1" })).s, 409, "두 번은 안 됨");
eq((await call("POST", "/admin/api/ai/key", {}, { cookie })).s, 403, "다른 사이트의 요청");
// 링크로 바로 들어가기
const own = cookie; cookie = ""; eq((await adm("POST", "/enter", { code: "wrong" })).s, 403, "틀린 링크"); eq((await adm("POST", "/enter", {})).s, 403, "빈 링크"); eq((await adm("GET", "/overview")).s, 401, "링크 없이는 못 봄");
eq((await adm("POST", "/enter", { code: Bun.env.ADMIN_LINK ?? "local-link-0123456789-0123456789-abcd" })).s, 200, "링크로 들어가기"); eq((await adm("GET", "/state")).o.admin.role, "owner", "바로 소유자"); cookie = own;
// GitHub Secrets에서 키 넘겨받기: 이 저장소, 이 브랜치, 이 작업의 신분증만 통한다
const pair = await crypto.subtle.generateKey({ name: "RSASSA-PKCS1-v1_5", hash: "SHA-256", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]) }, true, ["sign", "verify"]); seen.jwks.keys = [{ ...await crypto.subtle.exportKey("jwk", pair.publicKey), kid: "k1" }];
const ref = "refs/heads/feature/ssam-reader-20261223", nowS = Math.floor(Date.now() / 1000), claims = { iss: "https://token.actions.githubusercontent.com", aud: "ssam-server", repository: "lyonbegin/hitel-room", ref, workflow_ref: "lyonbegin/hitel-room/.github/workflows/ssam-server-key.yml@" + ref, event_name: "push", nbf: nowS - 5, exp: nowS + 300 };
const pass = async (x: object, head: object = {}) => { const e = (o: object) => Buffer.from(JSON.stringify(o)).toString("base64url"), t = e({ alg: "RS256", kid: "k1", ...head }) + "." + e({ ...claims, ...x }); return t + "." + Buffer.from(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", pair.privateKey, Buffer.from(t))).toString("base64url"); };
const give = async (jwt: string, key = "sk-test-from-github-0001") => call("POST", "/v1/hand/ai-key", { key }, { authorization: "Bearer " + jwt }), good = await pass({});
for (const [x, what] of [[{ repository: "other/repo" }, "다른 저장소"], [{ ref: "refs/heads/x" }, "다른 브랜치"], [{ workflow_ref: "x" }, "다른 작업"], [{ event_name: "pull_request" }, "다른 계기"], [{ aud: "x" }, "다른 받는 곳"], [{ exp: nowS - 5 }, "지난 신분증"]] as const) eq((await give(await pass(x))).s, 401, what);
eq((await give(good.split(".").map((v, i) => i === 1 ? Buffer.from(JSON.stringify({ ...claims, exp: nowS + 9999 })).toString("base64url") : v).join("."))).s, 401, "고친 신분증"); eq((await give(await pass({}, { alg: "none" }))).s, 401, "서명 없는 신분증"); eq((await give("")).s, 401, "신분증 없음");
const gave = await give(good); eq([gave.s, gave.o.saved, gave.o.openai, JSON.stringify(gave.o).includes("sk-")], [200, true, 200, false], "키 넘겨받기"); eq((await give(good, "sk-test-from-github-0002")).o.saved, false, "있는 키는 그대로");
const ai0 = (await adm("GET", "/ai")).o; eq([ai0.keys[0].hint, ai0.set.default_on], ["…0001", false], "처음에는 앱에 안 내려감");
await adm("DELETE", "/ai/key"); await adm("PUT", "/ai", { ...ai0.set, default_on: true });
// 고객
const a0 = phone("dev-a");
eq((await a0("POST", "/v1/signup", { login: "Kim1", password: "short", name: "김" })).s, 400, "짧은 비밀번호");
const join = await a0("POST", "/v1/signup", { login: "Kim1", password: "student-1", name: "김학생", model: "Pixel", android: "15", app: "0.11.0" });
eq([join.s, join.o.account.login], [200, "kim1"], "가입");
eq((await a0("POST", "/v1/signup", { login: "kim1", password: "student-1", name: "x" })).s, 409, "같은 아이디");
const a = phone("dev-a", join.o.token);
eq((await a0("GET", "/v1/me")).s, 401, "토큰 없음"); eq((await a("GET", "/v1/me")).o.account.name, "김학생", "나");
eq((await a0("POST", "/v1/login", { login: "kim1", password: "nope-nope" })).s, 401, "틀린 비밀번호");
// 기본 AI 키
eq((await a("GET", "/v1/ai/default")).s, 503, "키 없음");
eq((await adm("PUT", "/ai/key", { key: "sk-ant-000000000000000000000" })).s, 400, "다른 회사 키");
eq((await adm("PUT", "/ai/key", { key: "sk-test-key-for-check-only-0001" })).s, 200, "키 저장");
eq(JSON.stringify((await adm("GET", "/ai")).o).includes("check-only"), false, "관리 화면에 키가 보이지 않음");
eq((await adm("PUT", "/ai", { default_on: true, model: "gpt-6-luna", daily_limit: 2, providers: { openai: true, claude: true, gemini: false, gemma: true } })).s, 200, "AI 설정");
const d = await a("GET", "/v1/ai/default"); eq([d.o.key, d.o.model, d.o.limit, d.o.used], ["sk-test-key-for-check-only-0001", "gpt-6-luna", 2, 0], "기본 키 받기");
eq((await a0("GET", "/v1/ai/default")).s, 401, "로그인 안 하면 키 없음");
await a("POST", "/v1/ai/usage", { provider: "base" }); eq((await a("POST", "/v1/ai/usage", { provider: "base" })).o.used, 2, "사용 기록"); eq((await a("GET", "/v1/ai/default")).s, 429, "하루 한도");
const acc = (await adm("GET", "/accounts?q=kim")).o.rows[0].id;
eq((await adm("PATCH", "/accounts/" + acc, { ai_limit: 5 })).s, 200, "개인 한도"); eq((await a("GET", "/v1/ai/default")).o.limit, 5, "개인 한도 적용");
// 동기화: 두 기기
const s1 = await a("POST", "/v1/sync", { since: 0, items: [{ kind: "session", id: "s1", data: { name: "첫 대화" } }, { kind: "class", id: "c1", data: { course: { name: "중2 수학", subject: "수학" }, plan: { teacher: "수리" }, days: [{ report: { status: "met" } }] } }, { kind: "profile", id: "me", data: { school: "한빛중", grade: "중2" } }] });
eq([s1.s, s1.o.items.length], [200, 0], "올리기");
const b = phone("dev-b", (await phone("dev-b")("POST", "/v1/login", { login: "KIM1", password: "student-1" })).o.token);
const s2 = await b("POST", "/v1/sync", { since: 0, items: [] }); eq(s2.o.items.map((i: any) => i.id).sort(), ["c1", "me", "s1"], "다른 기기에서 받기"); eq(s2.o.items.find((i: any) => i.id === "s1").data, { name: "첫 대화" }, "내용 그대로");
await b("POST", "/v1/sync", { since: s2.o.rev, items: [{ kind: "session", id: "s1", deleted: true }] });
const s3 = await a("POST", "/v1/sync", { since: s1.o.rev, items: [] }); eq(s3.o.items, [{ kind: "session", id: "s1", data: null, deleted: true }], "지운 것도 전달"); eq((await a("POST", "/v1/sync", { since: s3.o.rev, items: [] })).o.items, [], "다시 받지 않음");
eq((await a("POST", "/v1/sync", { since: 0, items: [{ kind: "bad", id: "x" }] })).s, 400, "모르는 종류");
const det = (await adm("GET", "/accounts/" + acc)).o; eq([det.school, det.grade, det.classes[0].done, det.devices.length], ["한빛중", "중2", 1, 2], "고객 상세");
// 다른 고객의 기록은 보이지 않는다
const c = phone("dev-c", (await phone("dev-c")("POST", "/v1/signup", { login: "lee2", password: "student-2", name: "이학생" })).o.token);
eq((await c("POST", "/v1/sync", { since: 0, items: [] })).o.items, [], "남의 기록");
// 책방
eq((await a("GET", "/v1/shelf")).s, 409, "빈 책방");
eq((await adm("GET", "/store")).o.courses.length > 30, true, "분류는 처음부터 있음");
const cmd = (await adm("POST", "/files/command", {})).o; eq(cmd.url, BASE + "/bulk.py", "대량 올리기 주소");
const { shelf, got: put } = await sample(BASE, cmd.token); eq([put.books, put.items], [shelf.books.length, shelf.items.length], "분류표 넣기");
eq((await sample(BASE, cmd.token)).got.items, 0, "다시 넣어도 그대로"); eq((await call("POST", "/v1/bulk/sign", { files: [] }, { authorization: "Bearer nope" })).s, 401, "만료된 명령어");
// 파일이 없는 책은 앱에 보이지 않는다
const none = await a("GET", "/v1/shelf"); eq([none.s, none.o.books, none.o.items, none.o.texts.name], [200, [], [], "쌤 책방"], "파일이 없으면 빈 책방");
Object.assign(Bun.env, { BUCKET: "b", S3_ENDPOINT: "http://127.0.0.1:3950", S3_KEY: "k", S3_SECRET: "s", S3_PATH_STYLE: "1" });
// 앞의 세 문서(첫 책)만 남기고 파일을 잇는다
const bare = shelf.items.slice(0, 3).map((i: any) => i[0]), filled = shelf.items.slice(3).map((i: any) => i[0]);
await link(BASE, cmd.token, filled);
const got = await a("GET", "/v1/shelf"); eq([got.s, got.o.books.length, got.o.items.length, got.o.items.some((i: any) => bare.includes(i[0]))], [200, new Set(shelf.items.slice(3).map((i: any) => i[1])).size, filled.length, false], "파일이 있는 것만 책방에");
eq((await call("GET", "/v1/shelf", undefined, { authorization: "Bearer " + join.o.token, "if-none-match": got.r.headers.get("etag")! })).s, 304, "바뀐 것 없음");
// 앱에서 파일 받기: 로그인, 그리고 관리자가 허용한 책만
const pick = got.o.items[0], file = "/v1/file?doc=" + pick[0];
eq([pick[5], (await a("GET", file)).s], [0, 403], "처음에는 받기가 꺼져 있음"); eq((await a0("GET", file)).s, 403, "로그인 안 해도 허용 안 한 책은 못 받음");
const owned = (await adm("GET", "/books?q=" + encodeURIComponent(got.o.books.find((x: any) => x[0] === pick[1])[1]))).o.rows.find((x: any) => x.id === pick[1]);
eq((await adm("PUT", "/books/" + owned.id, { ...owned, share: true })).s, 200, "받기 허용");
eq((await a("GET", "/v1/shelf")).o.items.find((x: any) => x[0] === pick[0])[5], 1, "앱에 받을 수 있다고 알림");
eq((await a0("GET", "/v1/shelf")).o.items.length, filled.length, "책방은 로그인 없이"); eq((await a0("GET", file)).s, 200, "허용한 책은 로그인 없이"); eq((await a0("POST", "/v1/label", {})).s, 401, "이름표 제안은 로그인");
const f = await a("GET", file), bytes = new Uint8Array(await (await fetch(f.o.url)).arrayBuffer()); eq([f.s, bytes.length, bytes.length === f.o.size, f.o.name.endsWith(".pdf")], [200, tinyPdf().length, true, true], "파일 받기");
eq((await adm("PUT", "/books/" + owned.id, { ...owned, share: undefined })).s, 200, "허용 칸 없이 고쳐도"); eq((await a("GET", file)).s, 200, "허용은 그대로");
const lose = [...store.keys()].find((k) => k.startsWith(`books/${pick[0]}/`))!, keepIt = store.get(lose)!; store.delete(lose); eq((await a("GET", file)).s, 404, "버킷에 없으면 못 받음"); store.set(lose, keepIt);
eq((await a("GET", "/v1/file?doc=" + bare[0])).s, 404, "파일 없는 문서");
await adm("PUT", "/books/" + owned.id, { ...owned, share: false }); eq((await a("GET", file)).s, 403, "다시 끄면 못 받음");
const bk = (await adm("GET", "/books?q=")).o.rows.find((x: any) => x.files > 0); eq((await adm("PUT", "/books/" + bk.id, { ...bk, title: "바꾼 이름" })).s, 200, "책 수정"); eq((await a("GET", "/v1/shelf")).o.books.find((x: any) => x[0] === bk.id)[1], "바꾼 이름", "앱에 반영");
eq((await adm("PUT", "/books/" + bk.id, { ...bk, buy_url: "javascript:alert(1)" })).s, 400, "이상한 주소");
eq((await adm("PUT", "/books/" + bk.id, { ...bk, title: "바꾼 이름", buy_url: "https://book.example.com/1" })).s, 200, "구매 주소 넣기"); eq((await a("GET", "/v1/shelf")).o.books.find((x: any) => x[0] === bk.id)[9], "https://book.example.com/1", "앱에 구매 주소");
eq([(await adm("GET", "/books?buy=yes")).o.rows.map((x: any) => x.id), (await adm("GET", "/books?buy=no")).o.rows.some((x: any) => x.id === bk.id)], [[bk.id], false], "구매 연결로 거르기");
const lost = got.o.books.find((x: any) => x[3] === "box"), it = got.o.items.find((x: any) => x[1] === lost[0]);
eq((await a("POST", "/v1/label", { document_id: it[0], title: "중2 함수", subject: "math", course: "m21" })).o.waiting, true, "이름표 제안"); eq((await a("GET", "/v1/shelf")).o.books.find((x: any) => x[0] === lost[0])[1], lost[1], "승인 전에는 그대로");
eq((await adm("PUT", "/labels/" + (await adm("GET", "/labels")).o.rows[0].id, { status: "done" })).s, 200, "승인"); eq((await a("GET", "/v1/shelf")).o.books.find((x: any) => x[0] === lost[0])[1], "중2 함수", "승인 뒤 반영");
// 책 파일: 버킷으로 바로 올리고, ID가 있으면 잇고, 없으면 AI가 채운 것을 확인한다
Object.assign(Bun.env, { BUCKET: "examplebucket", S3_ENDPOINT: "https://s3.amazonaws.com", S3_KEY: "AKIAIOSFODNN7EXAMPLE", S3_SECRET: "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY", S3_REGION: "us-east-1", S3_PATH_STYLE: "" });
eq(signed("GET", "test.txt", 86400, {}, new Date("2013-05-24T00:00:00Z")).split("Signature=")[1], "aeeed9bbccd4d02ee5c0109b86d86835f995330da4c265957d157751f604d404", "AWS 문서의 서명 예와 같음");
Object.assign(Bun.env, { BUCKET: "b", S3_ENDPOINT: "http://127.0.0.1:3950", S3_PATH_STYLE: "1" }); await allow([BASE]);
eq(seen.cors.includes("<AllowedMethod>PUT</AllowedMethod>"), true, "버킷 허락");
const known = shelf.items[0], doc = known[0], pdf = (n: number) => new Uint8Array(n).fill(37);
const sign = async (files: any[]) => (await adm("POST", "/files/sign", { files })).o.files;
const up = async (name: string, data: Uint8Array) => { const p = (await sign([{ name, size: data.length }]))[0]; if (p.state !== "put") return p; await fetch(p.url, { method: "PUT", body: data }); return { ...p, end: (await adm("POST", "/files/done", { id: p.id })).o }; };
const k1 = await up(`쎈 중2-1_${doc}.pdf`, pdf(1000)); eq([k1.known, k1.doc, k1.end.status, store.has(`books/${doc}/${k1.id}.pdf`)], [true, doc, "done", true], "ID로 바로 연결");
eq((await up(`쎈 중2-1_${doc}.pdf`, pdf(1000))).state, "have", "다시 올리면 건너뜀");
eq((await sign([{ name: "a.exe", size: 5 }]))[0].state, "no", "다른 종류의 파일");
const lead = shelf.items[2][0], l1 = (await sign([{ name: `${lead}_${lead}-222쎈중등수학3-1.pdf`, size: 700 }, { name: "123456_모르는 번호.pdf", size: 701 }])); eq([l1[0].doc, l1[0].known, l1[1].doc[0]], [lead, true, "N"], "맨 앞의 ID"); await adm("POST", "/files/drop", { ids: l1.map((x: any) => x.id) });
const half = (await sign([{ name: "끊긴 책.pdf", size: 50 }]))[0]; eq((await adm("POST", "/files/done", { id: half.id })).s, 409, "덜 올라온 파일"); eq((await sign([{ name: "끊긴 책.pdf", size: 50 }]))[0].id, half.id, "이어 올리기");
const m1 = await up("개념원리 공통수학1.pdf", pdf(2000)), m2 = await up("개념원리 공통수학1 정답.pdf", pdf(300)), m3 = await up("무슨 파일_20240305.pdf", pdf(400)), m4 = await up("처음 보는 수학_987654321.pdf", pdf(500));
eq([m1.doc.slice(0, 1), m1.end.status, m3.doc.slice(0, 1), m4.doc], ["N", "wait", "N", "987654321"], "새 ID, 날짜는 ID가 아님, 모르는 ID는 그대로");
let list: any; for (let i = 0; i < 40; i++) { list = (await adm("GET", "/files")).o; if (list.rows.every((x: any) => x.guess || x.known)) break; await Bun.sleep(150); }
const row = (id: number) => list.rows.find((x: any) => x.id === id);
eq([row(m1.id).guess.course, row(m1.id).guess.sure, row(m2.id).guess.part, row(m3.id).guess.sure], ["hm1", true, "정답·해설", false], "AI가 채움");
eq([seen.titles.includes("개념원리 공통수학1"), seen.titles.some((t) => t.includes("987654321")), seen.body.response_format.json_schema.strict], [true, false, true], "AI에는 제목만 감");
eq((await a("GET", "/v1/shelf")).o.books.some((x: any) => x[1] === "개념원리 공통수학1"), false, "확인 전에는 앱에 안 보임");
const g = (id: number, more = {}) => ({ id, ...row(id).guess, ...more });
eq((await adm("POST", "/files/confirm", { rows: [g(m3.id, { course: "" })] })).s, 400, "덜 고른 것은 안 됨");
eq((await adm("POST", "/files/confirm", { rows: [g(m1.id), g(m2.id), g(m4.id, { subject: "sci", course: "m21", mood: "sheet", title: "고친 이름" })] })).o.n, 3, "확인");
const after = (await a("GET", "/v1/shelf")).o, nb = after.books.filter((x: any) => x[1] === "개념원리 공통수학1"); eq([nb.length, after.items.filter((x: any) => x[1] === nb[0][0]).length], [1, 2], "본책과 정답이 한 권으로"); eq(after.books.find((x: any) => x[1] === "고친 이름")[3], "sci", "고친 분류로 저장");
eq((await adm("GET", `/books/${nb[0][0]}/files`)).o.rows.filter((x: any) => x.url).length, 2, "책 상세의 파일");
const on = (await adm("GET", "/books?file=yes")).o, off = (await adm("GET", "/books?file=no")).o, every = (await adm("GET", "/books")).o.total; eq([on.rows.length > 0 && on.rows.every((x: any) => x.files > 0), off.rows.every((x: any) => x.files === 0), on.total + off.total === every], [true, true, true], "파일이 연결된 책만 보기");
const again = await up(`쎈 중2-1 새 판_${doc}.pdf`, pdf(1200)); eq([again.end.status, again.end.note.includes("이미 다른 파일")], ["wait", true], "이미 파일이 있는 문서"); await adm("POST", "/files/confirm", { rows: [{ id: again.id }] }); eq([store.has(`books/${doc}/${k1.id}.pdf`), store.has(`books/${doc}/${again.id}.pdf`)], [false, true], "바꾸면 옛 파일은 지움");
eq((await adm("POST", "/files/drop", { ids: [m3.id, half.id, m1.id] })).o.n, 2, "빼기"); eq([store.has(`books/${m3.doc}/${m3.id}.pdf`), store.has(`books/${m1.doc}/${m1.id}.pdf`)], [false, true], "연결한 파일은 그대로");
// 터미널 프로그램을 진짜로 돌려 본다
const dir = (await Bun.$`mktemp -d`.text()).trim(); await Bun.$`mkdir -p ${dir}/중등/안쪽`; const d2 = shelf.items[1][0];
await Bun.write(`${dir}/중등/책 이름 [1]_${d2}.pdf`, pdf(3_000_000)); await Bun.write(`${dir}/중등/안쪽/블랙라벨 대수.pdf`, pdf(70_000)); await Bun.write(`${dir}/메모.txt`, "x");
await Bun.write(`${dir}/분류표.csv`, "\ufeff번호,문서 ID,원문 제목,2022 세부과목,학교급,학년,학기\n1,555000111,쎈 중2-1 정답,수학,중등,2,1\n2,555000222,EBS 수능특강 영어,영어,고등,,\n");
const go = async () => { const p = Bun.spawn(["python3", "-c", await (await fetch(cmd.url)).text()], { env: { ...process.env, SSAM_TOKEN: cmd.token, no_proxy: "127.0.0.1" }, stdin: new Blob([`${dir.replace(/ /g, "\\ ")}\n`]), stdout: "pipe", stderr: "pipe" }); const t = (await new Response(p.stdout).text()) + (await new Response(p.stderr).text()); return [await p.exited, t] as const; };
const run1 = await go(); if (run1[0]) console.log(run1[1]); eq([run1[0], /새 문서 2개/.test(run1[1]), /책에 연결: 1개/.test(run1[1]), /확인 필요: 1개/.test(run1[1])], [0, true, true, true], "터미널로 올리기");
const run2 = await go(); eq([run2[0], /건너뜀: 2개/.test(run2[1]), /새 문서 0개/.test(run2[1])], [0, true, true], "같은 명령 다시"); await Bun.$`rm -rf ${dir}`;
eq((await a("GET", "/v1/shelf")).o.items.some((x: any) => x[0] === "555000111"), false, "분류표에만 있는 문서는 안 보임");
await link(BASE, cmd.token, ["555000111"]);
eq((await a("GET", "/v1/shelf")).o.items.find((x: any) => x[0] === "555000111")[3], "정답·해설", "파일을 올리면 보임");
// 표지만 올리기: PDF는 안 가고 첫 장 그림만 간다. AI가 아니라고 한 것은 안 보인다
const page1 = "%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 300 400]/Contents 4 0 R>>endobj\n4 0 obj<</Length 42>>stream\n1 0 0 rg 30 30 200 300 re f 0 0 1 rg 9 9 9 9 re f\nendstream endobj\ntrailer<</Root 1 0 R>>\n%%EOF";
const cdir = (await Bun.$`mktemp -d`.text()).trim(), all = got.o, main1 = (t: RegExp) => { const b = all.books.find((x: any) => t.test(x[1]) && x[3] !== "box" && all.items.some((i: any) => i[1] === x[0] && i[3] === "본책")); return { id: b[0], doc: all.items.find((i: any) => i[1] === b[0] && i[3] === "본책")[0] }; };
const yes1 = main1(/유형 사냥꾼/), no1 = main1(/끝판왕/), ans = all.items.find((i: any) => i[3] === "정답·해설")[0];
for (const x of [no1.doc, ans]) await Bun.write(`${cdir}/[책] 이름 (22개정)_${x}.pdf`, page1); await Bun.write(`${cdir}/${yes1.doc}_${yes1.doc}-유형-20251001.pdf`, page1); await Bun.write(`${cdir}/깨진 것_${main1(/하루 셈/).doc}.pdf`, "x");
const before = store.size, cov = async () => { const p = Bun.spawn(["python3", "-c", await (await fetch(cmd.url)).text()], { env: { ...process.env, SSAM_TOKEN: cmd.token, SSAM_WHAT: "covers", SSAM_PATH: cdir, no_proxy: "127.0.0.1" }, stdout: "pipe", stderr: "pipe" }); const t = (await new Response(p.stdout).text()) + (await new Response(p.stderr).text()); return [await p.exited, t] as const; };
const c1 = await cov(); if (c1[0]) console.log(c1[1]); eq([c1[0], /첫 장 그림 2개를 보냈어요/.test(c1[1]), /열 수 없는 PDF: 1개/.test(c1[1]), store.size - before, [...store.keys()].filter((k) => k.startsWith("covers/")).length], [0, true, true, 2, 2], "표지 올리기");
for (let i = 0; i < 40 && (await adm("GET", "/store")).o.covers.checking; i++) await Bun.sleep(150);
eq([(await adm("GET", "/store")).o.covers.ok, (await adm("GET", "/books?cover=yes")).o.rows.map((x: any) => x.id)], [1, [yes1.id]], "맞는 표지만 붙음");
const sh = (await a("GET", "/v1/shelf")).o.books, ck = sh.find((x: any) => x[0] === yes1.id)[10]; eq([ck.startsWith("covers/" + yes1.doc), sh.find((x: any) => x[0] === no1.id)[10]], [true, ""], "앱 책방의 표지");
const cu = (await a("GET", "/v1/cover?key=" + encodeURIComponent(ck))).o.url, jpg = new Uint8Array(await (await fetch(cu)).arrayBuffer()); eq([jpg[0], jpg[1], jpg.length > 500], [0xff, 0xd8, true], "표지 받기"); eq((await a("GET", "/v1/cover?key=books/" + doc + "/1.pdf")).s, 404, "책 파일은 이 주소로 못 받음"); eq((await a0("GET", "/v1/cover?key=" + encodeURIComponent(ck))).s, 200, "표지는 로그인 없이");
eq(/새로 할 것이 없어요|새로 뽑을 첫 장 1개/.test((await cov())[1]), true, "다시 돌리면 이어서");
// 책 파일을 올리면 첫 장 표지도 이어서 간다
{ const udir = (await Bun.$`mktemp -d`.text()).trim(); const doc = "555000333"; await Bun.write(`${udir}/쎈 중3-1_${doc}.pdf`, page1); await Bun.write(`${udir}/분류표.csv`, "\ufeff번호,문서 ID,원문 제목,2022 세부과목,학교급,학년,학기\n1,555000333,쎈 중3-1,수학,중등,3,1\n");
  const p = Bun.spawn(["python3", "-c", await (await fetch(cmd.url)).text()], { env: { ...process.env, SSAM_TOKEN: cmd.token, SSAM_PATH: udir, no_proxy: "127.0.0.1" }, stdout: "pipe", stderr: "pipe" }), t = (await new Response(p.stdout).text()) + (await new Response(p.stderr).text());
  if (await p.exited || !/첫 장 표지: 1개/.test(t)) console.log(t);
  eq([/책에 연결: 1개/.test(t), /첫 장 표지: 1개/.test(t), [...store.keys()].some((k) => k.startsWith("covers/" + doc + "-"))], [true, true, true], "올리면 표지까지"); await Bun.$`rm -rf ${udir}`; } await Bun.$`rm -rf ${cdir}`;
await adm("DELETE", `/books/${yes1.id}/cover`); eq((await a("GET", "/v1/shelf")).o.books.find((x: any) => x[0] === yes1.id)[10], "", "표지 빼기");
// 앱 설정, 버전, 공지, 문의, 오류
await adm("POST", "/versions", { code: 30, name: "1.0", url: "https://example.com/a.apk", required: true }); const cfg = (await a0("GET", "/v1/app")).o; eq([cfg.update.code, cfg.update.required, cfg.providers.gemini], [30, true, false], "업데이트 안내"); eq((await phone("x", "", "30")("GET", "/v1/app")).o.update, null, "최신 앱");
await adm("POST", "/notices", { title: "안녕", body: "공지" }); eq((await a0("GET", "/v1/app")).o.notices[0].title, "안녕", "공지");
await a("POST", "/v1/tickets", { body: "질문 있어요" }); await adm("PUT", "/tickets/" + (await adm("GET", "/tickets")).o.rows[0].id, { reply: "답이에요" }); eq((await a("GET", "/v1/tickets")).o.tickets[0].reply, "답이에요", "문의 답변");
await a("POST", "/v1/errors", { message: "NullPointer", stack: "at x" }); eq((await adm("GET", "/errors?q=Null")).o.rows[0].login, "kim1", "오류 수집");
await adm("PUT", "/app", { closed: false, flags: { signup: false, store: true, together: true, mission: true, makebook: true } }); eq((await a0("POST", "/v1/signup", { login: "park3", password: "student-3", name: "박" })).s, 403, "가입 막기");
// 권한
await adm("POST", "/admins", { login: "watch", password: "watch-pass-1", role: "viewer" }); const owner = cookie; await adm("POST", "/login", { login: "watch", password: "watch-pass-1" }); eq((await adm("GET", "/accounts")).s, 200, "보기 권한"); eq((await adm("PATCH", "/accounts/" + acc, { status: "blocked" })).s, 403, "보기만"); eq((await adm("PUT", "/ai/key", { key: "sk-test-key-for-check-only-0002" })).s, 403, "키는 소유자만"); eq((await adm("POST", "/files/sign", { files: [] })).s, 403, "올리기는 편집부터"); cookie = owner;
// 정지, 비밀번호, 로그아웃, 탈퇴
eq((await a("POST", "/v1/password", { old: "student-1", password: "student-9" })).s, 200, "비밀번호 변경"); eq((await b("GET", "/v1/me")).s, 401, "다른 기기는 로그아웃");
await adm("PATCH", "/accounts/" + acc, { status: "blocked" }); eq((await a("GET", "/v1/me")).s, 401, "정지하면 끊김"); eq((await a0("POST", "/v1/login", { login: "kim1", password: "student-9" })).o.blocked, true, "정지 안내");
await c("POST", "/v1/logout", {}); eq((await c("GET", "/v1/me")).s, 401, "로그아웃");
const c2 = phone("dev-c", (await phone("dev-c")("POST", "/v1/login", { login: "lee2", password: "student-2" })).o.token); eq((await c2("DELETE", "/v1/me", { password: "wrong-one" })).s, 403, "탈퇴 확인"); eq((await c2("DELETE", "/v1/me", { password: "student-2" })).s, 200, "탈퇴"); eq((await phone("dev-c")("POST", "/v1/login", { login: "lee2", password: "student-2" })).s, 401, "탈퇴 뒤");
for (let i = 0; i < 9; i++) await a0("POST", "/v1/login", { login: "guess", password: "x" }); eq((await a0("POST", "/v1/login", { login: "guess", password: "x" })).s, 429, "계속 두드리면 막음");
faked.stop(true);
eq((await adm("GET", "/audit")).o.total > 10, true, "작업 이력"); eq((await adm("GET", "/overview")).s, 200, "대시보드");
console.log(`확인 ${done}개 모두 통과`);
