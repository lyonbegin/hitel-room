// hitel-relay: 하이텔 방 연결 서버 + SSAI 내 링크.
// 코드는 lyonbegin/hitel-room 의 정해진 커밋에서 받고, 지문이 맞을 때만 실행한다. 원본: android/ssai/relay/
const COMMIT = "@@COMMIT", SHA256 = "@@SHA";
const path = "lyonbegin/hitel-room@@AT" + COMMIT + "/android/ssai/relay/index.tsx";
const places = ["https://raw.githubusercontent.com/" + path.replace("@", "/"), "https://cdn.jsdelivr.net/gh/" + path];
let code = "";
for (let n = 0; !code; n++) {
  try {
    const res = await fetch(places[n % places.length], { signal: AbortSignal.timeout(10_000) });
    const text = await res.text();
    if (res.ok && new Bun.CryptoHasher("sha256").update(text).digest("hex") === SHA256) code = text;
    else console.error("코드가 맞지 않음 HTTP", res.status);
  } catch (e: any) { console.error("코드를 받지 못함:", e.message); }
  if (!code) await Bun.sleep(Math.min(1000 * (n + 1), 10_000));
}
const at = "/tmp/relay/index.tsx";
await Bun.write(at, code);
await import(at);
export {};
