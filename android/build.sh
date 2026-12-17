#!/usr/bin/env bash
# Build ripetibile senza Gradle: aapt2 + javac + d8 + zipalign + apksigner.
set -euo pipefail
cd "$(dirname "$0")"

export JAVA_HOME="${JAVA_HOME:-$HOME/workspace/tools/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_SDK:-$HOME/workspace/tools/android-sdk}"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
KEYSTORE="${KEYSTORE:-$HOME/workspace/private/eventi-sagre-android/release.keystore}"
KS_PASS_FILE="${KS_PASS_FILE:-$HOME/workspace/private/eventi-sagre-android/keystore-password.txt}"
KS_ALIAS="${KS_ALIAS:-eventi-sagre}"
OUT="${OUT:-$HOME/workspace/goals/orario-di-uscita-zucchetti/files/zucchetti-uscita-v2.0.apk}"

python3 make-icons.py

rm -rf build
mkdir -p build/gen build/classes build/dex build/test-classes

echo "== Test calcolo =="
"$JAVA_HOME/bin/javac" -encoding UTF-8 -d build/test-classes \
  src/me/mdeangelis/zucchettiuscita/Calc.java src/me/mdeangelis/zucchettiuscita/Stats.java test/CalcTest.java
"$JAVA_HOME/bin/java" -cp build/test-classes CalcTest

echo "== Risorse e manifest =="
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml --java build/gen \
  --min-sdk-version 24 --target-sdk-version 34 build/res.zip

echo "== Compilazione Java =="
find src build/gen -name '*.java' > build/sources.txt
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_JAR" \
  -d build/classes @build/sources.txt
"$JAVA_HOME/bin/jar" cf build/classes.jar -C build/classes .

echo "== Dex =="
"$BT/d8" --lib "$ANDROID_JAR" --min-api 24 --output build/dex build/classes.jar
cp build/unsigned.apk build/with-dex.apk
(cd build/dex && zip -q ../with-dex.apk classes.dex)

echo "== Allineamento e firma =="
"$BT/zipalign" -f 4 build/with-dex.apk build/aligned.apk
mkdir -p "$(dirname "$OUT")"
KS_PW="$(cat "$KS_PASS_FILE")"; export KS_PW
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KS_ALIAS" \
  --ks-pass env:KS_PW --key-pass env:KS_PW \
  --out "$OUT" build/aligned.apk

echo "APK: $OUT"
ls -l "$OUT"
sha256sum "$OUT"
