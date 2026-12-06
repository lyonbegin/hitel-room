#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
TOOLS="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
mkdir -p build/gen build/classes build/dex
"$TOOLS/aapt2" compile --dir res -o build/res.zip
"$TOOLS/aapt2" link -I "$JAR" --manifest AndroidManifest.xml --java build/gen -A assets -o build/resources.apk build/res.zip
javac -encoding UTF-8 -source 8 -target 8 -classpath "$JAR" -d build/classes $(find src build/gen -name '*.java')
"$TOOLS/d8" --lib "$JAR" --min-api 23 --output build/dex $(find build/classes -name '*.class')
cp build/resources.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$TOOLS/zipalign" -f 4 build/unsigned.apk build/aligned.apk
keytool -genkeypair -keystore build/preview-key.jks -storepass android -keypass android -alias preview -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=HITEL UI Preview' -noprompt >/dev/null 2>&1
"$TOOLS/apksigner" sign --ks build/preview-key.jks --ks-pass pass:android --key-pass pass:android --out build/HITEL_Education_UI_Preview.apk build/aligned.apk
"$TOOLS/apksigner" verify --verbose build/HITEL_Education_UI_Preview.apk
sha256sum build/HITEL_Education_UI_Preview.apk > build/SHA256.txt
