// 마을 장부: 마을, 몬, 땅, 하트를 서버에 적고, 친구와 함께하는 마을의 저장본과 차례를 맡는다.
// 앱은 일어난 일(events)을 보내고 서버가 센 장부를 돌려받는다. 폰이 보낸 채점 결과는 그대로 믿되, 개수와 겹침은 서버가 지킨다
import { randomBytes } from "node:crypto";
import { sql, Stop, bad, js, text, slow, today } from "./kit";

// FREE: 배터리 팩 하나로 할 수 있는 질문 수. hearts는 여분의 배터리 팩, free는 쓰는 중인 팩에 남은 질문이다. PACK: 팩 하나를 바꾸는 세금
export const FREE = 50, GIFT = 1, PACK = 200, SPECIES = 24, SETS = 40, KINDS = SPECIES * SETS, FRIENDS = 5;
const DAY_TAX = 10000, DAY_MONS = 300, LEASE = 45;
export const TOWN = `
create table if not exists ssam.towns(account_id uuid primary key references ssam.accounts on delete cascade, free int not null default ${FREE}, at timestamptz not null default now());
create table if not exists ssam.shares(id text primary key, code text not null unique, owner uuid references ssam.accounts on delete set null, name text not null, course jsonb not null, turn int not null default 0, rev int not null default 0, save text, saved_at timestamptz, run_device text, run_account uuid, run_until timestamptz, created_at timestamptz not null default now());
create table if not exists ssam.town_villages(account_id uuid not null references ssam.accounts on delete cascade, id text not null, name text not null default '', day date not null default now(), share text references ssam.shares on delete set null, primary key(account_id,id));
create index if not exists town_villages_share on ssam.town_villages(share) where share is not null;
create table if not exists ssam.town_mons(account_id uuid not null references ssam.accounts on delete cascade, id text not null, village text not null, key text not null, kind int not null, how text not null default '', lesson text not null default '', book text not null default '', page int not null default 0, at int not null default 0, quote text not null default '', day date not null default now(), seq bigserial, primary key(account_id,id), unique(account_id,key));
create table if not exists ssam.town_lands(account_id uuid not null references ssam.accounts on delete cascade, lesson text not null, village text not null, at timestamptz not null default now(), primary key(account_id,lesson));
create table if not exists ssam.town_hearts(account_id uuid not null references ssam.accounts on delete cascade, id text not null, n int not null, why text not null default '', at timestamptz not null default now(), seq bigserial, primary key(account_id,id));
create table if not exists ssam.town_coins(account_id uuid not null references ssam.accounts on delete cascade, id text not null, n int not null, why text not null default '', at timestamptz not null default now(), seq bigserial, primary key(account_id,id));
create table if not exists ssam.town_marks(account_id uuid not null references ssam.accounts on delete cascade, key text not null, solved boolean not null, data jsonb, at timestamptz not null default now(), primary key(account_id,key));
create table if not exists ssam.town_seen(account_id uuid not null references ssam.accounts on delete cascade, id text not null, at timestamptz not null default now(), primary key(account_id,id));
create table if not exists ssam.share_members(share_id text not null references ssam.shares on delete cascade, account_id uuid not null references ssam.accounts on delete cascade, village text not null, seat bigserial, seen_at timestamptz, today jsonb, primary key(share_id,account_id));
create table if not exists ssam.town_worlds(account_id uuid primary key references ssam.accounts on delete cascade, rev int not null default 0, save text not null, at timestamptz not null default now());
alter table ssam.town_mons add column if not exists trait int not null default -1;
alter table ssam.shares add column if not exists circle text not null default '';
create index if not exists shares_circle on ssam.shares(circle) where circle<>'';
create table if not exists ssam.share_taxes(share_id text not null references ssam.shares on delete cascade, id text not null, n int not null, day date not null, primary key(share_id,id));
`;
const LETTERS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
export const ring = (s: unknown) => String(s ?? "").normalize("NFC").replace(/\s+/g, "").slice(0, 120);
export const invite = () => [...randomBytes(8)].map((b) => LETTERS[b % LETTERS.length]).join("");
export const tidyCode = (s: unknown) => String(s ?? "").toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 12);
const int = (x: unknown, lo: number, hi: number) => Math.max(lo, Math.min(hi, Math.trunc(Number(x)) || 0));
type Tx = any;

