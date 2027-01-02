"""Report actual JUnit results by task, without implying agency or full workflow success."""
import argparse
import csv
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET

CASE = re.compile(r"\[(B\d{3})\|([^|\]]+)\|([^|\]]+)\]")
CLASS = "BizBusinessOutcomeMatrixTest"
PREPARATION = {"applicant-draft", "ad-preparation", "action-plan", "legal-draft", "dossier", "survey-form", "hire-plan", "hire-post"}

def category(scenario):
    if scenario == "input-contract":
        return "input"
    if scenario == "local-handoff":
        return "handoff"
    if scenario in {"human-event-record", "receipt-integrity"}:
        return "record_integrity"
    if scenario in PREPARATION:
        return "preparation"
    return "outcome"

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--catalog", type=Path, default=Path("app/src/main/assets/biz/catalog.json"))
    parser.add_argument("--results", type=Path, default=Path("app/build/test-results/testDebugUnitTest"))
    parser.add_argument("--out", type=Path, default=Path("app/build/reports/tests/biz-outcomes"))
    args = parser.parse_args()
    tasks = json.loads(args.catalog.read_text(encoding="utf-8"))
    by_id = {t["id"]: t for t in tasks}
    errors, cases, sequences, industries = [], {}, {}, {}
    for path in sorted(args.results.rglob("TEST-*.xml")):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError as exc:
            errors.append(f"{path}: {exc}")
            continue
        for case in root.iter("testcase"):
            name, cls = case.get("name", ""), case.get("classname", "")
            if "BizPermitCaseMatrixTest" in cls:
                match = re.search(r"\[([A-Z][A-Z0-9]{1,9}-[0-9]{4,6})\]", name) or re.search(r"\[([A-Z][A-Z0-9]{1,9}-[0-9]{4,6})\]", cls)
                if not match:
                    errors.append(f"Unrecognized industry test: {cls} {name}")
                    continue
                key = match.group(1)
                if key in industries:
                    errors.append(f"Duplicate industry test: {key}")
                industries[key] = "FAILED" if case.find("failure") is not None or case.find("error") is not None else ("SKIPPED" if case.find("skipped") is not None else "PASSED")
                continue
            if "BizPreparationFlowMatrixTest" in cls:
                match = re.search(r"\[(B\d{3})\]", name) or re.search(r"\[(B\d{3})\]", cls)
                if not match or match.group(1) not in by_id:
                    errors.append(f"Unrecognized local preparation sequence: {cls} {name}")
                    continue
                tid = match.group(1)
                if tid in sequences:
                    errors.append(f"Duplicate local preparation sequence: {tid}")
                sequences[tid] = "FAILED" if case.find("failure") is not None or case.find("error") is not None else (
                    "SKIPPED" if case.find("skipped") is not None else "PASSED")
                continue
            if CLASS not in cls:
                continue
            match = CASE.search(name) or CASE.search(cls)
            if not match:
                errors.append(f"Unrecognized matrix case: {cls} {name}")
                continue
            task, tool, scenario = match.groups()
            if task not in by_id or (tool != "common" and tool not in by_id[task]["allowed_tools"]):
                errors.append(f"Undeclared case: {match.group(0)}")
                continue
            status = "FAILED" if case.find("failure") is not None or case.find("error") is not None else (
                "SKIPPED" if case.find("skipped") is not None else "PASSED")
            key = (task, tool, scenario)
            if key in cases:
                errors.append(f"Duplicate result: {key}")
            cases[key] = status

    rows = []
    for t in tasks:
        tid = t["id"]
        evidence = [(tool, scenario, result) for (task, tool, scenario), result in cases.items() if task == tid]
        row = {"task_id": tid, "task_name": t["name"], "domain": t["domain"],
               "input_contract": cases.get((tid, "common", "input-contract"), "NOT_RUN"),
               "declared_tools": len(t["allowed_tools"]),
               "distinct_tools_passed": len({tool for tool, scenario, result in evidence if tool != "common" and result == "PASSED"}),
               "failed": sum(result == "FAILED" for _, _, result in evidence),
               "skipped": sum(result == "SKIPPED" for _, _, result in evidence),
               "local_preparation_sequence": sequences.get(tid, "NOT_RUN"),
               "workflow_end_to_end": "NOT_RUN", "agency_submission": "NOT_RUN"}
        for group in ("outcome", "preparation", "handoff", "record_integrity"):
            row[group + "_passed"] = sum(category(s) == group and result == "PASSED" for _, s, result in evidence)
        rows.append(row)
    summary = {"tasks": len(rows), "matrix_cases_observed": len(cases),
               "passed": sum(s == "PASSED" for s in cases.values()),
               "failed": sum(s == "FAILED" for s in cases.values()),
               "skipped": sum(s == "SKIPPED" for s in cases.values()),
               "input_tasks_passed": sum(r["input_contract"] == "PASSED" for r in rows),
               "local_outcome_tasks_passed": sum(r["outcome_passed"] > 0 for r in rows),
               "preparation_tasks_passed": sum(r["preparation_passed"] > 0 for r in rows),
               "handoff_tasks_passed": sum(r["handoff_passed"] > 0 for r in rows),
               "record_integrity_tasks_passed": sum(r["record_integrity_passed"] > 0 for r in rows),
               "procedure_reconciliations_passed": sum(v == "PASSED" and s == "procedure-reconciliation" for (_,_,s),v in cases.items()),
               "registry_reconciliations_passed": sum(v == "PASSED" and s == "registry-reconciliation" for (_,_,s),v in cases.items()),
               "industry_case_tests_passed": sum(s == "PASSED" for s in industries.values()),
               "industry_case_tests_failed": sum(s == "FAILED" for s in industries.values()),
               "specialized_ad_plans_passed": sum(v == "PASSED" and s == "ad-specialized-plan" for (_,_,s),v in cases.items()),
               "no_local_outcome_tasks": sum(r["outcome_passed"] == 0 for r in rows),
               "local_preparation_sequences_passed": sum(s == "PASSED" for s in sequences.values()),
               "local_preparation_sequences_failed": sum(s == "FAILED" for s in sequences.values()),
               "local_preparation_sequences_skipped": sum(s == "SKIPPED" for s in sequences.values()),
               "local_preparation_sequences_not_run": len(rows) - len(sequences),
               "workflow_end_to_end_verified": 0, "agency_submission_verified": 0,
               "declared_task_tool_pairs": sum(r["declared_tools"] for r in rows),
               "observed_passed_task_tool_pairs": sum(r["distinct_tools_passed"] for r in rows)}
    if len(by_id) != len(tasks):
        errors.append("Duplicate catalog task IDs")
    if summary["input_tasks_passed"] != len(rows):
        errors.append("Not every task passed its input-contract scenario")
    if summary["local_preparation_sequences_passed"] != len(rows):
        errors.append("Not every task passed its simulated local preparation sequence")
    if summary["specialized_ad_plans_passed"] != 10:
        errors.append("Not every specialized advertising planning scenario passed")
    if summary["procedure_reconciliations_passed"] != 11:
        errors.append("Not every procedure reconciliation passed")
    if summary["registry_reconciliations_passed"] != 7:
        errors.append("Not every registry reconciliation passed")
    if summary["industry_case_tests_passed"] != 899:
        errors.append("Not all 899 industry case tests passed")
    if not summary["local_outcome_tasks_passed"]:
        errors.append("No local outcomes passed")
    if summary["failed"] or summary["skipped"]:
        errors.append("Matrix has failed or skipped scenarios")
    args.out.mkdir(parents=True, exist_ok=True)
    with (args.out / "tasks.csv").open("w", newline="", encoding="utf-8-sig") as f:
        writer = csv.DictWriter(f, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)
    (args.out / "results.json").write_text(json.dumps({"summary": summary, "errors": errors, "tasks": rows,
        "cases": [{"task_id": t, "tool": n, "scenario": s, "status": v} for (t,n,s),v in sorted(cases.items())]},
        ensure_ascii=False, indent=2), encoding="utf-8")
    md = ["# SSAI Biz outcome verification", "", "Local test evidence only. Preparation sequences simulate user confirmations; Android UI, live agency screens, all agency submissions and full domain workflows are NOT_RUN.", "",
          "| Metric | Count |", "|---|---:|"] + [f"| {k} | {v} |" for k,v in summary.items()]
    md += ["", "## Tasks without verified local outcomes", "", ", ".join(r["task_id"] for r in rows if not r["outcome_passed"]) or "None",
           "", "## Verification errors", ""] + (errors or ["None"])
    report = "\n".join(md) + "\n"
    (args.out / "summary.md").write_text(report, encoding="utf-8")
    print(report)
    return int(bool(errors))

if __name__ == "__main__":
    raise SystemExit(main())
