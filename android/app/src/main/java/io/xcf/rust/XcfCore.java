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

    public static native String rankingRecipesUrl(String rankingListId, String cursor, int size);

    public static native String allRankingsUrl();

    public static native String categoryUrl(String name, String cursor, int size);

    public static native String themesUrl(String cursor, int size);

    public static native String parseRecipeCells(String rawJson);

    public static native String parseRankings(String rawJson);

    public static native String parseThemes(String rawJson);

    public static native String engineVersion();

    private XcfCore() {
    }
}
