#!/usr/bin/env bash
# Runs the unit tests and Android lint, then looks at the permissions of the finished app.
#
#   scripts/check.sh                    everything, needed before a commit
#   scripts/check.sh core [TEST_CLASS]  only the tests of :core
#   scripts/check.sh app [TEST_CLASS]   only the tests of :app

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

run_quick_check() {
    local task="$1"
    local test_class="${2:-}"

    if [ -n "$test_class" ]; then
        run_gradle "$task" --tests "*$test_class*"
    else
        run_gradle "$task"
    fi

    echo "Quick check passed. Run scripts/check.sh before the commit."
}

run_full_check() {
    [ -x "$AAPT" ] || fail "The Android build tools are missing. Run scripts/setup.sh"

    run_gradle :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
    check_permissions

    echo "All checks passed."
}

[ "$#" -le 2 ] || fail "Usage: scripts/check.sh [core|app [TEST_CLASS]]"
require_setup

case "${1:-}" in
    "") run_full_check ;;
    core) run_quick_check :core:test "${2:-}" ;;
    app) run_quick_check :app:testDebugUnitTest "${2:-}" ;;
    *) fail "Usage: scripts/check.sh [core|app [TEST_CLASS]]" ;;
esac
