#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CRATE="$ROOT/rust/xcf-core"
LIBS="$ROOT/android/app/src/main/jniLibs"

command -v cargo >/dev/null 2>&1 || { echo "缺少 cargo，请先安装 Rust 工具链" >&2; exit 1; }
cargo ndk --version >/dev/null 2>&1 || {
  echo "缺少 cargo-ndk：cargo install cargo-ndk" >&2
  exit 1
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

echo "下一步：cd android && ./gradlew assembleRelease"
echo "产物：app/build/outputs/apk/release/app-arm64-v8a-release.apk（64 位）与 app-armeabi-v7a-release.apk（32 位）"
