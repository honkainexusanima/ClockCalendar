#!/bin/bash
# 时钟日历 —— 无 Gradle 构建脚本（aapt2 + javac + d8 + apksigner）
set -e
ROOT=$(cd "$(dirname "$0")" && pwd)
SDK=${SDK:-/home/user/android-sdk}
JDK=${JDK:-/home/user/jdk17}
BT=$SDK/build-tools/33.0.2
AJ=$SDK/platforms/android-33/android.jar
export JAVA_HOME=$JDK
export PATH=$JDK/bin:$BT:$PATH
OUT=$ROOT/build
rm -rf "$OUT"; mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"
echo "[1/5] aapt2 compile"
"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$OUT/res.zip"
echo "[2/5] aapt2 link"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$AJ" --manifest "$ROOT/app/src/main/AndroidManifest.xml" \
  --java "$OUT/gen" --auto-add-overlay "$OUT/res.zip"
echo "[3/5] javac"
find "$ROOT/app/src/main/java" -name '*.java' > "$OUT/sources.txt"
find "$OUT/gen" -name '*.java' >> "$OUT/sources.txt"
if ! javac -source 8 -target 8 -g:none -encoding UTF-8 -bootclasspath "$AJ:$BT/core-lambda-stubs.jar" -d "$OUT/classes" @"$OUT/sources.txt" > "$OUT/javac.log" 2>&1; then
  cat "$OUT/javac.log"; echo "COMPILE FAILED"; exit 1
fi
grep -v "^Note:" "$OUT/javac.log" || true
echo "[4/5] dex + shrink (R8)"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
if ! java -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 19 \
      --lib "$AJ" --output "$OUT/dex" --pg-conf "$ROOT/proguard-rules.pro" \
      @"$OUT/classes.txt" > "$OUT/r8.log" 2>&1; then
  echo "R8 failed, fallback to d8"; tail -20 "$OUT/r8.log"
  "$BT/d8" --release --min-api 19 --lib "$AJ" --output "$OUT/dex" @"$OUT/classes.txt"
fi
echo "[5/5] package"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -j "$OUT/unsigned.apk" classes.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
KS=$ROOT/keystore.jks
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass clockcalendar -keypass clockcalendar \
    -alias clockcal -keyalg RSA -keysize 2048 -validity 36500 \
    -dname "CN=Clock Calendar, OU=App, O=Personal, L=Baoji, ST=Shaanxi, C=CN" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:clockcalendar --key-pass pass:clockcalendar \
  --out "$OUT/ClockCalendar.apk" "$OUT/aligned.apk"
"$BT/zipalign" -c 4 "$OUT/ClockCalendar.apk"
echo "OK: $OUT/ClockCalendar.apk"
ls -lh "$OUT/ClockCalendar.apk"
