// 버킷(S3 방식)과 이야기하는 곳. 파일은 서버를 지나지 않는다: 서버는 그 파일 하나만 올리거나 받을 수 있는 임시 주소만 만든다
import { createHash, createHmac } from "node:crypto";
import { env, Stop } from "./kit";

const conf = () => {
  const { BUCKET, S3_ENDPOINT, S3_KEY, S3_SECRET } = env;
  if (!BUCKET || !S3_ENDPOINT || !S3_KEY || !S3_SECRET) throw new Stop(503, "버킷이 아직 서버에 연결되지 않았어요");
  const u = new URL(S3_ENDPOINT), path = env.S3_PATH_STYLE === "1";
  return { host: path ? u.host : `${BUCKET}.${u.host}`, base: path ? `/${BUCKET}` : "", proto: u.protocol, key: S3_KEY, secret: S3_SECRET, region: env.S3_REGION || "auto" };
};
export const bucketOn = () => !!(env.BUCKET && env.S3_ENDPOINT && env.S3_KEY && env.S3_SECRET);
/** 브라우저가 파일을 보내도 되는 곳 (CSP) */
export const bucketOrigin = () => { if (!bucketOn()) return ""; const c = conf(); return `${c.proto}//${c.host}`; };
const enc = (s: string) => encodeURIComponent(s).replace(/[!'()*]/g, (c) => "%" + c.charCodeAt(0).toString(16).toUpperCase());
const hmac = (k: string | Buffer, s: string) => createHmac("sha256", k).update(s).digest();

/** AWS 서명 v4가 붙은 임시 주소 */
export function signed(method: string, key: string, seconds: number, query: Record<string, string> = {}, now = new Date()) {
  const c = conf(), at = now.toISOString().replace(/[-:]|\.\d{3}/g, ""), day = at.slice(0, 8), scope = `${day}/${c.region}/s3/aws4_request`;
  const path = c.base + "/" + key.split("/").map(enc).join("/");
  const q: Record<string, string> = { ...query, "X-Amz-Algorithm": "AWS4-HMAC-SHA256", "X-Amz-Credential": `${c.key}/${scope}`, "X-Amz-Date": at, "X-Amz-Expires": String(seconds), "X-Amz-SignedHeaders": "host" };
  const qs = Object.keys(q).sort().map((k) => enc(k) + "=" + enc(q[k])).join("&");
  const ask = [method, path, qs, "host:" + c.host + "\n", "host", "UNSIGNED-PAYLOAD"].join("\n");
  const sign = ["AWS4-HMAC-SHA256", at, scope, createHash("sha256").update(ask).digest("hex")].join("\n");
  const k = hmac(hmac(hmac(hmac("AWS4" + c.secret, day), c.region), "s3"), "aws4_request");
  return `${c.proto}//${c.host}${path}?${qs}&X-Amz-Signature=${createHmac("sha256", k).update(sign).digest("hex")}`;
}
export async function head(key: string) {
  const r = await fetch(signed("HEAD", key, 60), { method: "HEAD", signal: AbortSignal.timeout(20000) });
  if (r.status === 404) return null;
  if (!r.ok) throw new Stop(502, `버킷이 ${r.status}로 답했어요`);
  return { size: Number(r.headers.get("content-length") ?? 0), tag: (r.headers.get("etag") ?? "").replace(/"/g, "") };
}
export async function erase(key: string) {
  if (!key) return;
  const r = await fetch(signed("DELETE", key, 60), { method: "DELETE", signal: AbortSignal.timeout(20000) });
  if (!r.ok && r.status !== 404) throw new Stop(502, `버킷이 ${r.status}로 답했어요`);
}
/** 관리자 화면에서 버킷으로 바로 올릴 수 있게 버킷에 허락을 적어 둔다 */
export async function allow(origins: string[]) {
  const xml = `<CORSConfiguration xmlns="http://s3.amazonaws.com/doc/2006-03-01/"><CORSRule>${origins.map((o) => `<AllowedOrigin>${o}</AllowedOrigin>`).join("")}<AllowedMethod>PUT</AllowedMethod><AllowedMethod>GET</AllowedMethod><AllowedHeader>*</AllowedHeader><ExposeHeader>ETag</ExposeHeader><MaxAgeSeconds>3600</MaxAgeSeconds></CORSRule></CORSConfiguration>`;
  const r = await fetch(signed("PUT", "", 60, { cors: "" }), { method: "PUT", body: xml, headers: { "content-type": "application/xml", "content-md5": createHash("md5").update(xml).digest("base64") }, signal: AbortSignal.timeout(20000) });
  if (!r.ok) throw Error(`cors ${r.status} ${(await r.text()).slice(0, 300)}`);
}
