// ---- 홈: 무엇을 어떤 모양으로 몇 번째에 보일지, 누르면 어떤 스킬로 이어질지, 그 스킬이 공유되어 있는지를 DB가 정한다. ----
// 앱은 GET /ssai/home 으로 받아 그대로 그린다. 첫 내용은 앱에 예비로 든 것과 같은 home.json 이고, 표가 비어 있을 때만 넣는다.
const SEED: any = JSON.parse(@@HOME);
const ssaiHome = (() => {
  let kept: { until: number; page: any } | null = null;
  const parse = (v: any) => (typeof v === "string" ? JSON.parse(v) : v);
  async function tables(db: any) {
    await db`create table if not exists ssai_apps (id text primary key, name text not null, package text not null default '')`;
    // shared: none 아직 없음, shared 공유됨(file 을 내려준다), stopped 문제가 있어 멈춤
    await db`create table if not exists ssai_skills (id text primary key, place int not null default 0, category text not null, app text not null references ssai_apps(id), title text not null, goal text not null, answer boolean not null default true, shared text not null default 'none' check (shared in ('none', 'shared', 'stopped')), file text not null default '', edited timestamptz not null default now())`;
    await db`create table if not exists ssai_home (id text primary key, place int not null, kind text not null, shown boolean not null default true, starts date, ends date, body jsonb not null, edited timestamptz not null default now())`;
    // 채용 화면의 추천 크루: 업종마다 [이름, 하는 일, 찾는 말]
    await db`create table if not exists ssai_sectors (id serial primary key, place int not null, name text not null, photo text not null, kind text not null, shown boolean not null default true, crews jsonb not null)`;
    await db.begin(async (t: any) => {
      await t`lock table ssai_sectors in exclusive mode`;
      if (!Number((await t`select count(*) as n from ssai_sectors`)[0].n)) for (const [i, [name, photo, kind, crews]] of SECTORS.entries()) await t`insert into ssai_sectors (place, name, photo, kind, crews) values (${(i + 1) * 10}, ${name}, ${photo}, ${kind}, ${JSON.stringify(crews)}::text::jsonb)`;
    });
    await db.begin(async (t: any) => {
      await t`lock table ssai_home in exclusive mode`;
      if (Number((await t`select count(*) as n from ssai_home`)[0].n)) return;
      for (const a of SEED.apps) await t`insert into ssai_apps (id, name, package) values (${a.id}, ${a.name}, ${a.package}) on conflict (id) do nothing`;
      for (const [i, s] of SEED.skills.entries()) await t`insert into ssai_skills (id, place, category, app, title, goal, answer) values (${s.id}, ${(i + 1) * 10}, ${s.category}, ${s.app}, ${s.title}, ${s.goal}, ${s.answer}) on conflict (id) do nothing`;
      for (const [i, s] of SEED.sections.entries()) { const { id, kind, ...body } = s; await t`insert into ssai_home (id, place, kind, body) values (${id}, ${(i + 1) * 10}, ${kind}, ${JSON.stringify(body)}::text::jsonb)`; }
    });
  }
  async function make(db: any) {
    if (kept && kept.until > Date.now()) return kept.page;
    const apps = await db`select id, name, package from ssai_apps order by id`;
    const skills = await db`select id, category, app, title, goal, answer, shared, extract(epoch from edited)::bigint as edited from ssai_skills order by place, id`;
    const rows = await db`select id, kind, body from ssai_home where shown and (starts is null or starts <= (now() at time zone 'Asia/Seoul')::date) and (ends is null or ends >= (now() at time zone 'Asia/Seoul')::date) order by place, id`;
    const sectors = await db`select name, photo, kind, crews from ssai_sectors where shown order by place, id`;
    const doc = { apps: apps.map((a: any) => ({ ...a })), skills: skills.map((s: any) => ({ ...s, edited: Number(s.edited) })), sections: rows.map((r: any) => ({ id: r.id, kind: r.kind, ...parse(r.body) })), sectors: sectors.map((s: any) => [s.name, s.photo, s.kind, parse(s.crews)]) };
    const p = page(JSON.stringify(doc), "application/json; charset=utf-8");
    kept = { until: Date.now() + Number(env.SSAI_HOME_KEEP_MS ?? 20_000), page: p };
    return p;
  }
  async function file(db: any, id: string) {
    const r = (await db`select file from ssai_skills where id = ${id} and shared = 'shared' and file <> ''`)[0];
    return r ? new Response(r.file, { headers: { "content-type": "text/markdown; charset=utf-8", "cache-control": "no-cache", "x-content-type-options": "nosniff" } }) : json({ error: "not shared" }, 404);
  }
  return { tables, make, file, fresh: () => { kept = null; } };
})();

