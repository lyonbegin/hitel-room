import copy, argparse, hashlib, json, pathlib, re, shutil, zipfile
p=argparse.ArgumentParser()
p.add_argument("apk",type=pathlib.Path)
p.add_argument("base",type=pathlib.Path)
p.add_argument("models",type=pathlib.Path)
a=p.parse_args(); a.base.mkdir(parents=True,exist_ok=True); a.models.parent.mkdir(parents=True,exist_ok=True)
def sig(n):
    n=n.upper()
    return n.startswith('META-INF/') and (n=='META-INF/MANIFEST.MF' or n.endswith(('.SF','.RSA','.DSA','.EC')) or n.split('/')[-1].startswith('SIG-'))
with zipfile.ZipFile(a.apk) as z:
    manifest=json.loads(z.read("assets/model-manifest.json"))
    expected={}
    for k in ("asr_c1","llm_observer_v2"):
        c=manifest["components"][k]
        d=c.pop("apk_asset_dir")
        assert d=="models/"+c["subdir"], (k,d)
        for f in c["files"]:
            expected["assets/"+d+"/"+f["name"]]=f
    assert set(n for n in z.namelist() if n.startswith("assets/models/") and not n.endswith("/"))==set(expected)
    with zipfile.ZipFile(a.models,"w",compression=zipfile.ZIP_STORED,allowZip64=True) as modelzip:
        for n,f in expected.items():
            h=hashlib.sha256(); size=0
            with z.open(n) as src,modelzip.open(n.removeprefix("assets/"),"w",force_zip64=True) as dst:
                while b:=src.read(1024*1024):
                    h.update(b);size+=len(b);dst.write(b)
            assert size==f["bytes"] and h.hexdigest()==f["sha256"],n
            print("MODEL_SPLIT_VERIFIED",n,size,h.hexdigest(),flush=True)
    with zipfile.ZipFile(a.base/"base-lite.apk","w",allowZip64=True) as out:
        for i in z.infolist():
            n=i.filename
            if sig(n) or n.startswith("assets/models/"):continue
            if n=="assets/model-manifest.json":
                out.writestr(copy.copy(i),json.dumps(manifest,ensure_ascii=False,indent=2).encode("utf-8"))
            else:
                with z.open(i) as src,out.open(copy.copy(i),"w") as dst:shutil.copyfileobj(src,dst,1024*1024)
    (a.base/"classes.dex").write_bytes(z.read("classes.dex"))
with zipfile.ZipFile(a.apk) as old,zipfile.ZipFile(a.base/"base-lite.apk") as new:
    retained=[n for n in old.namelist() if not sig(n) and not n.startswith("assets/models/") and n!="assets/model-manifest.json"]
    assert all(old.getinfo(n).CRC==new.getinfo(n).CRC and old.getinfo(n).file_size==new.getinfo(n).file_size for n in retained)
    assert not any(n.startswith("assets/models/") for n in new.namelist())
    print("UNCHANGED_BASELINE_ENTRIES",len(retained))
    print("BASE_LITE_BYTES",(a.base/"base-lite.apk").stat().st_size)
    print("MODEL_ZIP_BYTES",a.models.stat().st_size)
