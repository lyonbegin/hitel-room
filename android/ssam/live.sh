set -ex
BT=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
python3 android/ssam/inject.py apk/ssam.apk unsigned.apk
"$BT/zipalign" -f -p 4 unsigned.apk live.apk
keytool -genkeypair -keystore ci.jks -storepass citemp123 -keypass citemp123 -alias ci -keyalg RSA -keysize 2048 -validity 2 -dname CN=ci
for f in live.apk apk/tests.apk; do "$BT/apksigner" sign --ks ci.jks --ks-pass pass:citemp123 "$f"; done
adb install live.apk
adb install -t apk/tests.apk
mkdir -p out
adb shell am instrument -w -r -e live 1 -e class com.hitel.ssam.LiveTest com.hitel.ssam.test/androidx.test.runner.AndroidJUnitRunner | tee out/test.txt
adb pull /sdcard/Android/data/com.hitel.ssam/files/. out/ || true
rm -f live.apk unsigned.apk ci.jks
grep -F 'OK (' out/test.txt
