package io.legado.app.ui.main.home

import android.app.Application
import androidx.core.content.edit
import coil3.ImageLoader
import coil3.memory.MemoryCache
import io.legado.app.domain.gateway.CoverSettingsGateway
import io.legado.app.help.config.LocalConfig
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.widget.components.image.cover.buildCoverImageRequest
import io.legado.app.ui.widget.components.image.cover.coverMemoryCacheKey
import io.legado.app.ui.widget.components.image.cover.isDefaultCoverPath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * 首页首屏封面预热。
 *
 * 和书架预热（[io.legado.app.ui.main.bookshelf.BookshelfCoverPreloader]）同一个思路：
 * 进程刚起来时 Coil 内存缓存是空的，首页卡片必须等「读盘 + 解码」完成才有封面，
 * 开屏揭开后还是一片灰底陆续补图。这里在 MainActivity.onCreate 就按上一次会话
 * 记下的首页封面清单提前解码，卡片请求带了 placeholderMemoryCacheKey，
 * 内存缓存命中时第一帧直接就是封面。
 *
 * 清单在首页每次数据变化后落盘（[updateManifest]），所以「关闭应用前预备下次启动」
 * 不依赖任何退出回调——Android 没有可靠的退出时机，清单随时都是最新的，
 * 下次冷启动直接读它即可。
 */
class HomeCoverPreloader(
    private val application: Application,
    private val imageLoader: ImageLoader,
    private val coverSettingsGateway: CoverSettingsGateway,
) {

    /** Activity 因主题/语言重建会再走 onCreate，同一进程只预热一次。 */
    @Volatile
    private var warmed = false

    /** 一条待预热的首页封面：slot 决定内存缓存键的命名空间，必须和卡片请求完全一致。 */
    data class Entry(
        val slot: String,
        val bookUrl: String,
        val coverPath: String,
        val sourceOrigin: String?,
    )

    suspend fun preloadFromManifest(): Int {
        if (warmed) return 0
        val coverSettings = coverSettingsGateway.currentSettings
        // 全局默认封面时卡片根本不加载真实封面，预热白耗解码
        if (coverSettings.useDefaultCover) return 0
        val entries = withContext(Dispatchers.IO) { readManifest() }
        if (entries.isEmpty()) return 0

        return withContext(Dispatchers.IO) {
            val density = application.resources.displayMetrics.density
            val targets = entries.mapNotNull { entry ->
                val key = entry.memoryCacheKey() ?: return@mapNotNull null
                if (imageLoader.memoryCache?.get(MemoryCache.Key(key))?.image != null) {
                    return@mapNotNull null
                }
                val widthPx = (entry.slot.widthDp() * density).roundToInt().coerceAtLeast(1)
                PreloadTarget(
                    memoryCacheKey = key,
                    entry = entry,
                    widthPx = widthPx,
                    heightPx = (widthPx * 7f / 5f).roundToInt(),
                )
            }.distinctBy { it.memoryCacheKey }.take(MAX_PRELOAD_COVERS)
            if (targets.isEmpty()) {
                warmed = true
                return@withContext 0
            }
            val semaphore = Semaphore(PRELOAD_CONCURRENCY)
            coroutineScope {
                targets.forEach { target ->
                    launch {
                        semaphore.withPermit {
                            try {
                                val request = buildCoverImageRequest(
                                    context = application,
                                    data = target.entry.coverPath,
                                    sourceOrigin = target.entry.sourceOrigin,
                                    loadOnlyWifi = coverSettings.loadOnlyOnWifi,
                                    // 预热结果只进内存缓存，不经过 target，过渡动画没有意义
                                    crossfade = false,
                                    memoryCacheKey = target.memoryCacheKey,
                                    bookUrl = target.entry.bookUrl,
                                    preferCache = true,
                                ) {
                                    size(target.widthPx, target.heightPx)
                                }
                                imageLoader.execute(request)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                // 预热失败不影响卡片：卡片自己的请求会照常重试
                            }
                        }
                    }
                }
            }
            warmed = true
            targets.size
        }
    }

    /** 首页数据变化后落盘最新清单；内容没变不写。 */
    suspend fun updateManifest(entries: List<Entry>) {
        withContext(Dispatchers.IO) {
            val serialized = entries
                .filterNot { isDefaultCoverPath(it.coverPath) }
                .take(MAX_MANIFEST_ENTRIES)
                .joinToString("\n") { entry ->
                    listOf(entry.slot, entry.bookUrl, entry.coverPath, entry.sourceOrigin.orEmpty())
                        .joinToString("\t")
                }
            if (serialized != LocalConfig.getString(MANIFEST_KEY, null)) {
                LocalConfig.edit { putString(MANIFEST_KEY, serialized) }
            }
        }
    }

    private fun readManifest(): List<Entry> =
        LocalConfig.getString(MANIFEST_KEY, null)
            ?.lineSequence()
            ?.mapNotNull { line ->
                val parts = line.split("\t")
                if (parts.size < 3) return@mapNotNull null
                Entry(
                    slot = parts[0],
                    bookUrl = parts[1],
                    coverPath = parts[2],
                    sourceOrigin = parts.getOrNull(3)?.takeIf { it.isNotEmpty() },
                )
            }
            ?.toList()
            .orEmpty()

    private fun Entry.memoryCacheKey(): String? {
        val sharedKey = when (slot) {
            SLOT_RECENT -> bookCoverSharedElementKey(bookUrl)
            SLOT_CAROUSEL -> bookCoverSharedElementKey(bookUrl, "home-carousel")
            SLOT_TO_READ -> bookCoverSharedElementKey(bookUrl, "home-to-read-list")
            SLOT_IN_PROGRESS -> bookCoverSharedElementKey(bookUrl, "home-in-progress-list")
            else -> return null
        }
        return coverMemoryCacheKey(sharedCoverKey = sharedKey, explicitKey = null, path = coverPath)
    }

    /** 各 slot 的显示宽度（dp）：按卡片布局取值，宁大勿小，小了缓存图会发虚。 */
    private fun String.widthDp(): Int = when (this) {
        SLOT_RECENT -> 72
        SLOT_CAROUSEL -> 90
        else -> 36
    }

    private data class PreloadTarget(
        val memoryCacheKey: String,
        val entry: Entry,
        val widthPx: Int,
        val heightPx: Int,
    )

    companion object {
        const val SLOT_RECENT = "recent"
        const val SLOT_CAROUSEL = "carousel"
        const val SLOT_TO_READ = "to-read"
        const val SLOT_IN_PROGRESS = "in-progress"

        private const val MANIFEST_KEY = "homeCoverManifest"
        private const val MAX_MANIFEST_ENTRIES = 32
        private const val MAX_PRELOAD_COVERS = 24
        private const val PRELOAD_CONCURRENCY = 2
    }
}