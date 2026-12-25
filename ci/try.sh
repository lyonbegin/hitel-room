#!/usr/bin/env bash
# The real Gemma 4 on the emulator's processor, playing the real game. Slow, but the same model and the same path as on a phone.
set -uo pipefail
P=com.hitel.space; A="adb shell am start -W -n $P/.MainActivity"
adb install -r apk/app-debug.apk
adb logcat -G 16M; adb shell svc power stayon true; adb shell wm dismiss-keyguard; adb shell settings put global hide_error_dialogs 1
$A; sleep 25; adb exec-out screencap -p > 1-first.png
adb push gemma.litertlm /sdcard/Android/data/$P/files/gemma-4-E2B-it.litertlm | tail -1
adb shell ls -l /sdcard/Android/data/$P/files/
adb shell am force-stop $P; $A
for i in $(seq 1 60); do adb logcat -d -s SpaceGemma:I | grep -q "ready in" && break; sleep 5; done
adb logcat -d -s SpaceGemma:V | tail -5
js(){ adb shell "am start -n $P/.MainActivity --es js '$1'" > /dev/null; }
# drawing is stopped so that the processor is left to Gemma; the clock, the rules and the questions run as they are
js 'const g=gemma;window.gemma=(i,t,e,m)=>{const r=T_.AI.cur;g(i,t,e,m);const a=r&&T_.AI.ans.get(r.s);console.log("PICK "+(m/1000).toFixed(1)+" ["+(a&&a.s)+"] <= "+t)}'
js 'T_.stop();document.getElementById("a0")?.click();[1,12].forEach(s=>{T_.met(s);T_.send(s,1)});let L=5;setInterval(()=>{T_.adv(Date.now());for(const c of T_.S().c)if(c.n>0&&c.m.ask&&L>0){L--;T_.lend(c.s)}},200)'
for i in $(seq 1 3); do sleep 180; js 'console.log("N "+T_.AI.n+" bad "+T_.AI.bad+" late "+T_.AI.late+" ms "+Math.round(T_.AI.ms)+" pcs "+T_.S().b[1])'; sleep 1; adb logcat -d -v brief -s SpaceGemma:I SpaceWeb:I | grep -E 'answer|"N |ERROR|N [0-9]' | tail -3 | cut -c1-300; done
js 'T_.start();T_.go(1)'; sleep 40; adb exec-out screencap -p > 2-play.png
js 'T_.view(T_.AI.say?.s??0)'; sleep 40; adb exec-out screencap -p > 3-one.png
js 'T_.stop();T_.diary().split("\n").forEach(l=>console.log("D "+l))'; sleep 8
js 'console.log("STORY "+T_.story(T_.S().c[0],T_.menu(T_.S().c[0])))'; sleep 3
adb logcat -d -v brief -s SpaceGemma:V SpaceWeb:V AndroidRuntime:E > log.txt
python3 -c "
from PIL import Image
for f in ('1-first.png','2-play.png','3-one.png'):
    i=Image.open(f).convert('RGB');w,h=i.size;s=i.resize((90,200));print('SHOT',f,w,h,'colours',len(set(s.getdata())),'top',i.getpixel((w//2,60)),'middle',i.getpixel((w//2,h//2)),'bottom',i.getpixel((w//2,h-60)))"
echo "=== LOG"; grep -v "SpaceWeb.*INFO.*three" log.txt | cut -c1-1200; echo "=== END"
grep -c "answer" log.txt; grep "SpaceWeb.*N " log.txt | tail -6
adb logcat -d -b crash > crash.txt; test ! -s crash.txt || head -40 crash.txt
test "$(grep -c 'SpaceGemma.*answer.*|' log.txt)" -ge 5
