package io.legado.app.core.ui.morph

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import java.util.concurrent.ConcurrentHashMap

/**
 * 记录图书封面在全局坐标中的锚点信息，用于无缝 Morph 展开到阅读器、漫画或有声书界面。
 */
@Immutable
data class BookCoverMorphAnchor(
    val bounds: Rect,
    val cornerRadiusPx: Float,
    val bookName: String?,
    val author: String?,
    val coverPath: String?,
    val sourceOrigin: String? = null,
    val bookUrl: String? = null,
    val badgeText: String? = null,
    val showBadgeDot: Boolean = false,
    val leftBottomText: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
)

object BookCoverMorphAnchors {
    /**
     * 只存坐标引用和元数据，不存每帧算好的 bounds：首页每块封面每帧都会回调 report，
     * 以前每次回调都 boundsInRoot() 遍历坐标树 + 新建锚点对象，滑动期是固定的主线程开销和 GC 来源。
     * bounds 改为 [get] 时（morph 真正开始的那一刻）按需算一次，永远比逐帧缓存更新鲜。
     */
    private class Entry(
        val coordinates: LayoutCoordinates,
        val cornerRadiusPx: Float,
        val bookName: String?,
        val author: String?,
        val coverPath: String?,
        val sourceOrigin: String?,
        val bookUrl: String?,
        val badgeText: String?,
        val showBadgeDot: Boolean,
        val leftBottomText: String?,
        val timestamp: Long,
    ) {
        /** 节点已 detach 时的兜底 bounds（封面已离屏销毁，morph 起点用最后一次已知位置）。 */
        var lastBounds: Rect = Rect.Zero
    }

    private val anchors = ConcurrentHashMap<String, Entry>()

    var activeMorphKey by mutableStateOf<String?>(null)
    var activeMorphState by mutableStateOf<BookMorphState?>(null)

    fun setActiveMorph(key: String?, state: BookMorphState?) {
        activeMorphKey = key
        activeMorphState = state
    }

    fun clearActiveMorph(key: String?) {
        if (key == null || isMorphing(key)) {
            activeMorphKey = null
            activeMorphState = null
        }
    }

    fun clearActiveMorphKey(key: String?) {
        clearActiveMorph(key)
    }

    fun isMorphing(key: String?): Boolean {
        val active = activeMorphKey ?: return false
        if (key.isNullOrBlank()) return false
        if (key == active) return true
        val isDetailActive = isDetailKey(active)
        val isDetailCurrent = isDetailKey(key)
        if (isDetailActive != isDetailCurrent) return false
        val cleanActive = cleanKey(active)
        val cleanCurrent = cleanKey(key)
        return cleanActive == cleanCurrent ||
                cleanActive.endsWith(":$cleanCurrent") ||
                cleanCurrent.endsWith(":$cleanActive")
    }

    private fun isDetailKey(key: String): Boolean =
        key.startsWith("cover:detail:") || key.startsWith("book-info-cover:")

    private fun cleanKey(key: String): String =
        key.removePrefix("cover:shelf:")
            .removePrefix("cover:detail:")
            .removePrefix("book-info-cover:")
            .removePrefix("book-cover:")

    /**
     * 判断指定书源/书架封面当前是否应当隐藏（让位给飞行封面）。
     *
     * 参考播放悬浮胶囊方案：在 graphicsLayer 内动态读取动画进度 progress.value。
     * - 动画进行中 (progress > 0.001f)：源封面隐藏 (alpha = 0f)，避免双封面叠影；
     * - 动画归零收回 (progress <= 0.001f)：源封面在同一绘制帧瞬间显现 (alpha = 1f)，
     *   与飞行封面隐去实现零延迟接力，彻底消除等待 onDispose/popBackStack 导致的空白跳闪。
     */
    fun isOriginCoverHidden(key: String?): Boolean {
        if (!isMorphing(key)) return false
        val state = activeMorphState ?: return true
        return state.progress.value > 0.001f
    }

    fun report(
        key: String?,
        coordinates: LayoutCoordinates,
        cornerRadiusPx: Float,
        bookName: String? = null,
        author: String? = null,
        coverPath: String? = null,
        sourceOrigin: String? = null,
        bookUrl: String? = null,
        badgeText: String? = null,
        showBadgeDot: Boolean = false,
        leftBottomText: String? = null,
    ) {
        if (key.isNullOrBlank() || !coordinates.isAttached) return
        // 坐标引用和元数据都没变就直接返回：滑动期每帧每封面零分配、零坐标树遍历。
        val existing = anchors[key]
        if (existing != null &&
            existing.coordinates === coordinates &&
            existing.cornerRadiusPx == cornerRadiusPx &&
            existing.bookName == bookName &&
            existing.author == author &&
            existing.coverPath == coverPath &&
            existing.sourceOrigin == sourceOrigin &&
            existing.bookUrl == bookUrl &&
            existing.badgeText == badgeText &&
            existing.showBadgeDot == showBadgeDot &&
            existing.leftBottomText == leftBottomText
        ) {
            return
        }
        anchors[key] = Entry(
            coordinates = coordinates,
            cornerRadiusPx = cornerRadiusPx,
            bookName = bookName,
            author = author,
            coverPath = coverPath,
            sourceOrigin = sourceOrigin,
            bookUrl = bookUrl,
            badgeText = badgeText,
            showBadgeDot = showBadgeDot,
            leftBottomText = leftBottomText,
            timestamp = System.currentTimeMillis(),
        ).also { it.lastBounds = existing?.lastBounds ?: Rect.Zero }
        // 批量淘汰：超出上限 16 条才扫一次降回 80，避免每帧每封面都做 O(n) 扫描
        if (anchors.size > 96) {
            anchors.entries.sortedBy { it.value.timestamp }
                .take(anchors.size - 80)
                .forEach { anchors.remove(it.key) }
        }
    }

    /** 按需取 bounds：节点还在就现算（最新位置），已销毁就用最后一次已知位置。 */
    private fun anchorOf(entry: Entry): BookCoverMorphAnchor? {
        val bounds = if (entry.coordinates.isAttached) {
            entry.coordinates.boundsInRoot().also { entry.lastBounds = it }
        } else {
            entry.lastBounds
        }
        if (bounds.isEmpty) return null
        return BookCoverMorphAnchor(
            bounds = bounds,
            cornerRadiusPx = entry.cornerRadiusPx,
            bookName = entry.bookName,
            author = entry.author,
            coverPath = entry.coverPath,
            sourceOrigin = entry.sourceOrigin,
            bookUrl = entry.bookUrl,
            badgeText = entry.badgeText,
            showBadgeDot = entry.showBadgeDot,
            leftBottomText = entry.leftBottomText,
            timestamp = entry.timestamp,
        )
    }

    fun get(key: String?): BookCoverMorphAnchor? {
        if (key.isNullOrBlank()) return null
        anchors[key]?.let { entry ->
            anchorOf(entry)?.let { return it }
        }
        val isDetail = isDetailKey(key)
        // 兜底策略：只在同一命名空间内允许部分匹配
        val fallback = anchors.entries.firstOrNull {
            isDetailKey(it.key) == isDetail &&
                    (it.key.contains(key) || key.contains(it.key))
        }?.value ?: return null
        return anchorOf(fallback)
    }

    fun remove(key: String?) {
        if (key != null) anchors.remove(key)
    }
}