const hearts = async (tx: Tx, id: string) => Number((await tx`select coalesce(sum(n),0) n from ssam.town_hearts where account_id=${id}`)[0].n);
const coins = async (tx: Tx, id: string) => Number((await tx`select coalesce(sum(n),0) n from ssam.town_coins where account_id=${id}`)[0].n);
const coin = (tx: Tx, who: string, id: string, n: number, why: string) => tx`insert into ssam.town_coins(account_id,id,n,why) values(${who},${id},${n},${why}) on conflict do nothing`;
const heart = (tx: Tx, who: string, id: string, n: number, why: string) => tx`insert into ssam.town_hearts(account_id,id,n,why) values(${who},${id},${n},${why}) on conflict do nothing`;
/** 같은 세계에 같은 번호의 몬이 둘 있으면 안 된다. 같은 종류의 다음 벌을 준다 */
async function fit(tx: Tx, who: string, share: string | null, want: number, except = "") {
  const rows = await tx`select kind from ssam.town_mons where account_id=${who} and id<>${except}
    union select m.kind from ssam.town_mons m join ssam.town_villages v on v.account_id=m.account_id and v.id=m.village where v.share=${share} and not (m.account_id=${who} and m.id=${except})`;
  const used = new Set(rows.map((r: any) => r.kind));
  for (let i = 0; i < SETS; i++) { const k = (want % SPECIES) + ((Math.floor(want / SPECIES) + i) % SETS) * SPECIES; if (!used.has(k)) return k; }
  for (let k = 0; k < KINDS; k++) if (!used.has(k)) return k;
  return -1;
}

