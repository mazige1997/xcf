package io.xcf.shell

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import io.xcf.shell.data.AppContainer
import io.xcf.shell.data.AppContainerImpl

class XcfApplication : Application(), ImageLoaderFactory {
    val container: AppContainer by lazy { AppContainerImpl(this) }

    /**
     * 全局图片加载配置，对齐官方 Jetcaster 示例：
     * - 内存缓存按可用内存的 25%，磁盘缓存 40MB，避免反复从网络解码；
     * - 关闭对 Cache-Control 头的严格遵循（图片 CDN 的缓存头常不稳定）；
     * - allowHardware 默认 true：使用硬件位图，减少内存与解码开销；
     * - 解码默认跑在 Dispatchers.IO 线程池，天然多线程并发解码。
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizePercent(0.25)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("image_cache"))
                .maxSizeBytes(40L * 1024 * 1024)
                .build()
        }
        .respectCacheHeaders(false)
        .allowHardware(true)
        .build()
}
