#!/usr/bin/env bash
# The real Gemma 4 on the emulator's processor, thinking for the real village. Slow, but the same app and the same path as on a phone.
set -uo pipefail
P=com.hitel.space.mind; A="adb shell am start -W -n $P/.MainActivity"
adb install -r apk/app-debug.apk; adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb logcat -G 16M; adb shell svc power stayon true; adb shell wm dismiss-keyguard; adb shell settings put global hide_error_dialogs 1
$A; for i in $(seq 1 40); do adb logcat -d -s SpaceVillage | grep -q "open on\|begin" && break; sleep 3; done
adb logcat -d -s SpaceVillage | tail -30; sleep 25; adb exec-out screencap -p > 1-first.png
js(){ adb shell "am start -n $P/.MainActivity --es js '$1'" > /dev/null; }
adb push gemma.litertlm /sdcard/Android/data/$P/files/gemma-4-E2B-it.litertlm | tail -1
adb shell am force-stop $P; $A
for i in $(seq 1 80); do adb logcat -d -s SpaceGemma:V | grep -q "ready in\|load" && break; sleep 5; done
adb logcat -d -s SpaceGemma:V | tail -8; sleep 20; adb exec-out screencap -p > 2-ready.png
js 'fetch("/api/speed",{method:"POST",headers:{"X-Space":"1"},body:JSON.stringify({speed:3})}).then(()=>fetch("/api/deploy",{method:"POST",headers:{"X-Space":"1"},body:JSON.stringify({id:"p0"})})).then(r=>r.text()).then(t=>console.log("DEPLOY "+t.slice(0,200)))'
sleep 20; adb shell input keyevent HOME                    # put away: the village must go on by itself
for i in $(seq 1 ${ROUNDS:-20}); do sleep 240; adb logcat -d -v brief -s SpaceThink:V | grep -v "^---" | tail -2 | cut -c1-420; adb shell dumpsys meminfo $P | grep -E "TOTAL PSS" ; adb shell pidof $P >/dev/null || { echo DEAD; break; }; done
n=$(adb logcat -d -s SpaceThink | grep -c "answer "); echo "앱을 내린 채로 한 생각: $n"
$A; sleep 40; adb exec-out screencap -p > 3-play.png
js 'space.view(space.S.c[0])'; sleep 25; adb exec-out screencap -p > 4-one.png
js 'space.CALLS()'; sleep 15; adb exec-out screencap -p > 5-calls.png
adb shell "run-as $P sh -c 'cd files/village/runs/* && tar cf - calls.jsonl feed.jsonl log.txt'" > record.tar; tar xf record.tar; zip -q record.zip calls.jsonl feed.jsonl log.txt
echo "=== THOUGHTS"; python3 - <<'PY'
import json
for l in open('calls.jsonl'):
    d=json.loads(l); print(d['sim'],'|',d['who'],'|',d['what'],'|',d['sec'],'s in',d['in'],'out',d['out'],'|',(d['output'] or str(d['calls']))[:500].replace('\n',' / '))
print('=== FEED')
for l in open('feed.jsonl'):
    d=json.loads(l); print(d['sim'],d['kind'],d['who'],(d.get('text') or '')[:300].replace('\n',' / '))
PY
echo "=== LOG"; tail -25 log.txt | cut -c1-300
adb logcat -d -v brief -s SpaceGemma:V SpaceThink:V SpaceVillage:V SpaceWeb:V python.stderr:V AndroidRuntime:E > log2.txt; mv log2.txt log.txt
adb logcat -d -b crash > crash.txt; test ! -s crash.txt || head -40 crash.txt
test "$n" -ge 5
