#!/usr/bin/env bash
set -euo pipefail
mkdir -p runtime-evidence
trap 'adb logcat -d -v threadtime > runtime-evidence/logcat.txt || true; adb exec-out screencap -p > runtime-evidence/final.png || true' EXIT
(cd ebook-preview-build && sha256sum -c apk.sha256)
adb shell getprop ro.build.version.sdk | tee runtime-evidence/api.txt
adb shell getprop ro.product.cpu.abilist | tee runtime-evidence/abi.txt
adb install -r ebook-preview-build/HITEL-Ebook-UI-Preview.apk | tee runtime-evidence/install.txt
grep -Fxq Success runtime-evidence/install.txt
adb shell am start -W -n com.hitel.ebookuipreview/.PreviewActivity | tee runtime-evidence/launch.txt
grep -q 'Status: ok' runtime-evidence/launch.txt
for n in $(seq 1 15); do
  adb shell uiautomator dump /sdcard/hitel-preview.xml >/dev/null
  adb pull /sdcard/hitel-preview.xml runtime-evidence/home.xml >/dev/null
  if grep -q '전자책 UI 비교' runtime-evidence/home.xml; then break; fi
  sleep 1
done
python3 - <<'PY'
import xml.etree.ElementTree as ET
root=ET.parse("runtime-evidence/home.xml").getroot()
texts=[n.get("text","") for n in root.iter("node")]
assert any("전자책 UI 비교" in t for t in texts), texts
assert any("교보문고" in t for t in texts), texts
print("PREVIEW_HOME_LAUNCH_PASS")
PY
adb exec-out screencap -p > runtime-evidence/home.png
echo 'Only prototype install/launch/home assertion. Eight original UIs and resource inflation NOT VERIFIED.' | tee runtime-evidence/scope.txt
