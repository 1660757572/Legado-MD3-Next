package io.legado.app.domain.model.settings

data class DownloadCacheSettings(
    val bitmapCacheSize: Int = 50,
    val imageRetainNum: Int = 0,
    val preDownloadNum: Int = 10,
    val preDownloadNumPrev: Int = 0,
    val threadCount: Int = 16,
    val cacheBookThreadCount: Int = 16,
    val userAgent: String = "",
    val cronetEnabled: Boolean = false,
    /** 是否允许自动清理书籍/图片/漫画缓存（关闭后只保留手动清理）。 */
    val autoCleanBookCache: Boolean = true,
)
