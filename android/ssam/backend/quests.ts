// 7일 용돈미션: 마을(교재)마다 하나씩 돌고, 해내면 후원자가 확인하면서 다음 미션을 승인한다. 하루를 거르면 첫날부터 다시 시작한다.
// 돈은 옮기지 않고 보냈다는 기록만 남긴다. 마친 날은 폰이 알려 준 것과 서버의 수업 기록을 합쳐서 센다
import { randomBytes } from "node:crypto";
import { sql, Stop, bad, js, text, slow, today } from "./kit";
import { invite, tidyCode } from "./town";

export const QUESTS = `
create table if not exists ssam.quest_links(id text primary key, account_id uuid not null references ssam.accounts on delete cascade, pid text not null, who text not null default '', code text unique, supporter uuid references ssam.accounts on delete set null, unique(account_id,pid));
create index if not exists quest_links_supporter on ssam.quest_links(supporter) where supporter is not null;
create table if not exists ssam.quests(account_id uuid not null references ssam.accounts on delete cascade, id text not null, seq bigserial, village text not null, pid text not null, state text not null, data jsonb not null, primary key(account_id,id));
create table if not exists ssam.quest_days(account_id uuid not null references ssam.accounts on delete cascade, village text not null, day date not null, primary key(account_id,village,day));
`;
export const LENGTH = 7;
export type Quest = { id: string; village: string; name: string; coach: string; count: number; amount: number; pid: string; who: string; state: string; start: string; days: number; at: string; say: string; here: boolean };
const money = (x: unknown) => Math.max(0, Math.min(1_000_000, Math.trunc(Number(x)) || 0));
const count = (x: unknown) => Math.max(1, Math.min(200, Math.trunc(Number(x)) || 1));
const arr = (x: unknown): any[] => Array.isArray(x) ? x : [];
export const add = (d: string, n: number) => new Date(Date.parse(d + "T00:00:00Z") + n * 86400_000).toISOString().slice(0, 10);
const LIVE = ["ask", "run"];
const next = (q: Quest): Quest => ({ ...q, id: "q-" + randomBytes(9).toString("hex"), state: "ask", start: "", days: 0, at: "", say: "", here: false });

/** 오늘까지의 기록으로 미션을 앞으로 돌린다. 새 줄은 뒤에 붙는다. 앱의 QuestRule.tick과 같은 셈이다 */
export function tick(rows: Quest[], done: (village: string) => Set<string>, now: string): Quest[] {
  const out: Quest[] = [];
  for (const q of rows) {
    if (q.state !== "run") { out.push(q); continue; }
    const d = done(q.village); let n = 0, at = q.start;
    while (n < LENGTH && d.has(at)) { n++; at = add(at, 1); }
    if (n === LENGTH) out.push({ ...q, days: n, state: "won", at: add(at, -1) }, next(q));
    else if (at < now) {
      // 하루도 하지 못했으면 실패로 남기지 않고 오늘부터 다시 센다
      if (!n) out.push({ ...q, start: now, days: d.has(now) ? 1 : 0 });
      else out.push({ ...q, days: n, state: "fail", at }, { ...next(q), state: "run", start: now, days: d.has(now) ? 1 : 0, here: q.here });
    } else out.push({ ...q, days: n });
  }
  return out;
}
/** 승인. 앞 미션을 끝낸 날과 겹치지 않게 그다음 날부터 센다 */
export function approve(rows: Quest[], id: string, now: string, more: Partial<Quest> = {}): Quest[] {
  const q = rows.find((x) => x.id === id); if (!q || q.state !== "ask") return rows;
  const last = rows.filter((x) => x.village === q.village && ["won", "paid", "got"].includes(x.state)).map((x) => x.at).sort().pop();
  const start = last && last >= now ? add(last, 1) : now;
  return rows.map((x) => x.id === id ? { ...x, ...more, state: "run", start, days: 0 } : x);
}

