package io.xcf.rust;

/**
 * Rust 核心的 JNI 入口，方法名与 rust/xcf-core/src/lib.rs 中的
 * Java_io_xcf_rust_XcfCore_* 一一对应。
 */
public final class XcfCore {
    static {
        System.loadLibrary("xcf_core");
    }

    public static native String recommendUrl(String cursor, int size);

    public static native String detailUrl(String recipeId);

    public static native String parseRecommend(String rawJson);

    public static native String parseDetail(String rawJson);

    public static native String engineVersion();

    private XcfCore() {
    }
}
