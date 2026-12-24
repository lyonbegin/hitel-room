// 학교 족보: PC나 브라우저에서 버킷으로 바로 올린 시험지 PDF와 그 분류. 파일이 버킷에 있는 것(done)만 앱과 목록에 나온다
import { sql, js, Stop, bad, text, slow, setting } from "./kit";
import { signed, head, erase, bucketOn } from "./bucket";
import { page as first, Broken } from "./covers";

const MAX = 300 * 1024 ** 2;
const list = (x: unknown) => sql.array((Array.isArray(x) ? x : []).map(String).filter((v) => /^[\w-]{1,40}$/.test(v)).slice(0, 500), "TEXT");
const like = (s: unknown) => "%" + String(s ?? "").trim().slice(0, 80).replace(/[\\%_]/g, "\\$&") + "%";
/** 같은 뜻으로 적힌 값을 하나로 맞춘다: 2학년→2, 1학기→1, 고등학교→고등, 중간고사→중간 */
export function clean(b: any) {
  const level = text(b.level, 20), y = Number(String(b.year ?? "").match(/(19|20)\d\d/)?.[0] ?? 0), q = Math.floor(Number(b.questions) || 0);
  return {
    title: text(b.title, 200), school: text(b.school, 60).replace(/\s+/g, " "), region: text(b.region, 40),
    level: /^초/.test(level) ? "초등" : /^중/.test(level) ? "중등" : /^고/.test(level) ? "고등" : level,
    grade: text(b.grade, 20).replace(/^[초중고]?\s*(\d)\s*(학년)?$/, "$1"), term: text(b.term, 20).replace(/^(\d)\s*학기$/, "$1"),
    kind: text(b.kind, 30).replace(/^(중간|기말)\s*고사$/, "$1"), subject: text(b.subject, 40), year: y || null, questions: q > 0 && q < 1000 ? q : null,
  };
}
/** 파일 이름에서 알 수 있는 만큼 채운다. 예) 등촌고 2025 2학년 1학기 중간 수학.pdf */
export function guess(name: string) {
  const s = name.normalize("NFC").replace(/\.pdf$/i, "").replace(/[_\-]+/g, " "), school = s.match(/[가-힣A-Za-z0-9]{1,20}?(?:고등학교|중학교|초등학교|여고|여중|고|중|초)(?=\s|\d|$)/)?.[0] ?? "";
  return clean({ title: s.replace(/\s+/g, " ").trim(), school, level: /고등학교$|고$/.test(school) ? "고등" : /중학교$|중$/.test(school) ? "중등" : /초등학교$|초$/.test(school) ? "초등" : "", year: s.match(/(?:19|20)\d\d/)?.[0], grade: s.match(/([1-6])\s*학년/)?.[1], term: s.match(/([12])\s*학기/)?.[1], kind: s.match(/중간|기말|모의|수행/)?.[0], subject: s.match(/수학|영어|국어|과학|사회|역사|한국사|물리|화학|생명과학|지구과학|도덕|기술가정|정보|한문|미적분|기하|확률과 통계|문학|독서/)?.[0] });
}
const FULL = ["school", "level", "grade", "subject", "year"] as const;
const whole = (r: any) => FULL.every((k) => r[k]);
const COLS = "no,title,school,region,level,grade,term,kind,subject,year,questions";

