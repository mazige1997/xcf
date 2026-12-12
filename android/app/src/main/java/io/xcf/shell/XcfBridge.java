package io.xcf.shell;

import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.xcf.rust.XcfCore;

/**
 * 暴露给 H5 的 JS 桥：window.XcfNative.*
 * 所有真实 API 请求由原生发起，彻底绕开 WebView 跨域限制。
 */
public final class XcfBridge {

    private final WebView webView;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public XcfBridge(WebView webView) {
        this.webView = webView;
    }

    /** JS 侧异步请求：网络在线程池执行，结果通过 window.__xcfResolve 回传。 */
    @JavascriptInterface
    public void httpGetAsync(String url, String callbackId) {
        executor.execute(() -> {
            String raw = httpGet(url);
            webView.post(() -> webView.evaluateJavascript(
                    "window.__xcfResolve(" + quote(callbackId) + "," + quote(raw) + ")", null));
        });
    }

    @JavascriptInterface
    public String recommendUrl(String cursor, int size) {
        return XcfCore.recommendUrl(cursor == null ? "" : cursor, size);
    }

    @JavascriptInterface
    public String detailUrl(String recipeId) {
        return XcfCore.detailUrl(recipeId == null ? "" : recipeId);
    }

    @JavascriptInterface
    public String parseRecommend(String rawJson) {
        return XcfCore.parseRecommend(rawJson == null ? "" : rawJson);
    }

    @JavascriptInterface
    public String parseDetail(String rawJson) {
        return XcfCore.parseDetail(rawJson == null ? "" : rawJson);
    }

    @JavascriptInterface
    public String engineVersion() {
        return XcfCore.engineVersion();
    }

    /** 原生 GET，返回响应体字符串；错误也以 JSON 返回，交由 Rust 解析。 */
    private String httpGet(String url) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("X-XCF-PDID", UUID.randomUUID().toString().toUpperCase());
            conn.setRequestProperty("X-XCF-NETWORK", "2");
            conn.setRequestProperty("carrier", "UNKNOWN");
            conn.setRequestProperty("User-Agent", "okhttp/4.9.3");

            int code = conn.getResponseCode();
            InputStream in = code >= 200 && code < 400 ? conn.getInputStream() : conn.getErrorStream();
            String body = readAll(in);
            if (code < 200 || code >= 300) {
                return "{\"__error__\":\"HTTP " + code + "\",\"body\":" + quote(body) + "}";
            }
            return body;
        } catch (Exception e) {
            return "{\"__error__\":" + quote(String.valueOf(e.getMessage())) + "}";
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(InputStream in) throws Exception {
        if (in == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        in.close();
        return out.toString("UTF-8");
    }

    private static String quote(String s) {
        if (s == null) return "\"\"";
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
            }
        }
        return b.append('"').toString();
    }
}
