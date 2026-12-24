#!/bin/sh
# Build the signed Play bundle, creating the upload key on the first run. Never replaces an existing key.
set -eu
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
dir="$HOME/.cannonball-signing"
if [ ! -e "$dir/release.jks" ] && [ ! -e "$dir/keystore.properties" ]; then
    umask 077
    mkdir -p "$dir"
    KEY_PASS=$(openssl rand -hex 16); export KEY_PASS
    "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$dir/release.jks" -alias upload -keyalg RSA \
        -keysize 2048 -validity 10000 -dname "CN=VihaGames" -storepass:env KEY_PASS -keypass:env KEY_PASS
    printf 'storeFile=%s\nstorePassword=%s\nkeyAlias=upload\nkeyPassword=%s\n' \
        "$dir/release.jks" "$KEY_PASS" "$KEY_PASS" > "$dir/keystore.properties"
    echo "Created your upload key. Back up the whole folder: $dir"
fi
./gradlew -q "$@" bundleRelease
aab=app/build/outputs/bundle/release/app-release.aab
"$JAVA_HOME/bin/jarsigner" -verify "$aab" | grep -q "jar verified" || { echo "The bundle is NOT signed." >&2; exit 1; }
echo "Signed and ready to upload: $PWD/$aab"
