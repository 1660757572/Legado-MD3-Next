package io.legado.app.help.config

import android.content.Context.MODE_PRIVATE
import androidx.core.content.edit
import splitties.init.appCtx

/**
 * 首页「回忆」组件里不想出现的书。
 *
 * 只按 bookUrl 记一个字符串集合：详情页开关写入，HomeViewModel 取随机笔记后过滤。
 * 单独用一份 SharedPreferences，避免为一个开关动 Book 表和 Room 迁移。
 *
 * 笔记/书签在换源后仍以「书名 + 作者」跨源关联，bookUrl 可能和详情页当前源不一致，
 * 所以同时记一个 `name\u0000author` 关联键，两边的任一个命中都算排除。
 */
object MemoryNoteExclusions {
    private const val PREFS = "MemoryNoteExclusions"
    private const val KEY_URLS = "excluded_book_urls"
    private const val KEY_IDENTITIES = "excluded_book_identities"

    private val sp by lazy { appCtx.getSharedPreferences(PREFS, MODE_PRIVATE) }

    private fun identityKey(bookName: String, bookAuthor: String): String? {
        val name = bookName.trim()
        if (name.isEmpty()) return null
        return "$name\u0000${bookAuthor.trim()}"
    }

    fun isExcluded(bookUrl: String, bookName: String = "", bookAuthor: String = ""): Boolean {
        val urls = sp.getStringSet(KEY_URLS, emptySet()).orEmpty()
        if (bookUrl.isNotBlank() && bookUrl in urls) return true
        val name = bookName.trim()
        if (name.isEmpty()) return false
        val author = bookAuthor.trim()
        return sp.getStringSet(KEY_IDENTITIES, emptySet()).orEmpty().any { id ->
            val sep = id.indexOf('\u0000')
            if (sep < 0) return@any false
            val storedName = id.substring(0, sep)
            val storedAuthor = id.substring(sep + 1)
            storedName == name &&
                (storedAuthor == author || storedAuthor.isEmpty() || author.isEmpty())
        }
    }

    fun setExcluded(
        bookUrl: String,
        bookName: String = "",
        bookAuthor: String = "",
        excluded: Boolean,
    ) {
        val urls = sp.getStringSet(KEY_URLS, emptySet()).orEmpty().toMutableSet()
        val identities = sp.getStringSet(KEY_IDENTITIES, emptySet()).orEmpty().toMutableSet()
        if (excluded) {
            if (bookUrl.isNotBlank()) urls += bookUrl
            identityKey(bookName, bookAuthor)?.let { identities += it }
        } else {
            if (bookUrl.isNotBlank()) urls -= bookUrl
            identityKey(bookName, bookAuthor)?.let { identities -= it }
        }
        sp.edit {
            putStringSet(KEY_URLS, urls)
            putStringSet(KEY_IDENTITIES, identities)
        }
    }
}
