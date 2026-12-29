import { createCipheriv, createDecipheriv, createHash, randomBytes, timingSafeEqual } from "node:crypto";
export const { sql } = Bun;
export const env = Bun.env;

export class Stop extends Error { constructor(public status: number, message: string, public more: object = {}) { super(message); } }
export const bad = (m: string) => new Stop(400, m);
export const reply = (x: unknown, status = 200, headers: Record<string, string> = {}) => new Response(JSON.stringify(x), { status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", ...headers } });
export const sha = (s: string) => createHash("sha256").update(s).digest("hex");
export const token = () => randomBytes(32).toString("base64url");
export const same = (a: string, b: string) => timingSafeEqual(Buffer.from(sha(a)), Buffer.from(sha(b)));
export const js = (x: unknown) => JSON.stringify(x ?? null);
export const text = (x: unknown, max: number) => String(x ?? "").trim().slice(0, max);

// 기본 AI 키는 서버 설정값 SSAM_SECRET으로 잠가서 DB에 둔다. DB만 새어 나가면 읽을 수 없다
const lock = () => { if (!env.SSAM_SECRET || env.SSAM_SECRET.length < 24) throw new Stop(503, "서버에 SSAM_SECRET이 설정되지 않았어요"); return createHash("sha256").update(env.SSAM_SECRET).digest(); };
export function seal(s: string) { const iv = randomBytes(12), c = createCipheriv("aes-256-gcm", lock(), iv), d = Buffer.concat([c.update(s, "utf8"), c.final()]); return Buffer.concat([iv, c.getAuthTag(), d]).toString("base64"); }
export function unseal(s: string) { const b = Buffer.from(s, "base64"), d = createDecipheriv("aes-256-gcm", lock(), b.subarray(0, 12)); d.setAuthTag(b.subarray(12, 28)); return d.update(b.subarray(28), undefined, "utf8") + d.final("utf8"); }

// 짧은 시간에 너무 많이 두드리는 것을 막는다 (서버 한 대 기준)
const hits = new Map<string, { n: number; until: number }>();
export function slow(key: string, max: number, minutes: number) {
  const now = Date.now(), h = hits.get(key);
  if (hits.size > 20000) for (const [k, v] of hits) if (v.until < now) hits.delete(k);
  if (!h || h.until < now) { hits.set(key, { n: 1, until: now + minutes * 60000 }); return; }
  if (++h.n > max) throw new Stop(429, "잠시 후 다시 시도해 주세요");
}
export const calm = (key: string) => hits.delete(key);

export async function body(req: Request, max = 200_000): Promise<any> {
  if (Number(req.headers.get("content-length") ?? 0) > max) throw new Stop(413, "보낸 자료가 너무 커요");
  let raw = new Uint8Array(await req.arrayBuffer());
  if (raw.length > max) throw new Stop(413, "보낸 자료가 너무 커요");
  if (raw[0] === 0x1f && raw[1] === 0x8b) { try { raw = new Uint8Array(Bun.gunzipSync(raw)); } catch { throw bad("압축을 풀지 못했어요"); } if (raw.length > max * 8) throw new Stop(413, "보낸 자료가 너무 커요"); }
  try { const o = JSON.parse(new TextDecoder().decode(raw)); if (o && typeof o === "object") return o; } catch {}
  throw bad("형식이 맞지 않아요");
}

export const FLAGS = { signup: "회원가입", store: "쌤 책방", exam: "학교 족보", together: "함께", mission: "용돈미션", makebook: "새 책 만들기" };
const defaults: Record<string, any> = {
  ai: { open: true, default_on: true, model: "gpt-6-luna", daily_limit: 100, providers: { openai: true, claude: true, gemini: true, gemma: true } },
  app: { closed: false, closed_note: "", flags: Object.fromEntries(Object.keys(FLAGS).map((k) => [k, true])) },
};
export async function setting(key: "ai" | "app") {
  const v = (await sql`select value from ssam.settings where key=${key}`)[0]?.value ?? {}, d = defaults[key];
  return key === "ai" ? { ...d, ...v, providers: { ...d.providers, ...v.providers } } : { ...d, ...v, flags: { ...d.flags, ...v.flags } };
}
export const keep = (key: string, value: unknown) => sql`insert into ssam.settings values(${key},${js(value)}::text::jsonb) on conflict(key) do update set value=excluded.value`;
export const passRule = (p: unknown) => { if (typeof p !== "string" || p.length < 8 || p.length > 100) throw bad("비밀번호는 8자 이상이어야 해요"); return p; };
export const loginRule = (s: unknown) => { const v = String(s ?? "").trim().toLowerCase(); if (!/^[a-z0-9][a-z0-9._@+-]{3,59}$/.test(v)) throw bad("아이디는 영문 소문자와 숫자로 4자 이상이어야 해요"); return v; };
export const today = () => new Date(Date.now() + 9 * 3600_000).toISOString().slice(0, 10);
