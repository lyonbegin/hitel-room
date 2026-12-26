"""Gemma 4 연결. 이 프로그램에서 AI를 부르는 길은 여기 하나뿐이다.

사용자 컴퓨터의 Ollama(또는 llama.cpp, LM Studio)만 부른다. 바깥 인터넷 API는 부르지 않는다.
AI가 답하지 않으면 규칙으로 대신 정하지 않고, 답할 때까지 기다린다.
보낸 글과 받은 글은 한 글자도 빼지 않고 전부 적어 둔다.
"""
import hashlib
import json
import os
import sys
import threading
import time
import urllib.error
import urllib.request

LANG = ("\n\n(Language: write everything people read in Korean, in plain everyday words. Keep section labels such as \"Thinking:\", \"Activity:\", "
        "\"Summary:\", \"Reflection:\", \"Environment:\", \"Next Speaker:\", all tags, action names, JSON keys, item codes and characters' names exactly as given.)")
tls = threading.local()


class Gemma:
    def __init__(self, cfg, folder):
        self.cfg, self.folder = cfg, folder
        os.makedirs(folder, exist_ok=True)
        self.path = os.path.join(folder, "calls.jsonl")
        self.lock, self.gate = threading.Lock(), threading.Semaphore(max(1, int(cfg.get("parallel", 1))))
        self.again = {}
        self.index, self.live, self.state = [], {}, {"ok": None, "text": "아직 부르지 않음"}
        self.total = {"calls": 0, "in": 0, "out": 0, "sec": 0.0, "gave_up": 0}
        if os.path.exists(self.path):
            at = 0
            for line in open(self.path, "rb"):
                try:
                    d = json.loads(line)
                    self._index(d, at)
                except ValueError:
                    pass
                at += len(line)

    def _index(self, d, at):
        self.index.append({k: d.get(k) for k in ("id", "at", "sim", "who", "what", "in", "out", "sec", "model", "ok")} | {"pos": at, "head": (d.get("output") or "")[:90]})
        self.total["calls"] += 1
        for k in ("in", "out", "sec"):
            self.total[k] += d.get(k) or 0

    def who(self, i):
        return next((m["who"] for m in reversed(self.index[-400:]) if m["id"] == i), None)

    def read(self, i):
        m = next((m for m in self.index if m["id"] == i), None)
        if not m:
            return None
        with open(self.path, "rb") as f:
            f.seek(m["pos"])
            return json.loads(f.readline())

    # ---------------------------------------------------------------- 연결 확인
    def models(self):
        """설치된 Gemma 4 이름들. 연결이 안 되면 None."""
        try:
            if self.cfg["kind"] == "ollama":
                d = json.loads(urllib.request.urlopen(self.cfg["url"].rstrip("/") + "/api/tags", timeout=4).read())
                return sorted(m["name"] for m in d.get("models", []))
            d = json.loads(urllib.request.urlopen(self.cfg["url"].rstrip("/") + "/v1/models", timeout=4).read())
            return sorted(m["id"] for m in d.get("data", []))
        except (OSError, ValueError, KeyError):
            return None

    def check(self):
        m = self.models()
        if m is None:
            self.state = {"ok": False, "text": "Gemma를 돌리는 프로그램(Ollama)이 켜져 있지 않아요", "models": []}
        else:
            g = [x for x in m if "gemma4" in x.lower().replace("-", "").replace("_", "")]
            have = self.cfg["model"] in m or self.cfg["model"] + ":latest" in m
            self.state = {"ok": have, "text": f"{self.cfg['model']} 준비됨" if have else f"{self.cfg['model']}이(가) 아직 없어요. 검은 창에 'ollama pull {self.cfg['model']}'를 입력해 주세요", "models": g}
        return self.state

    # ---------------------------------------------------------------- 부르기
    def chat(self, messages, tools=None, temperature=.7, max_tokens=2048):
        who, what, sim = caller()
        msgs = [dict(m) for m in messages]
        msgs[0]["content"] = (msgs[0].get("content") or "") + LANG      # 우리가 덧붙이는 말: 한국어로 써 달라는 한 줄. 늘 맨 앞 글에 붙여야 이미 읽은 데를 다시 읽지 않는다
        mark = self.mark(msgs, tools)
        with self.lock:
            old = (self.again.get(mark) or [None]).pop(0)
            if old and not self.again[mark]:
                del self.again[mark]
        if old:                                               # 끄기 전에 Gemma가 똑같은 물음에 이미 한 답: 다시 묻지 않고 그 답을 쓴다
            d = self.read(old)
            tls.last = old
            self.total["again"] = self.total.get("again", 0) + 1
            return {"content": d["output"], "thinking": d.get("thinking"), "finish": "stop", "tool_calls": d.get("calls") or [], "in": d["in"], "out": d["out"]}
        tok = {"who": who, "what": what, "sim": sim, "since": time.time(), "text": "", "wait": True}
        key = threading.get_ident()
        self.live[key] = tok
        try:
            with self.gate:
                tok["wait"], n, bad = False, 0, 0
                while True:
                    try:
                        tok["text"], t0 = "", time.time()
                        out = self._send(msgs, tools, temperature, max_tokens, tok)
                        break
                    except (OSError, ValueError, KeyError) as e:      # 연결이 끊김: 대신 정하지 않고 기다린다
                        n += 1
                        body = ""
                        if isinstance(e, urllib.error.HTTPError):
                            body = e.read().decode("utf-8", "replace")[:300]
                        alive = self.check()["ok"]
                        if alive:
                            self.state = {"ok": False, "text": f"Gemma가 답하지 않아 다시 부르는 중 ({n}번째) {body or e}", "models": self.state.get("models")}
                        tok["text"] = "연결을 기다리는 중"
                        if alive:
                            bad += 1
                            if bad > 5:                       # Gemma는 켜져 있는데 이 물음에만 거듭 답하지 못한다: 원본에게 실패를 알린다 (원본이 다시 묻고, 끝내 안 되면 경고로 남는다)
                                raise RuntimeError(f"Gemma could not answer this prompt: {body or e}") from e
                        time.sleep(min(20, 2 + 2 * n))
            self.state = {**self.state, "ok": True, "text": f"{self.cfg['model']} 생각 중"}
            rec = {"id": f"c{int(t0 * 1000)}-{len(self.index)}", "at": time.strftime("%m-%d %H:%M:%S", time.localtime(t0)), "sim": sim, "who": who, "what": what,
                   "model": self.cfg["model"], "messages": msgs, "tools": [t["function"]["name"] for t in tools or []], "output": out["content"], "thinking": out.get("thinking"),
                   "calls": out.get("tool_calls"), "in": out["in"], "out": out["out"], "sec": round(time.time() - t0, 2), "ok": True}
            with self.lock:
                line = (json.dumps(rec, ensure_ascii=False) + "\n").encode()
                with open(self.path, "ab") as f:
                    at = f.tell()
                    f.write(line)
                self._index(rec, at)
            tls.last = rec["id"]
            return out
        finally:
            self.live.pop(key, None)

    @staticmethod
    def mark(msgs, tools):
        t = [[m.get("role"), m.get("content"), [[c["function"]["name"], c["function"]["arguments"]] for c in m.get("tool_calls") or []]] for m in msgs]
        return hashlib.sha1(json.dumps([t, [q["function"]["name"] if isinstance(q, dict) else q for q in tools or []]], ensure_ascii=False).encode()).hexdigest()

    def remember(self, week):
        """이어서 켤 때: 그 주에 끄기 전까지 Gemma가 했던 답을 찾아 둔다. week는 'Y1-W03' 꼴."""
        for m in self.index:
            if (m["sim"] or "").startswith(week):
                d = self.read(m["id"])
                self.again.setdefault(self.mark(d["messages"], d["tools"]), []).append(m["id"])

    def peek(self, tok):
        return tok["text"]

    def _send(self, *a):
        return (self._ollama if self.cfg["kind"] == "ollama" else self._openai)(*a)

    def _post(self, path, body):
        q = urllib.request.Request(self.cfg["url"].rstrip("/") + path, json.dumps(body).encode(), {"Content-Type": "application/json", "Authorization": "Bearer local"})
        return urllib.request.urlopen(q, timeout=float(self.cfg.get("timeout", 900)))

    def _ollama(self, msgs, tools, temperature, max_tokens, tok):
        send, names = [], {}
        for m in msgs:
            q = {"role": m["role"], "content": m.get("content") or ""}
            if m.get("tool_calls"):
                q["tool_calls"] = []
                for t in m["tool_calls"]:
                    a = t["function"]["arguments"]
                    names[t.get("id")] = t["function"]["name"]
                    q["tool_calls"].append({"function": {"name": t["function"]["name"], "arguments": json.loads(a) if isinstance(a, str) else a}})
            if m["role"] == "tool":
                q["tool_name"] = m.get("name") or names.get(m.get("tool_call_id")) or ""
            send.append(q)
        body = {"model": self.cfg["model"], "messages": send, "stream": True, "keep_alive": "2h", "think": bool(self.cfg.get("think")),
                "options": {"num_ctx": int(self.cfg["context"]), "temperature": temperature, "num_predict": int(max_tokens), "repeat_penalty": 1.05}}
        if tools:
            body["tools"] = tools
        text, think, calls, end = [], [], [], {}
        with self._post("/api/chat", body) as r:
            for line in r:
                if not line.strip():
                    continue
                d = json.loads(line)
                if d.get("error"):
                    raise ValueError(d["error"])
                m = d.get("message") or {}
                if m.get("content"):
                    text.append(m["content"])
                if m.get("thinking"):
                    think.append(m["thinking"])
                calls += m.get("tool_calls") or []
                tok["text"] = ("".join(text) or "".join(think))[-700:]
                if d.get("done"):
                    end = d
        if not end:
            raise ValueError("답이 중간에 끊겼다")
        return {"content": "".join(text), "thinking": "".join(think) or None, "finish": "length" if end.get("done_reason") == "length" else "stop",
                "tool_calls": [{"id": f"call_{i}_{int(time.time() * 1000)}", "name": c["function"]["name"], "arguments": c["function"].get("arguments") or {}} for i, c in enumerate(calls)],
                "in": end.get("prompt_eval_count") or 0, "out": end.get("eval_count") or 0}

    def _openai(self, msgs, tools, temperature, max_tokens, tok):
        body = {"model": self.cfg["model"], "messages": msgs, "temperature": temperature, "max_tokens": int(max_tokens), "chat_template_kwargs": {"enable_thinking": bool(self.cfg.get("think"))}}
        if tools:
            body["tools"] = tools
        with self._post("/v1/chat/completions", body) as r:
            d = json.loads(r.read())
        c, u = d["choices"][0], d.get("usage") or {}
        m = c["message"]
        return {"content": m.get("content") or "", "thinking": m.get("reasoning_content"), "finish": c.get("finish_reason") or "stop",
                "tool_calls": [{"id": t.get("id") or f"call_{i}", "name": t["function"]["name"], "arguments": json.loads(t["function"]["arguments"] or "{}")} for i, t in enumerate(m.get("tool_calls") or [])],
                "in": u.get("prompt_tokens") or 0, "out": u.get("completion_tokens") or 0}


