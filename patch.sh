#!/usr/bin/env bash
# Turn the Jaecoo 7's own Android Auto receiver (SVAndroidAuto.apk, taken from your car) into an ordinary app that also
# draws on the instrument cluster. Runs in Git Bash on Windows and in bash on Linux or macOS.
#
# Usage:  bash patch.sh <SVAndroidAuto.apk> [output.apk]
# Tools: ANDROID_HOME (else the default SDK folder; build-tools and a platform), JAVA_HOME (JDK 17+), python,
#        APKTOOL (apktool 3.x jar; else tools/apktool.jar).
# Signing: signing.properties next to this script (gitignored: storeFile, storePassword, keyAlias, keyPassword), else
#        my.keystore, created on the first run. Keep it: only the same key can update the app on the car.
set -euo pipefail
VERSION_CODE=4007 VERSION_NAME=0.3.3
KNOWN=633fc0766c0ddc4262e208fdf256940f95b5d7a7cf19435133e020f65f68896b # c7a3c63_2026-03-05-g7ph-v41, firmware SOP6

HERE=$(cd "$(dirname "$0")" && pwd)
for d in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "${LOCALAPPDATA:-/none}/Android/Sdk" "$HOME/Android/Sdk" "$HOME/Library/Android/sdk"; do
  if [ -n "$d" ] && [ -d "$d/build-tools" ]; then SDK="$d"; break; fi
done
[ -n "${SDK:-}" ] || { echo "Android SDK not found: set ANDROID_HOME"; exit 1; }
BT=$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)
ANDROID_JAR=$(ls -d "$SDK"/platforms/android-*/android.jar | sort -V | tail -1)
APKTOOL="${APKTOOL:-$HERE/tools/apktool.jar}"
[ -f "$APKTOOL" ] || { echo "apktool jar not found: set APKTOOL, or put it at tools/apktool.jar"; exit 1; }
if [ -n "${JAVA_HOME:-}" ]; then PATH="$(cd "$JAVA_HOME" && pwd)/bin:$PATH"; fi
PY="${PYTHON:-$(command -v python || command -v python3)}"
if [ -f "$BT/aapt2.exe" ]; then EXE=.exe; else EXE=; fi
w() { if command -v cygpath >/dev/null; then cygpath -m "$1"; else echo "$1"; fi; }
prop() { [ -f "$HERE/signing.properties" ] && sed -n "s/^$1=//p" "$HERE/signing.properties" | tr -d '\r' || true; }

[ -f "${1:-}" ] || { echo "Usage: bash patch.sh <SVAndroidAuto.apk> [output.apk]"; exit 1; }
IN=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
OUT="${2:-$HERE/AndroidAuto-Cluster-$VERSION_NAME.apk}"
WORK="$HERE/work"; rm -rf "$WORK"; mkdir -p "$WORK/classes"
if [ "$("$PY" -c 'import hashlib,sys; print(hashlib.sha256(open(sys.argv[1],"rb").read()).hexdigest())' "$(w "$IN")" | tr -d '\r')" != "$KNOWN" ]; then
  echo "note: not the APK this was written for (another firmware?). The patch stops if something is missing."
fi

echo "== 1. decode"
java -jar "$(w "$APKTOOL")" d -f -o "$(w "$WORK/apk")" "$(w "$IN")" >/dev/null
echo "== 2. patch"
"$PY" "$(w "$HERE/tools/apply.py")" "$(w "$WORK/apk")" "$VERSION_CODE" "$VERSION_NAME"
echo "== 3. rebuild"
java -jar "$(w "$APKTOOL")" b -o "$(w "$WORK/unsigned.apk")" "$(w "$WORK/apk")" >/dev/null
echo "== 4. compile src/ as a second dex"
( cd "$HERE" && javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -cp "$(w "$ANDROID_JAR")" -d "$(w "$WORK/classes")" \
    $(find src stubs -name '*.java')
  java -cp "$(w "$BT/lib/d8.jar")" com.android.tools.r8.D8 --min-api 30 --lib "$(w "$ANDROID_JAR")" \
    --classpath "$(w "$WORK/classes")" --output "$(w "$WORK")" work/classes/com/carlosrpg/autosink/*.class )
"$PY" - "$(w "$WORK/classes.dex")" "$(w "$WORK/unsigned.apk")" <<'PY'
import sys, zipfile
with zipfile.ZipFile(sys.argv[2], "a", zipfile.ZIP_DEFLATED) as z:
    assert "classes2.dex" not in z.namelist()
    z.write(sys.argv[1], "classes2.dex")
PY
echo "== 5. align and sign"
"$BT/zipalign$EXE" -p -f 4 "$(w "$WORK/unsigned.apk")" "$(w "$WORK/aligned.apk")"
KEYSTORE=$(prop storeFile); KEYSTORE="${KEYSTORE:-my.keystore}"
ALIAS=$(prop keyAlias); ALIAS="${ALIAS:-my}"
export KS_PASS=$(prop storePassword); KS_PASS="${KS_PASS:-changeit}"
export KEY_PASS=$(prop keyPassword); KEY_PASS="${KEY_PASS:-$KS_PASS}"
cd "$HERE"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KS_PASS" -keypass "$KEY_PASS" -alias "$ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Auto cluster patch (personal)"
fi
java -jar "$(w "$BT/lib/apksigner.jar")" sign --ks "$KEYSTORE" --ks-key-alias "$ALIAS" --ks-pass env:KS_PASS --key-pass env:KEY_PASS \
  --v4-signing-enabled false --out "$(w "$OUT")" "$(w "$WORK/aligned.apk")"
java -jar "$(w "$BT/lib/apksigner.jar")" verify "$(w "$OUT")"
"$BT/aapt2$EXE" dump badging "$(w "$OUT")" | grep -q "name='com.carlosrpg.autosink' versionCode='$VERSION_CODE'" || { echo "FAIL: wrong package"; exit 1; }
echo "Done: $OUT"
echo "It contains the manufacturer's code, but not its Android Auto keys: those are read from the car's own app."
