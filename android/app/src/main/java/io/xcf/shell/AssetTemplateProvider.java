package io.xcf.shell;

import android.content.Context;

import com.lynx.tasm.provider.AbsTemplateProvider;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** 从 assets 加载 ReactLynx 构建产物 main.lynx.bundle。 */
public class AssetTemplateProvider extends AbsTemplateProvider {

    private final Context mContext;

    public AssetTemplateProvider(Context context) {
        this.mContext = context.getApplicationContext();
    }

    @Override
    public void loadTemplate(String uri, Callback callback) {
        new Thread(() -> {
            try (InputStream in = mContext.getAssets().open(uri);
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[1024];
                int len;
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
                callback.onSuccess(out.toByteArray());
            } catch (IOException e) {
                callback.onFailed(e.getMessage());
            }
        }, "xcf-template-loader").start();
    }
}
