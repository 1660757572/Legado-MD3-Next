package io.legado.app.help.config

import android.annotation.SuppressLint
import androidx.core.content.edit
import splitties.init.appCtx
import io.legado.app.data.entities.Book
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 待读清单：用户自己记录的「下一本想读」列表。
 * 只保存 bookUrl + 书名 + 作者，不写入数据库，避免 Room 迁移。
 */
object ToReadList {

    private const val PREFS_NAME = "to_read_list"
    private const val KEY_ENTRIES = "entries"

    data class Entry(
        val bookUrl: String,
        val name: String,
        val author: String,
    )

    private val prefs by lazy {
        appCtx.getSharedPreferences(PREFS_NAME, 0)
    }

    private val _changes = MutableStateFlow(0L)

    /** 列表内容版本号，供 Compose 观察刷新。 */
    val changes: StateFlow<Long> = _changes.asStateFlow()

    @SuppressLint("ApplySharedPref")
    private fun write(entries: List<Entry>) {
        val raw = entries.joinToString("\n") {
            "${it.bookUrl}\u0000${it.name}\u0000${it.author}"
        }
        prefs.edit().putString(KEY_ENTRIES, raw).commit()
        _changes.value = _changes.value + 1
    }

    fun entries(): List<Entry> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split('\u0000')
            if (parts.size >= 3 && parts[0].isNotBlank()) {
                Entry(parts[0], parts[1], parts[2])
            } else null
        }.toList()
    }

    /** 备份恢复用：用备份里的待读清单覆盖本机列表（去重并保持顺序）。 */
    fun replaceAll(entries: List<Entry>) {
        val seenUrls = hashSetOf<String>()
        val unique = entries.filter { entry ->
            entry.bookUrl.isNotBlank() && seenUrls.add(entry.bookUrl)
        }
        write(unique)
    }

    fun contains(bookUrl: String, name: String, author: String): Boolean {
        return entries().any { it.matches(bookUrl, name, author) }
    }

    fun contains(book: Book): Boolean = contains(book.bookUrl, book.name, book.author)

    fun add(book: Book): Boolean {
        if (contains(book)) return false
        write(entries() + Entry(book.bookUrl, book.name, book.author))
        return true
    }

    fun remove(bookUrl: String, name: String, author: String): Boolean {
        val current = entries()
        val next = current.filterNot { it.matches(bookUrl, name, author) }
        if (next.size == current.size) return false
        write(next)
        return true
    }

    fun remove(book: Book) = remove(book.bookUrl, book.name, book.author)

    fun toggle(book: Book): Boolean {
        return if (contains(book)) {
            remove(book)
            false
        } else {
            add(book)
            true
        }
    }

    private fun Entry.matches(bookUrl: String, name: String, author: String): Boolean {
        return this.bookUrl == bookUrl ||
            (this.name == name && this.author == author)
    }
}

