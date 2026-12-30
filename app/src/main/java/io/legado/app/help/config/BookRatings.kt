package io.legado.app.help.config

import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import splitties.init.appCtx

/**
 * 书籍评分：bookUrl -> 0.5 ~ 5.0。
 * 只保存在本地偏好，避免为一个可选字段做 Room 迁移。
 */
object BookRatings {

    private const val PREFS = "BookRatings"
    private const val KEY = "ratings"

    private val sp by lazy { appCtx.getSharedPreferences(PREFS, 0) }

    private data class Snapshot(val raw: String?, val ratings: Map<String, Float>)

    @Volatile
    private var snapshotCache: Snapshot? = null

    private val _changes = MutableStateFlow(0L)

    val changes: StateFlow<Long> = _changes.asStateFlow()

    private fun readRaw(): String? = sp.getString(KEY, null)

    private fun parse(raw: String?): Map<String, Float> {
        if (raw.isNullOrEmpty()) return emptyMap()
        val map = LinkedHashMap<String, Float>()
        raw.lineSequence().forEach { line ->
            val sep = line.indexOf('\u0000')
            if (sep > 0) {
                val url = line.substring(0, sep)
                line.substring(sep + 1).toFloatOrNull()?.let { map[url] = it }
            }
        }
        return map
    }

    /** 当前全部评分（按 bookUrl 索引）。内部按原始串缓存，避免列表/排序逐本重复解析。 */
    fun all(): Map<String, Float> {
        val raw = readRaw()
        val cached = snapshotCache
        if (cached != null && cached.raw == raw) return cached.ratings
        val parsed = parse(raw)
        snapshotCache = Snapshot(raw, parsed)
        return parsed
    }

    fun get(bookUrl: String): Float {
        if (bookUrl.isBlank()) return 0f
        return all()[bookUrl] ?: 0f
    }

    fun set(bookUrl: String, rating: Float) {
        if (bookUrl.isBlank()) return
        val value = rating.coerceIn(0f, 5f)
        val map = LinkedHashMap(all())
        if (value <= 0f) map.remove(bookUrl) else map[bookUrl] = value
        val raw = map.entries.joinToString("\n") { "${it.key}\u0000${it.value}" }
        sp.edit {
            putString(KEY, raw)
        }
        snapshotCache = Snapshot(raw, map)
        _changes.value = _changes.value + 1
    }

    fun format(rating: Float): String {
        if (rating <= 0f) return ""
        val rounded = kotlin.math.round(rating * 2f) / 2f
        return if (rounded % 1f == 0f) rounded.toInt().toString()
        else String.format(java.util.Locale.US, "%.1f", rounded)
    }
}
