package io.legado.app.data.entities.readRecord

import io.legado.app.data.entities.Book

/**
 * 「关闭阅读记录」不仅阻止后续写入，也要把已有历史从阅读记录、总览统计和时长中隐藏。
 *
 * 书籍移出隐私分组时 [Book.disableReadRecord] 会恢复为 false，历史记录随之重新出现，
 * 因此这里只做展示层过滤，不删除数据库里的任何行。
 */
object ReadRecordPrivacy {

    fun disabledKeys(books: List<Book>): Set<String> =
        books.asSequence()
            // 私密 = 单本私密标记 ∪ 所属私密分组（后者由 UpdateBooksGroupUseCase 同步为
            // disableReadRecord）。两者都视作不计入任何阅读数据。
            .filter { it.disableReadRecord || it.isPrivate }
            .map { ReadRecordIdentity.key(it.name, it.author) }
            .toSet()

    fun isVisible(
        bookName: String,
        bookAuthor: String,
        disabledKeys: Set<String>,
    ): Boolean = disabledKeys.isEmpty() ||
        ReadRecordIdentity.key(bookName, bookAuthor) !in disabledKeys

    fun visibleDetails(
        details: List<ReadRecordDetail>,
        disabledKeys: Set<String>,
    ): List<ReadRecordDetail> = if (disabledKeys.isEmpty()) {
        details
    } else {
        details.filter { isVisible(it.bookName, it.bookAuthor, disabledKeys) }
    }

    fun visibleRecords(
        records: List<ReadRecord>,
        disabledKeys: Set<String>,
    ): List<ReadRecord> = if (disabledKeys.isEmpty()) {
        records
    } else {
        records.filter { isVisible(it.bookName, it.bookAuthor, disabledKeys) }
    }

    fun visibleSessions(
        sessions: List<ReadRecordSession>,
        disabledKeys: Set<String>,
    ): List<ReadRecordSession> = if (disabledKeys.isEmpty()) {
        sessions
    } else {
        sessions.filter { isVisible(it.bookName, it.bookAuthor, disabledKeys) }
    }
}
