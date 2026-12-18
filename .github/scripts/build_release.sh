#!/bin/sh
# Called by semantic-release (prepare step): ./build_release.sh <version>, e.g. 1.0.0-dev.1
# Stamps module.prop, builds both zips and names them after the release.
set -eu
VERSION=$1
cd "$(dirname "$0")/../.."

core=${VERSION%%-*}
major=${core%%.*}; rest=${core#*.}; minor=${rest%%.*}; patch=${rest#*.}
# 1.0.0-dev.1 -> ...01, stable 1.0.0 -> ...99 so it always outranks its prereleases
if [ "$core" = "$VERSION" ]; then n=99; else n=${VERSION##*.}; fi
code=$((major * 1000000 + minor * 10000 + patch * 100 + n))

sed -i "s/^version=.*/version=v$VERSION/; s/^versionCode=.*/versionCode=$code/" module/module.prop
./build.sh
mv out/hpe_experience.zip "out/HPESpoofer-v$VERSION.zip"
mv out/hpe_experience_nozygisk.zip "out/HPESpoofer-v$VERSION-nozygisk.zip"
