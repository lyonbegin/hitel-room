#!/usr/bin/env bash
set -euo pipefail
cd ebook-native-module-smoke
mkdir -p evidence
collect() {
  adb logcat -d > evidence/logcat.txt || true
  adb shell dumpsys activity activities > evidence/activity.txt || true
  adb exec-out screencap -p > evidence/screen.png || true
}
trap collect EXIT
adb shell getprop ro.product.cpu.abi > evidence/emulator-abi.txt
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell am start -W -n com.hitel.ebookmodules/.MainActivity | tee evidence/start.txt
for i in $(seq 1 60); do
  adb logcat -d -s EBOOK_MODULE_SMOKE:I > evidence/module.log
  if grep -q PDF_MODULE_SMOKE_FAIL evidence/module.log; then cat evidence/module.log; exit 1; fi
  if grep -q PDF_MODULE_SMOKE_PASS evidence/module.log; then
    cat evidence/module.log
    grep -q 'PDF_LOAD pages=2' evidence/module.log
    grep -q 'PDF_RENDER pages=2' evidence/module.log
    grep -q 'PDF_PAGE page=1 count=2' evidence/module.log
    sleep 2
    exit 0
  fi
  sleep 1
done
cat evidence/module.log
exit 1
