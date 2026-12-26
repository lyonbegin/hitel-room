"""웹서버. 파이썬에 원래 들어 있는 것만 쓴다."""
import hashlib
import json
import mimetypes
import re
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

ROOT = Path(__file__).resolve().parent.parent
WEB = ROOT / "web"
mimetypes.add_type("text/javascript", ".js")
mimetypes.add_type("font/woff2", ".woff2")
IS_GEMMA4 = re.compile(r"gemma[-_ ]?4", re.I)


def verify():
    """agentopia 폴더의 모든 파일을 GitHub 원본의 지문(git blob 해시)과 견준다."""
    o = json.loads((ROOT / "space" / "original.json").read_text("utf-8"))
    same, diff, lost, here = 0, [], [], {}
    for p, h in o["files"].items():
        f = ROOT / "agentopia" / p
        if not f.is_file():
            lost.append(p)
            continue
        b = f.read_bytes()
        g = here[p] = hashlib.sha1(b"blob %d\0" % len(b) + b).hexdigest()
        if g == h:
            same += 1
        else:
            diff.append(p)
    return {"repo": o["repo"], "commit": o["commit"], "all": len(o["files"]), "same": same, "diff": diff, "lost": lost, "here": here}


def make(app):
    g, body, B = app.gemma, app.body, app.brains

    def live():
        gone = [x for x in g.live.copy().values()]
        if app.cfg["kind"] == "phone" or g.state["ok"] is None:
            g.check()
        return {"stage": B.stage, "sim": str(B.world.clock.get_time()) if B.world else "", "error": B.error or body.dead, "run": B.pause.is_set(), "speed": body.speed, "epoch": body.epoch,
                "gemma": {**g.state, "model": g.cfg["model"], "url": g.cfg["url"]}, "total": g.total, "queue": sum(1 for x in gone if x["wait"]),
                "live": [{"who": x["who"], "what": x["what"], "sec": round(time.time() - x["since"]), "text": g.peek(x)[-300:], "wait": x["wait"]} for x in gone],
                "bag": [{k: m.get(k) for k in ("id", "name", "about", "state", "fail")} for m in B.bag["mons"]], "feed": len(B.feed)}

    def feed(q):
        kinds, who, before, n = set(q.get("kind", "").split(",")) - {""}, q.get("who"), int(q.get("before") or 1 << 60), min(200, int(q.get("n") or 60))
        out = []
        for e in reversed(B.feed):
            if e["i"] < before and (not kinds or e["kind"] in kinds) and (not who or e["who"] == who or who in (e.get("with") or []) or who in (e.get("to") or [])):
                out.append(e)
                if len(out) >= n:
                    break
        return out

    def calls(q):
        who, before, n, out = q.get("who"), int(q.get("before") or 1 << 60), min(200, int(q.get("n") or 60)), []
        for i in range(min(len(g.index), before) - 1, -1, -1):
            m = g.index[i]
            if not who or m["who"] == who:
                out.append({**{k: v for k, v in m.items() if k != "pos"}, "n": i})
                if len(out) >= n:
                    break
        return out

    def check():
        from space.brain import LINKS, SETTINGS
        acts = {}
        ids = {m["id"] for m in g.index}
        for e in B.feed:
            if e["kind"] in ("body", "plan", "say", "mail", "diary", "memo", "living", "trade"):
                a = acts.setdefault(e["kind"], [0, 0])
                a[0] += 1
                a[1] += e.get("call") in ids
        return {**verify(), "links": LINKS, "settings": SETTINGS, "acts": acts}

    GET = {
        "begin": lambda q: {"now": body.full(), "epoch": body.epoch, **live()},
        "turn": lambda q: {"epoch": body.epoch, "turns": turns(int(q.get("t") or 0))},
        "live": lambda q: live(), "mon": lambda q: B.about(q.get("id")), "feed": feed, "calls": calls, "call": lambda q: g.read(q.get("id")), "verify": lambda q: check(),
        "settings": lambda q: {**app.cfg, "models": [m for m in g.models() or [] if IS_GEMMA4.search(m)], "state": g.check(), "folder": str(app.run.name), "phone": app.cfg["kind"] == "phone"},
    }

    def turns(t):
        s = body.after(t, 12)
        if s is None:
            return None
        out = []
        while s:
            out.append(s)
            if len(out) >= 40:
                break
            s = body.after(s["t"], 0)
        return out

    def deploy(d):
        st = g.check()
        if not st["ok"]:
            raise ValueError("Gemma 4에 연결되지 않아서 두뇌를 붙일 수 없어요. " + st["text"])
        B.deploy(d["id"], int(d.get("region") or 0))
        return live()

    def run(d):
        on = bool(d["run"])
        (B.pause.set if on else B.pause.clear)()
        with body.lock:
            body.paused = not on
            body.go.notify_all()
        app.on_run(on)
        return live()

    def speed(d):
        body.speed = max(1, min(3, int(d["speed"])))
        return live()

    def settings(d):
        c = {}
        if "url" in d:
            u = str(d["url"]).strip().rstrip("/")
            if not re.match(r"https?://[\w.\-\[\]:]+$", u):
                raise ValueError("주소는 http://127.0.0.1:11434 처럼 적어 주세요")
            c["url"] = u
        if "model" in d:
            if not IS_GEMMA4.search(str(d["model"])):
                raise ValueError("이 마을은 Gemma 4로만 돌아가요")
            c["model"] = str(d["model"])
        if "kind" in d:
            c["kind"] = "ollama" if d["kind"] == "ollama" else "openai"
        if "think" in d:
            c["think"] = bool(d["think"])
        app.cfg.update(c)
        app.save()
        return GET["settings"]({})

    POST = {"deploy": deploy, "new": lambda d: B.add(d.get("name"), d.get("about"), d.get("look") or 0), "run": run, "speed": speed, "settings": settings}

    class H(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def log_message(self, *a):
            pass

        def send(self, code, data, kind="application/json; charset=utf-8", keep=False):
            b = data if isinstance(data, bytes) else json.dumps(data, ensure_ascii=False).encode()
            self.send_response(code)
            self.send_header("Content-Type", kind)
            self.send_header("Content-Length", str(len(b)))
            self.send_header("Cache-Control", "max-age=86400" if keep else "no-store")
            self.end_headers()
            self.wfile.write(b)

        def ours(self):                                       # 폰에서는 이 앱의 화면만 들어올 수 있다
            return not app.token or f"k={app.token}" in (self.headers.get("Cookie") or "")

        def do_GET(self):
            u = urlparse(self.path)
            if not self.ours():
                return self.send(403, {"error": "이 앱의 화면에서만 볼 수 있어요"})
            try:
                if u.path.startswith("/api/"):
                    f = GET.get(u.path[5:])
                    if not f:
                        return self.send(404, {"error": "없는 주소"})
                    return self.send(200, f({k: v[0] for k, v in parse_qs(u.query).items()}))
                f = (WEB / (u.path.lstrip("/") or "index.html")).resolve()
                if WEB not in f.parents or not f.is_file():
                    return self.send(404, b"not found", "text/plain")
                t = mimetypes.guess_type(f.name)[0] or "application/octet-stream"
                self.send(200, f.read_bytes(), t + ("; charset=utf-8" if t.startswith("text/") else ""), f.suffix in (".woff2",))
            except (BrokenPipeError, ConnectionResetError):
                pass
            except Exception as e:
                self.fail(e)

        def do_POST(self):
            try:
                n = int(self.headers.get("Content-Length") or 0)
                b = self.rfile.read(min(n, 1 << 20))
                if self.headers.get("X-Space") != "1" or not self.ours():            # 다른 웹페이지가 몰래 누르지 못하게
                    return self.send(403, {"error": "이 화면에서만 누를 수 있어요"})
                f = POST.get(self.path[5:]) if self.path.startswith("/api/") else None
                if not f:
                    return self.send(404, {"error": "없는 주소"})
                self.send(200, f(json.loads(b or b"{}")))
            except (BrokenPipeError, ConnectionResetError):
                pass
            except ValueError as e:
                self.send(400, {"error": str(e)})
            except Exception as e:
                self.fail(e)

        def fail(self, e):
            import sys
            import traceback
            traceback.print_exc(file=sys.stderr)
            try:
                self.send(500, {"error": repr(e)})
            except OSError:
                pass

    return H


def serve(app, host, port):
    s = ThreadingHTTPServer((host, port), make(app))
    s.daemon_threads = True
    threading.Thread(target=s.serve_forever, daemon=True).start()
    return s
