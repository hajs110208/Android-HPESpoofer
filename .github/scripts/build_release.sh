#!/bin/sh
# Called by semantic-release (prepare step): ./build_release.sh <version>, e.g. 1.0.0-dev.1
# Stamps version.properties, builds the APK and names it after the release.
set -eu
VERSION=$1
cd "$(dirname "$0")/../.."

core=${VERSION%%-*}
major=${core%%.*}; rest=${core#*.}; minor=${rest%%.*}; patch=${rest#*.}
# 1.0.0-dev.1 -> ...01, stable 1.0.0 -> ...99 so it always outranks its prereleases
if [ "$core" = "$VERSION" ]; then n=99; else n=${VERSION##*.}; fi
code=$((major * 1000000 + minor * 10000 + patch * 100 + n))

printf 'versionName=%s\nversionCode=%s\n' "$VERSION" "$code" > version.properties

./gradlew --no-daemon --console=plain assembleRelease

rm -rf out
mkdir -p out
cp app/build/outputs/apk/release/app-release.apk "out/HPESpoofer-v$VERSION.apk"
