package io.legado.app.ui.main.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.data.repository.BookGroupRepository
import io.legado.app.data.repository.BookRepository
import io.legado.app.data.repository.ReadRecordRepository
import io.legado.app.domain.gateway.BackupSettingsGateway
import io.legado.app.domain.gateway.PrivateContentGateway
import io.legado.app.domain.model.DEFAULT_DAILY_READING_GOAL_MINUTES
import io.legado.app.domain.model.HomeDashboardSection
import io.legado.app.domain.model.HomeReadingBook
import io.legado.app.domain.model.WebDavBackup
import io.legado.app.domain.model.isPrivateBook
import io.legado.app.domain.usecase.BackupRestoreUseCase
import io.legado.app.domain.usecase.HomeDashboardUseCase
import io.legado.app.domain.usecase.WebDavBackupUseCase
import io.legado.app.domain.usecase.readRecord.GetReadRecordOverviewUseCase
import io.legado.app.domain.usecase.readRecord.ReadGoalStats
import io.legado.app.ui.book.readRecord.ReadPeriod
import io.legado.app.ui.book.readRecord.ReadingDayPart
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
    ) { details, sessions, dailyGoalMinutes, books ->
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
            finishedBooks = books.count { it.isFinished() },
        )
    }

    private fun Book.isFinished(): Boolean =
        totalChapterNum > 0 &&
            durChapterIndex >= totalChapterNum - 1 &&
            (durChapterIndex > totalChapterNum - 1 || durChapterPos > 0)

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
        homeDashboardUseCase.observeRecentProgressStyle(),
    ) { books, modulesEnabled, autoPlay, style, recentProgressStyle ->
        CarouselConfig(books, modulesEnabled, autoPlay, style, recentProgressStyle)
    }

    private data class CarouselConfig(
        val books: kotlinx.collections.immutable.ImmutableList<HomeCarouselBookUi>,
        val modulesEnabled: Boolean,
        val autoPlay: Boolean,
        val style: Int,
        val recentProgressStyle: Int,
    )

    val uiState = combine(
        dashboardData,
        _backupState,
        _activeDialog,
        _activeSheet,
        carouselData,
    ) { dashboardData, backup, dialog, sheet, carousel ->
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
            recentBook = dashboard.recentBooks.firstOrNull()?.toUi(),
            recentBooks = dashboard.recentBooks
                .drop(1)
                .take(10)
                .map { it.toUi() }
                .toImmutableList(),
            carouselBooks = carouselBooks,
            carouselAutoPlay = carousel.autoPlay,
            carouselStyle = carousel.style,
            recentProgressStyle = carousel.recentProgressStyle,
            selectedSourceSetUrl = selectedSourceUrl,
            visibleSections = visibleSections.toImmutableList(),
            homepageModulesEnabled = carousel.modulesEnabled,
            dashboardLongPressEditEnabled = longPressEditEnabled,
            latestBackup = backup.latest?.toUi(),
            isBackupLoading = backup.isLoading,
            isBackupLoadError = backup.isLoadError,
            isBackupActionRunning = backup.isActionRunning,
            activeDialog = dialog,
            activeSheet = sheet,
        )
    }.stateIn(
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
                        refreshLatestBackup()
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
            is HomeIntent.RecentHistoryBookClick -> openBook(intent.bookUrl)
            is HomeIntent.SelectSourceSet -> selectSourceSet(intent.sourceUrl)
            HomeIntent.DashboardSettingsClick -> {
                _activeSheet.value = HomeSheet.DashboardSettings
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
            is HomeIntent.SetDashboardLongPressEditEnabled -> {
                viewModelScope.launch {
                    homeDashboardUseCase.updateLongPressEditEnabled(intent.enabled)
                }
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

    private fun openRecentBook() {
        val bookUrl = uiState.value.recentBook?.bookUrl ?: return
        openBook(bookUrl)
    }

    private fun openBook(bookUrl: String) {
        viewModelScope.launch {
            bookRepository.getBook(bookUrl)?.let {
                _effects.emit(HomeEffect.OpenBook(it))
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

    private fun refreshLatestBackup() {
        backupRefreshJob?.cancel()
        backupRefreshJob = viewModelScope.launch(Dispatchers.IO) {
            loadLatestBackup()
        }
    }

    private suspend fun loadLatestBackup() {
        _backupState.update {
            it.copy(
                isLoading = true,
                isLoadError = false,
            )
        }
        try {
            val latest = webDavBackupUseCase.getLatestBackup()
            _backupState.update {
                it.copy(
                    latest = latest,
                    isLoading = false,
                    isLoadError = false,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            _backupState.update {
                it.copy(
                    isLoading = false,
                    isLoadError = true,
                )
            }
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
    )

    private companion object {
        const val CAROUSEL_BOOK_LIMIT = 8
    }
}
