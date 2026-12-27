// 용돈미션: 학생과 후원자(부모님)가 서로 다른 폰에서 같은 약속을 본다. 약속은 한 장(JSON)이고, 누가 어느 칸을 고칠 수 있는지는 서버가 지킨다.
// 이번 주를 해냈는지는 서버에 저장된 수업 기록으로 다시 센다. 돈은 옮기지 않고, 후원자가 보냈다고 적은 기록만 남긴다
import { randomBytes } from "node:crypto";
import { sql, Stop, bad, js, text, slow } from "./kit";
import { invite, tidyCode } from "./town";

export const MISSIONS = `
create table if not exists ssam.missions(account_id uuid primary key references ssam.accounts on delete cascade, id text not null unique, rev int not null default 1, state jsonb not null, at timestamptz not null default now());
create table if not exists ssam.mission_people(mission text not null references ssam.missions(id) on delete cascade, pid text not null, code text unique, supporter uuid references ssam.accounts on delete set null, primary key(mission,pid));
create index if not exists mission_people_supporter on ssam.mission_people(supporter);
`;
const PHASES = new Set(["new", "pending", "warm", "active", "paused", "won", "lost", "ended"]);
const money = (x: unknown) => Math.max(1, Math.min(1_000_000, Math.trunc(Number(x)) || 1));
const add = (d: string, n: number) => new Date(Date.parse(d + "T00:00:00Z") + n * 86400_000).toISOString().slice(0, 10);
const monday = (d: unknown) => typeof d === "string" && /^\d{4}-\d\d-\d\d$/.test(d) && new Date(d + "T00:00:00Z").getUTCDay() === 1;
const arr = (x: unknown): any[] => Array.isArray(x) ? x : [];
const obj = (x: unknown): any => x && typeof x === "object" && !Array.isArray(x) ? x : {};
type Done = Map<string, Set<string>>;

/** 서버에 저장된 수업 기록에서 마친 날만 모은다 */
async function done(q: any, who: string): Promise<Done> {
  const m: Done = new Map();
  for (const r of await q`select id,data from ssam.sync_items where account_id=${who} and kind='class' and not deleted`)
    m.set(r.id, new Set(arr(r.data?.days).filter((d) => d?.report?.status === "met" && d.report.required && d.report.understood && d.report.progress === d.quantity).map((d) => d.date)));
  return m;
}
/** 이번 주 과제와 마친 것. 앱의 Week.roll과 같은 셈이다 */
export function tasks(s: any, d: Done, week = s.week, plan = s.plan, moves = s.moves) {
  const out: { id: number; due: number; done: boolean }[] = [];
  for (const id of arr(plan?.ids).slice(0, 30)) for (let day = 0; day < 7; day++) {
    const due = obj(moves)[`${id}-${day}`] ?? day;
    if (due < 0) continue;
    const days = d.get(String(obj(s.titles)[id]?.[3] ?? ""));
    out.push({ id, due, done: !!days && (days.has(add(week, day)) || days.has(add(week, due))) });
  }
  return out;
}

