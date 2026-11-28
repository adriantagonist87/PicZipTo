#!/bin/sh
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
work="$root/.native-tools"
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to Android NDK r30}"
cmake=${CMAKE:-cmake}
ninja=${NINJA:-ninja}
src="$work/libjxl"
if [ ! -d "$src/.git" ]; then
    git clone --depth 1 --branch v0.13.0 https://github.com/libjxl/libjxl.git "$src"
fi
test "$(git -C "$src" rev-parse HEAD)" = 5a7da83447212fe4900fc29ce97430b881caa67e
git -C "$src" submodule update --init --depth 1 third_party/highway third_party/brotli third_party/skcms
abi=${1:-arm64-v8a}
build="$work/jxl-$abi"
"$cmake" -S "$root/native/formats" -B "$build" -G Ninja \
    -DCMAKE_MAKE_PROGRAM="$ninja" -DCMAKE_BUILD_TYPE=Release -DDEPS="$work" \
    -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
    -DANDROID_PLATFORM=android-29 -DANDROID_ABI="$abi" -DANDROID_STL=c++_static
"$cmake" --build "$build" --target piczipto_jxl --parallel 8
out="$root/app/src/main/jniLibs/$abi"
mkdir -p "$out"
striptool=$(find "$ANDROID_NDK_HOME/toolchains/llvm/prebuilt" -name llvm-strip | head -n 1)
"$striptool" --strip-unneeded -o "$out/libpiczipto_jxl.so" "$build/libpiczipto_jxl.so"
