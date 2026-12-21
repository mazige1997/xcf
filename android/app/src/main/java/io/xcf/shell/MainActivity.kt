package io.xcf.shell

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import io.xcf.shell.ui.XcfApp
import io.xcf.shell.util.JankMonitor

class MainActivity : ComponentActivity() {
    private val container by lazy { (application as XcfApplication).container }

    override fun onCreate(savedInstanceState: Bundle?) {
        // 与官方示例（JetNews/Jetcaster/Reply）一致：内容延伸到系统栏，
        // 由 Scaffold 的 insets 与主题里的状态栏图标配色统一处理。
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // 兜底：按系统主题先设一次状态栏图标明暗（默认 SYSTEM 主题）。
        // 主题切换时由 XcfTheme 的 SideEffect 再次按实际主题更新。
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isSystemInDarkThemeCompat()
            isAppearanceLightNavigationBars = !isSystemInDarkThemeCompat()
        }
        JankMonitor.install(window)
        // 帧率统计默认关闭，仅在设置页开启后跟踪，避免每帧无谓开销。
        setContent {
            XcfApp(container = container)
        }
    }

    private fun isSystemInDarkThemeCompat(): Boolean {
        val nightMask = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return nightMask == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }
}