/** 학생이 보낸 약속에서 후원자만 정할 수 있는 칸은 서버에 있던 값으로 되돌린다 */
export function byStudent(old: any, now: any, d: Done): any {
  const s = { ...now, people: [] as any[] }, was = new Map(arr(old?.people).map((p) => [p.id, p]));
  if (!PHASES.has(s.phase)) throw bad("약속의 상태가 이상해요");
  for (const p of arr(now.people).slice(0, 10)) {
    const o = was.get(p.id), q = { ...p, name: text(p.name, 20), amount: money(p.amount), note: text(p.note, 200) };
    if (!o) Object.assign(q, { status: "wait", msg: "", offer: null });
    else {
      const takes = o.status === "offer" && o.offer && p.status === "ok" && q.amount === money(o.offer.amount);
      if (!takes && p.status !== o.status && !["wait", "no"].includes(p.status)) q.status = o.status;
      if (q.status === "no" && o.status !== "no" && o.status !== "offer") q.status = o.status;
      // 승인한 금액은 후원자가 다시 승인해야 바뀐다
      if (q.status === "ok" && !takes && q.amount !== o.amount && q.amount !== old.next?.amount) q.amount = o.amount;
      q.msg = o.msg ?? ""; q.offer = q.status === "offer" ? o.offer : null;
      if (o.status === "ok" && q.status === "ok") q.once = o.once;
    }
    s.people.push(q);
  }
  const lead = s.people[0], led = lead?.status === "ok";
  const running = ["active", "warm", "paused", "won", "lost"].includes(s.phase);
  if (running && !led) s.phase = old && !["active", "warm", "paused", "won", "lost"].includes(old.phase) ? old.phase : "pending";
  // 승인한 조건도 마찬가지. 다음 주 변경을 승인받았을 때만 바뀐다
  if (old && led && was.get(lead.id)?.status === "ok" && !(monday(s.week) && s.week >= old.week)) s.week = old.week;
  const agreed = [js(arr(old?.plan?.ids)), js(arr(old?.next?.plan?.ids)), ...arr(old?.people).filter((p) => p.status === "offer" && p.offer).map(() => js(arr(now.plan?.ids)))];
  if (old && led && was.get(lead.id)?.status === "ok" && !agreed.includes(js(arr(now.plan?.ids)))) s.plan = old.plan;
  s.next = old?.next && now.next ? old.next : null;
  s.changeReply = text(old && !now.change && old.change ? "" : old?.changeReply ?? "", 200);
  // 과제를 빼는 것(-1)은 후원자의 허락이 있어야 한다
  s.moves = Object.fromEntries(Object.entries(obj(now.moves)).filter(([k, v]) => v !== -1 || (now.week === old?.week && obj(old?.moves)[k] === -1)));
  for (const [k, v] of Object.entries(obj(old?.moves))) if (v === -1 && now.week === old.week) s.moves[k] = -1;
  s.issues = arr(now.issues).slice(0, 50).map((x, i) => ({ ...x, msg: text(x.msg, 200), answer: now.week === old?.week ? old?.issues?.[i]?.answer ?? "" : "" }));
  const past = new Map(arr(old?.history).map((h) => [h.week, h]));
  s.history = arr(now.history).slice(0, 200).map((h) => {
    const o = past.get(h.week);
    // 받은 뒤의 인사와 확인은 학생이, 보낸 기록은 후원자가 적는다
    if (o && (o.ok || !h.ok)) return { ...o, pay: arr(o.pay).map((p, i) => { const n = arr(h.pay)[i] ?? {}; return { ...p, status: p.status === "sent" && n.status === "paid" ? "paid" : p.status, receivedAt: p.status !== "paid" && n.status === "paid" ? text(n.receivedAt, 10) : p.receivedAt, reminded: !!n.reminded, thanks: text(n.thanks, 200) }; }) };
    if (!h.ok) return { ...h, pay: [] };
    // 새로 해낸 주: 서버의 수업 기록으로 다시 센다
    const cur = h.week === old?.week, list = cur ? tasks({ ...s, titles: now.titles }, d, h.week, old.plan, s.moves) : [];
    if (!list.length || list.some((t) => !t.done)) throw new Stop(409, "이번 주 공부 기록이 아직 서버에 다 저장되지 않았어요. 잠시 후 다시 확인해 주세요", { proof: list.filter((t) => t.done).length, all: list.length });
    return { ...h, percent: 100, pay: arr(old.people).filter((p) => p.status === "ok").map((p) => ({ name: p.name, pid: p.id, amount: p.amount, once: !!p.once, status: "due", reminded: false, message: "", thanks: "", receivedAt: "" })) };
  });
  // 앞서 해낸 주의 기록은 지울 수 없다. 아직 받지 못한 용돈이 사라지지 않게 한다
  for (const h of arr(old?.history)) if (h.ok && !s.history.some((x: any) => x.week === h.week)) s.history.push(h);
  s.history.sort((a: any, b: any) => a.week < b.week ? 1 : -1);
  return s;
}
/** 후원자가 보낸 약속에서 자기 답장과 자기가 보낸 기록만 받는다. 대표 후원자는 기록 확인과 다음 주 변경에도 답한다 */
export function bySupporter(old: any, now: any, pid: string): any {
  const s = structuredClone(old), i = arr(s.people).findIndex((p) => p.id === pid), p = s.people[i], n = arr(now.people).find((x) => x.id === pid);
  if (!p) throw new Stop(404, "끝난 약속이에요");
  if (n && p.status === "wait" && ["ok", "no", "offer"].includes(n.status) && !["won", "lost", "ended"].includes(s.phase)) {
    p.status = n.status; p.msg = text(n.msg, 200);
    p.offer = n.status === "offer" ? { amount: money(n.offer?.amount), once: !!n.offer?.once, level: 2, msg: text(n.offer?.msg, 200) } : null;
    if (i === 0 && p.status === "ok" && s.phase === "pending" && ["warm", "active"].includes(now.phase) && monday(now.week)) { s.phase = now.phase; s.week = now.week; s.day = 0; s.clock = now.clock; }
  }
  if (i === 0) {
    if (s.change && !now.change) { if (now.next) { s.next = s.change; s.changeReply = "다음 주 변경을 승인했어요."; } else s.changeReply = "변경 요청이 거절되어 기존 조건을 유지해요."; s.change = null; }
    arr(s.issues).forEach((x, j) => {
      const a = arr(now.issues)[j]?.answer;
      if (x.answer || (a !== "승인" && a !== "반려")) return;
      x.answer = a;
      if (a === "승인") { const at = (k: string) => { if (Object.keys(obj(s.moves)).filter((q) => s.moves[q] === -1).length < arr(s.plan?.ids).length * 7 - 1) (s.moves ||= {})[k] = -1; }; if (x.type === "skip") { for (const [k, v] of Object.entries(obj(now.moves))) if (v === -1) at(k); } else if (x.key) at(text(x.key, 20)); }
    });
  }
  arr(s.history).forEach((h) => arr(h.pay).forEach((pay, j) => {
    const x = arr(now.history).find((q) => q.week === h.week)?.pay?.find((q: any) => q.pid === pay.pid);
    if (pay.pid === pid && pay.status === "due" && x?.status === "sent") { pay.status = "sent"; pay.message = text(x.message, 200); }
  }));
  return s;
}
/** 후원자에게 보낼 때: 다른 후원자의 금액과 말은 빼고, 추가 후원자에게는 해냈는지만 보인다 */
function shown(s: any, pid: string, d: Done) {
  const x = structuredClone(s), lead = x.people?.[0]?.id === pid;
  for (const p of arr(x.people)) if (p.id !== pid) Object.assign(p, { amount: 0, note: "", msg: "", offer: null });
  for (const h of arr(x.history)) { h.pay = arr(h.pay).map((p) => p.pid === pid ? p : { ...p, amount: 0, message: "", thanks: "" }); if (!lead) h.tasks = []; }
  x.progress = {};
  if (lead) { for (const id of arr(x.plan?.ids)) for (let day = 0; day < 7; day++) { const k = `${id}-${day}`, due = obj(x.moves)[k] ?? day, days = d.get(String(obj(x.titles)[id]?.[3] ?? "")); if (due >= 0 && days && (days.has(add(x.week, day)) || days.has(add(x.week, due)))) x.progress[k] = { n: 1, goalMet: true }; } }
  else { x.issues = []; x.moves = {}; x.change = null; x.next = null; }
  for (const k of Object.keys(obj(x.titles))) x.titles[k] = x.titles[k].slice(0, 3);
  return x;
}
async function view(q: any, who: string) {
  const m = (await q`select id,rev,state from ssam.missions where account_id=${who}`)[0];
  const people = m ? await q`select p.pid,coalesce(p.code,'') code,p.supporter is not null linked,coalesce(a.name,'') name from ssam.mission_people p left join ssam.accounts a on a.id=p.supporter where p.mission=${m.id}` : [];
  const helping = [];
  for (const h of await q`select m.id,m.rev,m.state,m.account_id,p.pid,a.name from ssam.mission_people p join ssam.missions m on m.id=p.mission join ssam.accounts a on a.id=m.account_id where p.supporter=${who} order by a.name,m.id`)
    if (arr(h.state.people).some((p) => p.id === h.pid)) helping.push({ id: h.id, rev: h.rev, pid: h.pid, student: h.name, state: shown(h.state, h.pid, await done(q, h.account_id)) });
  return { mine: m ? { id: m.id, rev: m.rev, state: m.state, people } : null, helping };
}

