package io.legado.app.data.entities

import io.legado.app.help.book.isDropped

data class BookProgress(
    val name: String,
    val author: String,
    val durChapterIndex: Int,
    val durChapterPos: Int,
    val durChapterTime: Long,
    val durChapterTitle: String?,
    /** 弃读标记；旧版云端文件没有该字段时为 null，保持本机状态不变。 */
    val isDropped: Boolean? = null,
) {

    constructor(book: Book) : this(
        name = book.name,
        author = book.author,
        durChapterIndex = book.durChapterIndex,
        durChapterPos = book.durChapterPos,
        durChapterTime = book.durChapterTime,
        durChapterTitle = book.durChapterTitle,
        isDropped = book.isDropped,
    )

}