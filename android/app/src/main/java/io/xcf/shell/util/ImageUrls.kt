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

/**
 * 把 Rust 解析出的步骤图（形如 ...?imageView2/1/w/800/h/800/q/75/format/jpeg）
 * 转成小尺寸缩略图 URL，用于列表/步骤卡片默认展示；点击后再加载原图。
 * 针对下厨房 url_pattern 的 {width}/{height}/{format} 三种占位符做透明替换。
 */
fun stepThumbUrl(url: String, size: Int = 360): String {
    if (url.isBlank()) return url
    return url
        .replace(Regex("(/w/)800(/h/)800"), "/w/$size/h/$size")
        .replace(Regex("_800w_800h"), "_${size}w_${size}h")
        .replace("w/800/h/800", "w/$size/h/$size")
}
