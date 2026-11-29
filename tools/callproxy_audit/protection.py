import zipfile,json,hashlib,re
from pathlib import Path
p=Path("build/callproxy/original.apk");out=Path("reports/protection");out.mkdir(parents=True,exist_ok=True)
terms=["libcovault-appsec","appsealing","appsealingzygote","sealed1.dex","inmemorydexclassloader","dexclassloader","apppeal_dump"]
rows=[]
with zipfile.ZipFile(p) as z:
 for n in z.namelist():
  if n.endswith((".dex",".so")) or n=="AndroidManifest.xml":
   data=z.read(n);lo=data.lower()
   rows.append({"path":n,"sha256":hashlib.sha256(data).hexdigest(),"magic":data[:8].hex(),"indicators":{t:lo.count(t.encode()) for t in terms}})
(out/"appsealing-reversal-comparison.json").write_text(json.dumps(rows,indent=2))
print("Appsealing-Reversal DOCUMENT COMPARISON, NOT EXECUTABLE; results:",json.dumps(rows))
