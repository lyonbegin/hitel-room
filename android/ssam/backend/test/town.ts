// 마을 장부, 함께하는 마을, 용돈미션을 빈 DB와 내 컴퓨터의 서버로 처음부터 끝까지 해 본다
const BASE = Bun.env.BASE ?? "http://127.0.0.1:3900";
if (!/^http:\/\/(127\.0\.0\.1|localhost)/.test(BASE)) throw Error("시험은 내 컴퓨터의 서버에서만 해요");
let done = 0; const eq = (a: unknown, b: unknown, what: string) => { if (JSON.stringify(a) !== JSON.stringify(b)) throw Error(`${what}: ${JSON.stringify(a)} ≠ ${JSON.stringify(b)}`); done++; };
const tail = Math.random().toString(36).slice(2, 8);
async function person(name: string, device = "dev-" + name) {
  const go = (token: string) => async (m: string, p: string, d?: unknown) => { const r = await fetch(BASE + p, { method: m, headers: { "content-type": "application/json", "x-ssam-device": device + tail, "x-ssam-app": "25", ...(token ? { authorization: "Bearer " + token } : {}) }, body: d === undefined ? undefined : JSON.stringify(d) }); return { s: r.status, o: await r.json() as any }; };
  const login = name + tail; let r = await go("")("POST", "/v1/signup", { login, password: "town-test-1", name }); if (r.s === 409) r = await go("")("POST", "/v1/login", { login, password: "town-test-1" });
  eq(r.s, 200, "들어가기"); return go(r.o.token);
}
let n = 0; const ev = (t: string, x: object) => ({ t, eid: "e" + ++n, ...x });
const mon = (village: string, id: string, kind: number, x: object = {}) => ev("mon", { village, id, kind, key: "k-" + id, lesson: "L-" + village, book: "b", page: 2, at: 1, quote: "문제 " + id, how: "문제 풀기", ...x });
const a = await person("alpha"), b = await person("bravo"), c = await person("charlie");
const put = async (who: typeof a, events: object[], more: object = {}) => { const r = await who("POST", "/v1/town", { events, ...more }); eq(r.s, 200, "장부"); return r.o; };

