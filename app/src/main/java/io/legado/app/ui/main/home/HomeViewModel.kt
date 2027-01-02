package io.legado.app.ui.main.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.data.repository.BookGroupRepository
import io.legado.app.data.repository.BookmarkRepository
import io.legado.app.data.repository.BookRepository
import io.legado.app.data.repository.ReadRecordRepository
import io.legado.app.domain.gateway.BackupSettingsGateway
import io.legado.app.domain.gateway.BookMarkingGateway
import io.legado.app.domain.gateway.PrivateContentGateway
import io.legado.app.domain.model.DEFAULT_BOOK_RATING_RANGE_MIN
import io.legado.app.domain.model.DEFAULT_DAILY_READING_GOAL_MINUTES
import io.legado.app.domain.model.HomeDashboardSection
import io.legado.app.domain.model.HomeReadingBook
import io.legado.app.domain.model.WebDavBackup
import io.legado.app.domain.model.isPrivateBook
import io.legado.app.help.book.isDropped
import io.legado.app.help.book.isNotShelf
import io.legado.app.help.config.BookRatings
import io.legado.app.help.config.MemoryNoteExclusions
import io.legado.app.help.config.ToReadList
import io.legado.app.domain.usecase.BackupRestoreUseCase
import io.legado.app.domain.usecase.HomeDashboardUseCase
import io.legado.app.domain.usecase.WebDavBackupUseCase
import io.legado.app.domain.usecase.readRecord.GetReadRecordOverviewUseCase
import io.legado.app.domain.usecase.readRecord.ReadGoalStats
import io.legado.app.ui.book.readRecord.ReadPeriod
import io.legado.app.ui.book.readRecord.ReadingDayPart
import io.legado.app.ui.book.readRecord.component.ShelfProgressStat
import io.legado.app.utils.isContentScheme
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.time.LocalDate

