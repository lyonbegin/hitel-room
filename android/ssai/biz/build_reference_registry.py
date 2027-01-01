import csv, glob, json, re, hashlib, pathlib, urllib.parse, sys
root=pathlib.Path(sys.argv[1] if len(sys.argv)>1 else "v10")
def rows(n):return list(csv.DictReader(open(glob.glob(str(root/(n+"*csv")))[0],encoding="utf-8-sig")))
sources={}
def add(id,title,url,status,filename="",pages="",hash="",note=""):
    if not id:return
    entry=sources.setdefault(id,dict(id=id,title=title,url=url,status=status,pages=pages,sha256=hash,note=note))
    for k,v in [("title",title),("url",url),("status",status),("pages",pages),("sha256",hash),("note",note)]:
        if v and not entry[k]:entry[k]=v
    if filename and (root/filename).is_file():
        actual=hashlib.sha256((root/filename).read_bytes()).hexdigest()
        if hash and actual!=hash:raise ValueError((id,hash,actual))
        entry["sha256"]=actual
for r in rows("20"):add(r["서식ID"],r["서식명"],r["원본URL"],r["검증"],r["파일"],r["페이지"],r["SHA256"],r["사용 제한"])
for r in rows("26"):add(r["자료ID"],r["자료명"],r["원본URL"],r["다운로드검증"],r["파일"],r["쪽"],r["SHA256"],r["사용제한"])
for r in rows("33"):add(r["자료ID"],r["명칭"],r["URL"],r["상태"],r["경로"],r["쪽수"],note=r["보충설명"])
for r in rows("44"):add(r["id"],r["id"]+" 조사 원본",r["url"],r["status"],r["path"],r["pages"])
for r in rows("43"):
    id=r["근거ID"]
    if id in sources and sources[id]["title"]==id+" 조사 원본":
        sources[id]["title"]=r["서류"]
        sources[id]["note"]=r["서식번호·판본"]+"; "+r["주의"]
for r in rows("51"):add(r["자료ID"],r["원문제목"],r["URL"],r["열람범위"],note=r["한계"])
for r in rows("45"):
    id=r["서식ID"];add(id,r["명칭"],r["원본URL"],"PDF 부분 대조",r["원문파일"],r["전체쪽수"],r["원본SHA256"],r["기존판본주의"])
    sources[id]["comparedPages"]=r["이번대조쪽"]
for r in rows("55"):
    id=r["자료ID"];add(id,id+" 조사 원본","","9차 PDF 부분 대조",r["파일"],r["전체쪽수"],r["해시"])
    sources[id]["comparedPages"]=r["PDF쪽"]
for r in rows("60"):
    if r["원본ID"] in sources:sources[r["원본ID"]]["correction"]=r["정정"]
tasks={}
pattern=re.compile(r"(?<![A-Za-z0-9])(?:T9-\d{3}|[FMS]\d{3}|S\d{2})(?!\d)")
for r in rows("58"):
    tokens=list(dict.fromkeys(pattern.findall(r["8차_관련서식"]+";"+r["9차_실제근거"])))
    ids=[x for x in tokens if x in sources]
    missing=[x for x in tokens if x not in sources]
    urls=[u.strip() for u in r["9차_공개URL"].split(";") if u.strip().startswith("https://")]
    tasks[r["업무ID"]]=dict(ids=ids,unresolved=missing,urls=list(dict.fromkeys(urls)),level=r["확인수준"],remaining=r["추가검증"])
# Keep candidate links, not claims of current legal applicability.
used=set(x for t in tasks.values() for x in t["ids"])
selected={k:sources[k] for k in sorted(used)}
for s in selected.values():
    if s["url"] and urllib.parse.urlparse(s["url"]).scheme!="https":s["url"]=""
out=dict(version="2026-12-31-v10",tasks=tasks,sources=selected)
p=pathlib.Path(sys.argv[2] if len(sys.argv)>2 else "src/android/ssai/app/src/main/assets/biz/references.json")
p.parent.mkdir(parents=True,exist_ok=True)
p.write_text(json.dumps(out,ensure_ascii=False,separators=(",",":")),encoding="utf-8")
print("tasks",len(tasks),"sources",len(selected),"direct",sum(bool(t["ids"] or t["urls"]) for t in tasks.values()),"unresolved",sum(len(t["unresolved"]) for t in tasks.values()),"bytes",p.stat().st_size)
print("unresolved IDs",sorted(set(x for t in tasks.values() for x in t["unresolved"])))