// 혼자 하는 마을
const first = [ev("village", { id: "math", name: "수학" }), ev("mon", { village: "math", id: "m0", kind: 5, key: "first|math", how: "첫 몬" })];
let s = await put(a, first); eq([s.town.villages.length, s.town.mons.length, s.town.hearts, s.town.free], [1, 1, 1, 50], "첫 마을, 첫 몬, 기본 배터리 팩");
s = await put(a, first); eq([s.town.mons.length, s.town.hearts], [1, 1], "같은 일을 다시 보내도 그대로");
s = await put(a, [ev("mon", { village: "math", id: "m9", kind: 6, key: "first|math" }), ev("mon", { village: "math", id: "mx", kind: 7, key: "공짜" })]); eq(s.town.mons.length, 1, "첫 몬은 하나, 수업 없는 몬은 없음");
s = await put(a, [mon("math", "m1", 5), mon("math", "m2", 9), mon("math", "m3", 9), mon("math", "m4", 12), mon("math", "m1", 20)]); eq(s.town.mons.map((m: any) => m.kind), [5, 29, 9, 33, 12], "문제마다 하나씩 한도 없이, 같은 번호는 다음 벌로");
s = await put(a, [mon("math", "m1b", 5, { key: "k-m1" }), mon("math", "m5", 2, { trait: 3 })]); eq([s.town.mons.length, s.town.mons.at(-1).trait], [6, 3], "같은 문제로 두 번은 안 되고, 성향이 남음");
s = await put(a, Array.from({ length: 50 }, () => ev("free", {}))); eq([s.town.hearts, s.town.free], [1, 0], "팩 하나로 질문 쉰 번"); s = await put(a, [ev("free", {})]); eq([s.town.hearts, s.town.free], [0, 49], "다 쓰면 다음 팩"); s = await put(a, Array.from({ length: 60 }, () => ev("free", {}))); eq([s.town.hearts, s.town.free], [0, 0], "팩이 없으면 더 못 씀");
s = await put(a, [ev("tax", { village: "math", id: "t1", n: 250 }), ev("tax", { village: "math", id: "t1", n: 250 }), ev("tax", { village: "없는 마을", id: "t2", n: 9 })]); eq(s.town.coins, 250, "세금은 한 번만");
s = await put(a, [ev("swap", { id: "s1" }), ev("swap", { id: "s1" }), ev("swap", { id: "s2" })]); eq([s.town.hearts, s.town.coins], [1, 50], "세금 200을 팩 하나로, 모자라면 안 됨"); s = await put(a, [ev("free", {}), ev("spend", { id: "p1", n: 40, name: "빌려주기" }), ev("spend", { id: "p2", n: 40, name: "빌려주기" })]); eq([s.town.hearts, s.town.free, s.town.coins], [0, 49, 10], "새 팩 쓰기, 있는 만큼만 빌려주기");
s = await put(a, [ev("drip", { id: "d1", n: 100 }), ev("drip", { id: "d1", n: 100 }), ev("drip", { id: "d2", n: 99999 })]); eq(s.town.coins, 10 + (6 + 2 * 6) * 25, "꺼 둔 동안의 세금은 몬 수에 맞는 하루치까지");
s = await put(a, [ev("fail", { id: "q1", village: "math", book: "b", page: 3, at: 1, quote: "어려운 문제" }), ev("fail", { id: "q2", village: "math" }), ev("pass", { id: "q1" }), ev("land", { id: "L1", village: "math" })]); eq([s.town.solved, s.town.missed.map((m: any) => m.key), s.town.lands], [["q1"], ["q2"], [{ id: "L1", village: "math" }]], "푼 문제와 틀린 문제, 땅");
s = await put(a, [ev("tax", { village: "math", id: "big1", n: 9000 }), ev("tax", { village: "math", id: "big2", n: 9000 }), ev("tax", { village: "math", id: "big3", n: 100 })]); eq(s.town.coins, 460 + 9750, "하루에 생기는 세금의 끝");
s = await put(b, [ev("village", { id: "eng", name: "영어" })], { seed: { hearts: 7, free: 4, coins: 90 } }); eq([s.town.hearts, s.town.free, s.town.coins], [7, 4, 90], "로그인 전에 모은 팩과 세금은 한 번만"); s = await put(b, [], { seed: { hearts: 300 } }); eq(s.town.hearts, 7, "두 번은 안 됨");

