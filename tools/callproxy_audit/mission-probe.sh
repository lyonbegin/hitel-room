#!/usr/bin/env bash
set -euo pipefail
mission="$1"
pkg=com.callproxy.assistant.s8
out=evidence/mission
mkdir -p "$out"
export OUT_DIR="$out" TARGET_PACKAGE="$pkg"
# Same environment as the verified baseline; do not alter the APK's security behavior.
bash tools/callproxy_audit/full-env-roundtrip.sh
adb uninstall "$pkg"
adb install -g build/callproxy/rebuilt.apk
adb shell am start -W -n "$pkg/com.callproxy.demo.agent.ui.AgentActivity" | tee "$out/launch.txt"
for i in $(seq 1 20); do
  adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep -F "$pkg/" > "$out/foreground.txt" && break
  sleep 2
done
test -s "$out/foreground.txt"
adb exec-out screencap -p > "$out/screen.png"
adb shell pidof "$pkg" | tr -d '\r' > "$out/pid.txt"
# A real Frida attach with a read-only metadata query, not just frida-ps.
# One retry with a fresh process if startup races the instrumentation connection.
for attempt in 1 2; do
  if timeout 45 .callproxy-tools/venv/bin/python tools/callproxy_audit/mission-probe.py "$mission" > "$out/probe-attempt-$attempt.log" 2>&1; then
    echo "ATTACH_ATTEMPT=$attempt" >> "$out/status.env"
    break
  fi
  if [ "$attempt" = 2 ]; then cat "$out/probe-attempt-$attempt.log"; exit 1; fi
  adb shell am force-stop "$pkg"
  adb shell am start -W -n "$pkg/com.callproxy.demo.agent.ui.AgentActivity" >/dev/null
  sleep 4
done
adb logcat -b crash -d > "$out/crash.txt"
adb shell pidof "$pkg" >/dev/null
if grep -Fq "$pkg" "$out/crash.txt"; then exit 1; fi
echo "$mission=PASS" | tee -a "$out/status.env"
