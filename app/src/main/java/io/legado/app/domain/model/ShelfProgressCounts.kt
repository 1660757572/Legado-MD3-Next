package io.legado.app.domain.model

/**
 * 书架系统分组的真实计数（已剔除私密分组与临时阅读书）。
 *
 * 首页「书架完成进度」、阅读总览的「已读 / 在读」和阅读记录页的「已读 X 本书」
 * 共用这一口径，避免不同页面对同一概念给出不同数字。
 */
data class ShelfProgressCounts(
    val total: Int = 0,
    val finished: Int = 0,
    val reading: Int = 0,
) {
    val unread: Int = (total - finished - reading).coerceAtLeast(0)
}
