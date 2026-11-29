#!/usr/bin/env bash
set -uo pipefail
mkdir -p evidence/milestones
pkg=com.callproxy.assistant.s8
activity="$pkg/com.callproxy.demo.agent.ui.AgentActivity"
failed=0
emit(){
  local id="$1" status="$2" detail="$3"
  python3 - "$id" "$status" "$detail" <<'PY' >> evidence/milestones/events.jsonl
import json,sys,os,datetime
print(json.dumps(dict(milestone=sys.argv[1],status=sys.argv[2],detail=sys.argv[3],run_id=os.getenv("GITHUB_RUN_ID"),sha=os.getenv("GITHUB_SHA"),time=datetime.datetime.now(datetime.timezone.utc).isoformat())))
PY
  echo "MILESTONE $id $status $detail"
  printf '### %s — %s\n%s\n\n' "$id" "$status" "$detail" >> "$GITHUB_STEP_SUMMARY"
  if [[ "$status" == FAIL ]]; then failed=1; echo "::error title=$id::$detail"; else echo "::notice title=$id::$status $detail"; fi
  if [[ -n "$MILESTONE_WEBHOOK_URL" ]]; then
    tail -n 1 evidence/milestones/events.jsonl | curl --proto '=https' --max-time 10 --retry 1 -fsS -o /dev/null -H 'Content-Type: application/json' --data-binary @- "$MILESTONE_WEBHOOK_URL" || echo "::warning::Milestone delivery failed"
  fi
}
export MILESTONE_WEBHOOK_URL="${MILESTONE_WEBHOOK_URL:-}"
capture(){
  local tag="$1"
  adb exec-out screencap -p > "evidence/milestones/$tag.png"
  adb shell uiautomator dump /sdcard/cpa-window.xml >/dev/null 2>&1 && adb pull /sdcard/cpa-window.xml "evidence/milestones/$tag.xml" >/dev/null
  adb shell dumpsys activity activities > "evidence/milestones/$tag.activities.txt"
  adb shell dumpsys window > "evidence/milestones/$tag.window.txt"
  adb logcat -d -v threadtime > "evidence/milestones/$tag.logcat.txt"
  adb logcat -b crash -d > "evidence/milestones/$tag.crash.txt"
}
foreground(){
  adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep -F "$pkg/"
}
launch(){
  local tag="$1" apk="$2"
  adb uninstall "$pkg" >/dev/null 2>&1 || true
  adb logcat -c
  adb install -g "$apk" > "evidence/milestones/$tag.install.txt" || return 1
  adb shell am start -W -n "$activity" > "evidence/milestones/$tag.launch.txt" || return 1
  for i in $(seq 1 12); do
    foreground > "evidence/milestones/$tag.foreground.txt" && break
    sleep 2
  done
  sleep 4
  capture "$tag"
  foreground >/dev/null && adb shell pidof "$pkg" >/dev/null && ! grep -Fq "$pkg" "evidence/milestones/$tag.crash.txt"
}
# Reuse the proven environment bootstrap, including root and tool checks.
emit ENV START "Pinned API 34 environment bootstrap"
if bash tools/callproxy_audit/full-env-roundtrip.sh; then emit ENV PASS "Environment and basic roundtrip verified"; else emit ENV FAIL "Read environment.log; continue independent checks"; fi
emit M1 START "Original and rebuilt main-activity foreground check"
original=0; rebuilt=0
launch original build/callproxy/original.apk && original=1
launch rebuilt build/callproxy/rebuilt.apk && rebuilt=1
if [[ "$original" == 1 && "$rebuilt" == 1 ]]; then emit M1 PASS "Both foreground activities belong to target package"; else emit M1 FAIL "At least one APK did not reach foreground; see screenshots and activity logs"; fi
emit M2 START "Compare observable screen structure"
if python3 - <<'PY'
import xml.etree.ElementTree as E,json,pathlib
p=pathlib.Path("evidence/milestones")
def nodes(name):
 root=E.parse(p/(name+".xml"))
 return sorted(set((n.get("class",""),n.get("resource-id",""),n.get("package","")) for n in root.iter("node")))
a,b=nodes("original"),nodes("rebuilt")
r={"original_nodes":a,"rebuilt_nodes":b,"only_original":sorted(set(a)-set(b)),"only_rebuilt":sorted(set(b)-set(a))}
(p/"ui-comparison.json").write_text(json.dumps(r,indent=2))
assert a and b and a==b and any("com.callproxy.assistant.s8"==n[2] for n in a)
PY
then emit M2 PASS "Visible UI hierarchy matches; not full feature equivalence"; else emit M2 FAIL "UI difference or missing hierarchy; inspect ui-comparison.json"; fi
emit M3 START "Validate analysis tool connectivity"
if timeout 30 .callproxy-tools/venv/bin/frida-ps -U > evidence/milestones/frida-processes.txt && adb shell pm path com.october.apppealing > evidence/milestones/apppealing.txt && adb shell su -c 'ls -ld /data/adb/modules/zygisk_lsposed' > evidence/milestones/lsposed.txt; then
 emit M3 PARTIAL "Frida process enumeration and installed helpers verified; target instrumentation not established"
else emit M3 FAIL "Tool connectivity or installation check failed"; fi
emit M4 START "Map static Java native declarations, invokes, and ELF exports"
if python3 - <<'PY'
import pathlib,re,subprocess,json
p=pathlib.Path("evidence/milestones"); base=pathlib.Path("build/callproxy")
classes=decls=calls=0
with (p/"jni-declarations.tsv").open("w") as d,(p/"java-invokes.tsv").open("w") as c:
 for f in sorted((base/"smali").rglob("*.smali")):
  classes+=1; owner=method=""
  for i,line in enumerate(f.read_text(errors="replace").splitlines(),1):
   if line.startswith(".class "): owner=line.split()[-1]
   if line.startswith(".method "):
    method=line.split()[-1]
    if " native " in line:
     d.write(f"{owner}\t{method}\t{f.relative_to(base)}:{i}\n");decls+=1
   if re.match(r"\s*invoke-",line):
    c.write(f"{owner}\t{method}\t{line.strip()}\t{f.relative_to(base)}:{i}\n");calls+=1
for f in sorted(base.glob("*.so")):
 with (p/(f.name+".elf.txt")).open("w") as o:
  subprocess.run(["readelf","-h","-d","-Ws",str(f)],stdout=o,check=True)
(p/"static-counts.json").write_text(json.dumps(dict(classes=classes,native_declarations=decls,invoke_sites=calls)))
assert classes>0 and calls>0 and decls>0
PY
then emit M4 PARTIAL "Static JNI declarations, Java invoke sites and ELF symbols collected; dynamic dispatch not verified"; else emit M4 FAIL "Static index extraction failed"; fi
emit M5 START "Audio capability and application runtime state"
adb shell dumpsys audio > evidence/milestones/audio.txt
adb shell dumpsys media.audio_flinger > evidence/milestones/audio-flinger.txt
adb shell dumpsys package "$pkg" > evidence/milestones/package.txt
adb shell dumpsys telecom > evidence/milestones/telecom.txt
emit M5 NOT_TESTED "Audio enabled; end-to-end STT/AI/TTS requires confirmed test input, model and observable app controls; no live call made"
emit M6 START "Independent fresh installation and regression check"
if launch regression build/callproxy/rebuilt.apk; then emit M6 PARTIAL "Fresh rebuilt install reached foreground; no speculative app patch applied"; else emit M6 FAIL "Fresh rebuilt launch failed; inspect regression evidence"; fi
cat evidence/milestones/events.jsonl
exit "$failed"