async function event(tx: Tx, who: string, device: string, e: any) {
  const id = text(e?.id, 200), village = text(e?.village, 200);
  switch (e?.t) {
    case "village": {
      if (!id) return;
      const n = Number((await tx`select count(*) n from ssam.town_villages where account_id=${who}`)[0].n);
      if (n < 200) await tx`insert into ssam.town_villages(account_id,id,name,day) values(${who},${id},${text(e.name, 80)},${today()}::date) on conflict(account_id,id) do update set name=excluded.name`;
      return heart(tx, who, "gift", GIFT, "처음 받은 배터리 팩");
    }
    case "mon": {
      const key = text(e.key, 300) || id, lesson = text(e.lesson, 100);
      const v = (await tx`select share from ssam.town_villages where account_id=${who} and id=${village}`)[0];
      if (!id || !v) return;
      // 문제 하나에 몬 하나, 첫 몬은 마을마다 하나. 수에는 한도가 없고, 하루에 지나치게 많이 오는 것만 막는다
      if (!lesson && key !== "first|" + village || (await tx`select 1 from ssam.town_mons where account_id=${who} and key=${key}`).length) return;
      if (Number((await tx`select count(*) n from ssam.town_mons where account_id=${who} and day=${today()}::date`)[0].n) >= DAY_MONS) return;
      const kind = await fit(tx, who, v.share, int(e.kind, 0, KINDS - 1));
      if (kind >= 0) await tx`insert into ssam.town_mons(account_id,id,village,key,kind,trait,how,lesson,book,page,at,quote,day) values(${who},${id},${village},${key},${kind},${int(e.trait ?? -1, -1, 3)},${text(e.how, 20)},${lesson},${text(e.book, 100)},${int(e.page, -1, 1e5)},${int(e.at, 0, 1e5)},${text(e.quote, 200)},${today()}::date) on conflict do nothing`;
      return;
    }
    case "land": {
      if (!id || Number((await tx`select count(*) n from ssam.town_lands where account_id=${who} and at>now()-interval '1 day'`)[0].n) >= 20) return;
      return tx`insert into ssam.town_lands(account_id,lesson,village) select ${who}::uuid,${id},v.id from ssam.town_villages v where v.account_id=${who} and v.id=${village} on conflict do nothing`;
    }
    // 세금을 배터리 팩으로 바꾸기, 몬에게 세금 빌려주기
    case "swap": if (id && await coins(tx, who) >= PACK && (await tx`insert into ssam.town_coins(account_id,id,n,why) values(${who},${"swap|" + id},${-PACK},'배터리 팩으로 바꾸기') on conflict do nothing returning id`).length) await heart(tx, who, "swap|" + id, 1, "세금으로 바꾼 팩"); return;
    case "spend": { const n = int(e.n, 0, 1000); if (id && n && await coins(tx, who) >= n) await coin(tx, who, "spend|" + id, -n, text(e.name, 80)); return; }
    // 마을 화면이 꺼져 있어도 몬들이 하던 일을 하며 내는 세금. 몬이 많을수록 많고, 하루치까지만 쌓인다
    case "drip": {
      const top = (6 + 2 * Number((await tx`select count(*) n from ssam.town_mons where account_id=${who}`)[0].n)) * 25;
      const day = Number((await tx`select coalesce(sum(n),0) n from ssam.town_coins where account_id=${who} and id like 'drip|%' and at>now()-interval '1 day'`)[0].n), n = Math.min(int(e.n, 0, 1e5), top - day);
      if (id && n > 0) await coin(tx, who, "drip|" + id, n, "몬들이 낸 세금");
      return;
    }
    case "free": if (!(await tx`update ssam.towns set free=free-1 where account_id=${who} and free>0 returning free`).length && await hearts(tx, who) > 0) { await heart(tx, who, "pack|" + text(e.eid, 60), -1, "새 배터리 팩 쓰기"); await tx`update ssam.towns set free=${FREE - 1} where account_id=${who}`; } return;
    case "pass": return id && tx`insert into ssam.town_marks(account_id,key,solved) values(${who},${id},true) on conflict(account_id,key) do update set solved=true,data=null,at=now()`;
    case "fail": return id && tx`insert into ssam.town_marks(account_id,key,solved,data) values(${who},${id},false,${js({ village, book: text(e.book, 100), page: int(e.page, 0, 1e5), at: int(e.at, 0, 1e5), quote: text(e.quote, 200), day: today() })}::text::jsonb) on conflict do nothing`;
    case "tax": {
      const n = int(e.n, 0, DAY_TAX);
      if (!id || !n) return;
      const s = (await tx`select id,name,turn from ssam.shares where id=${village} and run_account=${who} and run_device=${device} for update`)[0];
      if (s) {
        // 함께하는 마을: 똑같이 나누고, 남는 것은 다음 차례 학생부터
        const day = Number((await tx`select coalesce(sum(n),0) n from ssam.share_taxes where share_id=${s.id} and day=${today()}::date`)[0].n), give = Math.min(n, DAY_TAX - day);
        if (give < 1 || !(await tx`insert into ssam.share_taxes values(${s.id},${id},${give},${today()}::date) on conflict do nothing returning n`).length) return;
        const m = await tx`select account_id from ssam.share_members where share_id=${s.id} order by seat`, each = new Map<string, number>();
        for (let i = 0; i < give; i++) { const a = m[(s.turn + i) % m.length].account_id; each.set(a, (each.get(a) ?? 0) + 1); }
        for (const [a, k] of each) await coin(tx, a, `tax|${s.id}|${id}`, k, s.name + " 세금 나누기");
        await tx`update ssam.shares set turn=${(s.turn + give) % m.length} where id=${s.id}`;
        return;
      }
      const v = (await tx`select name from ssam.town_villages where account_id=${who} and id=${village} and share is null`)[0];
      if (!v) return;
      const day = Number((await tx`select coalesce(sum(n),0) n from ssam.town_coins where account_id=${who} and id like 'tax|%' and at>now()-interval '1 day'`)[0].n);
      if (day < DAY_TAX) await coin(tx, who, "tax|" + id, Math.min(n, DAY_TAX - day), (v.name || "마을") + " 세금");
      return;
    }
  }
}

