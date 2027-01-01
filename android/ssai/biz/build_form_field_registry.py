"""Generate historical field groups from the extracted v10 archive, not live portal fields."""
import csv,glob,json,collections,pathlib,sys
root=pathlib.Path(sys.argv[1])
references=pathlib.Path(sys.argv[2])
destination=pathlib.Path(sys.argv[3])
def rows(n):
    return list(csv.DictReader(open(glob.glob(str(root/(n+"*csv")))[0],encoding="utf-8-sig")))
sources=json.loads(references.read_text(encoding="utf-8"))["sources"]
fields=collections.defaultdict(list)
for r in rows("46"):
    s=r["서식ID"]
    if s in sources:fields[s].append(dict(id=r["항목ID"],page=r["PDF쪽"],group=r["영역"],label=r["기재항목·선택그룹"],kind=r["구분"],condition=r["적용조건"],basis=r["필요자료 출처"]))
for r in rows("54"):
    s=r["원본ID"]
    if s in sources:fields[s].append(dict(id=r["항목ID"],page=r["원본PDF쪽"],group=r["서식·화면명"],label=r["입력·출력·선택 항목"],kind=r["구분"],condition="",basis=""))
all_fields=[f for fs in fields.values() for f in fs]
assert len(all_fields)==len({f["id"] for f in all_fields})
destination.parent.mkdir(parents=True,exist_ok=True)
destination.write_text(json.dumps(dict(fields),ensure_ascii=False,separators=(",",":")),encoding="utf-8")
print("forms",len(fields),"field groups",len(all_fields))
