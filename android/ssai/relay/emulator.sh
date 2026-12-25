#!/bin/bash
# A customer's Chrome calls SSAI in the emulator through the relay with a real Postgres.
cd "$(dirname "$0")"
python3 build.py; sudo ./db.sh /tmp/ssaidb 5544
adb reverse tcp:4800 tcp:4800; adb logcat -c
adb shell am instrument -w -r -e link http://127.0.0.1:4800 -e class com.hitel.ssai.LinkTest com.hitel.ssai.test/androidx.test.runner.AndroidJUnitRunner > instrumentation-link.txt & A=$!
node emulator.mjs; S=$?
wait $A; tail -30 instrumentation-link.txt
adb logcat -d -s SsaiLink SsaiFace LinkTest AndroidRuntime:E org.webrtc.Logging:E > link-log.txt; tail -70 link-log.txt
# The desk: accounts, versions, inquiries and shared skills, with the same server on a fresh database.
sudo ./db.sh /tmp/ssaidb-desk 5546; sed -i s/5544/5546/ desk.mjs; adb reverse tcp:4802 tcp:4802; adb reverse tcp:4803 tcp:4803
node desk.mjs > desk.txt 2>&1 & D=$!
adb shell am instrument -w -r -e desk http://127.0.0.1:4802 -e class com.hitel.ssai.DeskTest com.hitel.ssai.test/androidx.test.runner.AndroidJUnitRunner > instrumentation-desk.txt; kill $D; cat desk.txt; tail -30 instrumentation-desk.txt
adb pull /sdcard/Android/data/com.hitel.ssai/files/ evidence > /dev/null 2>&1
grep -F 'OK (2 tests)' instrumentation-link.txt && [ $S = 0 ] && grep -F 'OK (1 test)' instrumentation-desk.txt && grep -F 'ALL OK' desk.txt
