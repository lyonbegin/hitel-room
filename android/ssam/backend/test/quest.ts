// 7일 용돈미션을 빈 DB와 내 컴퓨터의 서버로 처음부터 끝까지 해 본다
import { tick, approve, add, type Quest } from "../quests";
const BASE = Bun.env.BASE ?? "http://127.0.0.1:3900";
if (!/^http:\/\/(127\.0\.0\.1|localhost)/.test(BASE)) throw Error("시험은 내 컴퓨터의 서버에서만 해요");
let n = 0; const eq = (a: unknown, b: unknown, what: string) => { if (JSON.stringify(a) !== JSON.stringify(b)) throw Error(`${what}: ${JSON.stringify(a)} ≠ ${JSON.stringify(b)}`); n++; };
// 셈
const T = "2026-12-30", row = (x: Partial<Quest>): Quest => ({ id: "q-aaaaaa", village: "v", name: "블랙라벨", coach: "concept", count: 5, amount: 5000, pid: "mom", who: "엄마", state: "run", start: T, days: 0, at: "", say: "", here: false, ...x });
const did = (...d: string[]) => () => new Set(d), back = (k: number) => add(T, -k), span = (a: number, b: number) => Array.from({ length: a - b + 1 }, (_, i) => back(a - i));
const st = (r: Quest[]) => r.map((x) => [x.state, x.days, x.start]);
eq(st(tick([row({})], did(), T)), [["run", 0, T]], "첫날, 아직 안 함"); eq(st(tick([row({})], did(T), T)), [["run", 1, T]], "첫날을 해냄");
eq(st(tick([row({ start: back(3) })], did(...span(3, 1)), T)), [["run", 3, back(3)]], "사흘 하고 오늘은 아직");
eq(st(tick([row({ start: back(3) })], did(back(3), back(2)), T)), [["fail", 2, back(3)], ["run", 0, T]], "어제를 거르면 다시 시작"); eq(st(tick([row({ start: back(3) })], did(T), T)), [["run", 1, T]], "하루도 못 했으면 실패로 남기지 않음");
const w = tick([row({ start: back(6) })], did(...span(6, 0)), T); eq([st(w), w[0].at, w[1].amount], [[["won", 7, back(6)], ["ask", 0, ""]], T, 5000], "일곱 날이면 해내고 다음 미션이 준비됨");
eq(approve(w, w[1].id, T)[1].start, add(T, 1), "끝낸 날에 승인하면 내일부터"); eq(st(tick(w, did(...span(6, 0)), T)), st(w), "다시 세어도 그대로");
// 서버
const tail = Math.random().toString(36).slice(2, 8);
async function person(name: string) {
  const go = (t: string) => async (m: string, p: string, d?: unknown) => { const r = await fetch(BASE + p, { method: m, headers: { "content-type": "application/json", "x-ssam-device": "dev-" + name + tail, "x-ssam-app": "28", ...(t ? { authorization: "Bearer " + t } : {}) }, body: d === undefined ? undefined : JSON.stringify(d) }); return { s: r.status, o: await r.json().catch(() => ({})) as any }; };
  const r = await go("")("POST", "/v1/signup", { login: name + tail, password: "quest-test-1", name }); eq(r.s, 200, "가입"); return go(r.o.token);
}
const now = new Date(Date.now() + 9 * 3600_000).toISOString().slice(0, 10), kid = await person("kid"), mom = await person("mom"), other = await person("other");
const make = (id: string, village: string, more = {}) => ({ t: "make", id, village, name: "블랙라벨", coach: "concept", count: 5, amount: 5000, pid: "mom", who: "엄마", ...more });
const say = async (ops: object[], done: object = {}) => { const r = await kid("POST", "/v1/quest", { ops, done }); eq(r.s, 200, "학생"); return r.o; };
let o = await say([make("q-first01", "math"), make("q-first02", "math")]); eq([o.rows.length, o.rows[0].state, o.links.length, o.links[0].linked], [1, "ask", 1, false], "마을 하나에 미션 하나");
o = await say([make("q-first01", "math"), { t: "edit", id: "q-first01", count: 8, amount: 7000 }]); eq([o.rows.length, o.rows[0].amount, o.rows[0].count], [1, 7000, 8], "승인 전에는 고칠 수 있음");
const code = o.links[0].code; eq((await kid("POST", "/v1/quest/join", { code })).s, 409, "본인은 후원자가 못 됨"); let h = (await mom("POST", "/v1/quest/join", { code })).o; eq([h.helping.length, h.helping[0].student, h.helping[0].rows[0].state], [1, "kid", "ask"], "코드로 이어짐");
eq((await other("POST", "/v1/quest/join", { code })).s, 404, "코드는 한 번만"); const link = h.helping[0].id;
eq((await say([{ t: "here", id: "q-first01" }])).rows[0].state, "ask", "부모님 폰이 이어지면 학생 폰에서 승인할 수 없음"); eq((await other("POST", "/v1/quest/answer", { link, id: "q-first01", do: "ok" })).s, 404, "남은 답할 수 없음");
h = (await mom("POST", "/v1/quest/answer", { link, id: "q-first01", do: "no", say: "이번 주는 쉬자" })).o; eq((await say([])).rows[0].say, "이번 주는 쉬자", "다음에 하자는 답");
h = (await mom("POST", "/v1/quest/answer", { link, id: "q-first01", do: "ok", amount: 6000 })).o; eq([h.helping[0].rows[0].state, h.helping[0].rows[0].amount, h.helping[0].rows[0].start], ["run", 6000, now], "금액을 바꿔 승인");
o = await say([{ t: "edit", id: "q-first01", count: 1, amount: 900000 }, { t: "got", id: "q-first01" }]); eq([o.rows[0].amount, o.rows[0].state], [6000, "run"], "승인한 조건은 학생이 못 바꿈");
o = await say([], { math: [now] }); eq(o.rows[0].days, 1, "오늘을 해냄"); h = (await mom("POST", "/v1/quest", {})).o; eq([h.helping[0].rows[0].days, h.helping[0].today["q-first01"]], [1, true], "부모님이 보는 진도");
// 부모님 폰이 없는 마을은 학생의 폰에서 확인한다
o = await say([make("q-dad0001", "eng", { pid: "dad", who: "아빠" }), { t: "here", id: "q-dad0001" }]); const d = o.rows.find((x: any) => x.id === "q-dad0001"); eq([d.state, d.here], ["run", true], "이 폰에서 확인"); eq((await mom("POST", "/v1/quest", {})).o.helping[0].rows.length, 1, "다른 후원자의 미션은 보이지 않음");
o = await say([{ t: "drop", id: "q-dad0001" }]); eq(o.rows.length, 1, "그만두기");
// 해낸 미션: 날짜를 앞당겨 DB에 심고 끝까지 간다
if (Bun.env.DATABASE_URL) {
  const { sql } = await import("../kit"); const back = add(now, -6), who = (await sql`select id from ssam.accounts where login=${"kid" + tail}`)[0].id;
  await sql`update ssam.quests set data=jsonb_set(data,'{start}',to_jsonb(${back}::text)) where account_id=${who}`;
  o = await say([], { math: Array.from({ length: 7 }, (_, i) => add(back, i)) }); eq(o.rows.map((x: any) => x.state), ["won", "ask"], "해내면 다음 미션이 준비됨"); eq((await say([{ t: "pay", id: "q-first01" }])).rows[0].state, "won", "보냈다는 표시는 부모님만");
  h = (await mom("POST", "/v1/quest/answer", { link, id: "q-first01", do: "pay", next: true, amount: 8000 })).o; eq(h.helping[0].rows.map((x: any) => [x.state, x.amount]), [["paid", 6000], ["run", 8000]], "보내면서 다음 미션을 승인"); eq(h.helping[0].rows[1].start, add(now, 1), "새 미션은 내일부터");
  o = await say([{ t: "got", id: "q-first01" }]); eq(o.rows[0].state, "got", "받았다는 표시"); eq((await mom("POST", "/v1/quest/answer", { link, id: "q-first01", do: "pay" })).s, 409, "두 번 보낼 수 없음"); await sql.end();
}
eq((await kid("POST", "/v1/quest/unlink", { pid: "mom" })).o.links[0].linked, false, "끊기"); eq((await mom("POST", "/v1/quest", {})).o.helping.length, 0, "끊긴 뒤에는 안 보임");
console.log(`7일 용돈미션 ${n}개 모두 통과`); process.exit(0);
