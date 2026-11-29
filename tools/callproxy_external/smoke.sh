#!/usr/bin/env bash
set -euo pipefail
pkg=com.callproxy.assistant.s8
component="$pkg/com.callproxy.demo.agent.ui.AgentActivity"
mkdir -p evidence
adb install -g "dist/$SIGNED_APK" | tee evidence/install.txt
adb shell am start -W -n "$component" | tee evidence/launch.txt
dump() {
  for i in 1 2 3; do
    adb shell uiautomator dump /sdcard/callproxy-lite-ui.xml >/dev/null 2>&1 && adb pull /sdcard/callproxy-lite-ui.xml evidence/ui.xml >/dev/null 2>&1 && return 0
    sleep 1
  done
  return 1
}
tap_text() {
  dump || return 1
  local coord
  coord=$(python3 - "$@" <<'PY'
import sys,re,xml.etree.ElementTree as ET
root=ET.parse('evidence/ui.xml')
for target in sys.argv[1:]:
    for n in root.iter('node'):
        if target not in [n.get('text',''),n.get('content-desc','')]:continue
        b=list(map(int,re.findall(r'\d+',n.get('bounds',''))))
        if len(b)==4 and b[2]>b[0] and b[3]>b[1]:
            print((b[0]+b[2])//2,(b[1]+b[3])//2);sys.exit(0)
sys.exit(1)
PY
  ) || return 1
  adb shell input tap $coord
}
contains_text() {
  dump || return 1
  python3 - "$1" <<'PY'
import sys,xml.etree.ElementTree as ET
root=ET.parse('evidence/ui.xml')
nodes=list(root.iter('node'))
# UIAutomator also returns views hidden under the onboarding overlay.
if any(n.get('resource-id','').endswith(':id/surface_onboarding') for n in nodes):sys.exit(1)
sys.exit(0 if any(sys.argv[1] in (n.get('text',''),n.get('content-desc','')) for n in nodes) else 1)
PY
}
screen() {
  adb exec-out screencap -p > "$1"
}
adb logcat -d -s HITEL_MODEL_IMPORT:I > evidence/model-attach.log
grep -E 'HOME_BUTTON_ATTACHED' evidence/model-attach.log
for i in $(seq 1 15); do
  contains_text "AI 모델 ZIP 선택" && break
  if tap_text "다음" "사용 시작" "나중에" "확인" "나중에 설정" "건너뛰기" "시작" "허용" "모두 허용"; then sleep 1; else sleep 1; fi
done
screen evidence/home.png
contains_text "AI 모델 ZIP 선택"
echo HOME_PICKER_BUTTON_VISIBLE=PASS | tee -a evidence/status.env
adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep -F "$pkg/" > evidence/foreground.txt
test -s evidence/foreground.txt
if [ -f dist/CallProxy_AI_Models.zip ]; then
  adb shell mkdir -p /sdcard/Download
  adb push dist/CallProxy_AI_Models.zip /sdcard/Download/CallProxy_AI_Models.zip | tee evidence/model-push.txt
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Download/CallProxy_AI_Models.zip >/dev/null || true
  tap_text "AI 모델 ZIP 선택"
  sleep 2
  adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' > evidence/picker-activity.txt || true
  screen evidence/picker.png
  grep -Ei "documentsui|filepicker|filemanager" evidence/picker-activity.txt || { dump || true; cp evidence/ui.xml evidence/picker-failed.xml; echo PICKER_NOT_FOREGROUND; exit 1; }
  if ! tap_text "CallProxy_AI_Models.zip"; then
    tap_text "Show roots" "Open navigation drawer" "루트 표시" "탐색 메뉴 열기" "Show navigation drawer" || true
    sleep 1
    tap_text "Downloads" "Download" "다운로드" || true
    sleep 1
    if ! tap_text "CallProxy_AI_Models.zip"; then
      dump || true
      cat evidence/ui.xml || true
      echo MODEL_PICKER_FILE_SELECTION_FAILED
      exit 1
    fi
  fi
  for i in $(seq 1 120); do
    adb logcat -d -s HITEL_MODEL_IMPORT:I > evidence/model-import.log
    grep -F 'MODEL_IMPORT_SUCCESS' evidence/model-import.log && break
    if grep -F 'IMPORT_FAILED' evidence/model-import.log; then cat evidence/model-import.log; exit 1; fi
    sleep 2
  done
  grep -F 'MODEL_IMPORT_SUCCESS 589439895' evidence/model-import.log
  test "$(grep -c MODEL_FILE_VERIFIED evidence/model-import.log)" -ge 5
  tap_text "확인" || true
  sleep 2
  adb shell am force-stop "$pkg"
  adb shell am start -W -n "$component" > evidence/restart.txt
  for i in $(seq 1 12); do contains_text "AI 모델 설치 완료" && break; sleep 1; done
  contains_text "AI 모델 설치 완료"
  echo MODEL_RESTART_PERSISTENCE=PASS | tee -a evidence/status.env
  adb install -r "dist/$SIGNED_APK" > evidence/update.txt
  adb shell am start -W -n "$component" > evidence/update-launch.txt
  for i in $(seq 1 12); do contains_text "AI 모델 설치 완료" && break; sleep 1; done
  contains_text "AI 모델 설치 완료"
  echo MODEL_UPDATE_PERSISTENCE=PASS | tee -a evidence/status.env
  screen evidence/model-ready.png
else
  echo MODEL_ZIP_IMPORT_NOT_REPEATED_BASELINE_REUSED | tee -a evidence/status.env
fi
adb logcat -b crash -d > evidence/crash.txt
! grep -Fq "$pkg" evidence/crash.txt
echo APK_SMOKE=PASS | tee -a evidence/status.env
