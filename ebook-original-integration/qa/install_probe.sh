#!/usr/bin/env bash
set -euxo pipefail
adb shell getprop sys.boot_completed | tee environment-evidence/boot.txt
grep -qx 1 environment-evidence/boot.txt
adb shell getprop ro.product.cpu.abilist | tee environment-evidence/abi.txt
adb shell getprop ro.dalvik.vm.native.bridge | tee environment-evidence/native-bridge.txt
adb install -r /tmp/ebook-sdk-probe/probe.apk | tee environment-evidence/install.txt
grep -q Success environment-evidence/install.txt
adb shell am start -W -n kr.hitel.integration.envprobe/.Probe | tee environment-evidence/launch.txt
adb logcat -d -s HITEL_ENV_PROBE:I | tee environment-evidence/logcat.txt
grep -q ACTIVITY_STARTED environment-evidence/logcat.txt
adb shell pm path kr.hitel.integration.envprobe | tee environment-evidence/package.txt
