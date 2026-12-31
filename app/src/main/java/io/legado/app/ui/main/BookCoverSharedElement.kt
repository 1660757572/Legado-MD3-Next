package io.legado.app.ui.main

/**
 * 图书形变动画封面键规范。
 * 通过显式的作用域命名空间（shelf / detail）实现天然隔离，
 * 杜绝字符串模糊匹配与不同层级间的锚点污染。
 */
object BookCoverSharedElement {
    fun forShelf(bookUrl: String, sourceId: String? = null): String {
        val source = sourceId?.takeIf { it.isNotBlank() } ?: return "cover:shelf:$bookUrl"
        return "cover:shelf:$source:$bookUrl"
    }

    fun forDetail(bookUrl: String): String = "cover:detail:$bookUrl"
}

fun bookCoverSharedElementKey(bookUrl: String, sourceId: String? = null): String {
    val source = sourceId?.takeIf { it.isNotBlank() } ?: return "book-cover:$bookUrl"
    return "book-cover:$source:$bookUrl"
}

fun bookInfoCoverSharedElementKey(bookUrl: String, openRequestId: Long = 0L): String =
    BookCoverSharedElement.forDetail(bookUrl).let { key ->
        if (openRequestId == 0L) key else "$key:request:$openRequestId"
    }

fun homeCarouselCardSharedElementKey(bookUrl: String): String =
    "home-carousel-card:$bookUrl"

fun isHomeCarouselCardSharedElementKey(key: String?): Boolean =
    key?.startsWith("home-carousel-card:") == true

/**
 * 详情页 / 首页入口的「开始阅读」按钮 → 阅读页正文的展开锚点；独立于封面键，避免封面隐藏时断链。
 *
 * [sourceId] 用于区分同一本书在首页不同组件里的按钮（阅读目标卡片、待读清单），
 * 否则同一 composition 里会出现两个相同 shared key 的持有者。
 */
fun readerStartButtonSharedElementKey(bookUrl: String, sourceId: String? = null): String {
    val source = sourceId?.takeIf { it.isNotBlank() } ?: return "reader-start:$bookUrl"
    return "reader-start:$source:$bookUrl"
}