async function days(q: any, who: string) {
  const m = new Map<string, Set<string>>(), put = (v: string, d: string) => { if (!m.has(v)) m.set(v, new Set()); m.get(v)!.add(d); };
  for (const r of await q`select village,day::text d from ssam.quest_days where account_id=${who}`) put(r.village, r.d);
  for (const r of await q`select id,data from ssam.sync_items where account_id=${who} and kind='class' and not deleted`)
    for (const d of arr(r.data?.days)) if (d?.quantity > 0 && d?.report?.progress >= d.quantity && /^\d{4}-\d\d-\d\d$/.test(d.date)) put(r.id, d.date);
  return (v: string) => m.get(v) ?? new Set<string>();
}
const load = async (q: any, who: string): Promise<Quest[]> => (await q`select data from ssam.quests where account_id=${who} order by seq`).map((r: any) => r.data);
async function save(q: any, who: string, old: Quest[], rows: Quest[]) {
  const was = new Map(old.map((x) => [x.id, js(x)]));
  for (const x of rows) if (was.get(x.id) !== js(x)) await q`insert into ssam.quests(account_id,id,village,pid,state,data) values(${who},${x.id},${x.village},${x.pid},${x.state},${js(x)}::text::jsonb) on conflict(account_id,id) do update set village=excluded.village,pid=excluded.pid,state=excluded.state,data=excluded.data`;
  const keep = new Set(rows.map((x) => x.id));
  for (const x of old) if (!keep.has(x.id)) await q`delete from ssam.quests where account_id=${who} and id=${x.id}`;
}
async function view(q: any, who: string) {
  const links = await q`select l.pid,l.who,coalesce(l.code,'') code,l.supporter is not null linked,coalesce(a.name,'') name from ssam.quest_links l left join ssam.accounts a on a.id=l.supporter where l.account_id=${who} order by l.pid`;
  const helping = [], now = today();
  for (const l of await q`select l.id,l.pid,l.who,l.account_id,a.name from ssam.quest_links l join ssam.accounts a on a.id=l.account_id where l.supporter=${who} order by a.name,l.id`) {
    // 후원자가 볼 때는 세기만 하고 적지 않는다. 학생의 폰이 아직 못 올린 기록 때문에 실패로 남지 않게 한다
    const d = await days(q, l.account_id), rows = (await load(q, l.account_id)).filter((x) => x.pid === l.pid);
    helping.push({ id: l.id, student: l.name, who: l.who, today: Object.fromEntries(rows.filter((x) => x.state === "run").map((x) => [x.id, d(x.village).has(now)])), rows: rows.map((x) => { if (x.state !== "run") return x; const t = tick([x], d, now)[0]; return ["run", "won"].includes(t.state) ? t : { ...x, days: t.days }; }) });
  }
  return { rows: await load(q, who), links, helping };
}