/** 올릴 곳을 정한다. 분류가 함께 오면(PC의 DB) 그것을, 아니면 이름에서 짐작한 것을 적어 둔다 */
export async function plan(asks: any[], source: "web" | "bulk") {
  if (!bucketOn()) throw new Stop(503, "버킷이 아직 서버에 연결되지 않았어요");
  if (!Array.isArray(asks) || !asks.length || asks.length > 100) throw bad("한 번에 100개까지 물어볼 수 있어요");
  const items: any[] = asks.map((a) => { const name = String(a.name ?? "").normalize("NFC").replace(/^.*[\/\\]/, "").replace(/[\u0000-\u001f]/g, "").slice(0, 300); return { a, name, size: Math.floor(Number(a.size)), no: text(a.no, 40) || (name.match(/^(\d{5,12})\.pdf$/i)?.[1] ?? "") }; });
  const have = new Map<string, any>((await sql`select no,status,file_name,file_size::float8 size from ssam.exams where no=any(${list(items.map((i) => i.no))})`).map((r: any) => [r.no, r]));
  const out: any[] = [], add: any[] = [];
  for (const i of items) {
    if (!/\.pdf$/i.test(i.name)) { out.push({ state: "no", note: "시험지는 PDF만 올릴 수 있어요" }); continue; }
    if (!(i.size > 0) || i.size > MAX) { out.push({ state: "no", note: i.size > MAX ? "300MB보다 큰 파일은 올릴 수 없어요" : "빈 파일이에요" }); continue; }
    if (i.no && !/^[\w-]{1,40}$/.test(i.no)) { out.push({ state: "no", note: "시험지 번호를 알 수 없어요" }); continue; }
    if (!i.no) {
      const same = (await sql`select no,status from ssam.exams where file_name=${i.name} and file_size=${i.size} order by at desc limit 1`)[0];
      if (same && same.status !== "sending") { out.push({ state: "have", note: same.status === "wait" ? "이미 올라가서 확인을 기다리고 있어요" : "이미 올라온 시험지예요", doc: same.no }); continue; }
      i.no = same?.no ?? "W" + String((await sql`select nextval('ssam.exam_seq') n`)[0].n).padStart(6, "0");
    } else {
      const old = have.get(i.no);
      if (old && old.status !== "sending") { out.push(old.size === i.size ? { state: "have", note: "이미 올라온 시험지예요", doc: i.no } : { state: "no", note: `${i.no}번은 다른 내용으로 이미 올라와 있어요. 바꾸려면 먼저 목록에서 지워 주세요`, clash: true }); continue; }
    }
    const v = source === "bulk" ? clean(i.a) : guess(i.name);
    if (!add.some((x) => x.no === i.no)) add.push({ no: i.no, ...v, name: i.name, size: i.size, source });
    out.push({ state: "put", id: i.no, doc: i.no, url: signed("PUT", `zocbo/${i.no}.pdf`, 6 * 3600) });
  }
  if (add.length) await sql.unsafe(`insert into ssam.exams(${COLS},file_name,file_size,source) select v->>'no',v->>'title',v->>'school',v->>'region',v->>'level',v->>'grade',v->>'term',v->>'kind',v->>'subject',(v->>'year')::int,(v->>'questions')::int,v->>'name',(v->>'size')::bigint,v->>'source' from json_array_elements($1::text::json) v
    on conflict(no) do update set (title,school,region,level,grade,term,kind,subject,year,questions,file_name,file_size,source,at)=(excluded.title,excluded.school,excluded.region,excluded.level,excluded.grade,excluded.term,excluded.kind,excluded.subject,excluded.year,excluded.questions,excluded.file_name,excluded.file_size,excluded.source,now()) where ssam.exams.status='sending'`, [js(add)]);
  return out;
}
/** 버킷에 끝까지 올라왔는지 본다. PC의 DB에서 온 것은 바로 넣고, 손으로 올린 것은 분류를 확인받는다 */
export async function arrived(no: string) {
  const r = (await sql`select no,status,file_size::float8 size,source from ssam.exams where no=${no}`)[0];
  if (!r) throw new Stop(404, "없는 시험지예요");
  if (r.status !== "sending") return { status: r.status, note: "" };
  const h = await head(`zocbo/${no}.pdf`);
  if (!h || h.size !== r.size) throw new Stop(409, "파일이 끝까지 올라오지 않았어요. 다시 올려 주세요");
  const status = r.source === "bulk" ? "done" : "wait";
  await sql`update ssam.exams set status=${status},file_tag=${h.tag},at=now() where no=${no} and status='sending'`;
  return { status, note: status === "wait" ? "학교와 과목을 확인해 주세요" : "" };
}
export async function arrivedAll(nos: unknown) {
  const ids: string[] = (Array.isArray(nos) ? nos : []).map(String).slice(0, 100), bad: string[] = [];
  for (let i = 0; i < ids.length; i += 10) await Promise.all(ids.slice(i, i + 10).map((n) => arrived(n).catch(() => bad.push(n))));
  return { n: ids.length - bad.length, bad };
}
export async function edit(no: string, b: any) {
  const v = clean(b); if (!whole(v)) throw bad("학교, 학교 종류, 학년, 과목, 연도를 모두 적어 주세요");
  const r = await sql`update ssam.exams set title=${v.title || [v.school, v.year, v.subject].join(" ")},school=${v.school},region=${v.region},level=${v.level},grade=${v.grade},term=${v.term},kind=${v.kind},subject=${v.subject},year=${v.year},questions=${v.questions},visible=${b.visible !== false},status='done' where no=${no} and status in ('wait','done') returning no`;
  if (!r.length) throw new Stop(404, "없는 시험지예요");
}
/** 목록에서 지우고 버킷의 파일도 지운다 */
export async function drop(nos: unknown) {
  const rows = await sql`select no,cover from ssam.exams where no=any(${list(nos)})`;
  for (let i = 0; i < rows.length; i += 10) await Promise.all(rows.slice(i, i + 10).map(async (r: any) => { await erase(`zocbo/${r.no}.pdf`); if (r.cover.startsWith("covers/")) await erase(r.cover); await sql`delete from ssam.exams where no=${r.no}`; }));
  return rows.length;
}
export async function show(nos: unknown, on: boolean) { return (await sql`update ssam.exams set visible=${on} where no=any(${list(nos)}) and status='done' returning no`).length; }
/** 이틀 넘게 올리다 만 것을 치운다 */
export async function sweepExams() { if (bucketOn()) await drop((await sql`select no from ssam.exams where status='sending' and at<now()-interval '2 days' limit 200`).map((r: any) => r.no)); }

