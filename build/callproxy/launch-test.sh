#!/usr/bin/env bash
set -euo pipefail
pkg=com.callproxy.assistant.s8
activity="$pkg/com.callproxy.demo.agent.ui.AgentActivity"
adb shell getprop > evidence/device-props.txt
launch_test() {
  local name="$1" apk="$2" rc=0
  adb logcat -c
  adb install "$apk" | tee "evidence/$name-install.txt" || rc=1
  if [ "$rc" -ne 0 ]; then echo "${name^^}_INSTALL=FAIL" >> evidence/status.env; return 1; fi
  echo "${name^^}_INSTALL=PASS" >> evidence/status.env
  adb shell am start -W -n "$activity" | tee "evidence/$name-launch.txt" || rc=1
  sleep 8
  adb shell pidof "$pkg" > "evidence/$name-pid.txt" || rc=1
  adb exec-out screencap -p > "evidence/$name-screen.png"
  adb logcat -d -v threadtime > "evidence/$name-logcat.txt"
  adb logcat -b crash -d > "evidence/$name-crash.txt"
  adb shell dumpsys activity activities > "evidence/$name-activities.txt"
  if grep -Eq 'Error:|Status: timeout' "evidence/$name-launch.txt"; then rc=1; fi
  if grep -Fq "$pkg" "evidence/$name-crash.txt"; then rc=1; fi
  if [ "$rc" -eq 0 ]; then echo "${name^^}_LAUNCH=PASS" >> evidence/status.env; else echo "${name^^}_LAUNCH=FAIL" >> evidence/status.env; fi
  return "$rc"
}
original=0
launch_test original build/callproxy/original.apk || original=1
adb uninstall "$pkg" | tee evidence/original-uninstall.txt
rebuilt=0
launch_test rebuilt build/callproxy/rebuilt.apk || rebuilt=1
cat evidence/status.env
test "$original" -eq 0 && test "$rebuilt" -eq 0
