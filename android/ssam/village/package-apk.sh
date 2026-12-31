#!/usr/bin/env bash
# Build the existing SSAM app. The signing key stays outside the source tree.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME}"
: "${SSAM_MONSTERS_KEY:?Point to the original private SSAM Monsters test keystore}"
: "${SSAM_MONSTERS_STOREPASS:?Set the private keystore password in the environment}"
export SSAM_MONSTERS_STOREPASS
cert=e35d3ff3aa737696089a3c129cd229aa6d9834cce3a79ea8865b38e02c1b8652
key=$(realpath "$SSAM_MONSTERS_KEY")
actual=$(keytool -exportcert -keystore "$key" -storepass:env SSAM_MONSTERS_STOREPASS -alias androiddebugkey | sha256sum | cut -d' ' -f1)
[[ "$actual" == "$cert" ]] || { echo 'Incorrect SSAM signing key' >&2; exit 1; }
tools="$ANDROID_HOME/build-tools/36.0.0"
if [[ $# == 0 ]]; then
  (
    cd village
    if [[ ! -d node_modules ]]; then npm install --no-audit --no-fund; fi
    node build.mjs
  )
  gradle --build-cache --console=plain -PssamSide=monsters -PssamAbi=arm64-v8a :app:assembleDebug
  set -- app/build/outputs/apk/debug/app-debug.apk
fi
input=$1
out=app/build/outputs/monsters/SSAM-Village-Mons.apk
mkdir -p "$(dirname "$out")"
"$tools/aapt" dump badging "$input" > "$out.info"
grep -q "^package: name='com.hitel.ssam.monsters'" "$out.info"
"$tools/apksigner" sign --ks "$key" --ks-key-alias androiddebugkey --ks-pass env:SSAM_MONSTERS_STOREPASS --out "$out" "$input"
"$tools/apksigner" verify --verbose --print-certs "$out" > "$out.verify"
grep -F "Signer #1 certificate SHA-256 digest: $cert" "$out.verify"
sha256sum "$out"
