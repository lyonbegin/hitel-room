// ---- SSAI 푸시: Firebase 열쇠는 여기에만 있다. SSAI 서버가 서명한 부탁만 들어준다. ----
const twice = (url: string, o: any) => fetch(url, o).catch((e) => { if (e.name === "TimeoutError") throw e; return fetch(url, o); });
const push = (() => {
  const SSAI = env.SSAI_SERVER ?? "https://ssai-production.up.railway.app";
  let account: any = null;
  try { account = env.FIREBASE_SERVICE_ACCOUNT ? JSON.parse(env.FIREBASE_SERVICE_ACCOUNT) : null; } catch { console.error("FIREBASE_SERVICE_ACCOUNT 형식이 올바르지 않습니다"); }
  let pass = { until: 0, token: "" };
  async function google() {
    if (Date.now() < pass.until) return pass.token;
    const now = Math.floor(Date.now() / 1000), b = (o: any) => Buffer.from(JSON.stringify(o)).toString("base64url");
    const claim = b({ alg: "RS256", typ: "JWT" }) + "." + b({ iss: account.client_email, scope: "https://www.googleapis.com/auth/firebase.messaging", aud: "https://oauth2.googleapis.com/token", iat: now, exp: now + 3600 });
    const jwt = claim + "." + createSign("RSA-SHA256").update(claim).sign(account.private_key, "base64url");
    const res = await fetch("https://oauth2.googleapis.com/token", { method: "POST", body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion: jwt }), signal: AbortSignal.timeout(8000) });
    if (!res.ok) throw new Error("Google 인증 HTTP " + res.status);
    const o: any = await res.json();
    pass = { until: Date.now() + (o.expires_in - 600) * 1000, token: o.access_token };
    return pass.token;
  }
  // SSAI 서버의 공개 열쇠. 맞지 않으면 바뀌었을 수 있으니 다시 받되 자주 묻지는 않는다.
  let known: CryptoKey | null = null, asked = 0;
  async function server(again: boolean) {
    if ((!known || again) && Date.now() - asked > (known ? 30_000 : 1000)) {
      asked = Date.now();
      const o: any = await (await fetch(SSAI + "/ssai/key", { signal: AbortSignal.timeout(6000) })).json();
      known = await crypto.subtle.importKey("spki", Buffer.from(o.key, "base64"), "Ed25519", false, ["verify"]);
    }
    return known;
  }
  async function signed(raw: string, sign: string) {
    for (const again of [false, true]) {
      const k = await server(again).catch(() => null);
      if (k && (await crypto.subtle.verify("Ed25519", k, Buffer.from(sign, "base64"), Buffer.from(raw)).catch(() => false))) return true;
    }
    return false;
  }
  return {
    ready: async () => { if (env.SSAI_PUSH_URL) return true; if (!account) return false; try { await google(); return true; } catch (e: any) { console.error("푸시 준비 실패:", e.message); return false; } },
    async take(req: Request) {
      const raw = await req.text();
      if (raw.length > 8192) return json({ error: "too large" }, 413);
      if (!(await signed(raw, req.headers.get("x-ssai-sign") ?? ""))) return json({ error: "sign" }, 401);
      const m = JSON.parse(raw);
      if (Math.abs(Date.now() - m.at) > 120_000) return json({ error: "old" }, 401);
      const body = JSON.stringify({ message: { token: m.token, data: m.data, android: { priority: "HIGH", ttl: m.seconds + "s" } } });
      try {
        if (env.SSAI_PUSH_URL) return json({ ok: (await twice(env.SSAI_PUSH_URL, { method: "POST", body })).ok }); // 시험용
        if (!account) return json({ error: "no account" }, 503);
        const res = await twice("https://fcm.googleapis.com/v1/projects/" + account.project_id + "/messages:send", { method: "POST", headers: { authorization: "Bearer " + (await google()), "content-type": "application/json" }, body, signal: AbortSignal.timeout(8000) });
        if (res.ok) return json({ ok: true });
        const why = await res.text(), code = why.match(/"errorCode":\s*"(\w+)"/)?.[1] ?? "";
        console.error("푸시 실패 HTTP", res.status, code);
        return json({ error: "HTTP " + res.status + " " + code, gone: code === "UNREGISTERED" }, 502);
      } catch (e: any) { console.error("푸시 실패:", e.message); return json({ error: "failed" }, 502); }
    },
  };
})();
