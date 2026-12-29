// 쌤 대화: 서버가 AI를 대신 부르고 답만 흘려보낸다. 키는 폰으로 내려가지 않는다. 로그인하지 않은 폰도 쓴다(관리자가 끌 수 있다)
import { sql, env, Stop, bad, text, slow, body, setting, unseal, today } from "./kit";
import { me, device } from "./app";

const EFFORT = ["none", "low", "medium", "high", "xhigh", "max"], ROLE = ["system", "user", "assistant"];
/** 로그인하지 않은 폰 전체가 하루에 쓸 수 있는 횟수. 주소가 새어 나가도 여기서 멈춘다 */
const GUESTS = Number(env.GUEST_DAILY ?? 2000);
function clean(m: any) {
  if (!ROLE.includes(m?.role)) throw bad("대화 형식이 맞지 않아요");
  if (typeof m.content === "string") return { role: m.role, content: m.content };
  if (!Array.isArray(m.content) || m.content.length > 5) throw bad("대화 형식이 맞지 않아요");
  return { role: m.role, content: m.content.map((p: any) => {
    if (p?.type === "text" && typeof p.text === "string") return { type: "text", text: p.text };
    const url = p?.image_url?.url;
    if (p?.type === "image_url" && typeof url === "string" && /^data:image\/(jpeg|png|webp);base64,/.test(url)) return { type: "image_url", image_url: { url } };
    throw bad("대화 형식이 맞지 않아요");
  }) };
}
export async function chat(req: Request, ip: string): Promise<Response> {
  if (req.method !== "POST") throw new Stop(404, "없는 주소예요");
  const ai = await setting("ai");
  // 로그인이 풀린 폰도 열려 있는 동안에는 손님으로 받는다. 멈춘 계정은 그대로 막는다
  const who = await me(req).catch((e) => { if (ai.open && e instanceof Stop && e.status === 401) return null; throw e; });
  if (!ai.open && !ai.default_on) throw new Stop(403, "지금은 기본 AI를 쓸 수 없어요. AI 설정에서 내 키를 넣어 주세요.");
  slow("chat:" + (who?.id ?? ip), 60, 10);
  const b = await body(req, 8_500_000);
  if (!Array.isArray(b.messages) || !b.messages.length || b.messages.length > 80) throw bad("대화 형식이 맞지 않아요");
  const messages = b.messages.map(clean), effort = EFFORT.includes(b.reasoning_effort) ? b.reasoning_effort : "medium";
  const k = (await sql`select sealed from ssam.ai_default_keys where provider='openai'`)[0];
  if (!k) throw new Stop(503, "기본 AI가 아직 준비되지 않았어요.");
  const over = (n: number) => new Stop(429, `오늘 쓸 수 있는 ${n}번을 모두 썼어요. 내일 다시 써 주세요.`);
  let fail: () => Promise<unknown>;
  if (who) {
    const max = ((await sql`select ai_limit from ssam.accounts where id=${who.id}`)[0]?.ai_limit ?? ai.daily_limit) as number;
    const n = (await sql`insert into ssam.ai_usage values(${who.id},${today()}::date,'base',1,0) on conflict(account_id,day,provider) do update set calls=ssam.ai_usage.calls+1 returning calls`)[0].calls;
    fail = () => sql`update ssam.ai_usage set failed=failed+1 where account_id=${who.id} and day=${today()}::date and provider='base'`;
    if (max > 0 && n > max) { await fail(); throw over(max); }
  } else {
    const d = device(req); if (!d) throw bad("기기 번호가 없어요");
    const max = ai.daily_limit || 100, sum = (await sql`select coalesce(sum(calls),0)::int n from ssam.ai_guests where day=${today()}::date`)[0].n;
    if (sum >= GUESTS) throw new Stop(429, "오늘은 손님이 많아 여기까지예요. 로그인하면 이어서 쓸 수 있어요.");
    const n = (await sql`insert into ssam.ai_guests values(${d},${today()}::date,1,0) on conflict(device_id,day) do update set calls=ssam.ai_guests.calls+1 returning calls`)[0].calls;
    fail = () => sql`update ssam.ai_guests set failed=failed+1 where device_id=${d} and day=${today()}::date`;
    if (n > max) { await fail(); throw over(max); }
  }
  const r = await fetch((env.OPENAI_BASE ?? "https://api.openai.com") + "/v1/chat/completions", { method: "POST", signal: req.signal, headers: { authorization: "Bearer " + unseal(k.sealed), "content-type": "application/json", accept: "text/event-stream" },
    body: JSON.stringify({ model: ai.model, messages, stream: true, reasoning_effort: effort, max_completion_tokens: 16000 }) }).catch((e) => { console.error("chat", (e as Error).message); return null; });
  if (!r?.ok || !r.body) {
    await fail(); if (r) console.error("chat openai", r.status, text(await r.text(), 300));
    throw new Stop(r?.status === 429 ? 429 : 502, r?.status === 429 ? "쌤에게 물어보는 사람이 많아요. 잠시 후 다시 시도해 주세요." : `쌤이 답하지 못했어요 (${r?.status ?? "연결 안 됨"}). 잠시 후 다시 시도해 주세요.`);
  }
  return new Response(r.body, { headers: { "content-type": "text/event-stream; charset=utf-8", "cache-control": "no-store", "x-accel-buffering": "no" } });
}
