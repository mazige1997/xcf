#!/usr/bin/env bash
# 用 cargo-ndk 编译 Rust 核心为 Android 动态库，并放入 Lynx 原生壳的 jniLibs 目录。
# 前置条件：Rust 工具链、Android NDK、cargo-ndk
#   rustup target add aarch64-linux-android armv7-linux-androideabi
#   cargo install cargo-ndk
#   export ANDROID_NDK_HOME=/path/to/android-ndk
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CRATE="$ROOT/rust/xcf-core"
LIBS="$ROOT/android/app/src/main/jniLibs"

command -v cargo >/dev/null 2>&1 || { echo "缺少 cargo，请先安装 Rust 工具链" >&2; exit 1; }
command -v cargo-ndk >/dev/null 2>&1 || cargo ndk --version >/dev/null 2>&1 || {
  echo "缺少 cargo-ndk：cargo install cargo-ndk" >&2; exit 1;
}
: "${ANDROID_NDK_HOME:?请设置 ANDROID_NDK_HOME 指向 Android NDK 目录}"

mkdir -p "$LIBS"
rm -f "$LIBS"/*/libxcf_core.so 2>/dev/null || true

cargo ndk \
  -t arm64-v8a \
  -t armeabi-v7a \
  -o "$LIBS" \
  build --release --manifest-path "$CRATE/Cargo.toml"

echo "已生成："
find "$LIBS" -name 'libxcf_core.so' -print

echo
echo "下一步："
echo "  1) npm install && npm run build   # 生成 dist/main.lynx.bundle"
echo "  2) cp dist/main.lynx.bundle android/app/src/main/assets/"
echo "  3) cd android && ./gradlew assembleRelease   # 直接产出 APK，无需 HBuilderX"
