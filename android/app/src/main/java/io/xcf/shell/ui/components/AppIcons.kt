package io.xcf.shell.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * 仅补充 material-icons-core 未包含、而项目需要用到的两个图标。
 * 用自定义 ImageVector 避免引入体积巨大的 material-icons-extended（数千图标全部进 dex）。
 * path 采用 Material Icons 官方 24dp 标准数据。
 */
private fun materialPath(
    name: String,
    pathString: String,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).addPath(
    pathData = PathParser().parsePathString(pathString).toNodes(),
    fill = SolidColor(Color.Black),
).build()

/** 发现页图标（对应 core 中缺失的 Icons.Filled.Explore）。 */
val Explore: ImageVector = materialPath(
    name = "Explore",
    pathString = "M12 10.9c-.61 0-1.1.49-1.1 1.1s.49 1.1 1.1 1.1c.61 0 1.1-.49 1.1-1.1s-.49-1.1-1.1-1.1zM12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm2.19 12.19L6 18l3.81-8.19L18 6l-3.81 8.19z",
)

/** 全屏播放图标（对应 core 中缺失的 Icons.Filled.Fullscreen）。 */
val Fullscreen: ImageVector = materialPath(
    name = "Fullscreen",
    pathString = "M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z",
)