async function shares(q: Tx, who: string) {
  const out = [];
  for (const s of await q`select s.id,s.code,s.name,s.course,s.owner,s.rev,s.run_account,s.run_until>now() live,m.village from ssam.shares s join ssam.share_members m on m.share_id=s.id where m.account_id=${who} order by m.seat`) {
    const ms = await q`select m.account_id,m.village,m.seat::int seat,m.today,m.seen_at>now()-interval '40 seconds' here,a.name from ssam.share_members m join ssam.accounts a on a.id=m.account_id where m.share_id=${s.id} order by m.seat`;
    const seat = new Map(ms.map((m: any) => [m.account_id, m.seat]));
    const mons = await q`select m.account_id,m.id,m.kind,m.trait,m.quote,m.how,m.key,m.book,m.page from ssam.town_mons m join ssam.town_villages v on v.account_id=m.account_id and v.id=m.village where v.share=${s.id} order by m.seq`;
    const lands = await q`select l.account_id,l.lesson from ssam.town_lands l join ssam.town_villages v on v.account_id=l.account_id and v.id=l.village where v.share=${s.id} order by l.at`;
    out.push({ id: s.id, code: s.code, name: s.name, course: s.course, village: s.village, rev: s.rev, owner: s.owner === who, runner: s.live ? seat.get(s.run_account) ?? 0 : 0,
      members: ms.map((m: any) => ({ seat: m.seat, name: m.name, me: m.account_id === who, here: !!m.here, today: m.today?.date === today() ? m.today : null, mons: mons.filter((x: any) => x.account_id === m.account_id).length })),
      // 친구의 몬은 종류만 보인다. 무슨 문제를 풀었는지는 본인에게만 보낸다
      mons: mons.map((m: any) => ({ id: m.id, kind: m.kind, trait: m.trait, who: seat.get(m.account_id), mine: m.account_id === who, open: m.account_id === who && m.page >= 0 && !!m.book })),
      lands: lands.map((l: any) => `${seat.get(l.account_id)}|${l.lesson}`) });
  }
  return out;
}
async function state(q: Tx, who: string) {
  const [t, villages, mons, lands, rows, coin_, marks, n] = [
    (await q`select free from ssam.towns where account_id=${who}`)[0],
    await q`select id,name,day::text,coalesce(share,'') share from ssam.town_villages where account_id=${who} order by day,id`,
    await q`select id,kind,trait,village,key,how,lesson,book,page,at,quote,day::text from ssam.town_mons where account_id=${who} order by seq`,
    await q`select lesson id,village from ssam.town_lands where account_id=${who} order by at`,
    await q`select id,n,why,floor(extract(epoch from at)*1000)::float8 "time" from ssam.town_hearts where account_id=${who} order by seq desc limit 100`,
    await coins(q, who),
    await q`select key,solved,data from ssam.town_marks where account_id=${who} order by at desc limit 4000`,
    await hearts(q, who)];
  return { town: { villages, mons, lands, hearts: n, rows, coins: coin_, free: t?.free ?? FREE, solved: marks.filter((m: any) => m.solved).map((m: any) => m.key), missed: marks.filter((m: any) => !m.solved).slice(0, 200).map((m: any) => ({ key: m.key, ...m.data })), gift: villages.length > 0 }, shares: await shares(q, who) };
}
const member = async (q: Tx, share: string, who: string) => { const s = (await q`select s.*,m.village,m.seat from ssam.shares s join ssam.share_members m on m.share_id=s.id where s.id=${share} and m.account_id=${who} for update of s`)[0]; if (!s) throw new Stop(404, "함께하는 마을이 아니에요"); return s; };
/** 나가면 그 학생의 몬은 혼자 하는 마을로 돌아가고, 아무도 없으면 마을을 닫는다 */
async function part(tx: Tx, share: string, who: string) {
  await tx`delete from ssam.share_members where share_id=${share} and account_id=${who}`;
  await tx`update ssam.town_villages set share=null where share=${share} and account_id=${who}`;
  const next = (await tx`select account_id from ssam.share_members where share_id=${share} order by seat limit 1`)[0];
  if (!next) await tx`delete from ssam.shares where id=${share}`;
  else await tx`update ssam.shares set turn=0,owner=case when owner=${who} or owner is null then ${next.account_id}::uuid else owner end,run_until=case when run_account=${who} then null else run_until end where id=${share}`;
}
/** 탈퇴한 학생만 남은 마을을 치우고, 주인이 사라진 마을은 다음 학생에게 넘긴다 */
export async function tidyTowns() {
  await sql`delete from ssam.shares s where not exists(select 1 from ssam.share_members m where m.share_id=s.id)`;
  await sql`update ssam.shares s set owner=(select account_id from ssam.share_members m where m.share_id=s.id order by seat limit 1) where owner is null`;
  await sql`delete from ssam.town_seen where at<now()-interval '60 days'`;
}

