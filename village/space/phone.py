"""안드로이드 앱 안에서 켜기. 앱이 start()를 부른다. 두뇌와 몸은 컴퓨터에서와 똑같고, Gemma를 부르는 길만 폰 안의 것으로 바꾼다."""
import json
import socket
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))
import server                                                 # noqa: E402
from space.llm import Gemma                                   # noqa: E402

APP = None
SAY = {"none": "Gemma 4를 깨우기 전이에요", "loading": "Gemma 4를 깨우는 중이에요", "error": "Gemma 4를 깨우지 못했어요"}
ERR = {"MEMORY": "폰의 메모리가 모자라요", "STORAGE": "폰의 저장 공간이 모자라요", "NETWORK": "내려받기가 끊겼어요", "FILE": "Gemma 4 파일이 아니에요"}


class PhoneGemma(Gemma):
    def __init__(self, cfg, folder, think):
        self.think = think
        super().__init__(cfg, folder)

    def models(self):
        return ["gemma-4-E2B"]

    def check(self):
        s = json.loads(self.think.state())
        if s.get("dl"):
            t = "Gemma 4를 받는 중이에요 " + (f"{100 * s['got'] // max(1, s['total'])}%" if s["dl"] != "wait" else "(연결을 기다림)")
        elif not s["model"]:
            t = "Gemma 4를 먼저 받아 주세요. 소식, 설정에 있어요"
        elif s["ai"] == "ready":
            t = "폰 안의 Gemma 4 준비됨"
        else:
            t = SAY.get(s["ai"], "")
        if s.get("err"):
            t += ". " + ERR.get(s["err"], s["err"])
        self.state = {"ok": s["ai"] == "ready", "text": t, "models": self.models()}
        return self.state

    def peek(self, tok):
        return tok["text"] or ("" if tok["wait"] else self.think.partial())

    def _send(self, msgs, tools, temperature, max_tokens, tok):
        out = json.loads(self.think.chat(json.dumps({
            "messages": [{"role": m["role"], "content": m.get("content") or "", "name": m.get("name") or "", "id": m.get("tool_call_id") or "",
                          "calls": [{"id": c.get("id") or "", "name": c["function"]["name"], "arguments": c["function"]["arguments"] if isinstance(c["function"]["arguments"], str) else json.dumps(c["function"]["arguments"], ensure_ascii=False)}
                                    for c in m.get("tool_calls") or []]} for m in msgs],
            "tools": [json.dumps(t["function"], ensure_ascii=False) for t in tools or []], "temperature": temperature, "max": int(max_tokens), "think": bool(self.cfg.get("think"))}, ensure_ascii=False)))
        if out.get("error"):
            raise ValueError(out["error"])
        for i, c in enumerate(out["tool_calls"]):
            c["id"] = f"call_{i}_{len(self.index)}"
        return out


class PhoneApp(server.App):
    def __init__(self, think, token, new):
        self.think, self.token = think, token
        super().__init__(new)
        self.cfg.update(kind="phone", url="", model="gemma-4-E2B", context=int(self.cfg.get("phone_context") or 24576), parallel=1)

    def gemma_(self):
        return PhoneGemma(self.cfg, str(self.run), self.think)

    def on_run(self, on):
        self.think.awake(on)


def start(think, token, new=False):
    """서버를 켜고 문 번호를 돌려준다. 문은 이 폰 안에서만 열린다."""
    global APP
    APP = PhoneApp(think, str(token), bool(new))
    APP.start()
    from space.web import serve
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        port = s.getsockname()[1]
    serve(APP, "127.0.0.1", port)
    return port
