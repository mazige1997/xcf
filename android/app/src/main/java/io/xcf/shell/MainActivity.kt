package io.xcf.shell

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import io.xcf.shell.ui.XcfApp
import io.xcf.shell.util.JankMonitor

class MainActivity : ComponentActivity() {
    private val container by lazy { (application as XcfApplication).container }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        JankMonitor.install(window)
        JankMonitor.setTracking(true)
        setContent {
            XcfApp(container = container)
        }
    }

    override fun onResume() {
        super.onResume()
        JankMonitor.setTracking(true)
    }

    override fun onPause() {
        JankMonitor.setTracking(false)
        super.onPause()
    }
}
