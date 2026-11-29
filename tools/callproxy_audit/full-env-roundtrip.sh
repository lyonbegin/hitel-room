#!/usr/bin/env bash
set -uo pipefail
mkdir -p evidence
exec > >(tee -a evidence/environment.log) 2>&1
fail=0
mark(){ printf '%s=%s\n' "$1" "$2" | tee -a evidence/status.env; }
step(){ local label="$1"; shift; if "$@"; then mark "$label" PASS; return 0; else mark "$label" FAIL; fail=1; return 1; fi; }
wait_boot(){
  timeout 60 adb wait-for-device || return 1
  for i in $(seq 1 120); do
    [ "$(timeout 8 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && return 0
    sleep 2
  done
  return 1
}
root_adb(){ adb root && wait_boot && adb shell id | grep -q 'uid=0'; }
root_magisk(){ adb shell su -c id | tee evidence/magisk-id.txt | grep -q 'context=u:r:magisk:s0'; }
native_bridge(){ adb shell getprop ro.product.cpu.abilist | tee evidence/abi.txt | grep -q arm64-v8a && adb shell getprop ro.dalvik.vm.native.bridge | tee evidence/native-bridge.txt | grep -q libndk_translation.so; }
step EMULATOR_BOOT wait_boot || exit 1
step ARM64_NATIVE_BRIDGE native_bridge || true
step ADB_ROOT root_adb || true
if step MAGISK_INSTALL .callproxy-tools/avdroot root --magisk .callproxy-tools/Magisk.apk --yes --timeout 8m && step MAGISK_BOOT wait_boot && step MAGISK_ROOT root_magisk; then
  adb push .callproxy-tools/LSPosed.zip /data/local/tmp/cpa-lsposed.zip
  step LSPOSED_INSTALL adb shell su -c 'magisk --install-module /data/local/tmp/cpa-lsposed.zip' || true
  # Historical working approach: run a standalone Android shell script, not nested SQL in an inline adb command.
  cat > .callproxy-tools/enable-zygisk.sh <<'ZZ'
#!/system/bin/sh
magisk --sqlite "INSERT OR REPLACE INTO settings (key,value) VALUES ('zygisk',1);" || exit 1
magisk --sqlite "SELECT value FROM settings WHERE key='zygisk';"
ZZ
  adb push .callproxy-tools/enable-zygisk.sh /data/local/tmp/cpa-enable-zygisk.sh
  step ZYGISK_ENABLE adb shell su -c 'sh /data/local/tmp/cpa-enable-zygisk.sh' || true
  timeout 25 adb reboot || true
  step POST_ZYGISK_REBOOT wait_boot || exit 1
  step POST_ZYGISK_MAGISK_ROOT root_magisk || true
  step LSPOSED_MODULE_PRESENT adb shell su -c 'ls -ld /data/adb/modules/zygisk_lsposed' || true
  # Install the lab helper only. Do not configure target scope or attach to the tested APK.
  step APPPEALING_INSTALL adb install -r .callproxy-tools/apppealing.apk || true
else
  mark LSPOSED_INSTALL SKIPPED_NO_MAGISK
  mark ZYGISK_ENABLE SKIPPED_NO_MAGISK
fi
if step FRIDA_ADB_ROOT root_adb; then
  adb push .callproxy-tools/frida-server /data/local/tmp/cpa-frida-server
  adb shell chmod 755 /data/local/tmp/cpa-frida-server
  step FRIDA_SERVER_START adb shell '/data/local/tmp/cpa-frida-server -D' || true
  sleep 3
  step FRIDA_CLIENT_LIST timeout 30 .callproxy-tools/venv/bin/frida-ps -U || true
fi
# Independent install-and-launch evidence, even if optional lab setup failed.
step ROUNDTRIP_LAUNCH bash build/callproxy/launch-test.sh || true
cat evidence/status.env
exit "$fail"
