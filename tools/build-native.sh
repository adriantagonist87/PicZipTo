#!/bin/sh
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
work="$root/.native-tools"
src="$work/jpegli"
rev=c7d342c25d3587ac0110c915989ad94f414b6c8d
: "${ANDROID_NDK_HOME:?Use Android NDK 30.0.16248370}"
cmake=${CMAKE:-cmake}
ninja=${NINJA:-ninja}
mkdir -p "$work"
if [ ! -d "$src/.git" ]; then
    git init -q "$src"
    git -C "$src" remote add origin https://github.com/google/jpegli.git
    git -C "$src" fetch --depth 1 origin "$rev"
    git -C "$src" checkout --detach "$rev"
fi
test "$(git -C "$src" rev-parse HEAD)" = "$rev"
git -C "$src" submodule update --init --depth 1 third_party/highway third_party/libjpeg-turbo third_party/skcms
abi=${1:-arm64-v8a}
build="$work/build-$abi"
"$cmake" -S "$root/native" -B "$build" -G Ninja \
    -DCMAKE_MAKE_PROGRAM="$ninja" -DCMAKE_BUILD_TYPE=Release -DJPEGLI_DIR="$src" \
    -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
    -DANDROID_PLATFORM=android-29 -DANDROID_ABI="$abi" -DANDROID_STL=c++_static
"$cmake" --build "$build" --target piczipto_encoder --parallel 6
out="$root/app/src/main/jniLibs/$abi"
mkdir -p "$out"
striptool=$(find "$ANDROID_NDK_HOME/toolchains/llvm/prebuilt" -name llvm-strip | head -n 1)
"$striptool" --strip-unneeded -o "$out/libpiczipto_encoder.so" "$build/libpiczipto_encoder.so"
