#!/bin/bash
# MetroRift native port build: javac + d8 + aapt2 + zipalign + apksigner
set -e
cd "$(dirname "$0")"

: "${ANDROID_SDK_ROOT:=${ANDROID_HOME:-}}"
if [ -z "$ANDROID_SDK_ROOT" ]; then
  echo "Set ANDROID_SDK_ROOT (or ANDROID_HOME) to your Android SDK path." >&2
  exit 1
fi
if [ -n "${JAVA_HOME:-}" ]; then
  PATH="$JAVA_HOME/bin:$PATH"
fi

SDK="$ANDROID_SDK_ROOT"
BT="$SDK/build-tools/${BUILD_TOOLS_VERSION:-34.0.0}"
ANDROID_JAR="$SDK/platforms/android-${ANDROID_PLATFORM:-34}/android.jar"
VERSION_NAME="${VERSION_NAME:-1.2}"
VERSION_CODE="${VERSION_CODE:-12}"
OUT="${OUT:-$PWD/MetroRift-v${VERSION_NAME}.apk}"
KEYSTORE_PATH="${KEYSTORE_PATH:-$PWD/metrorift.keystore}"
KEY_ALIAS="${KEY_ALIAS:-metrorift}"

if [ -z "${KEYSTORE_PASSWORD:-}" ]; then
  echo "Set KEYSTORE_PASSWORD for signing." >&2
  exit 1
fi
KEY_PASSWORD="${KEY_PASSWORD:-$KEYSTORE_PASSWORD}"

rm -rf build && mkdir -p build/classes build/dex
mapfile -d '' SOURCES < <(find src -type f -name '*.java' -print0)
if [ ${#SOURCES[@]} -eq 0 ]; then echo 'No Java sources found under src' >&2; exit 1; fi
javac -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR" -d build/classes "${SOURCES[@]}"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output build/dex \
  $(find build/classes -name '*.class')
"$BT/aapt2" link -o build/unsigned.apk -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME"
cd build/dex && zip -q -X -9 ../unsigned.apk classes.dex && cd ../..
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk

if [ ! -f "$KEYSTORE_PATH" ]; then
  keytool -genkeypair -keystore "$KEYSTORE_PATH" \
    -storepass "$KEYSTORE_PASSWORD" -keypass "$KEY_PASSWORD" \
    -alias "$KEY_ALIAS" -keyalg RSA -keysize 2048 \
    -validity 10000 -dname "CN=MetroRift, O=GTA7 Project, C=CN"
fi

"$BT/apksigner" sign --ks "$KEYSTORE_PATH" \
  --ks-pass "pass:$KEYSTORE_PASSWORD" --key-pass "pass:$KEY_PASSWORD" \
  --ks-key-alias "$KEY_ALIAS" --out "$OUT" build/aligned.apk
"$BT/apksigner" verify --print-certs "$OUT" | head -3
"$BT/aapt2" dump badging "$OUT" | head -8
ls -la "$OUT"
sha256sum "$OUT"
