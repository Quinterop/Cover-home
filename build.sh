#!/bin/bash
# Debian/Ubuntu: apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 openjdk-17-jdk-headless
set -euo pipefail
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
rm -rf out && mkdir -p out/gen out/cls
aapt package -f -m -J out/gen -M AndroidManifest.xml -S res -I "$JAR" -0 arsc -F out/u.apk
javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -d out/cls $(find src out/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/cls
(cd out && aapt add u.apk classes.dex)
zipalign -f 4 out/u.apk out/a.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Cover Home Debug"
apksigner sign --ks debug.keystore --ks-pass pass:android --out CoverHome.apk out/a.apk
