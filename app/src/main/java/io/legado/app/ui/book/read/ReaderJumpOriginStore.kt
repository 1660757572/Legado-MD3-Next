package io.legado.app.ui.book.read

/**
 * 详情页从书签/笔记跳读时暂存的原阅读进度。
 *
 * 跳读仍会按原有逻辑更新书籍进度；这里只记住跳转前的位置，退出阅读时询问是否回到原处。
 * 进程被杀后丢失也没关系：此时书籍进度已经落在跳读章节，属于正常阅读结果。
 */
object ReaderJumpOriginStore {

    data class Origin(
        val bookUrl: String,
        val chapterIndex: Int,
        val chapterPos: Int,
        val chapterTitle: String,
    )

    @Volatile
    private var origin: Origin? = null

    @Synchronized
    fun remember(origin: Origin) {
        this.origin = origin
    }

    @Synchronized
    fun peek(bookUrl: String? = null): Origin? {
        val current = origin ?: return null
        return if (bookUrl == null || current.bookUrl == bookUrl) current else null
    }

    @Synchronized
    fun clear() {
        origin = null
    }

    fun hasPending(bookUrl: String? = null): Boolean =
        if (bookUrl == null) peek() != null else peek(bookUrl) != null
}
