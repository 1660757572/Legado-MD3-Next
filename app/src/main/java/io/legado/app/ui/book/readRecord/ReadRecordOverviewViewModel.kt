package io.legado.app.ui.book.readRecord

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.readRecord.ReadRecord
import io.legado.app.data.entities.readRecord.ReadRecordDetail
import io.legado.app.data.entities.readRecord.ReadRecordSession
import io.legado.app.data.repository.BookGroupRepository
import io.legado.app.data.repository.BookRepository
import io.legado.app.data.repository.ReadRecordRepository
import io.legado.app.domain.gateway.HomeDashboardGateway
import io.legado.app.domain.gateway.PrivateContentGateway
import io.legado.app.domain.model.DEFAULT_BOOK_RATING_RANGE_MIN
import io.legado.app.domain.model.DEFAULT_DAILY_READING_GOAL_MINUTES
import io.legado.app.domain.model.ShelfProgressCounts
import io.legado.app.domain.model.isPrivateBook
import io.legado.app.domain.usecase.readRecord.GetReadRecordOverviewUseCase
import io.legado.app.help.book.isNotShelf
import io.legado.app.help.config.BookRatings
import io.legado.app.help.config.ReadRecordOverviewCardKey
import io.legado.app.help.config.ReadRecordOverviewCardOrder
import io.legado.app.ui.book.readRecord.component.ReadFavoriteBookUi
import io.legado.app.ui.book.readRecord.component.ShelfProgressStat
import io.legado.app.ui.book.readRecord.component.toShelfProgressStat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@Stable
data class ReadRecordOverviewUiState(
    val period: ReadPeriod = ReadPeriod.DAY,
    val referenceDate: LocalDate = LocalDate.now(),
    /** 首次聚合尚未返回时为 true，用于展示占位骨架而不是全 0 卡片。 */
    val isLoading: Boolean = false,
    val totalTime: Long = 0,
    val readingDays: Int = 0,
    val totalBooks: Int = 0,
    val finishedBooks: Int = 0,
    val readingBooks: Int = 0,
    /** 书架整体完成度（已读/在读/未读），只在总视图作为一张卡展示。 */
    val shelfProgress: ShelfProgressStat = ShelfProgressStat(),
    val dailyTimeData: List<Pair<LocalDate, Long>> = emptyList(),
    val topBooks: List<ReadBookRanking> = emptyList(),
    val dailyTopBook: Map<LocalDate, Pair<String, String>> = emptyMap(),
    val allReadTimes: Map<LocalDate, Long> = emptyMap(),
    val allReadCounts: Map<LocalDate, Int> = emptyMap(),
    val hourlyMillis: List<Long> = List(24) { 0L },
    val mostReadHour: Int? = null,
    val mostReadDayPart: ReadingDayPart? = null,
    val averageStartMinute: Int? = null,
    val nightShare: Float = 0f,
    val maxSingleDayTime: Long = 0L,
    val longestSessionStart: Long? = null,
    val longestSessionEnd: Long? = null,
    val goalDays: Int = 0,
    val goalStreak: Int = 0,
    val categoryRankings: List<ReadCategoryRanking> = emptyList(),
    /** 未按「排除分类」过滤的完整排行，供编辑面板列出所有分类。 */
    val allCategoryRankings: List<ReadCategoryRanking> = emptyList(),
    val dailyGoalMinutes: Int = DEFAULT_DAILY_READING_GOAL_MINUTES,
    /** 「我的最爱」：总视图为高评分书架上书；月/年视图限定该周期内读过的书。 */
    val favoriteBooks: List<ReadFavoriteBookUi> = emptyList(),
    val favoriteMinRating: Float = DEFAULT_BOOK_RATING_RANGE_MIN,
    /** 用户自定义的卡片排列顺序。 */
    val cardOrder: List<ReadRecordOverviewCardKey> = ReadRecordOverviewCardKey.entries.toList(),
) {
    val hasTimeOfDayData: Boolean
        get() = hourlyMillis.sum() > 0L
}

data class ReadBookRanking(
    val bookName: String,
    val bookAuthor: String,
    val readTime: Long,
    var coverPath: String? = null
)

data class ReadCategoryRanking(
    val tag: String?,
    val readTime: Long,
    val bookCount: Int,
)

enum class ReadPeriod {
    DAY, WEEK, MONTH, YEAR, ALL
}

