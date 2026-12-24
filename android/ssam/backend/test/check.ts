// 빈 DB(DATABASE_URL)와 서버(BASE)를 상대로 앱과 관리자가 하는 일을 처음부터 끝까지 해 본다. 실제 서비스에는 돌리지 않는다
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
const phone = (device: string, token = "", app = "19") => (m: string, p: string, d?: unknown) => call(m, p, d, { "x-ssam-device": device, "x-ssam-app": app, ...(token ? { authorization: "Bearer " + token } : {}) });

eq((await call("GET", "/health")).o, { ready: true }, "준비");
// 관리자
eq((await adm("GET", "/overview")).s, 401, "로그인 전");
eq((await adm("POST", "/setup", { code: "wrong", login: "boss", password: "test-pass-1" })).s, 403, "틀린 설치 코드");
eq((await adm("POST", "/setup", { code: SETUP, login: "boss", password: "test-pass-1" })).s, 200, "소유자 만들기");
eq((await adm("POST", "/setup", { code: SETUP, login: "boss2", password: "test-pass-1" })).s, 409, "두 번은 안 됨");
eq((await call("POST", "/admin/api/ai/key", {}, { cookie })).s, 403, "다른 사이트의 요청");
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
const shelf = await Bun.file(import.meta.dir + "/../../app/src/main/assets/shelf.json").json();
eq((await adm("POST", "/store/import", shelf)).o.books, shelf.books.length, "자료 넣기");
const got = await a("GET", "/v1/shelf"); eq([got.s, got.o.books.length, got.o.items.length, got.o.texts.name], [200, shelf.books.length, shelf.items.length, "쌤 책방"], "앱이 받는 책방");
eq((await call("GET", "/v1/shelf", undefined, { authorization: "Bearer " + join.o.token, "if-none-match": got.r.headers.get("etag")! })).s, 304, "바뀐 것 없음");
const bk = (await adm("GET", "/books?q=")).o.rows[0]; eq((await adm("PUT", "/books/" + bk.id, { ...bk, title: "바꾼 이름" })).s, 200, "책 수정"); eq((await a("GET", "/v1/shelf")).o.books.find((x: any) => x[0] === bk.id)[1], "바꾼 이름", "앱에 반영");
eq((await adm("PUT", "/books/" + bk.id, { ...bk, buy_url: "javascript:alert(1)" })).s, 400, "이상한 주소");
const lost = shelf.books.find((x: any) => x[3] === "box"), it = shelf.items.find((x: any) => x[1] === lost[0]);
eq((await a("POST", "/v1/label", { document_id: it[0], title: "중2 함수", subject: "math", course: "m21" })).o.waiting, true, "이름표 제안"); eq((await a("GET", "/v1/shelf")).o.books.find((x: any) => x[0] === lost[0])[1], lost[1], "승인 전에는 그대로");
eq((await adm("PUT", "/labels/" + (await adm("GET", "/labels")).o.rows[0].id, { status: "done" })).s, 200, "승인"); eq((await a("GET", "/v1/shelf")).o.books.find((x: any) => x[0] === lost[0])[1], "중2 함수", "승인 뒤 반영");
// 앱 설정, 버전, 공지, 문의, 오류
await adm("POST", "/versions", { code: 30, name: "1.0", url: "https://example.com/a.apk", required: true }); const cfg = (await a0("GET", "/v1/app")).o; eq([cfg.update.code, cfg.update.required, cfg.providers.gemini], [30, true, false], "업데이트 안내"); eq((await phone("x", "", "30")("GET", "/v1/app")).o.update, null, "최신 앱");
await adm("POST", "/notices", { title: "안녕", body: "공지" }); eq((await a0("GET", "/v1/app")).o.notices[0].title, "안녕", "공지");
await a("POST", "/v1/tickets", { body: "질문 있어요" }); await adm("PUT", "/tickets/" + (await adm("GET", "/tickets")).o.rows[0].id, { reply: "답이에요" }); eq((await a("GET", "/v1/tickets")).o.tickets[0].reply, "답이에요", "문의 답변");
await a("POST", "/v1/errors", { message: "NullPointer", stack: "at x" }); eq((await adm("GET", "/errors?q=Null")).o.rows[0].login, "kim1", "오류 수집");
await adm("PUT", "/app", { closed: false, flags: { signup: false, store: true, together: true, mission: true, makebook: true } }); eq((await a0("POST", "/v1/signup", { login: "park3", password: "student-3", name: "박" })).s, 403, "가입 막기");
// 권한
await adm("POST", "/admins", { login: "watch", password: "watch-pass-1", role: "viewer" }); const owner = cookie; await adm("POST", "/login", { login: "watch", password: "watch-pass-1" }); eq((await adm("GET", "/accounts")).s, 200, "보기 권한"); eq((await adm("PATCH", "/accounts/" + acc, { status: "blocked" })).s, 403, "보기만"); eq((await adm("PUT", "/ai/key", { key: "sk-test-key-for-check-only-0002" })).s, 403, "키는 소유자만"); cookie = owner;
// 정지, 비밀번호, 로그아웃, 탈퇴
eq((await a("POST", "/v1/password", { old: "student-1", password: "student-9" })).s, 200, "비밀번호 변경"); eq((await b("GET", "/v1/me")).s, 401, "다른 기기는 로그아웃");
await adm("PATCH", "/accounts/" + acc, { status: "blocked" }); eq((await a("GET", "/v1/me")).s, 401, "정지하면 끊김"); eq((await a0("POST", "/v1/login", { login: "kim1", password: "student-9" })).o.blocked, true, "정지 안내");
await c("POST", "/v1/logout", {}); eq((await c("GET", "/v1/me")).s, 401, "로그아웃");
const c2 = phone("dev-c", (await phone("dev-c")("POST", "/v1/login", { login: "lee2", password: "student-2" })).o.token); eq((await c2("DELETE", "/v1/me", { password: "wrong-one" })).s, 403, "탈퇴 확인"); eq((await c2("DELETE", "/v1/me", { password: "student-2" })).s, 200, "탈퇴"); eq((await phone("dev-c")("POST", "/v1/login", { login: "lee2", password: "student-2" })).s, 401, "탈퇴 뒤");
for (let i = 0; i < 9; i++) await a0("POST", "/v1/login", { login: "guess", password: "x" }); eq((await a0("POST", "/v1/login", { login: "guess", password: "x" })).s, 429, "계속 두드리면 막음");
eq((await adm("GET", "/audit")).o.total > 10, true, "작업 이력"); eq((await adm("GET", "/overview")).s, 200, "대시보드");
console.log(`확인 ${done}개 모두 통과`);
