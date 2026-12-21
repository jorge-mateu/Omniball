#!/bin/sh
# Builds build/bolaflotante.apk with the Android SDK tools and a Kotlin compiler (no Gradle).
set -eu
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="$SDK/build-tools/${BUILD_TOOLS:-36.0.0}"
JAR="$SDK/platforms/${PLATFORM:-android-35}/android.jar"
cd "$(dirname "$0")"
rm -rf build && mkdir -p build/classes

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk --manifest AndroidManifest.xml -I "$JAR" build/res.zip
# Kotlin compiler: `kotlinc` if installed, else the one bundled with a local Gradle.
# Set KOTLIN_LIB to a folder holding kotlin-compiler-embeddable and kotlin-stdlib jars.
KLIB="${KOTLIN_LIB:-$(ls -d "$HOME"/.gradle/wrapper/dists/gradle-*/*/gradle-*/lib 2>/dev/null | sort -V | tail -1)}"
STDLIB="$(ls "$KLIB"/kotlin-stdlib-[0-9]*.jar)"
kotlinc() {
    java -cp "$(ls "$KLIB"/kotlin-compiler-embeddable-*.jar "$KLIB"/kotlin-script-runtime-*.jar \
        "$KLIB"/kotlin-reflect-*.jar "$KLIB"/annotations-*.jar \
        "$KLIB"/kotlinx-coroutines-core-jvm-*.jar | tr '\n' ':')$STDLIB" \
        org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 1.8 "$@"
}

# Self-check of the pure layout arithmetic, on the host JVM.
kotlinc -cp "$STDLIB" -d build/test src/org/bolaflotante/Geometry.kt test/GeometryTest.kt
java -cp "build/test:$STDLIB" org.bolaflotante.GeometryTestKt

kotlinc -cp "$JAR:$STDLIB" -d build/classes src/org/bolaflotante/*.kt
# R8 instead of d8: it drops the unused part of the Kotlin standard library.
java -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 24 --lib "$JAR" \
    --pg-conf proguard.pro --output build $(find build/classes -name '*.class') "$STDLIB"
(cd build && zip -q unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

# Self-signed key, generated once and kept out of the repo (see .gitignore).
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android \
    -keypass android -alias bola -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=bolaflotante"
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
    --out build/bolaflotante.apk build/aligned.apk
echo "OK build/bolaflotante.apk"
