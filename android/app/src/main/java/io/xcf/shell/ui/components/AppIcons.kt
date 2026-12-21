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

// ===== 播放控制图标：core 只含 PlayArrow，以下三个采用 Material Icons 官方 24dp path =====
/** 暂停（对应 Icons.Filled.Pause）。 */
val Pause: ImageVector = materialPath(
    name = "Pause",
    pathString = "M6 19h4V5H6v14zm8-14v14h4V5h-4z",
)

/** 回退（对应 Icons.Filled.Replay，后退 10 秒）。 */
val Replay: ImageVector = materialPath(
    name = "Replay",
    pathString = "M12 5V1L7 6l5 5V7c3.31 0 6 2.69 6 6s-2.69 6-6 6-6-2.69-6-6H4c0 4.42 3.58 8 8 8s8-3.58 8-8-3.58-8-8-8z",
)

/** 快进（对应 Icons.Filled.FastForward，前进 10 秒）。 */
val FastForward: ImageVector = materialPath(
    name = "FastForward",
    pathString = "M4 18l8.5-6L4 6v12zm9-12v12l8.5-6L13 6z",
)

// ===== 详情/我的页图标：core 未稳定提供，统一用官方 24dp path 自定义，避免 extended 体积 =====
/** 评分星标（对应 Icons.Filled.Star）。 */
val Star: ImageVector = materialPath(
    name = "Star",
    pathString = "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z",
)

/** 外观/主题（对应 Icons.Filled.Palette）。 */
val Palette: ImageVector = materialPath(
    name = "Palette",
    pathString = "M12 3c-4.97 0-9 4.03-9 9s4.03 9 9 9c.83 0 1.5-.67 1.5-1.5 0-.39-.15-.74-.39-1.01-.23-.26-.38-.61-.38-.99 0-.83.67-1.5 1.5-1.5H16c2.76 0 5-2.24 5-5 0-4.42-4.03-8-9-8z",
)

/** 设置/通用（对应 Icons.Filled.Settings）。 */
val SettingsGear: ImageVector = materialPath(
    name = "Settings",
    pathString = "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.06-.94l2.03-1.58c.18-.14.23-.41.12-.61l-1.92-3.32c-.12-.22-.37-.29-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94L14.4 2.81c-.04-.24-.24-.41-.48-.41h-3.84c-.24 0-.43.17-.47.41L9.25 5.35C8.66 5.59 8.12 5.92 7.63 6.29L5.24 5.33c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.04.3-.06.62-.06.94s.02.64.06.94l-2.03 1.58c-.18.14-.23.41-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .43-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.49-.12-.61l-2.03-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z",
)

/** 关于/信息（对应 Icons.Filled.Info）。 */
val InfoCircle: ImageVector = materialPath(
    name = "Info",
    pathString = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-6h2v6zm0-8h-2V7h2v2z",
)

/** 清除缓存（对应 Icons.Filled.Delete）。 */
val Trash: ImageVector = materialPath(
    name = "Delete",
    pathString = "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z",
)

/** 列表项右箭头（对应 Icons.Filled.KeyboardArrowRight）。 */
val ChevronRight: ImageVector = materialPath(
    name = "KeyboardArrowRight",
    pathString = "M8.59 16.59L13.17 12 8.59 7.41 10 6l6 6-6 6-1.41-1.41z",
)

/** 搜索（对应 Icons.Filled.Search）。 */
val SearchIcon: ImageVector = materialPath(
    name = "Search",
    pathString = "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z",
)

/** 收藏夹（对应 Icons.Filled.FavoriteBorder，我的页入口）。 */
val Bookmark: ImageVector = materialPath(
    name = "BookmarkBorder",
    pathString = "M17 3H7c-1.1 0-1.99.9-1.99 2L5 21l7-3 7 3V5c0-1.1-.9-2-2-2zm0 15l-5-2.18L7 18V5h10v13z",
)
