#!/usr/bin/env bash
# Builds أذكار السامي (com.moaz.azkar) into out/azkari.apk
# Needs: JDK 11+, Android SDK with build-tools 33.0.2 and platform android-33.
set -e

SDK="${ANDROID_SDK_ROOT:-$HOME/android/sdk}"
BT="$SDK/build-tools/${BUILD_TOOLS:-33.0.2}"
AJ="$SDK/platforms/android-${PLATFORM:-33}/android.jar"
VERSION_CODE="${VERSION_CODE:-4}"
VERSION_NAME="${VERSION_NAME:-1.3}"

cd "$(dirname "$0")"
rm -rf out; mkdir -p out/gen out/classes out/dex

AOPT=""
if [ -n "$(ls -A assets 2>/dev/null)" ]; then AOPT="-A assets"; fi

"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -o out/base.apk -I "$AJ" --manifest AndroidManifest.xml --java out/gen $AOPT out/res.zip \
  --min-sdk-version 24 --target-sdk-version 33 --version-code "$VERSION_CODE" --version-name "$VERSION_NAME"
javac -encoding UTF-8 --release 8 -cp "$AJ" -d out/classes $(find src out/gen -name '*.java')
"$BT/d8" --release --lib "$AJ" --min-api 24 --output out/dex $(find out/classes -name '*.class')
cp out/base.apk out/unsigned.apk
(cd out/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 out/unsigned.apk out/aligned.apk

# Signing is optional. Export KEYSTORE, KEY_ALIAS, KS_PASS and KEY_PASS to sign.
if [ -n "${KEYSTORE:-}" ] && [ -n "${KS_PASS:-}" ]; then
  "$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "${KEY_ALIAS:-azkar}" \
    --ks-pass env:KS_PASS --key-pass "env:${KEY_PASS_VAR:-KS_PASS}" \
    --out out/azkari.apk out/aligned.apk
  "$BT/apksigner" verify out/azkari.apk
else
  cp out/aligned.apk out/azkari.apk
  echo "No KEYSTORE/KS_PASS set: out/azkari.apk is unsigned and will not install."
fi
ls -l out/azkari.apk
