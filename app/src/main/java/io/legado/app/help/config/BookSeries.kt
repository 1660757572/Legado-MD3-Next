package io.legado.app.help.config

import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import splitties.init.appCtx

/**
 * 系列书归纳：用户把书架里同一系列的多本书归到一组。
 * 只保存 bookUrl 分组，不改书架展示、不写数据库，避免 Room 迁移。
 */
object BookSeries {

    private const val PREFS = "BookSeries"
    private const val KEY = "groups"

    private val sp by lazy { appCtx.getSharedPreferences(PREFS, 0) }

    private val _changes = MutableStateFlow(0L)

    val changes: StateFlow<Long> = _changes.asStateFlow()

    private fun readGroups(): List<List<String>> {
        val raw = sp.getString(KEY, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val urls = line.split('\u0001').filter { it.isNotBlank() }.distinct()
            urls.takeIf { it.size >= 2 }
        }.toList()
    }

    private fun write(groups: List<List<String>>) {
        val raw = groups
            .map { it.distinct() }
            .filter { it.size >= 2 }
            .joinToString("\n") { it.joinToString("\u0001") }
        sp.edit().putString(KEY, raw).apply()
        _changes.value = _changes.value + 1
    }

    /** 某本书所属系列的全部成员（包含自己）；未归纳时为空集。 */
    fun membersOf(bookUrl: String): Set<String> {
        if (bookUrl.isBlank()) return emptySet()
        return readGroups().firstOrNull { bookUrl in it }?.toSet() ?: emptySet()
    }

    /** 某本书的同系列其他书；未归纳时为空。 */
    fun relatedOf(bookUrl: String): List<String> {
        return membersOf(bookUrl).filter { it != bookUrl }.toList()
    }

    /**
     * 以 [anchorUrl] 为当前书重设它所在系列的成员（不含自己）。
     * 选中的书会从旧系列移出，避免一本书同时出现在多个系列里；空选择等同取消归纳。
     */
    fun setSeries(anchorUrl: String, selectedUrls: Collection<String>) {
        if (anchorUrl.isBlank()) return
        val nextMembers = (selectedUrls + anchorUrl)
            .filter { it.isNotBlank() }
            .distinct()
        val kept = readGroups()
            .map { group -> group.filterNot { it in nextMembers } }
            .filter { it.size >= 2 }
        val nextGroups = if (nextMembers.size >= 2) kept + listOf(nextMembers) else kept
        write(nextGroups)
    }

    /** 把某本书从所属系列移出；系列剩余不足两本时整组移除。 */
    fun clear(bookUrl: String) {
        if (bookUrl.isBlank()) return
        val next = readGroups()
            .map { group -> group.filterNot { it == bookUrl } }
            .filter { it.size >= 2 }
        write(next)
    }
}