class HomeViewModel(
    private val homeDashboardUseCase: HomeDashboardUseCase,
    private val bookRepository: BookRepository,
    private val bookGroupRepository: BookGroupRepository,
    private val privateContentGateway: PrivateContentGateway,
    private val webDavBackupUseCase: WebDavBackupUseCase,
    private val backupRestoreUseCase: BackupRestoreUseCase,
    private val backupSettingsGateway: BackupSettingsGateway,
    private val readRecordRepository: ReadRecordRepository,
    private val getReadRecordOverviewUseCase: GetReadRecordOverviewUseCase,
    private val markingGateway: BookMarkingGateway,
    private val bookmarkRepository: BookmarkRepository,
) : ViewModel() {

    private val _backupState = MutableStateFlow(HomeBackupState())
    private val _activeDialog = MutableStateFlow<HomeDialog?>(null)
    private val _activeSheet = MutableStateFlow<HomeSheet?>(null)
    private val _effects = MutableSharedFlow<HomeEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()
    private var backupRefreshJob: Job? = null
    private val backupActionMutex = Mutex()

    private data class HomeReadingStats(
        val hourlyMillis: kotlinx.collections.immutable.ImmutableList<Long>,
        val mostReadHour: Int?,
        val mostReadDayPart: ReadingDayPart?,
        val averageStartMinute: Int?,
        val nightShare: Float,
        val dailyReadCounts: ImmutableMap<LocalDate, Int>,
        val dailyReadTimes: ImmutableMap<LocalDate, Long>,
        val goalDays: Int,
        val goalStreak: Int,
        val finishedBooks: Int,
        val shelfProgress: ShelfProgressStat,
    )

    /**
     * 首页「阅读时段 / 阅读热力图」直接复用阅读总览的日视图口径：
     * 时段按 0-23 点汇总全部历史会话，热力图使用全部日期的每日阅读次数/时长。
     * 这里不能只看当天：当天还没读或只读了很短时间时，阅读时段卡片会整块消失。
     */
    private val homeReadingStats = combine(
        readRecordRepository.getAllRecordDetails(""),
        readRecordRepository.getAllSessions(),
        homeDashboardUseCase.observeDailyGoal(),
        bookRepository.getAllBooks(),
        bookRepository.flowShelfProgressCounts(),
    ) { details, sessions, dailyGoalMinutes, books, shelfCounts ->
        val goalMillis = dailyGoalMinutes.coerceAtLeast(1) * 60_000L
        val overview = getReadRecordOverviewUseCase(
            period = ReadPeriod.DAY,
            refDate = LocalDate.now(),
            details = details,
            latestRecords = emptyList(),
            allBooks = books,
            sessions = sessions,
            dailyGoalMinutes = dailyGoalMinutes,
        )
        HomeReadingStats(
            hourlyMillis = overview.hourlyMillis.toImmutableList(),
            mostReadHour = overview.mostReadHour,
            mostReadDayPart = overview.mostReadDayPart,
            averageStartMinute = overview.averageStartMinute,
            nightShare = overview.nightShare,
            dailyReadCounts = overview.allReadCounts.toImmutableMap(),
            dailyReadTimes = overview.allReadTimes.toImmutableMap(),
            goalDays = ReadGoalStats.countGoalDays(overview.allReadTimes, goalMillis),
            goalStreak = ReadGoalStats.longestStreak(overview.allReadTimes, goalMillis),
            // 「读完」按书架「已读」系统分组统计，私密分组和临时阅读书在 SQL 层已排除。
            finishedBooks = shelfCounts.finished,
            shelfProgress = ShelfProgressStat(
                total = shelfCounts.total,
                finished = shelfCounts.finished,
                reading = shelfCounts.reading,
                unread = shelfCounts.unread,
            ),
        )
    }

    private val dashboardData = combine(
        homeDashboardUseCase.observe(),
        homeDashboardUseCase.observeSelectedSourceSetUrl(),
        homeDashboardUseCase.observeVisibleSections(),
        homeReadingStats,
        homeDashboardUseCase.observeLongPressEditEnabled(),
    ) { dashboard, selectedSourceUrl, visibleSections, reading, longPressEditEnabled ->
        HomeDashboardData(
            dashboard,
            selectedSourceUrl,
            visibleSections,
            reading,
            longPressEditEnabled,
        )
    }

    /**
     * 首页「回忆」：每次进程启动（= ViewModel 首次创建）从笔记里随机取一条。
     *
     * 用 `random()` 在 SQL 里抽，不把整本笔记读进内存；抽不到（用户还没做过笔记）时
     * 组件整块不显示，不留一张空卡。
     * 私密书籍（单本标记 ∪ 所属私密分组）的笔记不参与回忆：一次多抽几条，
     * 从前往后取第一条非私密的即可。
     */
    private val memoryNote = MutableStateFlow<HomeMemoryUi?>(null)

    /** 回忆候选：标记笔记与书签笔记统一成一种形状，取到第一条非私密的就够了。 */
    private data class MemoryCandidate(
        val content: String,
        val bookName: String,
        val bookAuthor: String,
        val bookUrl: String,
    )

    init {
        // 回忆每 15 秒换一句：先抽一句，再进入轮换；相邻两句尽量不来自同一本书。
        viewModelScope.launch {
            while (true) {
                loadMemoryNote()
                kotlinx.coroutines.delay(MEMORY_REFRESH_INTERVAL_MS)
            }
        }
        // 冷启动时数据库/私有分组的 flow 可能还没吐出第一批值，第一条回忆会抽空。
        // 书架数据就绪后再补一次。
        viewModelScope.launch {
            dashboardData.first()
            if (memoryNote.value == null) loadMemoryNote()
        }
    }

    /** 上一句回忆来自哪本书；轮换时优先避开，避免连着两句同一本书。 */
    private var lastMemoryBookUrl: String? = null

    private suspend fun loadMemoryNote() {
        runCatching {
            val candidates = buildList {
                runCatching { markingGateway.randomNotes(MEMORY_NOTE_SAMPLE_SIZE) }
                    .getOrNull().orEmpty()
                    .mapNotNullTo(this) { marking ->
                        // 本应用的"笔记"是划线本身：正文在 anchorJson 的 selectedText 里，
                        // note 只是可选备注。优先显示备注，没有备注就显示划线原文。
                        val text = marking.note.trim()
                            .ifBlank { marking.selectedTextOrEmpty() }
                            .trim()
                        text.takeIf { it.isNotEmpty() }?.let { noteText ->
                            MemoryCandidate(
                                content = noteText,
                                bookName = marking.bookName,
                                bookAuthor = marking.bookAuthor,
                                bookUrl = marking.bookUrl,
                            )
                        }
                    }
                runCatching { bookmarkRepository.randomNotes(MEMORY_NOTE_SAMPLE_SIZE) }
                    .getOrNull().orEmpty()
                    .mapNotNullTo(this) { bookmark ->
                        // 回忆只取用户自己写的笔记（批注），不再回落到划线原文——
                        // 只有划线内容的书签不算笔记，展示出来会和「书签」重复。
                        bookmark.content.trim().takeIf { it.isNotEmpty() }?.let {
                            MemoryCandidate(
                                content = it,
                                bookName = bookmark.bookName,
                                bookAuthor = bookmark.bookAuthor,
                                bookUrl = bookmark.bookUrl,
                            )
                        }
                    }
            }
            val visible = candidates.filterNot {
                isPrivateBook(it.bookUrl, it.bookName, it.bookAuthor) ||
                    MemoryNoteExclusions.isExcluded(it.bookUrl, it.bookName, it.bookAuthor)
            }
            if (visible.isEmpty()) {
                // 全被排除/没有可展示的笔记时要把旧句子清掉，否则被排除书的笔记会一直留在组件上。
                memoryNote.value = null
                return
            }
            // 只有 3 本以内的书有笔记时，无法避免重复；书多时避开上一句的书。
            val bookCount = visible.mapTo(mutableSetOf()) { it.bookUrl }.size
            val note = if (bookCount > MEMORY_MIN_DISTINCT_BOOKS) {
                visible.firstOrNull { it.bookUrl != lastMemoryBookUrl } ?: visible.first()
            } else {
                visible.first()
            }
            lastMemoryBookUrl = note.bookUrl
            val book = runCatching { bookRepository.getBook(note.bookUrl) }.getOrNull()
            memoryNote.value = HomeMemoryUi(
                content = note.content,
                bookName = note.bookName,
                bookAuthor = note.bookAuthor,
                bookUrl = note.bookUrl,
                origin = book?.origin,
                coverPath = book?.getDisplayCover(),
            )
        }
    }

    /** 划线原文存在 anchorJson 里；解析失败就当作没有内容。 */
    private fun io.legado.app.data.entities.BookMarking.selectedTextOrEmpty(): String =
        runCatching {
            io.legado.app.utils.GSON
                .fromJson(
                    anchorJson,
                    io.legado.app.domain.model.TextProcessAnchor::class.java,
                )
                ?.selectedText
                .orEmpty()
        }.getOrDefault("")

    /** 私密书籍（单本标记 ∪ 所属私密分组）的笔记不参与回忆。 */
    private suspend fun isPrivateBook(
        bookUrl: String,
        bookName: String,
        bookAuthor: String,
    ): Boolean {
        if (bookUrl.isNotBlank()) {
            return runCatching { privateContentGateway.isBookPrivate(bookUrl) }
                .getOrDefault(false)
        }
        return runCatching {
            privateContentGateway.factsOfByName(bookName, bookAuthor)?.isPrivate ?: false
        }.getOrDefault(false)
    }

    private data class HomeDashboardData(
        val dashboard: io.legado.app.domain.model.HomeDashboard,
        val selectedSourceUrl: String?,
        val visibleSections: List<HomeDashboardSection>,
        val reading: HomeReadingStats,
        val longPressEditEnabled: Boolean,
    )

    /**
     * 私密判定与书架一致：单独标记的 url ∪ 所属私密分组。
     *
     * `Book.isPrivate` 只是内存投影，重启后书架里真正的私密标记来自数据库查询，
     * 所以这里必须走 [PrivateContentGateway]，不能再看实体字段。
     */
    private val privateGroupMaskFlow = bookGroupRepository.flowAll()
        .map { groups ->
            groups.fold(0L) { acc, group ->
                if (group.groupId > 0 && group.isPrivate) acc or group.groupId else acc
            }
        }

    /** 首页「立体书架」：书架里的非私密书，按最近阅读时间排。 */
    private val dimensionalShelfBooks = combine(
        bookRepository.getAllBooks(),
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
    ) { books, privateBookUrls, privateGroupMask ->
        books.asSequence()
            .filter { book ->
                !isPrivateBook(
                    bookUrl = book.bookUrl,
                    group = book.group,
                    privateBookUrls = privateBookUrls,
                    privateGroupMask = privateGroupMask,
                )
            }
            .sortedByDescending { it.durChapterTime }
            .take(DIMENSIONAL_SHELF_BOOK_LIMIT)
            .map { it.toCarouselUi() }
            .toList()
            .toImmutableList()
    }.distinctUntilChanged()

    /** 首页「待读清单」：按用户加入顺序展示，只保留还没开始读的书。 */
    private val toReadBooks = combine(
        bookRepository.getAllBooks(),
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
        ToReadList.changes,
    ) { books, privateBookUrls, privateGroupMask, _ ->
        val byUrl = books.associateBy { it.bookUrl }
        ToReadList.entries().asSequence()
            .mapNotNull { entry ->
                byUrl[entry.bookUrl]
                    ?: books.firstOrNull { it.name == entry.name && it.author == entry.author }
            }
            .filter { book ->
                book.durChapterIndex == 0 && book.durChapterPos == 0 &&
                    !isPrivateBook(
                        bookUrl = book.bookUrl,
                        group = book.group,
                        privateBookUrls = privateBookUrls,
                        privateGroupMask = privateGroupMask,
                    )
            }
            .distinctBy { it.bookUrl }
            .take(TO_READ_LIST_CAPACITY)
            .map { it.toToReadUi() }
            .toList()
            .toImmutableList()
    }.distinctUntilChanged()

    /**
     * 首页「在读清单」：书架「在读」动态分组（已开始、还没读到最后一章），
     * 判定条件和 [io.legado.app.data.dao.BookDao] 里在读分组的 SQL 保持一致。
     * 「正在阅读」那一本由 UI 层拿 recentBook 再剔除。
     */
    private val inProgressBooks = combine(
        bookRepository.getAllBooks(),
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
    ) { books, privateBookUrls, privateGroupMask ->
        books.asSequence()
            .filter { book ->
                book.totalChapterNum > 0 &&
                    book.durChapterIndex > 0 &&
                    book.durChapterIndex < book.totalChapterNum - 1 &&
                    // 用户主动标记「弃读」的书归书架「已读」分组，不再算在读。
                    !book.isDropped &&
                    !isPrivateBook(
                        bookUrl = book.bookUrl,
                        group = book.group,
                        privateBookUrls = privateBookUrls,
                        privateGroupMask = privateGroupMask,
                    )
            }
            .sortedByDescending { it.durChapterTime }
            .take(TO_READ_LIST_CAPACITY)
            .map { it.toToReadUi() }
            .toList()
            .toImmutableList()
    }.distinctUntilChanged()

    /** 首页「好书重温」：书架上评分达到所选范围的书，按评分从高到低、同分按最近阅读排序。 */
    private val revisitBooks = combine(
        bookRepository.getAllBooks(),
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
        BookRatings.changes,
        homeDashboardUseCase.observeRevisitMinRating(),
    ) { books, privateBookUrls, privateGroupMask, _, minRating ->
        val ratings = BookRatings.all()
        books.asSequence()
            .filter { book ->
                !book.isNotShelf &&
                    (ratings[book.bookUrl] ?: 0f) >= minRating &&
                    !isPrivateBook(
                        bookUrl = book.bookUrl,
                        group = book.group,
                        privateBookUrls = privateBookUrls,
                        privateGroupMask = privateGroupMask,
                    )
            }
            .sortedWith(
                compareByDescending<Book> { ratings[it.bookUrl] ?: 0f }
                    .thenByDescending { it.durChapterTime }
            )
            .take(TO_READ_LIST_CAPACITY)
            .map { it.toToReadUi() }
            .toList()
            .toImmutableList()
    }.distinctUntilChanged()

    private fun Book.toToReadUi(): HomeToReadBookUi {
        val words = wordCount?.toIntOrNull() ?: 0
        val wordText = when {
            words >= 10000 -> String.format(
                java.util.Locale.US, "%.1f万字", words / 10000f,
            )
            words > 0 -> "${words}字"
            else -> null
        }
        return HomeToReadBookUi(
            bookUrl = bookUrl,
            name = name,
            author = author,
            origin = origin,
            coverPath = getDisplayCover(),
            wordCount = wordText,
            // 在读清单二级页在作者下面补一行「读到哪一章」，待读清单不显示。
            chapterTitle = durChapterTitle?.takeIf { it.isNotBlank() },
            chapterIndex = durChapterIndex,
        )
    }

    private val dashboardWithMemory = combine(
        dashboardData,
        memoryNote,
        dimensionalShelfBooks,
    ) { data, memory, shelfBooks ->
        Triple(data, memory, shelfBooks)
    }

    /**
     * 轮播推荐：从书架里随机抽几本。书架数据变化（新增/删除/换封面）才重新抽，
     * 单独的一次抽签结果在多次界面刷新间保持稳定。
     *
     * 只抽「未读」书：私密书不出现在任何列表里，读完的书（未读章节数为 0）也没有再推的必要。
     */
    private val carouselCandidates = combine(
        bookRepository.getAllBooks(),
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
    ) { books, privateBookUrls, privateGroupMask ->
        books.filter { book ->
            !isPrivateBook(
                bookUrl = book.bookUrl,
                group = book.group,
                privateBookUrls = privateBookUrls,
                privateGroupMask = privateGroupMask,
            ) && book.getUnreadChapterNum() > 0
        }
    }

    /**
     * 轮播推荐：从书架里随机抽几本，**只在进程内第一次拿到书架数据时**洗牌一次。
     *
     * 之前按签名（含未读章节数）重新洗牌，阅读进度一更新就会换内容；这里改成冷启动快照，
     * App 运行期间无论书架流量怎么重新发射都保持同一组书。
     */
    private var carouselSnapshotTaken = false
    private var carouselSnapshot: ImmutableList<HomeCarouselBookUi> = persistentListOf()

    private val carouselBooks = carouselCandidates
        .map { eligible ->
            if (!carouselSnapshotTaken && eligible.isNotEmpty()) {
                carouselSnapshot = eligible.shuffled()
                    .take(CAROUSEL_BOOK_LIMIT)
                    .map { it.toCarouselUi() }
                    .toImmutableList()
                carouselSnapshotTaken = true
            }
            carouselSnapshot
        }
        .distinctUntilChanged()

    /** 轮播数据与「首页模块」开关同属首页组件配置，一起进 UI 状态。 */
    private val carouselData = combine(
        carouselBooks,
        homeDashboardUseCase.observeHomepageModulesEnabled(),
        homeDashboardUseCase.observeCarouselAutoPlay(),
        homeDashboardUseCase.observeCarouselStyle(),
        // combine 只有 2..5 个参数的具名重载，最近阅读的两个样式先在这里并成一对。
        combine(
            homeDashboardUseCase.observeRecentProgressStyle(),
            homeDashboardUseCase.observeRecentBooksLayout(),
        ) { progressStyle, layout -> progressStyle to layout },
    ) { books, modulesEnabled, autoPlay, style, (recentProgressStyle, recentBooksLayout) ->
        CarouselConfig(
            books = books,
            modulesEnabled = modulesEnabled,
            autoPlay = autoPlay,
            style = style,
            recentProgressStyle = recentProgressStyle,
            recentBooksLayout = recentBooksLayout,
        )
    }.combine(homeDashboardUseCase.observeHomeHeaderVisible()) { config, headerVisible ->
        config.copy(headerVisible = headerVisible)
    }.combine(toReadBooks) { config, list ->
        config.copy(toReadBooks = list)
    }.combine(inProgressBooks) { config, list ->
        config.copy(inProgressBooks = list)
    }.combine(revisitBooks) { config, list ->
        config.copy(revisitBooks = list)
    }.combine(homeDashboardUseCase.observeRevisitMinRating()) { config, minRating ->
        config.copy(revisitMinRating = minRating)
    }

    private data class CarouselConfig(
        val books: kotlinx.collections.immutable.ImmutableList<HomeCarouselBookUi>,
        val modulesEnabled: Boolean,
        val autoPlay: Boolean,
        val style: Int,
        val recentProgressStyle: Int,
        val recentBooksLayout: Int = 0,
        val headerVisible: Boolean = true,
        val toReadBooks: kotlinx.collections.immutable.ImmutableList<HomeToReadBookUi> =
            kotlinx.collections.immutable.persistentListOf(),
        val inProgressBooks: kotlinx.collections.immutable.ImmutableList<HomeToReadBookUi> =
            kotlinx.collections.immutable.persistentListOf(),
        val revisitBooks: kotlinx.collections.immutable.ImmutableList<HomeToReadBookUi> =
            kotlinx.collections.immutable.persistentListOf(),
        val revisitMinRating: Float = DEFAULT_BOOK_RATING_RANGE_MIN,
    )

    val uiState = combine(
        _backupState,
        dashboardWithMemory,
        _activeDialog,
        _activeSheet,
        carouselData,
    ) { backup, dashboardWithMemory, dialog, sheet, carousel ->
        val (dashboardData, memory, shelfBooks) = dashboardWithMemory
        val (
            dashboard,
            selectedSourceUrl,
            visibleSections,
            reading,
            longPressEditEnabled,
        ) = dashboardData
        val carouselBooks = carousel.books
        HomeUiState(
            totalReadBooks = dashboard.totalReadBooks,
            totalReadTimeMillis = dashboard.totalReadTimeMillis,
            todayReadTimeMillis = dashboard.todayReadTimeMillis,
            dailyGoalMinutes = dashboard.dailyGoalMinutes,
            hourlyMillis = reading.hourlyMillis,
            mostReadHour = reading.mostReadHour,
            mostReadDayPart = reading.mostReadDayPart,
            averageStartMinute = reading.averageStartMinute,
            nightShare = reading.nightShare,
            dailyReadCounts = reading.dailyReadCounts,
            dailyReadTimes = reading.dailyReadTimes,
            goalDays = reading.goalDays,
            goalStreak = reading.goalStreak,
            finishedBooks = reading.finishedBooks,
            shelfProgress = reading.shelfProgress,
            memory = memory,
            recentBook = dashboard.recentBooks.firstOrNull()?.toUi(),
            recentBooks = dashboard.recentBooks
                .drop(1)
                .take(10)
                .map { it.toUi() }
                .toImmutableList(),
            carouselBooks = carouselBooks,
            toReadBooks = carousel.toReadBooks,
            listsReady = true,
            inProgressBooks = carousel.inProgressBooks.filter { book ->
                // 「正在阅读」已经由上面的卡片展示，这里不再重复列一遍。
                book.bookUrl != dashboard.recentBooks.firstOrNull()?.bookUrl
            }.toImmutableList(),
            revisitBooks = carousel.revisitBooks,
            revisitMinRating = carousel.revisitMinRating,
            dimensionalShelfBooks = shelfBooks,
            carouselAutoPlay = carousel.autoPlay,
            carouselStyle = carousel.style,
            recentProgressStyle = carousel.recentProgressStyle,
            recentBooksLayout = carousel.recentBooksLayout,
            selectedSourceSetUrl = selectedSourceUrl,
            visibleSections = visibleSections.toImmutableList(),
            dashboardSectionsReady = true,
            homepageModulesEnabled = carousel.modulesEnabled,
            dashboardLongPressEditEnabled = longPressEditEnabled,
            homeHeaderVisible = carousel.headerVisible,
            latestBackup = backup.latest?.toUi(),
            isBackupLoading = backup.isLoading,
            isBackupLoadError = backup.isLoadError,
            isBackupActionRunning = backup.isActionRunning,
            activeDialog = dialog,
            activeSheet = sheet,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    init {
        viewModelScope.launch {
            homeDashboardUseCase.observeVisibleSections()
                .map { HomeDashboardSection.WebDavBackup in it }
                .distinctUntilChanged()
                .collect { visible ->
                    if (visible) {
                        refreshLatestBackup(initialDelay = true)
                    } else {
                        backupRefreshJob?.cancel()
                        _backupState.update { it.copy(isLoading = false) }
                    }
                }
        }
    }

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.RecentBookClick -> openRecentBook()
            HomeIntent.ContinueReadingClick -> openRecentBook(fromContinueButton = true)
            is HomeIntent.RecentHistoryBookClick -> openBook(
                bookUrl = intent.bookUrl,
                fromToReadButton = intent.fromStartButton,
            )
            is HomeIntent.OpenBookList -> {
                _effects.tryEmit(HomeEffect.OpenBookList(intent.kind))
            }
            is HomeIntent.SelectSourceSet -> selectSourceSet(intent.sourceUrl)
            HomeIntent.DashboardSettingsClick -> {
                _activeSheet.value = HomeSheet.DashboardSettings
            }
            HomeIntent.DashboardStyleClick -> {
                _activeSheet.value = HomeSheet.DashboardStyle
            }
            is HomeIntent.SetSectionOrder -> {
                val visible = uiState.value.visibleSections.toSet()
                val ordered = intent.sections.filter { it in visible }
                if (ordered.isNotEmpty()) {
                    viewModelScope.launch {
                        homeDashboardUseCase.updateVisibleSections(ordered)
                    }
                }
            }

            is HomeIntent.SetSectionVisible -> {
                setSectionVisible(intent.section, intent.visible)
            }
            is HomeIntent.MoveSection -> moveSection(intent.section, intent.offset)
            is HomeIntent.SetHomepageModulesEnabled -> {
                viewModelScope.launch {
                    homeDashboardUseCase.updateHomepageModulesEnabled(intent.enabled)
                }
            }
            is HomeIntent.SetCarouselAutoPlay -> {
                viewModelScope.launch {
                    homeDashboardUseCase.updateCarouselAutoPlay(intent.enabled)
                }
            }
            is HomeIntent.SetCarouselStyle -> {
                viewModelScope.launch {
                    homeDashboardUseCase.updateCarouselStyle(intent.style)
                }
            }
            is HomeIntent.SetRecentProgressStyle -> {
                viewModelScope.launch {
                    homeDashboardUseCase.updateRecentProgressStyle(intent.style)
                }
            }
            is HomeIntent.SetRecentBooksLayout -> {
                viewModelScope.launch {
                    homeDashboardUseCase.updateRecentBooksLayout(intent.layout)
                }
            }
            is HomeIntent.SetDashboardLongPressEditEnabled -> {
                viewModelScope.launch {
                    homeDashboardUseCase.updateLongPressEditEnabled(intent.enabled)
                }
            }
            is HomeIntent.SetHomeHeaderVisible -> {
                viewModelScope.launch {
                    homeDashboardUseCase.updateHomeHeaderVisible(intent.visible)
                }
            }
            is HomeIntent.SetRevisitMinRating -> {
                viewModelScope.launch {
                    homeDashboardUseCase.updateRevisitMinRating(intent.rating)
                }
            }
            HomeIntent.RevisitRatingRangeEdit -> {
                _activeSheet.value = HomeSheet.RevisitRatingRange
            }
            HomeIntent.ReadingGoalClick -> {
                _activeDialog.value = HomeDialog.SetReadingGoal(
                    uiState.value.dailyGoalMinutes
                )
            }

            is HomeIntent.UpdateReadingGoal -> updateReadingGoal(intent.minutes)
            HomeIntent.BackupClick -> _activeSheet.value = HomeSheet.BackupOptions
            is HomeIntent.BackupDestinationSelected -> {
                requestBackup(intent.destination)
            }

            is HomeIntent.BackupDirectorySelected -> {
                backup(
                    destination = intent.destination,
                    path = intent.path,
                    savePath = true,
                )
            }

            HomeIntent.RestoreClick -> _activeSheet.value = HomeSheet.RestoreOptions
            HomeIntent.RestoreFromLocal -> {
                _activeSheet.value = null
                _effects.tryEmit(HomeEffect.SelectRestoreFile)
            }

            HomeIntent.RestoreFromNetwork -> {
                _activeSheet.value = null
                requestRestore()
            }

            is HomeIntent.RestoreLocalFileSelected -> restoreLocal(intent.uri)
            HomeIntent.ConfirmRestore -> restore()
            HomeIntent.BackupSettingsClick -> {
                _effects.tryEmit(HomeEffect.OpenBackupSettings)
            }

            HomeIntent.RetryBackupInfo -> refreshLatestBackup()
            HomeIntent.DismissDialog -> _activeDialog.value = null
            HomeIntent.DismissSheet -> _activeSheet.value = null
        }
    }

    private fun openRecentBook(fromContinueButton: Boolean = false) {
        val bookUrl = uiState.value.recentBook?.bookUrl ?: return
        openBook(bookUrl, fromContinueButton)
    }

    private fun openBook(
        bookUrl: String,
        fromContinueButton: Boolean = false,
        fromToReadButton: Boolean = false,
    ) {
        viewModelScope.launch {
            bookRepository.getBook(bookUrl)?.let {
                _effects.emit(
                    HomeEffect.OpenBook(
                        book = it,
                        fromContinueButton = fromContinueButton,
                        fromToReadButton = fromToReadButton,
                    )
                )
            }
        }
    }

    private fun updateReadingGoal(minutes: Int) {
        _activeDialog.value = null
        viewModelScope.launch {
            homeDashboardUseCase.updateDailyGoal(minutes)
        }
    }

    private fun selectSourceSet(sourceUrl: String) {
        viewModelScope.launch {
            homeDashboardUseCase.updateSelectedSourceSetUrl(sourceUrl)
        }
    }

    private fun setSectionVisible(
        section: HomeDashboardSection,
        visible: Boolean,
    ) {
        val current = uiState.value.visibleSections
        val sections: List<HomeDashboardSection> = if (visible) {
            if (section in current) {
                current
            } else {
                // 重新打开时放在默认顺序对应的位置，而不是一律追加到末尾。
                val insertAt = current.indexOfFirst { defaultOrderOf(it) > defaultOrderOf(section) }
                current.toMutableList().apply {
                    add(if (insertAt < 0) size else insertAt, section)
                }
            }
        } else {
            current.filterNot { it == section }
        }
        viewModelScope.launch {
            homeDashboardUseCase.updateVisibleSections(sections)
        }
    }

    private fun moveSection(
        section: HomeDashboardSection,
        offset: Int,
    ) {
        val current = uiState.value.visibleSections
        val from = current.indexOf(section)
        if (from < 0) return
        val to = (from + offset).coerceIn(0, current.lastIndex)
        if (to == from) return
        val sections = current.toMutableList().apply {
            val moved = removeAt(from)
            add(to, moved)
        }
        viewModelScope.launch {
            homeDashboardUseCase.updateVisibleSections(sections)
        }
    }

    private fun defaultOrderOf(section: HomeDashboardSection): Int =
        HomeDashboardSection.entries.indexOf(section)

    private fun requestRestore() {
        val backup = _backupState.value.latest
        if (backup == null) {
            _effects.tryEmit(
                HomeEffect.ShowMessage(
                    if (_backupState.value.isLoadError) {
                        R.string.home_webdav_backup_load_error
                    } else {
                        R.string.home_no_webdav_backup
                    }
                )
            )
            return
        }
        _activeDialog.value = HomeDialog.ConfirmRestore(backup.name)
    }

    private fun requestBackup(destination: HomeBackupDestination) {
        _activeSheet.value = null
        if (destination == HomeBackupDestination.WebDav) {
            backup(destination = destination, path = null)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val path = backupSettingsGateway.currentSettings.backupPath
            if (path.isNullOrBlank()) {
                _effects.emit(HomeEffect.SelectBackupDirectory(destination))
            } else if (!path.isContentScheme()) {
                _effects.emit(
                    HomeEffect.RequestBackupStoragePermission(
                        destination = destination,
                        path = path,
                    )
                )
            } else {
                backup(destination = destination, path = path)
            }
        }
    }

    private fun backup(
        destination: HomeBackupDestination,
        path: String?,
        savePath: Boolean = false,
    ) {
        if (!backupActionMutex.tryLock()) return
        _backupState.update { it.copy(isActionRunning = true) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                runCatching {
                    if (savePath) {
                        backupSettingsGateway.update { it.copy(backupPath = path) }
                    }
                    if (destination != HomeBackupDestination.Local) {
                        webDavBackupUseCase.refreshConfig()
                    }
                    backupRestoreUseCase.backup(path, destination.mode)
                }.onSuccess {
                    _effects.emit(HomeEffect.ShowMessage(R.string.backup_success))
                    if (destination != HomeBackupDestination.Local) {
                        refreshLatestBackup()
                    }
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    _effects.emit(
                        HomeEffect.ShowMessage(
                            messageRes = R.string.backup_error,
                            detail = error.localizedMessage,
                        )
                    )
                }
            } finally {
                _backupState.update { it.copy(isActionRunning = false) }
                backupActionMutex.unlock()
            }
        }
    }

    private fun restoreLocal(uri: String) {
        if (!backupActionMutex.tryLock()) return
        _backupState.update { it.copy(isActionRunning = true) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                runCatching {
                    backupRestoreUseCase.restoreLocal(uri)
                }.onSuccess {
                    _effects.emit(HomeEffect.ShowMessage(R.string.restore_success))
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    _effects.emit(
                        HomeEffect.ShowMessage(
                            messageRes = R.string.restore_error,
                            detail = error.localizedMessage,
                        )
                    )
                }
            } finally {
                _backupState.update { it.copy(isActionRunning = false) }
                backupActionMutex.unlock()
            }
        }
    }

    private fun restore() {
        val backup = _backupState.value.latest ?: return
        _activeDialog.value = null
        if (!backupActionMutex.tryLock()) return
        _backupState.update { it.copy(isActionRunning = true) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                runCatching {
                    webDavBackupUseCase.restore(backup.name)
                }.onSuccess {
                    _effects.emit(HomeEffect.ShowMessage(R.string.restore_success))
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    _effects.emit(
                        HomeEffect.ShowMessage(
                            messageRes = R.string.restore_error,
                            detail = error.localizedMessage,
                        )
                    )
                }
            } finally {
                _backupState.update { it.copy(isActionRunning = false) }
                backupActionMutex.unlock()
            }
        }
    }

    private fun refreshLatestBackup(initialDelay: Boolean = false) {
        backupRefreshJob?.cancel()
        backupRefreshJob = viewModelScope.launch(Dispatchers.IO) {
            // 冷启动让路：先让首页首帧组合与本地网络权限申请走完再访问 WebDAV。
            // 启动拥挤期 CPU/网络被占满、或 Android 17 局域网权限还没授予时，
            // 第一发请求很容易直接失败；失败后不再重试就会一直挂着「无法获取备份信息」。
            if (initialDelay) {
                kotlinx.coroutines.delay(BACKUP_FETCH_START_DELAY_MS)
            }
            var attempt = 0
            while (!loadLatestBackup()) {
                if (attempt >= BACKUP_FETCH_MAX_RETRIES) break
                attempt++
                kotlinx.coroutines.delay(BACKUP_FETCH_RETRY_DELAY_MS * attempt)
            }
        }
    }

    /** @return true = 成功拿到结果（含「没有备份」）；false = 请求失败，可重试。 */
    private suspend fun loadLatestBackup(): Boolean {
        _backupState.update {
            it.copy(
                isLoading = true,
                isLoadError = false,
            )
        }
        return try {
            val latest = webDavBackupUseCase.getLatestBackup()
            _backupState.update {
                it.copy(
                    latest = latest,
                    isLoading = false,
                    isLoadError = false,
                )
            }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            _backupState.update {
                it.copy(
                    isLoading = false,
                    isLoadError = true,
                )
            }
            false
        }
    }

    private data class HomeBackupState(
        val latest: WebDavBackup? = null,
        val isLoading: Boolean = true,
        val isLoadError: Boolean = false,
        val isActionRunning: Boolean = false,
    )

    private fun WebDavBackup.toUi() = HomeBackupUi(
        name = name,
        lastModify = lastModify,
    )

    private fun HomeReadingBook.toUi() = HomeRecentBookUi(
        bookUrl = bookUrl,
        name = name,
        author = author,
        origin = origin,
        coverPath = coverPath,
        chapterTitle = chapterTitle,
        chapterProgress = chapterProgress,
    )

    private fun Book.toCarouselUi() = HomeCarouselBookUi(
        bookUrl = bookUrl,
        name = name,
        author = author,
        origin = origin,
        coverPath = if (customCoverUrl.isNullOrEmpty()) coverUrl else customCoverUrl,
        tags = (listOfNotNull(customTag, kind.takeUnless { config.hideSourceTags }))
            .flatMap { it.split(',', '，', '/', '|') }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(4),
    )

    private companion object {
        const val CAROUSEL_BOOK_LIMIT = 8

        /** 冷启动首次拉取 WebDAV 备份前的让路延迟：避开启动拥挤与局域网权限申请窗口。 */
        const val BACKUP_FETCH_START_DELAY_MS = 2_000L

        /** 失败后的自动重试次数与退避基数（3s、6s）。 */
        const val BACKUP_FETCH_MAX_RETRIES = 2
        const val BACKUP_FETCH_RETRY_DELAY_MS = 3_000L

        /**
         * 首页「待读清单」的数据上限：卡片只显示前 [TO_READ_LIST_PREVIEW] 本，
         * 其余留给「查看更多」面板，所以这里放宽到 200，仅作为内存保护。
         */
        const val TO_READ_LIST_CAPACITY = 200

        /** 首页「待读清单」卡片内直接列出的本数，超过就出现「查看更多」。 */
        const val TO_READ_LIST_PREVIEW = 5

        /** 首页立体书架最多陈列多少本：够滑一阵，又不至于把整库封面都拉进内存。 */
        /**
     * 首页/斜向封面共用的书目上限：全部非私密书籍，按最近阅读倒序取前 N 本。
     * 之前只有 30 本，书多的用户会觉得"不是全部"；这里放宽到 120，
     * 真正的滚动与回收由 Lazy 列表承担。
     */
    const val DIMENSIONAL_SHELF_BOOK_LIMIT = 120

        /** 回忆一次抽多少条候选笔记：够跳过几条私密书笔记，又不至于把整库拉进内存。 */
        const val MEMORY_NOTE_SAMPLE_SIZE = 64

        /** 回忆轮换间隔：15 秒换一句。 */
        const val MEMORY_REFRESH_INTERVAL_MS = 15_000L

        /** 有笔记的书超过这个数量时，才强制相邻两句不来自同一本书。 */
        const val MEMORY_MIN_DISTINCT_BOOKS = 3
    }
}