export async function town(at: string, who: string, device: string, body: () => Promise<any>, q: URLSearchParams): Promise<object | null> {
  switch (at) {
    // 일어난 일을 차례로 적고 장부 전체를 돌려준다. 같은 일을 두 번 보내도 한 번만 적힌다
    case "POST /v1/town": {
      slow("town:" + who, 600, 10);
      const b = await body(), list = Array.isArray(b.events) ? b.events.slice(0, 3000) : [];
      return sql.begin(async (tx) => {
        await tx`select 1 from ssam.accounts where id=${who} for update`;
        const fresh = (await tx`insert into ssam.towns(account_id) values(${who}) on conflict do nothing returning account_id`).length > 0;
        if (fresh && b.seed) {
          // 로그인하기 전에 이 폰에서 모은 하트를 처음 한 번만 옮긴다
          await heart(tx, who, "gift", int(b.seed.hearts, 0, 300), "이 폰에서 모은 팩");
          await tx`update ssam.towns set free=${int(b.seed.free, 0, FREE)} where account_id=${who}`;
          if (int(b.seed.coins, 0, 100000)) await coin(tx, who, "gift", int(b.seed.coins, 0, 100000), "이 폰에서 모은 세금");
        }
        for (const e of list) {
          const eid = text(e?.eid, 60);
          if (!eid) throw bad("일 번호가 없어요");
          if ((await tx`insert into ssam.town_seen(account_id,id) values(${who},${eid}) on conflict do nothing returning id`).length) await event(tx, who, device, e);
        }
        if (Array.isArray(b.today)) for (const t of b.today.slice(0, 50)) await tx`update ssam.share_members set today=${js({ date: today(), progress: int(t.progress, 0, 999), quantity: int(t.quantity, 0, 999), done: !!t.done })}::text::jsonb where account_id=${who} and village=${text(t.village, 200)}`;
        return state(tx, who);
      });
    }
    // 혼자 하는 마을의 모습: 앱을 지우거나 폰을 바꿔도 이어 간다. 두 폰이 겹치면 먼저 올린 쪽이 남고, 늦은 쪽은 새로 받는다
    case "GET /v1/town/world": {
      const w = (await sql`select rev,save from ssam.town_worlds where account_id=${who}`)[0], have = Number(q.get("have")) || 0;
      return { rev: w?.rev ?? 0, save: w && w.rev > have ? w.save : "" };
    }
    case "POST /v1/town/world": {
      slow("world:" + who, 60, 10);
      const b = await body(), save = String(b.save ?? ""), rev = Math.max(0, Number(b.rev) || 0);
      if (save.length < 20 || save.length > 4_000_000 || !/^[A-Za-z0-9+/=]+$/.test(save)) throw bad("저장본이 이상해요");
      const r = rev ? await sql`update ssam.town_worlds set save=${save},rev=rev+1,at=now() where account_id=${who} and rev=${rev} returning rev`
        : await sql`insert into ssam.town_worlds(account_id,rev,save) values(${who},1,${save}) on conflict do nothing returning rev`;
      if (!r.length) throw new Stop(409, "다른 폰에서 마을이 더 나아갔어요");
      return { rev: r[0].rev };
    }
    case "POST /v1/share": {
      slow("share:" + who, 20, 60);
      const b = await body(), village = text(b.village, 200), course = b.course;
      if (!course?.course?.id || course.course.id !== village || js(course).length > 20000) throw bad("수업을 찾지 못했어요");
      return sql.begin(async (tx) => {
        await tx`select 1 from ssam.accounts where id=${who} for update`;
        const v = (await tx`select name,share from ssam.town_villages where account_id=${who} and id=${village}`)[0];
        if (!v) throw new Stop(409, "마을을 아직 서버에 적지 못했어요. 잠시 후 다시 해 주세요");
        if (v.share) throw new Stop(409, "이미 함께하는 마을이에요");
        const id = "s-" + randomBytes(9).toString("hex");
        await tx`insert into ssam.shares(id,code,owner,name,course,circle,run_device,run_account,run_until) values(${id},${invite()},${who},${v.name || text(course.course.name, 80)},${js(course)}::text::jsonb,${ring(b.circle)},${device},${who},now()+make_interval(secs=>${LEASE * 2}))`;
        await tx`insert into ssam.share_members(share_id,account_id,village,seen_at) values(${id},${who},${village},now())`;
        await tx`update ssam.town_villages set share=${id} where account_id=${who} and id=${village}`;
        return { id, ...await state(tx, who) };
      });
    }
    // 우리 반에 있는 마을. 이름과 사람 수만 보여 주고, 들어가려면 친구에게 초대 코드를 받아야 한다
    case "GET /v1/share/circle": {
      slow("circle:" + who, 60, 10);
      const key = ring(q.get("key"));
      return { villages: key ? (await sql`select s.name,count(m.account_id)::int n from ssam.shares s join ssam.share_members m on m.share_id=s.id where s.circle=${key} group by s.id,s.name order by max(s.created_at) desc limit 30`).map((r: any) => ({ name: r.name, n: r.n, full: r.n >= FRIENDS })) : [] };
    }
    case "POST /v1/share/join": {
      slow("join:" + who, 20, 10);
      const code = tidyCode((await body()).code);
      return sql.begin(async (tx) => {
        await tx`select 1 from ssam.accounts where id=${who} for update`;
        const s = (await tx`select id,name,course from ssam.shares where code=${code} for update`)[0];
        if (!s) throw new Stop(404, "초대 코드를 다시 확인해 주세요");
        const ms = await tx`select account_id from ssam.share_members where share_id=${s.id}`;
        if (ms.some((m: any) => m.account_id === who)) return { id: s.id, course: s.course, ...await state(tx, who) };
        if (ms.length >= FRIENDS) throw new Stop(409, `한 마을은 ${FRIENDS}명까지 함께할 수 있어요`);
        const village = s.course.course.id as string;
        if ((await tx`select 1 from ssam.town_villages where account_id=${who} and id=${village} and share is not null`).length) throw new Stop(409, "같은 수업으로 이미 다른 친구들과 함께하고 있어요");
        await tx`insert into ssam.towns(account_id) values(${who}) on conflict do nothing`;
        await tx`insert into ssam.town_villages(account_id,id,name,share) values(${who},${village},${s.name},${s.id}) on conflict(account_id,id) do update set share=excluded.share`;
        await heart(tx, who, "gift", GIFT, "처음 받은 배터리 팩");
        await tx`insert into ssam.share_members(share_id,account_id,village) values(${s.id},${who},${village})`;
        for (const m of await tx`select id,kind from ssam.town_mons where account_id=${who} and village=${village} order by seq`) { const k = await fit(tx, who, s.id, m.kind, m.id); if (k >= 0 && k !== m.kind) await tx`update ssam.town_mons set kind=${k} where account_id=${who} and id=${m.id}`; }
        return { id: s.id, course: s.course, ...await state(tx, who) };
      });
    }
    case "POST /v1/share/leave": {
      const b = await body(), id = text(b.id, 60), seat = Number(b.seat) || 0;
      return sql.begin(async (tx) => {
        const s = await member(tx, id, who);
        let out = who;
        if (seat && seat !== Number(s.seat)) {
          if (s.owner !== who) throw new Stop(403, "마을을 연 학생만 내보낼 수 있어요");
          const m = (await tx`select account_id from ssam.share_members where share_id=${id} and seat=${seat}`)[0];
          if (!m) throw new Stop(404, "이미 나간 친구예요");
          out = m.account_id;
          // 내보낸 친구가 같은 코드로 다시 들어오지 못하게 한다
          await tx`update ssam.shares set code=${invite()} where id=${id}`;
        }
        await part(tx, id, out);
        return state(tx, who);
      });
    }
    case "POST /v1/share/code": {
      slow("share:" + who, 20, 60);
      const id = text((await body()).id, 60);
      return sql.begin(async (tx) => { const s = await member(tx, id, who); if (s.owner !== who) throw new Stop(403, "마을을 연 학생만 코드를 바꿀 수 있어요"); await tx`update ssam.shares set code=${invite()} where id=${id}`; return state(tx, who); });
    }
    // 10초마다 부른다. can: 이 폰이 마을을 움직일 수 있는지. 한 번에 한 대만 허락하고, 소식이 끊기면 다음 폰이 이어받는다
    case "POST /v1/share/beat": {
      slow("beat:" + who, 400, 10);
      const b = await body(), id = text(b.id, 60), can = !!b.can;
      return sql.begin(async (tx) => {
        const s = await member(tx, id, who);
        await tx`update ssam.share_members set seen_at=now() where share_id=${id} and account_id=${who}`;
        const mine = s.run_device === device && s.run_account === who, open = !s.run_until || new Date(s.run_until).getTime() < Date.now(), run = can && (mine || open);
        if (run) await tx`update ssam.shares set run_device=${device},run_account=${who},run_until=now()+make_interval(secs=>${LEASE}) where id=${id}`;
        else if (mine) await tx`update ssam.shares set run_until=null where id=${id}`;
        const near = Number((await tx`select count(*) n from ssam.share_members where share_id=${id} and account_id<>${who} and seen_at>now()-interval '40 seconds'`)[0].n);
        return { run, near, rev: s.rev, hearts: await hearts(tx, who), coins: await coins(tx, who), share: (await shares(tx, who)).find((x) => x.id === id) };
      });
    }
    case "GET /v1/share/save": {
      const id = text(q.get("id"), 60);
      const s = (await sql`select s.rev,s.save from ssam.shares s join ssam.share_members m on m.share_id=s.id where s.id=${id} and m.account_id=${who}`)[0];
      if (!s) throw new Stop(404, "함께하는 마을이 아니에요");
      return { rev: s.rev, save: s.save ?? "" };
    }
    case "POST /v1/share/save": {
      const b = await body(), id = text(b.id, 60), save = String(b.save ?? "");
      if (save.length < 20 || save.length > 4_000_000 || !/^[A-Za-z0-9+/=]+$/.test(save)) throw bad("저장본이 이상해요");
      return sql.begin(async (tx) => {
        const s = await member(tx, id, who);
        // 다른 폰이 이어받았거나 그 사이에 새 저장본이 생겼으면 받지 않는다
        if (s.run_device !== device || s.run_account !== who || s.rev !== Number(b.rev)) throw new Stop(409, "다른 친구의 폰이 마을을 이어받았어요", { rev: s.rev });
        await tx`update ssam.shares set save=${save},rev=rev+1,saved_at=now(),run_until=case when ${!!b.last} then null else now()+make_interval(secs=>${LEASE}) end where id=${id}`;
        return { rev: s.rev + 1 };
      });
    }
  }
  return null;
}