export async function missions(at: string, who: string, body: () => Promise<any>): Promise<object | null> {
  switch (at) {
    case "GET /v1/mission": return view(sql, who);
    // 학생: 자기 약속을 올린다. 후원자: id를 주고 자기 답장을 올린다
    case "POST /v1/mission": {
      slow("mission:" + who, 300, 10);
      const b = await body(), now = b.state;
      if (!now || typeof now !== "object" || js(now).length > 180_000) throw bad("약속을 읽지 못했어요");
      return sql.begin(async (tx) => {
        const id = text(b.id, 40);
        if (id) {
          const m = (await tx`select m.*,p.pid from ssam.missions m join ssam.mission_people p on p.mission=m.id where m.id=${id} and p.supporter=${who} for update of m`)[0];
          if (!m) throw new Stop(404, "함께하는 약속이 아니에요");
          if (m.rev !== Number(b.rev)) throw new Stop(409, "약속이 그 사이에 바뀌었어요. 새로 불러왔어요", { stale: true, ...await view(tx, who) });
          await tx`update ssam.missions set state=${js(bySupporter(m.state, now, m.pid))}::text::jsonb,rev=rev+1,at=now() where id=${id}`;
          return view(tx, who);
        }
        await tx`select 1 from ssam.accounts where id=${who} for update`;
        const m = (await tx`select * from ssam.missions where account_id=${who} for update`)[0];
        if (m && m.rev !== Number(b.rev)) throw new Stop(409, "약속이 그 사이에 바뀌었어요. 새로 불러왔어요", { stale: true, ...await view(tx, who) });
        const s = byStudent(m?.state, now, await done(tx, who)), mid = m?.id ?? "m-" + randomBytes(9).toString("hex");
        if (new Set(s.people.map((p: any) => p.id)).size !== s.people.length || s.people.some((p: any) => !/^[\w-]{6,40}$/.test(p.id ?? ""))) throw bad("후원자 번호가 이상해요");
        if (m) await tx`update ssam.missions set state=${js(s)}::text::jsonb,rev=rev+1,at=now() where id=${mid}`;
        else await tx`insert into ssam.missions(account_id,id,state) values(${who},${mid},${js(s)}::text::jsonb)`;
        // 뺀 후원자의 연결은 지우고, 새 후원자에게는 초대 코드를 만든다. 받을 용돈이 남은 후원자는 남긴다
        const keep = new Set([...s.people.map((p: any) => p.id), ...arr(s.history).flatMap((h: any) => arr(h.pay).filter((p) => p.status !== "paid").map((p) => p.pid))]);
        for (const p of await tx`select pid from ssam.mission_people where mission=${mid}`) if (!keep.has(p.pid)) await tx`delete from ssam.mission_people where mission=${mid} and pid=${p.pid}`;
        for (const p of s.people) await tx`insert into ssam.mission_people(mission,pid,code) values(${mid},${p.id},${invite()}) on conflict do nothing`;
        return view(tx, who);
      });
    }
    case "POST /v1/mission/join": {
      slow("join:" + who, 20, 10);
      const code = tidyCode((await body()).code);
      return sql.begin(async (tx) => {
        const p = (await tx`select p.*,m.account_id from ssam.mission_people p join ssam.missions m on m.id=p.mission where p.code=${code} for update of p`)[0];
        if (!p) throw new Stop(404, "초대 코드를 다시 확인해 주세요");
        if (p.account_id === who) throw new Stop(409, "학생 본인은 후원자가 될 수 없어요. 부모님 계정으로 로그인해 주세요");
        if ((await tx`select 1 from ssam.mission_people where mission=${p.mission} and supporter=${who}`).length) throw new Stop(409, "이미 이 학생을 응원하고 있어요");
        // 코드는 한 번만 쓴다
        await tx`update ssam.mission_people set supporter=${who},code=null where mission=${p.mission} and pid=${p.pid}`;
        return { id: p.mission, ...await view(tx, who) };
      });
    }
    // 학생이 다시 초대하거나 후원자가 그만둘 때 연결을 끊는다
    case "POST /v1/mission/unlink": {
      slow("mission:" + who, 300, 10);
      const b = await body(), id = text(b.id, 40), pid = text(b.pid, 40);
      return sql.begin(async (tx) => {
        const m = (await tx`select m.account_id,m.state,p.supporter from ssam.missions m join ssam.mission_people p on p.mission=m.id where m.id=${id} and p.pid=${pid} for update of m`)[0];
        if (!m || (m.account_id !== who && m.supporter !== who)) throw new Stop(404, "함께하는 약속이 아니에요");
        const p = arr(m.state.people).find((x) => x.id === pid);
        if (p && p.status !== "wait") { p.status = "wait"; if (m.state.people[0].id === pid && ["warm", "active", "paused"].includes(m.state.phase)) m.state.phase = "pending"; }
        await tx`update ssam.missions set state=${js(m.state)}::text::jsonb,rev=rev+1 where id=${id}`;
        await tx`update ssam.mission_people set supporter=null,code=${invite()} where mission=${id} and pid=${pid}`;
        return view(tx, who);
      });
    }
  }
  return null;
}
