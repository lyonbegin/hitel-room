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
/** 수업 한 벌처럼 긴 답은 기기마다의 한도 대신 서버 전체에서 하루에 이만큼만 만든다 (서버 한 대 기준) */
const LONG = Number(env.LONG_DAILY ?? 300); let long = { day: "", n: 0 };
/** Responses의 흐름을 앱이 읽는 chat/completions 모양으로 바꾼다. max는 Responses에서만 되고, 긴 생각 동안 끊기지 않게 빈 줄을 보낸다 */
function likeChat(open: () => Promise<ReadableStream<Uint8Array>>) {
  const out = new TextEncoder(), line = (x: unknown) => out.encode("data: " + (typeof x === "string" ? x : JSON.stringify(x)) + "\n\n");
  let beat: Timer, gone = false, rd: ReadableStreamDefaultReader<string> | undefined;
  return new ReadableStream<Uint8Array>({ async start(c) {
    beat = setInterval(() => { try { c.enqueue(out.encode(": 생각 중\n\n")); } catch {} }, 15_000);
    let left = "", ended = false;
    const end = (why: string, usage?: unknown, tier?: string) => { if (ended) return; ended = true; c.enqueue(line({ choices: [{ delta: {}, finish_reason: why }], usage, service_tier: tier })); c.enqueue(line("[DONE]")); };
    try {
      rd = (await open()).pipeThrough(new TextDecoderStream()).getReader(); if (gone) { rd.cancel().catch(() => {}); return; }
      for (;;) {
        const { value, done } = await rd.read(); if (done) break;
        left += value; const L = left.split("\n"); left = L.pop()!;
        for (const l of L) {
          if (!l.startsWith("data:")) continue; let e: any; try { e = JSON.parse(l.slice(5)); } catch { continue; }
          if (e.type === "response.output_text.delta") c.enqueue(line({ choices: [{ delta: { content: e.delta } }] }));
          else if (e.type === "response.completed") end("stop", e.response?.usage, e.response?.service_tier);
          else if (e.type === "response.incomplete") end(e.response?.incomplete_details?.reason === "max_output_tokens" ? "length" : "content_filter", e.response?.usage, e.response?.service_tier);
          else if (e.type === "response.failed" || e.type === "error") { console.error("chat long", text(e.response?.error?.message ?? e.message, 300)); end("error"); }
        }
      }
      end("error");
    } catch (e) { try { if (e instanceof Stop) { ended = true; c.enqueue(line({ error: { message: e.message } })); } else end("error"); } catch {} } finally { clearInterval(beat); try { c.close(); } catch {} }
  }, cancel() { gone = true; clearInterval(beat); rd?.cancel().catch(() => {}); } });
}
const parts = (m: { role: string; content: any }) => ({ role: m.role, content: typeof m.content === "string" ? m.content : m.content.map((p: any) => p.type === "text" ? { type: "input_text", text: p.text } : { type: "input_image", image_url: p.image_url.url }) });
export async function chat(req: Request, ip: string): Promise<Response> {
  if (req.method !== "POST") throw new Stop(404, "없는 주소예요");
  const ai = await setting("ai");
  // 로그인이 풀린 폰도 열려 있는 동안에는 손님으로 받는다. 멈춘 계정은 그대로 막는다
  const who = await me(req).catch((e) => { if (ai.open && e instanceof Stop && e.status === 401) return null; throw e; });
  if (!ai.open && !ai.default_on) throw new Stop(403, "지금은 기본 AI를 쓸 수 없어요. AI 설정에서 내 키를 넣어 주세요.");
  slow("chat:" + (who?.id ?? ip), 60, 10);
  const b = await body(req, 8_500_000);
  if (!Array.isArray(b.messages) || !b.messages.length || b.messages.length > 80) throw bad("대화 형식이 맞지 않아요");
  const messages = b.messages.map(clean), effort = EFFORT.includes(b.reasoning_effort) ? b.reasoning_effort : "medium", big = b.long === true;
  if (big) { if (long.day !== today()) long = { day: today(), n: 0 }; if (long.n >= LONG) throw new Stop(429, "오늘 만들 수 있는 긴 수업을 모두 만들었어요. 내일 다시 해 주세요."); long.n++; }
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
    if (n > max && !big) { await fail(); throw over(max); }
  }
  // 먼저 해 볼 수업은 바로, 나머지는 값이 절반인 Flex로 만든다. Flex 자리가 없으면 보통 방식으로 한 번 더 부른다
  const ask = (flex: boolean) => fetch((env.OPENAI_BASE ?? "https://api.openai.com") + (big ? "/v1/responses" : "/v1/chat/completions"), { method: "POST", signal: req.signal, ...(big ? { timeout: false } : {}), headers: { authorization: "Bearer " + unseal(k.sealed), "content-type": "application/json", accept: "text/event-stream" },
    body: JSON.stringify(big ? { model: ai.model, input: messages.map(parts), stream: true, store: false, reasoning: { effort }, max_output_tokens: 60000, ...(b.json === true ? { text: { format: { type: "json_object" } } } : {}), ...(flex ? { service_tier: "flex" } : {}) } : { model: ai.model, messages, stream: true, reasoning_effort: effort, max_completion_tokens: 16000, ...(b.usage === true ? { stream_options: { include_usage: true } } : {}), ...(b.json === true ? { response_format: { type: "json_object" } } : {}) }) } as RequestInit).catch((e) => { console.error("chat", (e as Error).message); return null; });
  const take = async (flex: boolean) => {
    let r = await ask(flex);
    if (flex && !r?.ok && !req.signal.aborted) { console.error("chat flex", r?.status, r ? text(await r.text(), 300) : ""); r = await ask(false); }
    if (r?.ok && r.body) return r.body;
    await fail(); if (r) console.error("chat openai", r.status, text(await r.text(), 300));
    throw new Stop(r?.status === 429 ? 429 : 502, r?.status === 429 ? "쌤에게 물어보는 사람이 많아요. 잠시 후 다시 시도해 주세요." : `쌤이 답하지 못했어요 (${r?.status ?? "연결 안 됨"}). 잠시 후 다시 시도해 주세요.`);
  };
  // Flex는 자리를 기다리는 동안 답이 늦게 시작되므로 흐름부터 열어 둔다. 그때의 잘못은 흐름 안에 적어 보낸다
  let out: ReadableStream<Uint8Array>;
  if (big && b.flex === true) out = likeChat(() => take(true)); else { const got = await take(false); out = big ? likeChat(async () => got) : got; }
  return new Response(out, { headers: { "content-type": "text/event-stream; charset=utf-8", "cache-control": "no-store", "x-accel-buffering": "no" } });
}
