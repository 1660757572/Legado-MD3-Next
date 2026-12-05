package io.legado.app.domain.gateway

import io.legado.app.data.entities.BookMarking
import kotlinx.coroutines.flow.Flow

interface BookMarkingGateway {
    /** 全部划线与笔记，供书签管理页按书聚合和跨书搜索。 */
    fun flowAll(): Flow<List<BookMarking>>

    /** 按「书名+作者」查，供保存去重/定位；chapterIndex 可空。 */
    suspend fun getByBook(
        bookName: String,
        bookAuthor: String,
        chapterIndex: Int?
    ): List<BookMarking>

    /** 按「书名+作者」流式订阅全部章节，供目录 Sheet 笔记页跨源展示。 */
    fun flowByBook(bookName: String, bookAuthor: String): Flow<List<BookMarking>>

    /** 首页「回忆」：随机取若干条写了备注的笔记（调用方再筛掉私密书籍）。 */
    suspend fun randomNotes(limit: Int): List<BookMarking>

    suspend fun getById(id: String): BookMarking?
    suspend fun upsert(bookMarking: BookMarking)
    suspend fun setEnabled(id: String, enabled: Boolean)
    suspend fun delete(id: String)
}
