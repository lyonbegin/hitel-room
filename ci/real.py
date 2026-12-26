"""진짜 Gemma 4로 마을을 정해진 시간만큼 돌리고, 무엇을 했는지 적는다.  python ci/real.py 분 몬..."""
import json, subprocess, sys, time, urllib.request
A = "http://127.0.0.1:8800/api/"
def get(p): return json.loads(urllib.request.urlopen(A + p, timeout=60).read())
def post(p, d): return json.loads(urllib.request.urlopen(urllib.request.Request(A + p, json.dumps(d).encode(), {"X-Space": "1"}), timeout=60).read())
end = time.time() + 60 * float(sys.argv[1])
s = subprocess.Popen([sys.executable, "server.py", "--no-open"], cwd="village", stdout=open("server.txt", "w"))
time.sleep(6)
post("speed", {"speed": 3})
for i in sys.argv[2:]: post("deploy", {"id": i})
n = 0
while time.time() < end and s.poll() is None:
    time.sleep(30)
    try: d = get("live")
    except OSError: continue
    if d["total"]["calls"] - n >= 10 or d["error"]:
        n = d["total"]["calls"]; print(d["sim"], d["stage"], n, d["total"], d["gemma"]["text"], d["error"] or "", flush=True)
    if d["error"]: break
v = get("verify"); print("AI 글", v["acts"], "원본", v["same"], "/", v["all"])
for e in reversed(get("feed?kind=body,trade,plan,warn,news,mail&n=60")): print(e["sim"], e["kind"], e["who"], "|", e["text"][:700].replace("\n", " / "))
s.terminate()
