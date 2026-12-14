#!/bin/sh
# Builds the APK without Gradle. Each step is one lesson in how an APK is made.
# Signing key: debug key by default; a permanent key when KEYSTORE_FILE is set (releases).
set -e
SDK="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
BT=$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)        # aapt2, d8, zipalign, apksigner
JAR=$(ls -d "$SDK"/platforms/android-* | sort -V | tail -1)/android.jar
OUT=build/SimpleChat.apk

KS="${KEYSTORE_FILE:-debug.keystore}"
PASS="${KEYSTORE_PASS:-android}"
KPASS="${KEY_PASS:-$PASS}"
ALIAS="${KEY_ALIAS:-debug}"

rm -rf build && mkdir -p build/classes

# 1. Package the manifest (and resources, if any) into a bare APK
"$BT/aapt2" compile --dir app/res -o build/res.zip
"$BT/aapt2" link -o build/app.apk -I "$JAR" --manifest app/AndroidManifest.xml \
  -R build/res.zip --auto-add-overlay \
  --min-sdk-version 26 --target-sdk-version 34

# 2. Java source -> .class files
javac --release 8 -classpath "$JAR" -d build/classes \
  $(find app/src -name '*.java')

# 3. .class files -> classes.dex (the format Android runs)
"$BT/d8" --lib "$JAR" --min-api 26 --output build $(find build/classes -name '*.class')

# 4. Put classes.dex inside the APK
(cd build && zip -q app.apk classes.dex)

# 5. Signing key: use the permanent one if given, else make a debug key
if [ ! -f "$KS" ]; then
  if [ -n "$KEYSTORE_FILE" ]; then echo "Keystore $KEYSTORE_FILE not found"; exit 1; fi
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Debug"
fi

# 6. Align, then sign (Android refuses unsigned APKs)
"$BT/zipalign" -f -p 4 build/app.apk build/aligned.apk
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$PASS" --key-pass "pass:$KPASS" \
  --ks-key-alias "$ALIAS" --out "$OUT" build/aligned.apk

echo "Done: $OUT (signed with $KS)"
