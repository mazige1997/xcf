package io.xcf.shell.util

import android.view.Window
import androidx.metrics.performance.JankStats
import androidx.metrics.performance.PerformanceMetricsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object JankMonitor {
    private var jankStats: JankStats? = null
    private var stateHolder: PerformanceMetricsState.Holder? = null
    private val _jankFrames = MutableStateFlow(0)
    private val _totalFrames = MutableStateFlow(0)

    val jankFrames: StateFlow<Int> = _jankFrames.asStateFlow()
    val totalFrames: StateFlow<Int> = _totalFrames.asStateFlow()

    fun install(window: Window) {
        if (jankStats != null) return
        stateHolder = PerformanceMetricsState.getHolderForHierarchy(window.decorView)
        jankStats = JankStats.createAndTrack(
            window,
            JankStats.OnFrameListener { frameData ->
                _totalFrames.value += 1
                if (frameData.isJank) _jankFrames.value += 1
            },
        )
        // 默认不跟踪，避免每帧回调带来的常驻开销；由设置页按需开启。
        setTracking(false)
    }

    fun setScreen(name: String) {
        stateHolder?.state?.putState("screen", name)
    }

    fun setTracking(enabled: Boolean) {
        jankStats?.isTrackingEnabled = enabled
    }
}
