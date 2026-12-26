"""이어지는 공간. 몬들의 마을을 Gemma 4가 생각한다.

    python server.py            이어서 켜기 (처음이면 새 마을)
    python server.py --new      새 마을로 시작 (전 마을은 runs 폴더에 남는다)
    python server.py --lan      같은 와이파이의 휴대폰에서도 보기
"""
import argparse
import json
import socket
import sys
import time
import webbrowser
from pathlib import Path

ROOT = Path(__file__).resolve().parent
if sys.version_info < (3, 10):
    sys.exit("파이썬 3.10 이상이 필요합니다. https://www.python.org/downloads/")
sys.path.insert(0, str(ROOT))
DEFAULT = {"kind": "ollama", "url": "http://127.0.0.1:11434", "model": "gemma4:e2b", "context": 32768, "think": False, "parallel": 1, "rounds": 3, "answer": 3000, "answer_big": 6000, "timeout": 1800, "port": 8800}


class App:
    token = ""                                                # 폰 앱에서만 쓴다

    def on_run(self, on):
        pass

    def gemma_(self):
        from space.llm import Gemma
        return Gemma(self.cfg, str(self.run))

    def __init__(self, new=False):
        self.file = ROOT / "settings.json"
        self.cfg = {**DEFAULT, **(json.loads(self.file.read_text("utf-8")) if self.file.exists() else {})}
        if new or not self.cfg.get("run"):
            self.cfg["run"] = time.strftime("%Y%m%d-%H%M%S")
        self.save()
        self.run = ROOT / "runs" / self.cfg["run"]
        self.run.mkdir(parents=True, exist_ok=True)

    def save(self):
        self.file.write_text(json.dumps(self.cfg, ensure_ascii=False, indent=2), "utf-8")

    def start(self):
        sys.stderr = open(self.run / "log.txt", "a", encoding="utf-8", buffering=1)      # 원본의 자세한 기록은 파일로
        from space.body import Body
        from space.brain import Brains
        self.gemma = self.gemma_()
        self.body = Body(str(ROOT / "space" / "world.json"))
        self.brains = Brains(self.gemma, self.body, self.run, self.cfg)


def main():
    if not sys.flags.utf8_mode and sys.platform == "win32":     # 윈도우에서 한글이 깨지지 않게
        import subprocess
        try:
            sys.exit(subprocess.call([sys.executable, "-X", "utf8", __file__, *sys.argv[1:]]))
        except KeyboardInterrupt:
            sys.exit(0)
    a = argparse.ArgumentParser()
    a.add_argument("--new", action="store_true")
    a.add_argument("--lan", action="store_true")
    a.add_argument("--port", type=int)
    a.add_argument("--no-open", action="store_true")
    a = a.parse_args()
    app = App(a.new)
    port = a.port or int(app.cfg["port"])
    print("이어지는 공간을 켜는 중…")
    app.start()
    from space.web import serve
    try:
        serve(app, "0.0.0.0" if a.lan else "127.0.0.1", port)
    except OSError:
        sys.exit(f"{port}번 문을 다른 프로그램이 쓰고 있어요. python server.py --port {port + 1} 로 켜 주세요")
    st = app.gemma.check()
    print(f"\n  화면   http://localhost:{port}")
    if a.lan:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        try:
            s.connect(("10.255.255.255", 1))
            print(f"  휴대폰 http://{s.getsockname()[0]}:{port}")
        except OSError:
            pass
    print(f"  두뇌   {st['text']}\n  끄기   Ctrl+C (다시 켜면 그 주의 처음부터 이어집니다)\n")
    if not a.no_open:
        webbrowser.open(f"http://localhost:{port}")
    try:
        n, said = 0, ""
        while True:
            time.sleep(1)
            B, g = app.brains, app.gemma
            for m in g.index[n:]:
                print(f"  {m['sim'] or '-':<24} {m['who']:<6} {m['what']:<14} {m['sec']:>6.1f}초  들은 글 {m['in']} 쓴 글 {m['out']}")
            n = len(g.index)
            t = B.error or app.body.dead or ("" if g.state["ok"] is not False else g.state["text"])
            if t and t != said:
                print("  ! " + t)
            said = t
    except KeyboardInterrupt:
        print("\n껐습니다.")
        import os
        os._exit(0)


if __name__ == "__main__":
    main()