export async function quests(at: string, who: string, body: () => Promise<any>): Promise<object | null> {
  if (!at.includes(" /v1/quest")) return null;
  slow("quest:" + who, 400, 10);
  switch (at) {
    // 학생: 마친 날과 한 일을 보내고 지금 모습을 받는다. 후원자도 이것으로 학생들의 미션을 본다
    case "POST /v1/quest": {
      const b = await body();
      return sql.begin(async (tx) => {
        await tx`select 1 from ssam.accounts where id=${who} for update`;
        const old = await load(tx, who), now = today(); let rows = old.slice();
        for (const [v, list] of Object.entries(b.done && typeof b.done === "object" ? b.done : {}).slice(0, 200)) for (const d of arr(list).slice(-40))
          if (typeof d === "string" && /^\d{4}-\d\d-\d\d$/.test(d) && d <= now) await tx`insert into ssam.quest_days(account_id,village,day) values(${who},${text(v, 200)},${d}::date) on conflict do nothing`;
        rows = tick(rows, await days(tx, who), now);
        const alone = async (pid: string) => !(await tx`select 1 from ssam.quest_links where account_id=${who} and pid=${pid} and supporter is not null`).length;
        for (const o of arr(b.ops).slice(0, 100)) {
          const id = text(o?.id, 60), q = rows.find((x) => x.id === id);
          switch (o?.t) {
            case "make": {
              const village = text(o.village, 200), pid = text(o.pid, 40);
              if (!/^[\w-]{6,60}$/.test(id) || !village || !/^[\w-]{3,40}$/.test(pid) || q) break;
              if (rows.some((x) => x.village === village && LIVE.includes(x.state)) || rows.length > 3000) break;
              rows.push({ id, village, name: text(o.name, 80), coach: text(o.coach, 20), count: count(o.count), amount: money(o.amount), pid, who: text(o.who, 20), state: "ask", start: "", days: 0, at: "", say: "", here: false });
              if (!(await tx`select 1 from ssam.quest_links where account_id=${who} and pid=${pid}`).length) await tx`insert into ssam.quest_links(id,account_id,pid,who,code) values(${"l-" + randomBytes(9).toString("hex")},${who},${pid},${text(o.who, 20)},${invite()})`;
              break;
            }
            // 아직 승인받지 않은 미션의 조건은 학생이 고칠 수 있다
            case "edit": if (q?.state === "ask") rows = rows.map((x) => x === q ? { ...x, count: count(o.count), amount: money(o.amount), coach: text(o.coach, 20) || x.coach, say: "" } : x); break;
            case "drop": if (q && ["ask", "run"].includes(q.state)) rows = rows.filter((x) => x !== q); break;
            // 후원자의 폰이 이어져 있지 않을 때만, 후원자가 학생의 폰에서 확인한다
            case "here": if (q?.state === "ask" && await alone(q.pid)) rows = approve(rows, id, now, { here: true }); break;
            case "pay": if (q?.state === "won" && await alone(q.pid)) rows = rows.map((x) => x === q ? { ...x, state: "paid", here: true } : x); break;
            case "got": if (q?.state === "paid") rows = rows.map((x) => x === q ? { ...x, state: "got" } : x); break;
            case "name": rows = rows.map((x) => x.village === text(o.village, 200) ? { ...x, name: text(o.name, 80) } : x); break;
          }
        }
        rows = tick(rows, await days(tx, who), now);
        await save(tx, who, old, rows);
        return view(tx, who);
      });
    }
    // 후원자: 승인하거나, 조건을 바꿔 승인하거나, 다음에 하자고 답하거나, 보냈다고 적으면서 다음 미션을 승인한다
    case "POST /v1/quest/answer": {
      const b = await body(), link = text(b.link, 40), id = text(b.id, 60);
      return sql.begin(async (tx) => {
        const l = (await tx`select * from ssam.quest_links where id=${link} and supporter=${who}`)[0];
        if (!l) throw new Stop(404, "함께하는 학생이 아니에요");
        await tx`select 1 from ssam.accounts where id=${l.account_id} for update`;
        const old = await load(tx, l.account_id), now = today(); let rows = old.slice();
        const mine = (x?: Quest) => x && x.pid === l.pid ? x : undefined, q = mine(rows.find((x) => x.id === id));
        if (!q) throw new Stop(404, "없는 미션이에요");
        const terms = (x: Quest) => ({ amount: b.amount == null ? x.amount : money(b.amount), count: b.count == null ? x.count : count(b.count), say: text(b.say, 200) });
        if (b.do === "ok" && q.state === "ask") rows = approve(rows, id, now, terms(q));
        else if (b.do === "no" && q.state === "ask") rows = rows.map((x) => x === q ? { ...x, say: text(b.say, 200) || "다음에 하자고 하셨어요" } : x);
        else if (b.do === "pay" && q.state === "won") {
          rows = rows.map((x) => x === q ? { ...x, state: "paid", say: text(b.say, 200) } : x);
          const n = mine(rows.find((x) => x.village === q.village && x.state === "ask"));
          if (b.next && n) rows = approve(rows, n.id, now, { ...terms(n), say: "" });
        } else throw new Stop(409, "미션이 그 사이에 바뀌었어요. 다시 불러와 주세요");
        await save(tx, l.account_id, old, rows);
        return view(tx, who);
      });
    }
    case "POST /v1/quest/join": {
      slow("join:" + who, 20, 10);
      const code = tidyCode((await body()).code);
      return sql.begin(async (tx) => {
        const l = (await tx`select * from ssam.quest_links where code=${code} for update`)[0];
        if (!l) throw new Stop(404, "초대 코드를 다시 확인해 주세요");
        if (l.account_id === who) throw new Stop(409, "학생 본인은 후원자가 될 수 없어요. 부모님 계정으로 로그인해 주세요");
        if ((await tx`select 1 from ssam.quest_links where account_id=${l.account_id} and supporter=${who}`).length) throw new Stop(409, "이미 이 학생을 응원하고 있어요");
        await tx`update ssam.quest_links set supporter=${who},code=null where id=${l.id}`;
        return view(tx, who);
      });
    }
    case "POST /v1/quest/unlink": {
      const b = await body(), pid = text(b.pid, 40), link = text(b.link, 40);
      return sql.begin(async (tx) => {
        const l = (await tx`select * from ssam.quest_links where (id=${link} and supporter=${who}) or (account_id=${who} and pid=${pid}) for update`)[0];
        if (!l) throw new Stop(404, "이어진 폰이 없어요");
        await tx`update ssam.quest_links set supporter=null,code=${invite()} where id=${l.id}`;
        return view(tx, who);
      });
    }
  }
  return null;
}
