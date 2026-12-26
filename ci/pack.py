"""파이썬 프로그램 전체를 앱에 넣을 파일 하나로 묶는다. 원본 1,797개 파일이 빠지면 멈춘다."""
import hashlib, json, os, zipfile
o = json.load(open("village/space/original.json", encoding="utf-8"))["files"]
for p, h in o.items():
    b = open("village/agentopia/" + p, "rb").read()
    assert hashlib.sha1(b"blob %d\0" % len(b) + b).hexdigest() == h, p
os.makedirs("app/src/main/assets", exist_ok=True)
n = 0
with zipfile.ZipFile("app/src/main/assets/village.zip", "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
    for d, _, fs in sorted(os.walk("village")):
        if "__pycache__" in d or d.startswith("village/runs"): continue
        for f in sorted(fs):
            p = os.path.join(d, f)
            if p == "village/settings.json": continue
            z.write(p, os.path.relpath(p, "village")); n += 1
print("원본", len(o), "개 그대로, 모두", n, "개")
