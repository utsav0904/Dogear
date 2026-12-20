#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

# 1. Verify Java 17 & Android SDK environment
if [ -z "${JAVA_HOME:-}" ] || [ ! -x "${JAVA_HOME}/bin/java" ]; then
    export JAVA_HOME="/usr/lib/jvm/java-17-openjdk"
fi
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
echo "Using JAVA_HOME=$JAVA_HOME"
echo "Using ANDROID_HOME=$ANDROID_HOME"

# 2. Ensure Gradle wrapper is executable
chmod +x ./gradlew

# 3. Clean previous build outputs
./gradlew clean

# 4. Assemble signed, R8-optimized Beta Release APK (v1.0.0-beta.2)
./gradlew assembleRelease

echo ""
echo "Dogear v1.0.0-beta.2 APK ready at: app/build/outputs/apk/release/app-release.apk"
echo ""
echo "To remove old debug/local apps and install Beta Release:"
echo "  adb uninstall com.dogear.app.debug || true"
echo "  adb uninstall com.dogear.app.local || true"
echo "  adb install -r app/build/outputs/apk/release/app-release.apk"
