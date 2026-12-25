#!/usr/bin/env bash
# Builds the app, starts the emulator if needed, installs the app and opens it.
# Extra emulator options can be given in EMULATOR_OPTIONS, for example "-no-window".

set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"
source "$PROJECT_DIR/scripts/emulator.sh"

APK="$PROJECT_DIR/app/build/outputs/apk/debug/app-debug.apk"

require_setup

run_gradle :app:assembleDebug

open_emulator

emulator_adb install -r "$APK"
emulator_adb shell am start -W -n "$APP_ACTIVITY"

echo "Aced is running on $SERIAL."
