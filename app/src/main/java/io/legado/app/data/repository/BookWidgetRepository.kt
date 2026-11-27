package io.legado.app.data.repository

import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 桌面组件的数据入口，避免 UI 直接依赖 DAO。 */
object BookWidgetRepository {

    suspend fun getShelfBooks(limit: Int): List<Book> =
        appDb.bookDao.getWidgetShelfBooks(limit)

    suspend fun getRecentBook(): Book? =
        appDb.bookDao.getWidgetRecentBook()

    /** 桌面「随机推荐」：只从书架里取，打乱后取前几本，避免每次打开都是同一批。 */
    suspend fun getRandomRecommendations(limit: Int): List<Book> =
        appDb.bookDao.getWidgetShelfBooks(60).shuffled().take(limit)

    suspend fun getTodayReadMinutes(): Int {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val millis = appDb.readRecordDao.observeReadTimeByDate(date).first() ?: 0L
        return (millis / 60_000L).toInt()
    }
}
