package io.xcf.shell;

import android.app.Activity;
import android.os.Bundle;
import android.view.Window;

import com.lynx.tasm.LynxView;
import com.lynx.tasm.LynxViewBuilder;

/** 原生壳：用 LynxView 渲染 ReactLynx 产物 main.lynx.bundle。 */
public class MainActivity extends Activity {

    private static final String BUNDLE_URL = "main.lynx.bundle";

    private LynxView lynxView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        lynxView = buildLynxView();
        setContentView(lynxView);

        lynxView.renderTemplateUrl(BUNDLE_URL, "");
    }

    private LynxView buildLynxView() {
        LynxViewBuilder builder = new LynxViewBuilder();
        builder.setTemplateProvider(new AssetTemplateProvider(this));
        return builder.build(this);
    }

    @Override
    protected void onDestroy() {
        if (lynxView != null) {
            lynxView.destroy();
            lynxView = null;
        }
        super.onDestroy();
    }
}
