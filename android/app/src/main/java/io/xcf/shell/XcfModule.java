package io.xcf.shell;

import android.content.Context;

import com.lynx.jsbridge.LynxMethod;
import com.lynx.jsbridge.LynxModule;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;

import io.xcf.rust.XcfCore;

/**
 * ReactLynx 侧通过 NativeModules.XcfModule 调用。
 * 所有 @LynxMethod 由 Lynx 在后台线程调用，可安全执行 JNI 与网络请求。
 */
public class XcfModule extends LynxModule {

    public XcfModule(Context context) {
        super(context);
    }

    @LynxMethod
    public String recommendUrl(String cursor, int size) {
        return XcfCore.recommendUrl(cursor == null ? "" : cursor, size);
    }

    @LynxMethod
    public String detailUrl(String recipeId) {
        return XcfCore.detailUrl(recipeId == null ? "" : recipeId);
    }

    @LynxMethod
    public String parseRecommend(String rawJson) {
        return XcfCore.parseRecommend(rawJson == null ? "" : rawJson);
    }

    @LynxMethod
    public String parseDetail(String rawJson) {
        return XcfCore.parseDetail(rawJson == null ? "" : rawJson);
    }

    @LynxMethod
    public String engineVersion() {
        return "native · " + XcfCore.engineVersion();
    }

    @LynxMethod
    public void copyText(String text) {
        if (text == null) return;
        android.content.ClipboardManager cm =
                (android.content.ClipboardManager) mContext.getSystemService(
                        Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(android.content.ClipData.newPlainText("xcf video url", text));
        }
    }

    /** 原生 GET：请求头与逆向脚本一致；错误以 JSON 返回交由 Rust 解析。 */
    @LynxMethod
    public String httpGet(String url) {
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
            InputStream in = code >= 200 && code < 400
                    ? conn.getInputStream() : conn.getErrorStream();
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
