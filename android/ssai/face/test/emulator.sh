#!/bin/bash
# 에뮬레이터 안의 SSAI 가 보내는 얼굴 영상을 밖의 크롬에서 확인한다.
cd "$(dirname "$0")"
PORT=3000 bun hitel-relay.tsx > relay.log 2>&1 & R=$!
adb shell pm grant com.hitel.ssai android.permission.CAMERA; adb shell pm grant com.hitel.ssai android.permission.SEND_SMS; adb shell pm grant com.hitel.ssai android.permission.POST_NOTIFICATIONS
adb logcat -c
adb shell am instrument -w -r -e relay http://10.0.2.2:3000 -e class com.hitel.ssai.FaceTest com.hitel.ssai.test/androidx.test.runner.AndroidJUnitRunner > instrumentation-face.txt & A=$!
node emulator.mjs; S=$?
wait $A; kill $R; cat instrumentation-face.txt | tail -30
adb logcat -d -s SsaiFace FaceTest AndroidRuntime:E > face-log.txt; tail -60 face-log.txt
adb pull /sdcard/Android/data/com.hitel.ssai/files/ evidence > /dev/null 2>&1
grep -F 'OK (2 tests)' instrumentation-face.txt && [ $S = 0 ]
