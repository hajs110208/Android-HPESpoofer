#!/bin/sh
# Builds out/hpe_experience.zip and out/hpe_experience_nospoof.zip (same, without any Build spoof).
# Needs clang, lld, python3, zip and a JDK (only for jni.h; set JAVA_HOME if it is not found).
set -eu
cd "$(dirname "$0")"

if [ ! -f stub/jni.h ]; then
  JH=${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")}
  cp "$JH/include/jni.h" stub/jni.h
  cp "$JH/include/linux/jni_md.h" stub/jni_md.h
fi

rm -rf out
mkdir -p out module/zygisk module/system/framework

# app-inputmapping shared library (Input SDK shim)
python3 lib/mkdex.py module/system/framework/app-inputmapping.jar

# Zygisk library for every ABI. stub/libc.c is only a link-time stand-in for bionic.
for pair in arm64-v8a:aarch64-linux-android29 armeabi-v7a:armv7a-linux-androideabi29 \
            x86_64:x86_64-linux-android29 x86:i686-linux-android29; do
  abi=${pair%:*}; target=${pair#*:}
  clang --target=$target -fuse-ld=lld -shared -nostdlib -fPIC -fno-builtin \
    -Wl,-soname,libc.so stub/libc.c -o out/libc.so
  clang++ --target=$target -fuse-ld=lld -shared -nostdlib -nostdlibinc -fPIC -std=c++17 -Os \
    -fno-exceptions -fno-rtti -fno-threadsafe-statics -fno-builtin -fvisibility=hidden \
    -ffreestanding -Istub -include stub/types.h -Wall -Wl,-z,max-page-size=16384 -Wl,-z,now \
    -Wl,--hash-style=both -Wl,--no-undefined -Wl,-s jni/module.cpp -Lout -lc \
    -o module/zygisk/$abi.so
  rm out/libc.so
done
(cd module && zip -qr ../out/hpe_experience.zip .)

# Variant that leaves model and manufacturer alone. Same files otherwise; the installer must not
# restore an older spoof.conf, or the spoof would come back on update.
NOSPOOF=$(mktemp -d)
cp -r module/. "$NOSPOOF"
printf '# nospoof build: no Build fields are changed. Add FIELD=value lines to spoof.\n' > "$NOSPOOF/spoof.conf"
sed -i 's/for f in targets.txt spoof.conf; do/for f in targets.txt; do/' "$NOSPOOF/customize.sh"
sed -i 's/^description=.*/description=HPE_EXPERIENCE feature + app-inputmapping library + Zygisk, without Build spoof/' "$NOSPOOF/module.prop"
(cd "$NOSPOOF" && zip -qr "$OLDPWD/out/hpe_experience_nospoof.zip" .)
rm -rf "$NOSPOOF"
