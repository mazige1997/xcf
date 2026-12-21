package io.xcf.shell.util

import io.xcf.shell.data.RecommendItem

/**
 * 下厨房的图片 URL 模板支持 {width}/{height}/{format} 占位符。
 * 列表缩略图用较小的 webp 版本，能显著减少下载字节与解码内存
 * （参考官方 Jetcaster 示例按目标尺寸请求图片的思路）。
 */
fun thumbnailUrl(item: RecommendItem, size: Int = 480): String {
    val pattern = item.image?.urlPattern
    if (!pattern.isNullOrBlank() && pattern.contains("{width}")) {
        return pattern
            .replace("{width}", size.toString())
            .replace("{height}", size.toString())
            .replace("{format}", "webp")
    }
    return item.image?.url.orEmpty()
}
