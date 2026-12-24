// GitHub Secrets에 있는 OpenAI 키를 한 번 넘겨받는다. 이 저장소의 이 브랜치에서 도는 작업인지 GitHub가 서명한 신분증(OIDC)으로 확인한다
import { sql, env, reply, Stop, bad, body, seal, unseal, setting, js, slow } from "./kit";
import { think } from "./files";
const ISS = "https://token.actions.githubusercontent.com", REPO = "lyonbegin/hitel-room", REF = "refs/heads/feature/ssam-reader-20261223", FLOW = REPO + "/.github/workflows/ssam-server-key.yml@" + REF;
const no = () => new Stop(401, "허락된 작업이 아니에요");

async function who(jwt: string) {
  const [h, p, s, more] = jwt.split("."); if (!h || !p || !s || more !== undefined) throw no();
  try {
    const open = (x: string) => JSON.parse(Buffer.from(x, "base64url").toString("utf8")), head = open(h), c = open(p), now = Date.now() / 1000;
    if (head.alg !== "RS256" || c.iss !== ISS || c.aud !== "ssam-server" || c.repository !== REPO || c.ref !== REF || c.workflow_ref !== FLOW || c.event_name !== "push" || !(c.exp > now) || !(c.nbf <= now + 60)) throw no();
    const keys = (await (await fetch(env.OIDC_JWKS ?? ISS + "/.well-known/jwks", { signal: AbortSignal.timeout(10000) })).json() as any).keys, k = keys.find((x: any) => x.kid === head.kid && x.kty === "RSA"); if (!k) throw no();
    const alg = { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, pub = await crypto.subtle.importKey("jwk", { kty: "RSA", n: k.n, e: k.e }, alg, false, ["verify"]);
    if (!await crypto.subtle.verify(alg.name, pub, Buffer.from(s, "base64url"), Buffer.from(h + "." + p))) throw no();
  } catch { throw no(); }
}

export async function hand(req: Request, ip: string) {
  if (req.method !== "POST") throw new Stop(404, "없는 주소예요");
  slow("hand:" + ip, 20, 10);
  await who((req.headers.get("authorization") ?? "").replace(/^Bearer /, ""));
  const key = String((await body(req, 2000)).key ?? "").replace(/\s/g, "");
  if (!/^sk-(?!ant-).{17,300}$/.test(key)) throw bad("OpenAI 키가 아니에요");
  const hint = "…" + key.slice(-4);
  // 관리자가 넣은 키가 있으면 건드리지 않는다. 처음에는 서버만 쓰고, 앱에 내려보내는 것은 관리자가 'AI 쌤'에서 켠다
  const off = js({ ...await setting("ai"), default_on: false });
  const saved = await sql.begin(async (tx) => {
    if (!(await tx`insert into ssam.ai_default_keys values('openai',${seal(key)},${hint},now()) on conflict(provider) do nothing returning provider`).length) return false;
    await tx`insert into ssam.settings values('ai',${off}::text::jsonb) on conflict(key) do update set value=excluded.value`;
    await tx`insert into ssam.audit_logs(admin,action,target,detail) values('GitHub','기본 AI 키 넘겨받음','openai',${js({ hint })}::text::jsonb)`;
    return true;
  });
  const { model } = await setting("ai"), k = (await sql`select sealed from ssam.ai_default_keys where provider='openai'`)[0];
  const r = await fetch((env.OPENAI_BASE ?? "https://api.openai.com") + "/v1/models/" + encodeURIComponent(model), { headers: { authorization: "Bearer " + unseal(k.sealed) }, signal: AbortSignal.timeout(15000) }).catch(() => null);
  think();
  return reply({ saved, model, openai: r?.status ?? 0 });
}
