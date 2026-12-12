package io.xcf.rust

/**
 * Rust 核心的 JNI 入口。
 * 对应 rust/xcf-core/src/lib.rs 中的 Java_io_xcf_rust_XcfCore_* 函数。
 * 动态库 libxcf_core.so 由 scripts/build-rust-android.sh 生成，
 * 放置在 utssdk/app-android/libs/<abi>/ 下。
 */
object XcfCore {
    init {
        System.loadLibrary("xcf_core")
    }

    external fun recommendUrl(cursor: String, size: Int): String
    external fun detailUrl(recipeId: String): String
    external fun parseRecommend(rawJson: String): String
    external fun parseDetail(rawJson: String): String
    external fun engineVersion(): String
}
