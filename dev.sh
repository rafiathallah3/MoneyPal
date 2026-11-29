#!/usr/bin/env bash
set -euo pipefail

export JAVA_HOME="${JAVA_HOME:-$HOME/Android/jdk-21}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"

case "${1:-build}" in
  build)
    ./gradlew assembleDebug --console=plain
    ;;
  test)
    ./gradlew testDebugUnitTest --console=plain
    ;;
  run)
    ./gradlew installDebug --console=plain
    adb shell am start -n com.anonymous.MoneyPal.debug/com.anonymous.MoneyPal.MainActivity
    ;;
  release)
    ./gradlew assembleRelease --console=plain
    ;;
  bundle)
    ./gradlew bundleRelease --console=plain
    ;;
  *)
    echo "Usage: ./dev.sh [build|test|run|release|bundle]"
    exit 1
    ;;
esac
