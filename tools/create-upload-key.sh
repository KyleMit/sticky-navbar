#!/bin/sh
# Creates the Google Play upload key, once, and tells Gradle where to find it.
# The password is random and is never printed. Back up both files it names.
set -eu
umask 077

key="$HOME/.android/navbar/upload.p12"
properties="$HOME/.gradle/gradle.properties"

if [ -e "$key" ]; then
    echo "An upload key already exists at $key. Nothing was changed." >&2
    exit 1
fi
if grep -q '^navbar\.upload\.' "$properties" 2>/dev/null; then
    echo "$properties already has navbar.upload settings. Nothing was changed." >&2
    exit 1
fi

mkdir -p "$(dirname "$key")" "$(dirname "$properties")"
NAVBAR_PASSWORD=$(openssl rand -hex 24)
export NAVBAR_PASSWORD
keytool -genkeypair -keystore "$key" -storetype PKCS12 -storepass:env NAVBAR_PASSWORD \
    -alias upload -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Navbar upload"

cat >> "$properties" <<SETTINGS

navbar.upload.storeFile=$key
navbar.upload.storePassword=$NAVBAR_PASSWORD
navbar.upload.keyAlias=upload
navbar.upload.keyPassword=$NAVBAR_PASSWORD
SETTINGS
chmod 600 "$properties"

echo "Created $key"
echo "Saved its password in $properties"
echo "Back up both files somewhere safe, outside this repository."
