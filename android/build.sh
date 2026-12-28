#!/bin/sh
# Needs: aapt, apksigner, zipalign, dalvik-exchange, JDK, android.jar (API 23).
# assets/jre.zip = JRE 25 from github.com/Anmican/AndroidJre-build (tag 25.0.5.1-android.1.1), unpacked and zipped, plus lib/libc++_shared.so (arm64) from npm hermes-engine@0.11.0, hermes-cppruntime-release.aar.
set -e
Z="python3 -m ziglang cc -target aarch64-linux-none -nostdlib -fPIC -fno-stack-protector -fno-sanitize=all -O2 -w"
$Z -shared -Wl,-soname,libdl.so native/dl.c -o native/libdl.so
$Z -shared -Wl,-soname,libc.so native/c.c -o native/libc.so
$Z -fPIE -pie -Wl,--dynamic-linker=/system/bin/linker64 -Wl,-z,max-page-size=16384 native/java.c native/libc.so native/libdl.so -o assets/java
J=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
rm -rf out; mkdir -p out/c
aapt package -f -0 arsc -M AndroidManifest.xml -S res -A assets -I $J --min-sdk-version 29 --target-sdk-version 25 -F out/u.apk
javac --release 8 -cp $J -d out/c src/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/c
(cd out && aapt add u.apk classes.dex >/dev/null)
zipalign -f 4 out/u.apk out/a.apk
apksigner sign --ks "$KEYSTORE" --out Climentrium.apk out/a.apk
