#!/usr/bin/env bash
# 在本机运行 Rust 单元测试（校验签名向量、参数集、URL 编码）
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cargo test --manifest-path "$ROOT/rust/xcf-core/Cargo.toml"
