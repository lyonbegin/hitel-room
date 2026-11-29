#!/usr/bin/env bash
set -uo pipefail
mkdir -p reports/runtime
exec > >(tee -a reports/runtime/runtime.log) 2>&1
PKG=com.callproxy.assistant.s8
mark(){ echo "$1=$2" | tee -a reports/runtime/status.env; }
waitboot(){ timeout 60 adb wait-for-device && for i in $(seq 1 120); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && return 0; sleep 2; done; return 1; }
waitboot || { mark BOOT FAIL; exit 1; }
adb shell getprop ro.product.cpu.abilist; adb shell getprop ro.dalvik.vm.native.bridge
adb root || true
waitboot || { mark ROOT_BOOT FAIL; exit 1; }
if ! adb install -r build/callproxy/original.apk; then mark TARGET_INSTALL FAIL; exit 1; fi
mark TARGET_INSTALL PASS
if [ "$1" = apppealing ]; then
  if ! .callproxy-tools/avdroot root --magisk .callproxy-tools/Magisk.apk --yes --timeout 8m; then mark MAGISK FAIL; exit 1; fi
  waitboot || { mark MAGISK_BOOT FAIL; exit 1; }
  adb shell su -c id
  adb push .callproxy-tools/LSPosed.zip /data/local/tmp/callproxy-lsposed.zip
  adb shell su -c 'magisk --install-module /data/local/tmp/callproxy-lsposed.zip' || { mark LSPOSED FAIL; exit 1; }
  adb shell su -c "magisk --sqlite \"INSERT OR REPLACE INTO settings (key,value) VALUES ('zygisk',1);\"" || { mark ZYGISK FAIL; exit 1; }
  adb reboot || true
  waitboot || { mark ZYGISK_BOOT FAIL; exit 1; }
  adb install -r .callproxy-tools/apppealing.apk || { mark APPPEALING_INSTALL FAIL; exit 1; }
  mark APPPEALING_INSTALL PASS
  python3 tools/callproxy_audit/scope.py || { mark APPPEALING_SCOPE FAIL; exit 1; }
  mark APPPEALING_SCOPE PASS
  waitboot || { mark APPPEALING_BOOT FAIL; exit 1; }
fi
adb logcat -c || true
adb shell am start -n "$PKG/com.callproxy.demo.agent.ui.AgentActivity" || { mark LAUNCH FAIL; exit 1; }
sleep 12
adb shell pidof "$PKG" || { mark LIVE_PROCESS FAIL; adb logcat -d -t 300 > reports/runtime/logcat.txt; exit 1; }
mark LIVE_PROCESS PASS
if [ "$1" = frida ]; then
  adb push .callproxy-tools/frida-server /data/local/tmp/cpa-frida-server
  adb shell chmod 755 /data/local/tmp/cpa-frida-server
  adb shell '/data/local/tmp/cpa-frida-server -D'
  sleep 5
  .callproxy-tools/venv/bin/frida-ps -U || true
  mkdir -p build/frida-dump
  if timeout 240 .callproxy-tools/venv/bin/frida-dexdump -U -n "$PKG" -d -o build/frida-dump > reports/runtime/frida-dexdump.log 2>&1; then
    mark FRIDA_DEXDUMP_EXIT PASS
  else mark FRIDA_DEXDUMP_EXIT FAIL; fi
  python3 - <<'PY'
from pathlib import Path
import hashlib,json
files=[]
for p in Path("build/frida-dump").rglob("*"):
 if p.is_file():
  b=p.read_bytes()
  files.append({"name":p.name,"bytes":len(b),"magic":b[:8].hex(),"sha256":hashlib.sha256(b).hexdigest()})
Path("reports/runtime/frida-dex-manifest.json").write_text(json.dumps(files,indent=2))
print("FRIDA_DUMP_FILES",len(files))
PY
  rm -rf build/frida-dump
else
  adb shell su -c "ls -la /data/user/0/$PKG/apppeal_dump" > reports/runtime/apppealing-dump-list.txt 2>&1 || true
  adb shell su -c "find /data/adb/lspd/log -type f -name '*.log' -exec tail -100 {} \\;" > reports/runtime/lsposed-log.txt 2>&1 || true
  mark APPPEALING_DECRYPTION NOT_DEMONSTRATED
fi
adb logcat -d -t 1500 > reports/runtime/logcat.txt 2>&1 || true
adb shell am force-stop "$PKG" || true