// 함께하는 마을
const course = { course: { id: "math", name: "수학" }, plan: { subject: "수학" }, book: "문제집" };
eq((await a("POST", "/v1/share", { village: "math", course: { course: { id: "eng" } } })).s, 400, "다른 수업은 안 됨");
const made = (await a("POST", "/v1/share", { village: "math", course, circle: "학교|한빛 중|2|3" + tail })).o, sh = made.shares[0]; eq([sh.members.length, sh.owner, sh.mons.length, sh.village, made.town.villages[0].share === sh.id, sh.code.length], [1, true, 6, "math", true, 8], "열기");
eq((await a("POST", "/v1/share", { village: "math", course })).s, 409, "두 번 열지 않음");
eq((await b("GET", "/v1/share/circle?key=" + encodeURIComponent("학교|한빛중|2|3" + tail))).o.villages, [{ name: "수학", n: 1, full: false }], "우리 반 마을은 이름과 사람 수만"); eq((await b("GET", "/v1/share/circle?key=")).o.villages, [], "반이 없으면 아무것도 안 보임");
eq((await b("POST", "/v1/share/join", { code: "AAAAAAAA" })).s, 404, "틀린 코드"); eq((await b("GET", "/v1/share/save?id=" + sh.id)).s, 404, "남은 볼 수 없음"); eq((await b("POST", "/v1/share/beat", { id: sh.id, can: true })).s, 404, "남은 움직일 수 없음");
const jb = (await b("POST", "/v1/share/join", { code: sh.code.toLowerCase().replace(/(....)/, "$1-") })).o; eq([jb.course.course.name, jb.shares[0].members.map((m: any) => m.name), jb.town.villages.find((v: any) => v.id === "math").share], ["수학", ["alpha", "bravo"], sh.id], "들어가기"); eq(jb.shares[0].mons.some((m: any) => m.open || "quote" in m), false, "친구가 푼 문제는 안 보임");
s = await put(b, [ev("mon", { village: "math", id: "bm0", kind: 5, key: "first|math" }), mon("math", "m1", 9)]); const kinds = s.shares[0].mons.map((m: any) => m.kind); eq([kinds.length, new Set(kinds).size, kinds.at(-2) % 24, kinds.at(-1) % 24], [8, 8, 5, 9], "같은 마을에 같은 번호가 없음");
await c("POST", "/v1/share/join", { code: sh.code });
// 한 번에 한 대
const save = (t: string) => Buffer.from(Bun.gzipSync(Buffer.from(t.repeat(20)))).toString("base64");
eq((await a("POST", "/v1/share/save", { id: sh.id, rev: 0, save: save("처음") })).o.rev, 1, "처음 저장");
const beat = async (who: typeof a, can = true) => (await who("POST", "/v1/share/beat", { id: sh.id, can })).o;
eq([(await beat(a)).run, (await beat(b)).run, (await beat(a)).near], [true, false, 1], "한 대만 움직임");
eq((await b("POST", "/v1/share/save", { id: sh.id, rev: 1, save: save("끼어들기") })).s, 409, "차례가 아니면 저장 못 함"); eq((await a("POST", "/v1/share/save", { id: sh.id, rev: 0, save: save("옛것") })).s, 409, "옛 저장본 위에는 못 씀");
const got = (await b("GET", "/v1/share/save?id=" + sh.id)).o; eq([got.rev, Buffer.from(Bun.gunzipSync(Buffer.from(got.save, "base64"))).toString().startsWith("처음")], [1, true], "받아 보기");
const h = async (who: typeof a) => (await beat(who, false)).coins, before = [await h(b), await h(c)]; await beat(a);
s = await put(a, [ev("tax", { village: sh.id, id: "g1", n: 4 }), ev("tax", { village: sh.id, id: "g1", n: 4 })]); eq([s.town.coins, await h(b), await h(c)], [10212, before[0] + 1, before[1] + 1], "넷을 셋이 나누면 2, 1, 1");
await beat(a); s = await put(a, [ev("tax", { village: sh.id, id: "g2", n: 1 })]); eq([s.town.coins, await h(b)], [10212, before[0] + 2], "남은 하나는 다음 차례부터");
await put(b, [ev("tax", { village: sh.id, id: "g3", n: 50 })]); eq(await h(b), before[0] + 2, "움직이지 않는 폰의 세금은 안 셈");
await beat(a); eq((await a("POST", "/v1/share/save", { id: sh.id, rev: 1, save: save("나감"), last: true })).o.rev, 2, "나가면서 저장"); eq([(await beat(b)).run, (await beat(a)).run, (await beat(b)).rev], [true, false, 2], "다음 폰이 이어받음");
s = await put(b, [], { today: [{ village: "math", progress: 2, quantity: 3 }] }); eq(s.shares[0].members[1].today.progress, 2, "친구의 오늘 진도");
eq((await a("GET", "/v1/town/world?have=0")).o, { rev: 0, save: "" }, "아직 없는 마을 모습"); eq((await a("POST", "/v1/town/world", { rev: 0, save: save("혼자") })).o.rev, 1, "혼자 하는 마을 올리기"); eq([(await a("POST", "/v1/town/world", { rev: 0, save: save("늦은 폰") })).s, (await a("POST", "/v1/town/world", { rev: 1, save: save("다음") })).o.rev, (await a("GET", "/v1/town/world?have=2")).o.save, (await a("GET", "/v1/town/world?have=1")).o.save.length > 20, (await b("GET", "/v1/town/world")).o.rev], [409, 2, "", true, 0], "폰을 바꿔도 이어짐, 남의 것은 안 보임");
// 내보내기와 나가기
eq((await b("POST", "/v1/share/leave", { id: sh.id, seat: sh.members[0].seat })).s, 403, "주인만 내보냄"); const cs = (await beat(a)).share.members[2].seat, kicked = (await a("POST", "/v1/share/leave", { id: sh.id, seat: cs })).o; eq([kicked.shares[0].members.length, kicked.shares[0].code !== sh.code], [2, true], "내보내면 코드도 바뀜");
eq((await c("POST", "/v1/share/join", { code: sh.code })).s, 404, "옛 코드로는 못 들어옴"); eq((await b("POST", "/v1/share/code", { id: sh.id })).s, 403, "코드는 주인만");
const gone = (await a("POST", "/v1/share/leave", { id: sh.id })).o; eq([gone.shares.length, gone.town.villages[0].share, gone.town.mons.length], [0, "", 6], "나가도 내 몬은 내 것"); eq((await beat(b)).share.owner, true, "다음 학생이 주인"); eq((await b("POST", "/v1/share/leave", { id: sh.id })).o.shares.length, 0, "모두 나가면 닫힘"); eq((await b("GET", "/v1/share/save?id=" + sh.id)).s, 404, "저장본도 없음");

