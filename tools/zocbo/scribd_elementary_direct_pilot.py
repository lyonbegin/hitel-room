#!/usr/bin/env python3
"""Public Scribd direct-search pilot; reuses the November 10 search engine.
Only public search-result titles and links. Stop on a challenge or rate limit.
No PDF retrieval, login, alternative index, or challenge bypass.
"""
import csv
import json
from pathlib import Path
from collections import Counter
from playwright.sync_api import sync_playwright
from scribd_series_audit import crawl_one, url, write_csv

OUT = Path("scribd-elementary-direct")
OUT.mkdir(exist_ok=True)
manifest = Path(__file__).with_name("scribd_elementary_direct_pilot_terms.csv")
with manifest.open(encoding="utf-8-sig", newline="") as f:
    terms = list(csv.DictReader(f))
assert len(terms) == 18
assert Counter(r["Grade"] for r in terms) == {str(i): 3 for i in range(1, 7)}

states, hits, unique = [], [], {}
def checkpoint():
    write_csv(OUT / "query_status.csv", states,
              ["query", "grade_hint", "category_hint", "search_url", "http", "status", "count"])
    write_csv(OUT / "search_hits.csv", hits,
              ["query", "grade_hint", "category_hint", "document_id", "title", "url"])
    write_csv(OUT / "all_raw_document_links.csv", list(unique.values()),
              ["document_id", "title", "url"])
    summary = {"planned_queries": len(terms), "attempted_queries": len(states),
               "accessible_with_links": sum(r["count"] > 0 for r in states),
               "blocked_or_rate_limited": sum(r["status"] == "BLOCKED" for r in states),
               "unique_document_ids": len(unique),
               "coverage_complete": False, "source": "Scribd direct public search",
               "pdf_downloads": 0}
    (OUT / "summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")
    print("DIRECT_SEARCH_SUMMARY", json.dumps(summary, ensure_ascii=False), flush=True)

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    for term in terms:
        q = term["Root_Search_Term"]
        r = crawl_one(browser, q)
        blocked = r["status"] == "CAPTCHA 차단" or r.get("http_status") in (401,403,429)
        docs = [] if blocked else r["documents"]
        state = {"query": q, "grade_hint": term["Grade"], "category_hint": term["Category"],
                 "search_url": url(q), "http": r.get("http_status"),
                 "status": "BLOCKED" if blocked else r["status"], "count": len(docs)}
        states.append(state)
        for doc in docs:
            record = {k: doc[k] for k in ("document_id", "title", "url")}
            hits.append({**record, "query": q, "grade_hint": term["Grade"], "category_hint": term["Category"]})
            old = unique.get(doc["document_id"])
            if old is None or len(record["title"]) > len(old["title"]):
                unique[doc["document_id"]] = record
        print("DIRECT_QUERY", json.dumps(state, ensure_ascii=False), flush=True)
        checkpoint()
        if blocked:
            print("STOP: access challenge or restriction; not retrying.", flush=True)
            break
    browser.close()
checkpoint()
