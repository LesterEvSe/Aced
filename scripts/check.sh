#!/usr/bin/env bash
# Runs the unit tests and Android lint, then looks at the permissions of the finished app.

set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"

AAPT="$ANDROID_HOME/build-tools/$BUILD_TOOLS_VERSION/aapt2"
APK="$PROJECT_DIR/app/build/outputs/apk/release/app-release-unsigned.apk"

# Libraries can add permissions, so only the finished app shows all of them.
check_permissions() {
    local permissions
    permissions="$("$AAPT" dump permissions "$APK")"

    [[ "$permissions" == *"package: app.aced"* ]] || fail "The permissions of the app could not be read"

    if [[ "$permissions" == *"android.permission.INTERNET"* ]]; then
        fail "The app has the INTERNET permission"
    fi
}

require_setup
[ -x "$AAPT" ] || fail "The Android build tools are missing. Run scripts/setup.sh"

run_gradle :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
check_permissions

echo "All checks passed."
