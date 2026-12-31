#!/bin/bash
set -eu
tools=${CHAIN_TOOLS:-$PWD/.tools}
export PATH="$tools/kotlinc/bin:$tools/android-15:$PATH"
android="$tools/android-35/android.jar"
src=app/src/main
mkdir -p build
kotlinc "$src/java/dev/chainline/Streak.kt" "$src/java/dev/chainline/Backup.kt" tests/Test.kt -d build/tests.jar
kotlin -classpath build/tests.jar TestKt
kotlinc "$src/java" -classpath "$android" -d build/app.jar
aapt2 compile --dir "$src/res" -o build/resources.zip
aapt2 link -I "$android" --manifest "$src/AndroidManifest.xml" --rename-manifest-package dev.chainline --min-sdk-version 31 --target-sdk-version 35 -o build/base.apk build/resources.zip
cd build
d8 --min-api 31 --lib "$android" app.jar "$tools/kotlinc/lib/kotlin-stdlib.jar"
zip -q base.apk classes.dex
zipalign -f 4 base.apk aligned.apk
if [ ! -f "$tools/debug.jks" ]; then
  keytool -genkeypair -keystore "$tools/debug.jks" -storepass android -alias androiddebugkey -keyalg RSA -validity 10000 -dname CN=AndroidDebug
fi
apksigner sign --ks "$tools/debug.jks" --ks-pass pass:android --out Chainline.apk aligned.apk
apksigner verify --verbose Chainline.apk
