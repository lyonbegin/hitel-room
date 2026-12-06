#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Set ANDROID_HOME}}"
TOOLS="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
OUT="$PWD/build"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/assets"
# Original files can be supplied privately, organized as sources/0..7/*.apk.
if [[ -n "${PRIVATE_ASSETS:-}" ]]; then cp -a "$PRIVATE_ASSETS/." "$OUT/assets/"; fi
"$TOOLS/aapt2" link -o "$OUT/base.apk" --manifest AndroidManifest.xml -I "$JAR" -A "$OUT/assets"
javac --release 8 -cp "$JAR" -d "$OUT/classes" PreviewActivity.java
"$TOOLS/d8" --lib "$JAR" --min-api 30 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex"; zip -q "$OUT/base.apk" classes.dex)
"$TOOLS/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"
KEY="$OUT/preview.keystore"
if [[ ! -f "$KEY" ]]; then keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias preview -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=HITEL UI Preview"; fi
"$TOOLS/apksigner" sign --ks "$KEY" --ks-pass pass:android --key-pass pass:android --out "$OUT/HITEL-Ebook-UI-Preview.apk" "$OUT/aligned.apk"
"$TOOLS/apksigner" verify --verbose "$OUT/HITEL-Ebook-UI-Preview.apk"
sha256sum "$OUT/HITEL-Ebook-UI-Preview.apk" > "$OUT/apk.sha256"