const FACETS = ["region", "level", "grade", "subject", "year"] as const;
/** 관리 화면: 지금 무엇이 얼마나 있는지 */
export async function state() {
  const n = (await sql`select count(*) filter(where status='done')::int n,count(distinct (school,region)) filter(where status='done')::int schools,count(*) filter(where status='done' and not visible)::int hidden,count(*) filter(where status='wait')::int wait,count(*) filter(where status='sending')::int sending,coalesce(sum(file_size) filter(where status<>'sending'),0)::float8 bytes,max(at) filter(where status='done') as at from ssam.exams`)[0];
  const facets = Object.fromEntries(await Promise.all(FACETS.map(async (k) => [k, await sql.unsafe(`select coalesce(${k}::text,'') v,count(*)::int n from ssam.exams where status='done' group by 1 order by ${k === "year" ? "1 desc" : k === "grade" ? "1" : "2 desc,1"} limit 200`)])));
  const pc = (await sql`select value from ssam.settings where key='exam_pc'`)[0]?.value ?? null;
  return { ...n, facets, pc, ready: bucketOn() };
}
export const waiting = async () => sql.unsafe(`select ${COLS},file_name,file_size::float8 size from ssam.exams where status='wait' order by at limit 200`);
export async function rows(u: URLSearchParams) {
  const p = Math.max(1, Number(u.get("page")) || 1), q = like(u.get("q")), g = (k: string) => u.get(k) ?? "", v = g("visible");
  const r = await sql`select no,title,school,region,level,grade,term,kind,subject,year,questions,visible,file_name,file_size::float8 size,at,count(*) over()::int total from ssam.exams where status='done' and (school ilike ${q} or title ilike ${q} or no ilike ${q}) and (${g("region")}='' or region=${g("region")}) and (${g("level")}='' or level=${g("level")}) and (${g("grade")}='' or grade=${g("grade")}) and (${g("subject")}='' or subject=${g("subject")}) and (${g("year")}='' or year::text=${g("year")}) and (${v}='' or visible=(${v}='yes')) order by school,region,year desc nulls last,grade,subject,no limit 30 offset ${(p - 1) * 30}`;
  return { rows: r.map((x: any) => ({ ...x, url: bucketOn() ? signed("GET", `zocbo/${x.no}.pdf`, 900) : null })), page: p, total: r[0]?.total ?? 0 };
}
export const fileUrl = (no: string) => signed("GET", `zocbo/${no}.pdf`, 900);