// 용돈미션
const day = (d: string, n: number) => new Date(Date.parse(d + "T00:00:00Z") + n * 864e5).toISOString().slice(0, 10), kst = new Date(Date.now() + 9 * 36e5), mon0 = day(kst.toISOString().slice(0, 10), -((kst.getUTCDay() + 6) % 7));
const pa = "person-aaaa", pb = "person-bbbb", plan = { ids: [6], level: 2, mode: 0, source: "learning" };
const st = (x: object = {}) => ({ phase: "pending", plan, titles: { 6: ["수학", "수리", "수학 수업", "math"] }, linked: ["math"], people: [{ id: pa, name: "엄마", amount: 10000, status: "wait", note: "부탁해요" }, { id: pb, name: "아빠", amount: 5000, status: "wait" }], note: "", week: mon0, day: 0, moves: {}, issues: [], history: [], next: null, change: null, progress: {}, ...x });
const mine = async () => (await a("GET", "/v1/mission")).o.mine; let rev = 0;
const send = async (state: any) => { const r = await a("POST", "/v1/mission", { rev, state }); if (r.o.mine) rev = r.o.mine.rev; return r; };
let m = (await send(st({ phase: "active", people: [{ id: pa, name: "엄마", amount: 10000, status: "ok" }] }))).o.mine; eq([m.state.phase, m.state.people[0].status], ["pending", "wait"], "혼자서 승인할 수 없음");
m = (await send(st())).o.mine; eq([m.people.length, m.people.every((p: any) => p.code.length === 8 && !p.linked)], [2, true], "후원자마다 초대 코드");
eq((await a("POST", "/v1/mission", { rev: rev - 1, state: st() })).o.stale, true, "그 사이에 바뀐 약속"); eq((await a("POST", "/v1/mission/join", { code: m.people[0].code })).s, 409, "본인은 후원자가 못 됨");
const codeOf = (p: string) => m.people.find((x: any) => x.pid === p).code, jm = (await b("POST", "/v1/mission/join", { code: codeOf(pa) })).o; eq([jm.helping[0].student, jm.helping[0].pid, jm.helping[0].state.people[1].amount], ["alpha", pa, 0], "엄마 연결, 아빠의 금액은 안 보임"); eq((await c("POST", "/v1/mission/join", { code: codeOf(pa) })).s, 404, "코드는 한 번만"); await c("POST", "/v1/mission/join", { code: codeOf(pb) });
const help = async (who: typeof b) => (await who("GET", "/v1/mission")).o.helping[0], reply = async (who: typeof b, f: (s: any) => void) => { const x = await help(who); f(x.state); return who("POST", "/v1/mission", { id: x.id, rev: x.rev, state: x.state }); };
await reply(c, (s) => { s.people[0].status = "ok"; s.people[1].status = "ok"; s.phase = "active"; }); m = await mine(); eq([m.state.people.map((p: any) => p.status), m.state.phase], [["wait", "ok"], "pending"], "아빠는 자기 답장만"); rev = m.rev;
await reply(b, (s) => { s.people[0].status = "offer"; s.people[0].offer = { amount: 15000, msg: "더 해 볼까?" }; }); m = await mine(); rev = m.rev; eq(m.state.people[0].offer.amount, 15000, "조건 바꾸기");
let f = structuredClone(m.state); f.people[0].status = "ok"; f.people[0].amount = 99000; f.phase = "active"; m = (await send(f)).o.mine; eq([m.state.people[0].status, m.state.phase], ["offer", "pending"], "제안과 다른 금액으로는 못 받음");
f = structuredClone(m.state); f.people[0].status = "ok"; f.people[0].amount = 15000; f.phase = "active"; m = (await send(f)).o.mine; eq([m.state.people[0].status, m.state.people[0].amount, m.state.phase], ["ok", 15000, "active"], "제안 수락하고 시작");
f = structuredClone(m.state); f.people[0].amount = 50000; f.plan = { ...plan, ids: [7] }; f.moves = { "6-3": -1, "6-0": 2 }; m = (await send(f)).o.mine; eq([m.state.people[0].amount, m.state.plan.ids, m.state.moves], [15000, [6], { "6-0": 2 }], "승인한 약속은 학생이 못 바꿈");
f = structuredClone(m.state); f.issues = [{ type: "skip", day: 6, key: "6-6", msg: "아파요", answer: "승인" }]; m = (await send(f)).o.mine; eq(m.state.issues[0].answer, "", "답은 후원자가"); await reply(b, (s) => { s.issues[0].answer = "승인"; s.moves["6-6"] = -1; }); m = await mine(); rev = m.rev; eq([m.state.issues[0].answer, m.state.moves["6-6"]], ["승인", -1], "일정 빼 주기");
const win = () => { const x = structuredClone(m.state); x.phase = "won"; x.day = 6; x.history = [{ week: mon0, ok: true, percent: 100, tasks: [], pay: [{ name: "엄마", amount: 999999, status: "paid" }] }]; return x; };
const days = (k: number) => Array.from({ length: k }, (_, i) => ({ date: day(mon0, i), quantity: 3, report: { status: "met", required: true, understood: true, progress: 3 } })), study = (k: number) => a("POST", "/v1/sync", { since: 0, items: [{ kind: "class", id: "math", data: { course: { id: "math" }, days: days(k) } }] });
await study(3); const no = await send(win()); eq([no.s, no.o.proof], [409, 3], "공부 기록이 모자라면 성공으로 적지 않음"); eq((await help(b)).state.progress["6-1"].goalMet, true, "엄마는 진도를 봄"); eq(Object.keys((await help(c)).state.progress).length, 0, "추가 후원자에게는 진도를 안 보임");
await study(6); m = (await send(win())).o.mine; eq([m.state.phase, m.state.history[0].pay.map((p: any) => [p.pid, p.amount, p.status])], ["won", [[pa, 15000, "due"], [pb, 5000, "due"]]], "해낸 주의 용돈은 승인한 금액대로");
await reply(b, (s) => { for (const p of s.history[0].pay) { p.status = "sent"; p.message = "잘했어"; } }); m = await mine(); rev = m.rev; eq(m.state.history[0].pay.map((p: any) => p.status), ["sent", "due"], "자기 것만 보냈다고 적음");
f = structuredClone(m.state); f.history[0].pay.forEach((p: any) => { p.status = "paid"; p.thanks = "고마워요"; }); m = (await send(f)).o.mine; eq(m.state.history[0].pay.map((p: any) => p.status), ["paid", "due"], "보낸 것만 받았다고 적음"); f = structuredClone(m.state); f.history = []; m = (await send(f)).o.mine; eq(m.state.history.length, 1, "받을 기록은 지워지지 않음");
eq((await c("POST", "/v1/mission/unlink", { id: m.id, pid: pa })).s, 404, "남의 연결은 못 끊음"); eq((await b("POST", "/v1/mission/unlink", { id: m.id, pid: pa })).o.helping.length, 0, "그만 응원하기"); m = await mine(); eq([m.state.people[0].status, m.people.find((p: any) => p.pid === pa).code.length], ["wait", 8], "다시 초대할 수 있음");
// 탈퇴해도 남은 사람의 것은 남는다
eq((await a("DELETE", "/v1/me", { password: "town-test-1" })).s, 200, "탈퇴"); eq((await c("GET", "/v1/mission")).o.helping.length, 0, "학생이 탈퇴하면 약속도 사라짐");
console.log(`마을과 용돈미션 ${done}개 모두 통과`);
