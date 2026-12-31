package io.legado.app.help.config

import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import splitties.init.appCtx

/** 阅读总览卡片标识；顺序即默认展示顺序。 */
enum class ReadRecordOverviewCardKey {
    ShelfProgress,
    FavoriteBooks,
    DailyBarChart,
    TimeOfDay,
    Stats,
    PeriodShare,
    Heatmap,
    TopBooks,
    CategoryRanking,
    Calendar,
}

/** 阅读总览卡片排列顺序的本地持久化。 */
object ReadRecordOverviewCardOrder {

    private const val PREFS = "ReadRecordOverviewCardOrder"
    private const val KEY = "order"

    private val sp by lazy { appCtx.getSharedPreferences(PREFS, 0) }

    private val _changes = MutableStateFlow(0L)
    val changes: StateFlow<Long> = _changes.asStateFlow()

    fun order(): List<ReadRecordOverviewCardKey> {
        val saved = sp.getString(KEY, null)
            ?.split(',')
            ?.mapNotNull { name -> ReadRecordOverviewCardKey.entries.firstOrNull { it.name == name } }
            .orEmpty()
        return saved.distinct() + ReadRecordOverviewCardKey.entries.filterNot { it in saved }
    }

    fun setOrder(order: List<ReadRecordOverviewCardKey>) {
        val normalized = order.distinct() + ReadRecordOverviewCardKey.entries.filterNot { it in order }
        sp.edit { putString(KEY, normalized.joinToString(",") { it.name }) }
        _changes.value = _changes.value + 1
    }
}