// ---- 앱: 로그인 없이 본다
const now = new Map<string, Promise<string>>(); let running = 0; const line: (() => void)[] = [];
/** 첫 페이지는 처음 볼 때 한 번만 뽑는다 */
async function cover(no: string): Promise<string> {
  while (running >= 3) await new Promise<void>((r) => line.push(r));
  running++;
  try {
    const key = `covers/zocbo-${no}.jpg`;
    try { const up = await fetch(signed("PUT", key, 600), { method: "PUT", body: await first(`zocbo/${no}.pdf`), signal: AbortSignal.timeout(60000) }); if (!up.ok) throw Error("bucket " + up.status); }
    catch (e) { if (!(e instanceof Broken)) throw e; console.error("exam cover", no, e.message); await sql`update ssam.exams set cover='no' where no=${no}`; return "no"; }
    await sql`update ssam.exams set cover=${key} where no=${no}`; return key;
  } finally { running--; line.shift()?.(); }
}
export async function app(at: string, u: URLSearchParams, ip: string) {
  if (!(await setting("app")).flags.exam) throw new Stop(403, "족보가 잠시 쉬고 있어요");
  if (at === "GET /v1/exams/schools") {
    slow("exams:" + ip, 600, 10);
    const q = like(u.get("q")), lv = text(u.get("level"), 20), rg = text(u.get("region"), 40);
    const [schools, levels, regions, total] = await Promise.all([
      sql`select school,region,level,count(*)::int n from ssam.exams where status='done' and visible and school ilike ${q} and (${lv}='' or level=${lv}) and (${rg}='' or region=${rg}) group by school,region,level order by n desc,school limit 60`,
      sql`select level v from ssam.exams where status='done' and visible and level<>'' group by level order by array_position(array['초등','중등','고등'],level)`, sql`select region v from ssam.exams where status='done' and visible and region<>'' group by region order by region limit 60`,
      sql`select count(*)::int n from ssam.exams where status='done' and visible`]);
    return { schools, levels: levels.map((r: any) => r.v), regions: regions.map((r: any) => r.v), total: total[0].n };
  }
  if (at === "GET /v1/exams") {
    slow("exams:" + ip, 600, 10);
    return { exams: await sql`select no,title,school,region,level,grade,term,kind,subject,year,questions from ssam.exams where status='done' and visible and school=${text(u.get("school"), 60)} and region=${text(u.get("region"), 40)} and level=${text(u.get("level"), 20)} order by year desc nulls last,term desc,kind,no limit 2000` };
  }
  const no = text(u.get("no"), 40), r = (await sql`select no,title,file_size::float8 size,cover from ssam.exams where no=${no} and status='done' and visible`)[0];
  if (!r) throw new Stop(404, "없는 시험지예요");
  if (at === "GET /v1/exams/file") {
    slow("examfile:" + ip, 120, 60);
    if (!await head(`zocbo/${no}.pdf`)) throw new Stop(404, "파일을 찾지 못했어요. 문의해 주세요");
    return { url: signed("GET", `zocbo/${no}.pdf`, 600), name: no + ".pdf", size: r.size };
  }
  if (r.cover === "no") return { none: true };
  if (r.cover) return { url: signed("GET", r.cover, 900) };
  slow("examcover:" + ip, 600, 10);
  let job = now.get(no);
  if (!job) { job = cover(no).finally(() => now.delete(no)); now.set(no, job); job.catch((e) => console.error("exam cover", no, e.message)); }
  const key = await Promise.race([job.catch(() => ""), Bun.sleep(6000).then(() => "")]);
  return key === "no" ? { none: true } : key ? { url: signed("GET", key, 900) } : { wait: true };
}
