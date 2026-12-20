package io.xcf.rust;

public final class XcfCore {
    static {
        System.loadLibrary("xcf_core");
    }

    public static native String recommendUrl(String cursor, int size);

    public static native String detailUrl(String recipeId);

    public static native String searchUrl(String keyword, String cursor, int size);

    public static native String parseRecommend(String rawJson);

    public static native String parseDetail(String rawJson);

    public static native String parseSearch(String rawJson);

    public static native String engineVersion();

    private XcfCore() {
    }
}
