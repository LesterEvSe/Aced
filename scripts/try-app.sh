#!/usr/bin/env bash
# Tries a finished app in the emulator: try-app.sh APP.apk
# It installs the app, imports a sample file without a network and opens the app again.
# An older Aced in the emulator is removed with its data. A phone is never touched.

set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"
source "$PROJECT_DIR/scripts/emulator.sh"

APK="${1:-}"
SAMPLE="$PROJECT_DIR/core/src/test/resources/sample-bank.json"

APKSIGNER="$ANDROID_HOME/build-tools/$BUILD_TOOLS_VERSION/apksigner"
RESULT_DIR="$PROJECT_DIR/build/try-app"
TEST_APK="$RESULT_DIR/aced-test.apk"

# Android installs only signed apps, so this key is made for one test and then forgotten.
sign_for_test() {
    local key="$WORK_DIR/test.p12"

    "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$key" -storetype PKCS12 -storepass testing \
        -alias test -keyalg RSA -keysize 2048 -validity 2 -dname "CN=Test" 2> /dev/null

    "$APKSIGNER" sign --ks "$key" --ks-pass pass:testing --out "$TEST_APK" "$APK"
}

save_evidence() {
    emulator_adb logcat -d > "$RESULT_DIR/log.txt" 2> /dev/null || true
    emulator_adb exec-out screencap -p > "$RESULT_DIR/screen.png" 2> /dev/null || true
}

check_no_crash() {
    if emulator_adb logcat -d -b crash | grep -q "app.aced"; then
        fail "The app crashed. See $RESULT_DIR/log.txt"
    fi

    emulator_adb shell pidof app.aced > /dev/null || fail "The app is not running"
}

# Waits until the screen shows one of the texts.
wait_for_text() {
    local pattern="$1"
    local deadline=$((SECONDS + 60))

    while [ "$SECONDS" -lt "$deadline" ]; do
        check_no_crash

        local shown
        shown="$(emulator_adb exec-out uiautomator dump /dev/tty 2> /dev/null)" || true

        if grep -qE "text=\"($pattern)\"" <<< "$shown"; then
            return
        fi

        sleep 1
    done

    fail "The screen does not show \"$pattern\". See $RESULT_DIR/screen.png"
}

import_sample() {
    local name="aced-sample-$RANDOM.json"
    emulator_adb shell "rm -f /sdcard/Download/aced-sample-*.json"
    emulator_adb push "$SAMPLE" "/sdcard/Download/$name" > /dev/null

    # Android does not always notice a file that adb has copied.
    emulator_adb shell content call --uri content://media --method scan_volume --arg external_primary > /dev/null

    local id=""
    local deadline=$((SECONDS + 30))

    while [ -z "$id" ] && [ "$SECONDS" -lt "$deadline" ]; do
        id="$(emulator_adb shell "content query --uri content://media/external/file \
            --projection _id --where \"_display_name='$name'\"" | sed -n 's/.*_id=\([0-9]*\).*/\1/p' | head -n 1)"
        sleep 1
    done

    [ -n "$id" ] || fail "Android does not see the sample file"

    emulator_adb shell am start -W -a android.intent.action.VIEW -t application/json \
        -d "content://media/external/file/$id" --grant-read-uri-permission -n "$APP_ACTIVITY" > /dev/null
}

[ -f "$APK" ] || fail "Give the APK file: scripts/try-app.sh APP.apk"

WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT
mkdir -p "$RESULT_DIR"

sign_for_test

export EMULATOR_OPTIONS="${EMULATOR_OPTIONS:--no-window -no-audio -no-boot-anim}"
open_emulator
trap 'save_evidence; rm -rf "$WORK_DIR"' EXIT

# As root, adb may not share a file with an app. Without root this changes nothing.
emulator_adb unroot > /dev/null 2>&1 || true
emulator_adb wait-for-device

echo "Android $(emulator_adb shell getprop ro.build.version.release | tr -d '\r')"

emulator_adb uninstall app.aced > /dev/null 2>&1 || true
emulator_adb install "$TEST_APK" > /dev/null
emulator_adb logcat -b all -c || true
emulator_adb shell cmd connectivity airplane-mode enable

emulator_adb shell am start -W -n "$APP_ACTIVITY" > /dev/null
wait_for_text "Today"
echo "The app opens."

import_sample
wait_for_text "New tasks: 6"
echo "The sample tasks are imported."

emulator_adb shell am force-stop app.aced
emulator_adb shell am start -W -n "$APP_ACTIVITY" > /dev/null
wait_for_text "Today"
check_no_crash
echo "The app opens again. Everything works."
