#!/usr/bin/env python3
"""Elementary Scribd PUBLIC search index supplement; metadata only.
Reuses query() from the verified middle/high catalog base; does not fetch any document or PDF.
A search hit is not a verified book, grade, edition or license.
"""
import argparse, csv, json, time
from pathlib import Path
from collections import Counter
from catalog_all_school_subjects import query

HERE = Path(__file__).resolve().parent

def read_csv(path):
    with Path(path).open(encoding="utf-8-sig", newline="") as f:
        return list(csv.DictReader(f))

def write_csv(path, columns, rows):
    with path.open("w", encoding="utf-8-sig", newline="") as f:
        w = csv.DictWriter(f, fieldnames=columns)
        w.writeheader()
        w.writerows(rows)

def existing_ids(path):
    if not path:
        return set()
    rows = read_csv(path)
    if not rows:
        raise ValueError("Existing catalog is empty")
    field = next((k for k in ("문서 ID", "문서ID", "document_id", "id") if k in rows[0]), None)
    if not field:
        raise ValueError("Existing catalog has no supported document ID column")
    return {str(r[field]).strip() for r in rows if r[field]}

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--manifest", type=Path, default=HERE/"scribd_elementary_search_terms.csv")
    p.add_argument("--existing", type=Path, help="Existing 18,109-ID CSV, only read, never modified")
    p.add_argument("--out", type=Path, default=Path("elementary-catalog"))
    p.add_argument("--offset", type=int, default=0)
    p.add_argument("--limit", type=int, default=10)
    p.add_argument("--pages", type=int, choices=range(1,6), default=1)
    p.add_argument("--delay", type=float, default=3.0)
    p.add_argument("--dry-run", action="store_true")
    args = p.parse_args()
    if args.offset < 0 or not 1 <= args.limit <= 50 or args.delay < 2.5:
        p.error("offset >= 0, 1 <= limit <= 50, delay >= 2.5 required")
    rows = read_csv(args.manifest)
    if len({r["Root_Search_Term"] for r in rows}) != len(rows):
        raise ValueError("Duplicate search term")
    # High-priority queries first, stable ordering within priority.
    rows.sort(key=lambda r: (int(r["Priority"]), int(r["No"])))
    active = rows[args.offset:args.offset+args.limit]
    known = existing_ids(args.existing)
    print(json.dumps({"manifest_terms":len(rows),"categories":dict(Counter(r["Category"] for r in rows)),
                      "batch_terms":len(active),"offset":args.offset,
                      "existing_ids":len(known),"dry_run":args.dry_run},ensure_ascii=False))
    if args.dry_run:
        return
    out = args.out / ("batch_%05d" % args.offset)
    out.mkdir(parents=True, exist_ok=True)
    # Always isolate output from the original catalog.
    attempts, docs = [], {}
    stopped = False
    for row in active:
        for page in range(args.pages):
            term = row["Root_Search_Term"]
            result = query(term, 1+10*page)
            attempts.append({"term":term,"page":page+1,"http":result["http"],
                             "error":result["error"],"hit_count":len(result["results"])})
            for doc_id,title in result["results"]:
                if not doc_id.isdigit():
                    continue
                item = docs.setdefault(doc_id,{"document_id":doc_id,"title":title,
                    "source_url":"https://www.scribd.com/document/"+doc_id,
                    "matched_terms":set(),"existing_18109":"unknown" if not args.existing else ("existing" if doc_id in known else "new"),
                    "validation_status":"metadata_only_needs_review"})
                item["matched_terms"].add(term)
                if len(title)>len(item["title"]):
                    item["title"]=title
            # A blocked, failed or non-RSS response is not proof of absence.
            # No retries, proxies, CAPTCHA solutions, or document content retrieval.
            if result["http"] in (401,403,429) or result["error"]:
                stopped = True
                break
            time.sleep(args.delay)
        if stopped:
            break
    output=[]
    for item in docs.values():
        item=dict(item)
        item["matched_terms"]="; ".join(sorted(item["matched_terms"]))
        output.append(item)
    write_csv(out/"attempts.csv",["term","page","http","error","hit_count"],attempts)
    write_csv(out/"candidates.csv",["document_id","title","source_url","matched_terms","existing_18109","validation_status"],output)
    summary={"attempts":len(attempts),"unique_candidates":len(output),"stopped_on_error":stopped,
             "known_ids_loaded":len(known),"new_ids":sum(x["existing_18109"]=="new" for x in output),
             "next_offset":args.offset+len(active) if not stopped else None,
             "scope":"public index metadata; no PDF; unverified candidates"}
    (out/"summary.json").write_text(json.dumps(summary,ensure_ascii=False,indent=2),encoding="utf-8")
    print(json.dumps(summary,ensure_ascii=False))
if __name__=="__main__":
    main()