GOD = {"env_and_nsp": "대화 장면을 이어 줌", "evaluate_solo_activity": "혼자 한 일의 결과를 판정", "evaluate_joint_activity": "함께한 일의 결과를 판정", "evaluate_public_activity": "행사의 결과를 판정",
       "generate_consumption_offers": "살 물건을 보여 줌", "generate_public_events": "이번 주 행사를 만듦", "god_generate_encounter_events": "우연한 만남을 만듦", "god_evaluate_position_application": "일자리를 심사",
       "god_design_positions": "일자리를 만듦", "god_grow_positions": "새 일자리를 만듦", "update_yearly_profile": "한 해 뒤의 성격을 고침", "write_persona": "새 두뇌의 성격을 만듦"}
MON = {"plan": "계획", "signup_public_events": "행사 신청", "contact": "연락", "finalize_contact": "약속 확인", "enter_joint_activity": "만나기 전 생각", "act_in_activity": "행동", "exit_activity": "느낀 점",
       "review": "한 주 돌아보기", "settle_week": "물건 정리", "express_position_application_wishes": "일자리 고르기", "judge_others": "남을 평가", "_compact_response": "생각 줄여 적기"}


def caller():
    """누가 무슨 일로 불렀는지: 부른 코드를 거슬러 올라가 알아낸다."""
    f, who, what, sim, small = sys._getframe(2), None, None, None, None
    while f:
        n = f.f_code.co_name
        me = f.f_locals.get("self")
        if small is None and n == "_compact_response":
            small = MON[n]
        if n in GOD and what is None:
            who, what = "환경 AI", GOD[n]
        if type(me).__name__ == "RoleAgent" and n in MON and n != "_compact_response":
            if who is None:
                who, what = me.name, MON[n]
            sim = sim or str(me.clock.get_time())
        if type(me).__name__ == "SpaceWorld" and sim is None:
            sim = str(me.clock.get_time())
        f = f.f_back
    return who or "환경 AI", small or what or "생각", sim or getattr(tls, "sim", "")
