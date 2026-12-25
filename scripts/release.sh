#!/usr/bin/env bash
# Makes a release: release.sh 0.1.0
# It tags the version and pushes it, waits until GitHub has tested and built the app, signs that file
# on this computer and makes a draft on GitHub. You publish the draft yourself.
# After a problem run it again with the same version: finished parts are not repeated.

set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"

VERSION="${1:-}"
TAG="v$VERSION"

KEY_DIR="$HOME/.config/aced"
KEY_FILE="$KEY_DIR/release.p12"
PASSWORD_FILE="$KEY_DIR/release.password"
KEY_ALIAS="aced"

BUILD_FILE="$PROJECT_DIR/app/build.gradle.kts"
BUILD_TOOLS="$ANDROID_HOME/build-tools/$BUILD_TOOLS_VERSION"
RESULT_DIR="$PROJECT_DIR/build/release/$VERSION"
UNSIGNED_APK="$RESULT_DIR/app-release-unsigned.apk"
SIGNED_APK="$RESULT_DIR/aced-$VERSION.apk"

# Prints the number after "versionCode = " in the text of a build file.
read_version_code() {
    sed -n 's/^ *versionCode = \([0-9]*\)$/\1/p'
}

tag_exists() {
    git rev-parse --quiet --verify "refs/tags/$TAG" > /dev/null
}

check_version() {
    [[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "Give a version, for example: scripts/release.sh 0.1.0"

    grep -q "versionName = \"$VERSION\"" "$BUILD_FILE" || fail "versionName in app/build.gradle.kts is not $VERSION"

    local last
    last="$(git tag --list 'v*' --sort=-version:refname | grep -vx "$TAG" | head -n 1)" || true

    if [ -z "$last" ]; then
        return
    fi

    local old new
    old="$(git show "$last:app/build.gradle.kts" | read_version_code)"
    new="$(read_version_code < "$BUILD_FILE")"

    [ "$new" -gt "$old" ] || fail "versionCode must be bigger than $old, otherwise Android refuses the update"
}

check_repository() {
    [ "$(git branch --show-current)" = "main" ] || fail "A release is made from the branch main"
    [ -z "$(git status --porcelain)" ] || fail "Commit your changes first"

    gh auth status > /dev/null 2>&1 || fail "Sign in to GitHub first: gh auth login"
}

make_tag() {
    if ! tag_exists; then
        git tag --sign "$TAG" --message "Aced $VERSION"
        echo "Tag $TAG: created"
    fi

    [ "$(git rev-parse "$TAG^{commit}")" = "$(git rev-parse HEAD)" ] || fail "The tag $TAG belongs to another commit"
}

push_tag() {
    if [ -n "$(git ls-remote --tags origin "$TAG")" ]; then
        return
    fi

    read -r -p "Push main and $TAG to GitHub? Everybody can see them there. [y/N] " answer
    [ "$answer" = "y" ] || fail "Nothing was pushed"

    git push --atomic origin main "$TAG"
}

find_run() {
    gh run list --workflow release.yml --branch "$TAG" --commit "$(git rev-parse HEAD)" \
        --limit 1 --json databaseId --jq '.[].databaseId'
}

wait_for_github() {
    local deadline=$((SECONDS + 120))
    RUN="$(find_run)"

    while [ -z "$RUN" ] && [ "$SECONDS" -lt "$deadline" ]; do
        sleep 5
        RUN="$(find_run)"
    done

    [ -n "$RUN" ] || fail "GitHub did not start the tests. Look at the page Actions"

    gh run watch "$RUN" --exit-status --interval 15 || fail "The tests failed: gh run view $RUN --log-failed"
}

download_app() {
    rm -rf "$RESULT_DIR"
    mkdir -p "$RESULT_DIR"
    gh run download "$RUN" --name aced-unsigned --dir "$RESULT_DIR"
}

# An existing key is never replaced: without it the phone cannot take updates.
prepare_key() {
    if [ -f "$KEY_FILE" ] && [ -f "$PASSWORD_FILE" ]; then
        return
    fi

    if [ -e "$KEY_FILE" ] || [ -e "$PASSWORD_FILE" ]; then
        fail "Only one of $KEY_FILE and $PASSWORD_FILE exists. Restore both from your backup"
    fi

    echo "Creating the signing key of Aced in $KEY_DIR"

    # Only you can read the new files.
    (
        umask 077
        mkdir -p "$KEY_DIR"
        head -c 32 /dev/urandom | sha256sum | cut -d ' ' -f 1 > "$PASSWORD_FILE"

        "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEY_FILE" -storetype PKCS12 \
            -storepass:file "$PASSWORD_FILE" -alias "$KEY_ALIAS" \
            -keyalg RSA -keysize 4096 -validity 18000 -dname "CN=Aced"
    )
}

sign_app() {
    "$BUILD_TOOLS/apksigner" sign --ks "$KEY_FILE" --ks-key-alias "$KEY_ALIAS" \
        --ks-pass "file:$PASSWORD_FILE" --v4-signing-enabled false \
        --out "$SIGNED_APK" "$UNSIGNED_APK"

    "$BUILD_TOOLS/apksigner" verify "$SIGNED_APK"

    local about
    about="$("$BUILD_TOOLS/aapt2" dump badging "$SIGNED_APK")"

    [[ "$about" == *"package: name='app.aced'"*"versionName='$VERSION'"* ]] || fail "The file is not Aced $VERSION"
    [[ "$about" != *"android.permission.INTERNET"* ]] || fail "The app has the INTERNET permission"
}

make_draft() {
    if gh release view "$TAG" > /dev/null 2>&1; then
        fail "$TAG is on GitHub already. Look at the page Releases"
    fi

    gh release create "$TAG" "$SIGNED_APK" --draft --verify-tag --title "Aced $VERSION" --generate-notes
}

require_setup
cd "$PROJECT_DIR"

check_version
check_repository
make_tag
push_tag
wait_for_github
download_app
prepare_key
sign_app
make_draft

echo
echo "The draft is ready. Read it on GitHub and press Publish."
echo "Signed app: $SIGNED_APK"
echo "Back up $KEY_DIR to a safe place. Without this key the app cannot be updated."
