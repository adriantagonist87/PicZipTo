#!/bin/sh
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
work="$root/.native-tools"
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to Android NDK r30}"
cmake=${CMAKE:-cmake}
ninja=${NINJA:-ninja}
checkout() {
    if [ ! -d "$1/.git" ]; then
        git clone --depth 1 --branch "$3" "$2" "$1"
    fi
    test "$(git -C "$1" rev-parse HEAD)" = "$4"
}
checkout "$work/libjxl" https://github.com/libjxl/libjxl.git v0.13.0 5a7da83447212fe4900fc29ce97430b881caa67e
git -C "$work/libjxl" submodule update --init --depth 1 third_party/highway third_party/brotli third_party/skcms
checkout "$work/libavif" https://github.com/AOMediaCodec/libavif.git v1.4.2 c5240fc79fe5c2407e10afd35f5505ef6333ea49
checkout "$work/libavif/ext/aom" https://aomedia.googlesource.com/aom v3.14.1 03087864cf4bea6abb0d28f95cf7843511413d8f
abi=${1:-arm64-v8a}
build="$work/formats-$abi"
"$cmake" -S "$root/native/formats" -B "$build" -G Ninja \
    -DCMAKE_MAKE_PROGRAM="$ninja" -DCMAKE_BUILD_TYPE=Release -DDEPS="$work" \
    -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
    -DANDROID_PLATFORM=android-29 -DANDROID_ABI="$abi" -DANDROID_STL=c++_static
"$cmake" --build "$build" --target piczipto_formats --parallel 8
out="$root/app/src/main/jniLibs/$abi"
mkdir -p "$out"
striptool=$(find "$ANDROID_NDK_HOME/toolchains/llvm/prebuilt" -name llvm-strip | head -n 1)
"$striptool" --strip-unneeded -o "$out/libpiczipto_formats.so" "$build/libpiczipto_formats.so"
