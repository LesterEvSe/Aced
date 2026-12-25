# Starting and using the emulator of this project. It is not run by itself, it needs env.sh.

ADB="$ANDROID_HOME/platform-tools/adb"
EMULATOR="$ANDROID_HOME/emulator/emulator"
EMULATOR_LOG="$PROJECT_DIR/build/emulator.log"

APP_ACTIVITY="app.aced/.MainActivity"
BOOT_TIMEOUT_SECONDS=300

# Runs adb only on the emulator. A connected phone is never touched.
emulator_adb() {
    [[ "$SERIAL" == emulator-* ]] || fail "No emulator to use"
    "$ADB" -s "$SERIAL" "$@"
}

# Prints the adb name of the running emulator of this project, or nothing.
# 'adb devices' only lists the names. Phones and other virtual devices are skipped.
find_emulator() {
    local serials
    serials="$("$ADB" devices | awk '/^emulator-/ { print $1 }')"

    for serial in $serials; do
        local name
        name="$("$ADB" -s "$serial" emu avd name 2> /dev/null | head -n 1 | tr -d '\r')" || continue

        if [ "$name" = "$AVD_NAME" ]; then
            echo "$serial"
            return
        fi
    done
}

start_emulator() {
    echo "Starting the emulator. Its log is in $EMULATOR_LOG"
    mkdir -p "$(dirname "$EMULATOR_LOG")"

    local options=()
    read -r -a options <<< "${EMULATOR_OPTIONS:-}"

    # setsid keeps the emulator running after this script ends.
    setsid "$EMULATOR" -avd "$AVD_NAME" -memory 2048 "${options[@]}" \
        > "$EMULATOR_LOG" 2>&1 < /dev/null &
}

wait_for_android() {
    local deadline=$((SECONDS + BOOT_TIMEOUT_SECONDS))

    while [ "$SECONDS" -lt "$deadline" ]; do
        SERIAL="$(find_emulator)"

        if [ -n "$SERIAL" ]; then
            local booted
            booted="$(emulator_adb shell getprop sys.boot_completed 2> /dev/null | tr -d '\r')" || true

            if [ "$booted" = "1" ]; then
                return
            fi
        fi

        sleep 2
    done

    fail "Android did not start. See $EMULATOR_LOG"
}

# Afterwards SERIAL is the adb name of the running emulator.
open_emulator() {
    [ -x "$EMULATOR" ] || fail "The emulator is missing. Run scripts/setup.sh"

    "$ADB" start-server > /dev/null

    if [ -z "$(find_emulator)" ]; then
        start_emulator
    fi

    wait_for_android
}
