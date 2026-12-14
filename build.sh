#!/bin/sh
# Builds the APK without Gradle. Each step is one lesson in how an APK is made.
set -e
SDK="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
BT=$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)        # aapt2, d8, zipalign, apksigner
JAR=$(ls -d "$SDK"/platforms/android-* | sort -V | tail -1)/android.jar
OUT=SimpleChat-v1.apk

rm -rf build && mkdir -p build/classes

# 1. Package the manifest (and resources, if any) into a bare APK
"$BT/aapt2" link -o build/app.apk -I "$JAR" --manifest app/AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 34

# 2. Java source -> .class files
javac -source 8 -target 8 -bootclasspath "$JAR" -d build/classes \
  $(find app/src -name '*.java')

# 3. .class files -> classes.dex (the format Android runs)
"$BT/d8" --lib "$JAR" --min-api 26 --output build $(find build/classes -name '*.class')

# 4. Put classes.dex inside the APK
(cd build && zip -q app.apk classes.dex)

# 5. Align, then sign (Android refuses unsigned APKs)
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android \
  -keypass android -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Debug"
"$BT/zipalign" -f -p 4 build/app.apk build/aligned.apk
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --out "build/$OUT" build/aligned.apk

echo "Done: build/$OUT"
