#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PACKAGE="com.lumen.music"
APK="$ROOT/app/build/outputs/apk/release/app-release.apk"
OUT="$ROOT/qa/benchmarks"
ADB="${ADB:-$HOME/Android/Sdk/platform-tools/adb}"
KEEP_APPS="-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true"
export JAVA_HOME="${LUMEN_JAVA_HOME:-$HOME/.local/jdk/jdk-21.0.13.1+2}"

need_phone() {
    [ "$("$ADB" devices | grep -cw device)" -eq 1 ] || {
        echo "Connect exactly one phone with USB debugging on."
        exit 1
    }
    mkdir -p "$OUT"
}

install_release() {
    need_phone
    if ! "$ADB" install -r "$APK"; then
        echo
        echo "If the message says INSTALL_FAILED_UPDATE_INCOMPATIBLE, the phone has an older Lumen signed with another key."
        echo "Export your library in Settings > Privacy first: removing the old app deletes its data."
        exit 1
    fi
    "$ADB" shell cmd package compile -m speed -f "$PACKAGE"
}

generate_profile() {
    need_phone
    (cd "$ROOT" && ./gradlew :app:generateReleaseBaselineProfile "$KEEP_APPS")
    echo "Profile written under app/src/release/generated/baselineProfiles. Build and install the release again."
}

run_benchmarks() {
    need_phone
    (cd "$ROOT" && ./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest "$KEEP_APPS")
    find "$ROOT/benchmark/build/outputs" -name "*benchmarkData.json" -exec cp {} "$OUT/" \;
    ls -l "$OUT"
}

measure_memory() {
    need_phone
    "$ADB" shell dumpsys meminfo "$PACKAGE" | tee "$OUT/meminfo.txt" | grep -E "TOTAL PSS|TOTAL:|TOTAL  " || true
}

check_wakelocks() {
    need_phone
    "$ADB" shell dumpsys power > "$OUT/power.txt"
    if sed -n '/^Wake Locks/,/^$/p' "$OUT/power.txt" | grep -i -E "lumen|ExoPlayer"; then
        echo "A wake lock is held. That is right while a song plays and wrong while paused."
    else
        echo "No wake lock held by Lumen."
    fi
}

measure_storage() {
    need_phone
    echo "Reading the debug app ($PACKAGE.debug): Android hides the release app's private files from adb."
    "$ADB" shell "run-as $PACKAGE.debug du -sk files/downloads cache/media"
}

case "${1:-}" in
    install) install_release ;;
    profile) generate_profile ;;
    benchmarks) run_benchmarks ;;
    memory) measure_memory ;;
    wakelocks) check_wakelocks ;;
    storage) measure_storage ;;
    *)
        echo "Usage: tools/phone_qa.sh install|profile|benchmarks|memory|wakelocks|storage"
        exit 2
        ;;
esac
