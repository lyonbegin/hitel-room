#!/usr/bin/env bash
# Signs the owner's APK. Every SSAI since 0.5.1 carries this one certificate; an APK with any other cannot be installed over it.
# Usage: SSAI_KEYS=<private folder with app.p12 and password.txt> TOOLS=<folder with apksigner.jar> bash sign.sh aligned.apk SSAI_x.y.z.apk
set -euo pipefail
CERT=e2f22bf2c76fcffb9aed3227a5b31cde22caa8f9eff4f3bde6f0f3361baf5e47
[ -f "$SSAI_KEYS/app.p12" ] || { echo "SSAI signing key not found. Ask the owner for the key backup; never make a new one." >&2; exit 1; }
out=$(mktemp -u).apk
java -jar "$TOOLS/apksigner.jar" sign --ks "$SSAI_KEYS/app.p12" --ks-type PKCS12 --ks-pass "file:$SSAI_KEYS/password.txt" --ks-key-alias ssai --out "$out" "$1"
java -jar "$TOOLS/apksigner.jar" verify --print-certs "$out" 2>/dev/null | grep -q "SHA-256 digest: $CERT" || { rm -f "$out"; echo "Wrong certificate. Nothing was made." >&2; exit 1; }
mv "$out" "$2"; echo "OK $2 ($CERT)"
