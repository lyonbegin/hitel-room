import os, pathlib, hashlib, zipfile, subprocess, json
from pathlib import Path
root=Path("build/callproxy");root.mkdir(parents=True,exist_ok=True)
apk=root/"original.apk"
url="https://github.com/ndwuhuangwei/ndwuhuangwei.github.io/releases/download/callproxy-v1/CallProxyAssistant-release.apk"
expected={"classes.dex":"701080cce4fe594a17d5149e45f4cd622b8519874b1ef496655d6871ebd5d3d6","lib/arm64-v8a/libai-chat.so":"f8285d58ee81a6c054e84d91c78dbc563f5c9a0caf3c8719f2098135ce39bca2","lib/arm64-v8a/libonnxruntime.so":"994848008526a934dfb579ac773b00e5867929234852b061005d45aacaee9533","lib/arm64-v8a/libsherpa-onnx-jni.so":"a79ff75fbe1c3813cc239037b458a7828298a90a5b77f5314056508eefdf72bc"}
def sha(p):
 with p.open("rb") as f:return hashlib.file_digest(f,"sha256").hexdigest()
if not apk.exists():subprocess.run(["curl","-fL","--retry","3","--max-time","600",url,"-o",str(apk)],check=True)
assert sha(apk)=="715d18d8dbd0d88bd86126eaf1976286133eb06711d600125ea49cc093494a70"
out={}
with zipfile.ZipFile(apk) as z:
 for name,h in expected.items():
  data=z.read(name); actual=hashlib.sha256(data).hexdigest()
  assert actual==h,(name,actual,h)
  (root/Path(name).name).write_bytes(data);out[name]=actual
 names=z.namelist();out["apk_entries"]=len(names)
 out["appsealing_path_candidates"]=[n for n in names if any(x in n.lower() for x in ["appsealing","covault","sealed","apppeal"])]
print(json.dumps(out,indent=2));(root/"input-verification.json").write_text(json.dumps(out,indent=2))