enum class ReadingDayPart(val startHour: Int, val endHour: Int) {
    DAWN(0, 6),
    MORNING(6, 12),
    AFTERNOON(12, 18),
    EVENING(18, 24),
}

private data class OverviewSource(
    val details: List<ReadRecordDetail>,
    val latestRecords: List<ReadRecord>,
    val allBooks: List<Book>,
    val sessions: List<ReadRecordSession>,
    val dailyGoalMinutes: Int,
)

private data class OverviewInputs(
    val source: OverviewSource,
    val shelfCounts: ShelfProgressCounts,
    val excludedTags: Set<String>,
    val favoriteConfig: FavoriteBooksConfig,
)

class ReadRecordOverviewViewModel(
    private val repository: ReadRecordRepository,
    private val bookRepository: BookRepository,
    private val bookGroupRepository: BookGroupRepository,
    private val privateContentGateway: PrivateContentGateway,
    private val homeDashboardGateway: HomeDashboardGateway,
    private val getReadRecordOverviewUseCase: GetReadRecordOverviewUseCase
) : ViewModel() {

    private val _period = MutableStateFlow(ReadPeriod.DAY)
    private val _referenceDate = MutableStateFlow(LocalDate.now())

    private val source = combine(
        repository.getAllRecordDetails(""),
        repository.getLatestReadRecords(""),
        bookRepository.getAllBooks(),
        repository.getAllSessions(),
        homeDashboardGateway.observeDailyGoal(DEFAULT_DAILY_READING_GOAL_MINUTES),
    ) { details, latestRecords, allBooks, sessions, dailyGoalMinutes ->
        OverviewSource(
            details = details,
            latestRecords = latestRecords,
            allBooks = allBooks,
            sessions = sessions,
            dailyGoalMinutes = dailyGoalMinutes,
        )
    }

    private val privateGroupMaskFlow = bookGroupRepository.flowAll()
        .map { groups ->
            groups.fold(0L) { acc, group ->
                if (group.groupId > 0 && group.isPrivate) acc or group.groupId else acc
            }
        }

    private val favoriteConfig = combine(
        homeDashboardGateway.observeFavoriteMinRating(),
        BookRatings.changes,
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
    ) { minRating, _, privateBookUrls, privateGroupMask ->
        FavoriteBooksConfig(
            minRating = minRating,
            ratings = BookRatings.all(),
            privateBookUrls = privateBookUrls,
            privateGroupMask = privateGroupMask,
        )
    }

    private val cardOrderFlow = ReadRecordOverviewCardOrder.changes
        .map { ReadRecordOverviewCardOrder.order() }

    val uiState: StateFlow<ReadRecordOverviewUiState> = combine(
        _period,
        _referenceDate,
        combine(
            source,
            bookRepository.flowShelfProgressCounts(),
            repository.excludedCategoryTags,
            favoriteConfig,
        ) { data, shelfCounts, excludedTags, favorites ->
            OverviewInputs(data, shelfCounts, excludedTags, favorites)
        },
        cardOrderFlow,
    ) { period, refDate, inputs, cardOrder ->
        val (data, shelfCounts, excludedTags, favoriteConfig) = inputs
        val overview = getReadRecordOverviewUseCase(
            period = period,
            refDate = refDate,
            details = data.details,
            latestRecords = data.latestRecords,
            allBooks = data.allBooks,
            sessions = data.sessions,
            dailyGoalMinutes = data.dailyGoalMinutes,
            shelfFinishedBooks = shelfCounts.finished,
            shelfReadingBooks = shelfCounts.reading,
        )
        val favoriteBooks = computeFavoriteBooks(
            allBooks = data.allBooks,
            details = data.details,
            config = favoriteConfig,
            period = period,
            referenceDate = refDate,
            periodRange = getReadRecordOverviewUseCase::periodRange,
        )
        overview.copy(
            isLoading = false,
            shelfProgress = shelfCounts.toShelfProgressStat(),
            allCategoryRankings = overview.categoryRankings,
            // 「其他」是 tag 为 null 的兜底分类，不允许被排除。
            categoryRankings = overview.categoryRankings.filterNot { it.tag in excludedTags },
            favoriteBooks = favoriteBooks,
            favoriteMinRating = favoriteConfig.minRating,
            cardOrder = cardOrder,
        )
    }
        // 总览聚合要遍历全部阅读会话和整架书：默认跑在 viewModelScope（主线程）上，
        // 进页面时会压住主线程造成「卡一下」。挪到 Default 计算，UI 只收结果。
        .flowOn(Dispatchers.Default)
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReadRecordOverviewUiState(isLoading = true)
    )

    fun onIntent(intent: ReadRecordOverviewIntent) {
        when (intent) {
            is ReadRecordOverviewIntent.SetPeriod -> setPeriod(intent.period)
            ReadRecordOverviewIntent.NextDate -> nextDate()
            ReadRecordOverviewIntent.PreviousDate -> prevDate()
            is ReadRecordOverviewIntent.SetReferenceDate -> {
                _referenceDate.value = intent.date
            }

            ReadRecordOverviewIntent.JumpToToday -> {
                _referenceDate.value = LocalDate.now()
            }

            is ReadRecordOverviewIntent.SetCategoryExcluded -> {
                viewModelScope.launch {
                    repository.setCategoryExcluded(intent.tag, intent.excluded)
                }
            }

            is ReadRecordOverviewIntent.SetFavoriteMinRating -> {
                viewModelScope.launch {
                    homeDashboardGateway.updateFavoriteMinRating(intent.rating)
                }
            }
            is ReadRecordOverviewIntent.SetCardOrder -> {
                ReadRecordOverviewCardOrder.setOrder(intent.order)
            }
        }
    }

    fun setPeriod(period: ReadPeriod) {
        _period.value = period
    }

    fun nextDate() {
        val current = _referenceDate.value
        _referenceDate.value = when (_period.value) {
            ReadPeriod.DAY -> current.plusDays(1)
            ReadPeriod.WEEK -> current.plusWeeks(1)
            ReadPeriod.MONTH -> current.plusMonths(1)
            ReadPeriod.YEAR -> current.plusYears(1)
            ReadPeriod.ALL -> current
        }
    }

    fun prevDate() {
        val current = _referenceDate.value
        _referenceDate.value = when (_period.value) {
            ReadPeriod.DAY -> current.minusDays(1)
            ReadPeriod.WEEK -> current.minusWeeks(1)
            ReadPeriod.MONTH -> current.minusMonths(1)
            ReadPeriod.YEAR -> current.minusYears(1)
            ReadPeriod.ALL -> current
        }
    }

    /**
     * 总览列表滚动位置：导航到书籍详情等二级页时 Compose 页面会被移出组合，
     * 只有 ViewModel 还留在返回栈里，所以把位置存在这里，返回时直接按它恢复。
     */
    var overviewListIndex: Int = 0
        private set
    var overviewListOffset: Int = 0
        private set
    var overviewGridIndex: Int = 0
        private set
    var overviewGridOffset: Int = 0
        private set

    fun saveOverviewScroll(
        listIndex: Int,
        listOffset: Int,
        gridIndex: Int,
        gridOffset: Int,
    ) {
        overviewListIndex = listIndex
        overviewListOffset = listOffset
        overviewGridIndex = gridIndex
        overviewGridOffset = gridOffset
    }

    suspend fun getBookCover(name: String, author: String) = bookRepository.getBookCoverByNameAndAuthor(name, author)
}

sealed interface ReadRecordOverviewIntent {
    data class SetPeriod(val period: ReadPeriod) : ReadRecordOverviewIntent
    data object NextDate : ReadRecordOverviewIntent
    data object PreviousDate : ReadRecordOverviewIntent

    /** 日期快速选择：直接把参考日期落到用户挑的那一天。 */
    data class SetReferenceDate(val date: LocalDate) : ReadRecordOverviewIntent

            /** 双击日期标签：回到今天。 */
            data object JumpToToday : ReadRecordOverviewIntent

    /** 「阅读分类排行」里排除 / 恢复某个分类，立即持久化。 */
    data class SetCategoryExcluded(val tag: String, val excluded: Boolean) : ReadRecordOverviewIntent

    /** 「我的最爱」选择评分范围，立即持久化。 */
    data class SetFavoriteMinRating(val rating: Float) : ReadRecordOverviewIntent

    data class SetCardOrder(
        val order: List<ReadRecordOverviewCardKey>,
    ) : ReadRecordOverviewIntent
}

sealed interface ReadRecordOverviewEffect
