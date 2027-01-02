package io.legado.app.ui.main.home

import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import io.legado.app.data.entities.Book
import io.legado.app.domain.model.DEFAULT_BOOK_RATING_RANGE_MIN
import io.legado.app.domain.model.DEFAULT_DAILY_READING_GOAL_MINUTES
import io.legado.app.domain.model.HomeDashboardSection
import io.legado.app.ui.book.readRecord.ReadingDayPart
import io.legado.app.ui.book.readRecord.component.ShelfProgressStat
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import java.time.LocalDate

@Stable
data class HomeUiState(
    val totalReadBooks: Int = 0,
    val totalReadTimeMillis: Long = 0L,
    val todayReadTimeMillis: Long = 0L,
    val dailyGoalMinutes: Int = DEFAULT_DAILY_READING_GOAL_MINUTES,
    /** 当天 0-23 点的阅读时长；首页「阅读时段」组件使用。 */
    val hourlyMillis: ImmutableList<Long> = List(24) { 0L }.toImmutableList(),
    val mostReadHour: Int? = null,
    val mostReadDayPart: ReadingDayPart? = null,
    val averageStartMinute: Int? = null,
    val nightShare: Float = 0f,
    /** 阅读总览页热力图的按日阅读次数与时长。 */
    val dailyReadCounts: ImmutableMap<LocalDate, Int> = persistentMapOf(),
    val dailyReadTimes: ImmutableMap<LocalDate, Long> = persistentMapOf(),
    /** 历史累计达标天数。 */
    val goalDays: Int = 0,
    /** 历史最长连续达标天数。 */
    val goalStreak: Int = 0,
    /** 书架中已读完的书籍数。 */
    val finishedBooks: Int = 0,
    /** 书架完成进度：已读 / 在读 / 未读 三档。 */
    val shelfProgress: ShelfProgressStat = ShelfProgressStat(),
    /** 首页「回忆」组件当前那句笔记；没有笔记时为 null（整块不显示）。 */
    val memory: HomeMemoryUi? = null,
    val recentBook: HomeRecentBookUi? = null,
    val recentBooks: ImmutableList<HomeRecentBookUi> = persistentListOf(),
    val carouselBooks: ImmutableList<HomeCarouselBookUi> = persistentListOf(),
    /** 首页「待读清单」组件。 */
    val toReadBooks: ImmutableList<HomeToReadBookUi> = persistentListOf(),
    /** 首页「在读清单」组件：书架「在读」分组，已剔除当前正在阅读的那本。 */
    val inProgressBooks: ImmutableList<HomeToReadBookUi> = persistentListOf(),
    /** 首页「好书重温」组件：书架上评分达到所选范围的书。 */
    val revisitBooks: ImmutableList<HomeToReadBookUi> = persistentListOf(),
    val revisitMinRating: Float = DEFAULT_BOOK_RATING_RANGE_MIN,
    /**
     * 书架流是否已经发过第一帧数据。
     *
     * 冷启动时 [toReadBooks] / [inProgressBooks] 是空列表，和「确实没有书」不可区分；
     * 二级页据此决定画骨架还是空态文案。
     */
    val listsReady: Boolean = false,
    /** 首页「立体书架」组件：书架里最近阅读过的书。 */
    val dimensionalShelfBooks: ImmutableList<HomeCarouselBookUi> = persistentListOf(),
    /** 「随机推荐」是否自动轮播；关闭后只保留手动横滑。 */
    val carouselAutoPlay: Boolean = true,
    /** 「随机推荐」样式：0 = 经典横排，1 = Mochi 轮播，2 = 卡片堆叠。 */
    val carouselStyle: Int = 0,
    /** 「最近阅读」进度样式：0 = 横向进度条，1 = 右侧圆环。 */
    val recentProgressStyle: Int = 0,
    /** 「最近阅读」布局：0 = 横向封面卡片，1 = 竖向列表（类似待读清单）。 */
    val recentBooksLayout: Int = 0,
    val selectedSourceSetUrl: String? = null,
    /**
     * 顺序即首页渲染顺序；不在列表里表示该组件已关闭。
     *
     * 初始值刻意留空：持久化配置要等 Repository/DataStore 第一次发射才可用，若这里先放全集，
     * 冷启动首帧会把「阅读时段」「热力图」等已关闭组件画出来，下一帧再消失。
     */
    val visibleSections: ImmutableList<HomeDashboardSection> = persistentListOf(),
    /** 持久化的组件配置是否已经到达：区分「还没加载」和「用户真的把组件全关了」。 */
    val dashboardSectionsReady: Boolean = false,
    /** 关闭后隐藏首页模块流与右上角「首页模块管理」入口。 */
    val homepageModulesEnabled: Boolean = true,
    /** 横屏首页是否允许长按组件进入拖拽编辑模式。 */
    val dashboardLongPressEditEnabled: Boolean = true,
    /** 首页顶栏大标题是否显示；关闭后顶部只剩操作按钮（仅首页）。 */
    val homeHeaderVisible: Boolean = true,
    val latestBackup: HomeBackupUi? = null,
    val isBackupLoading: Boolean = true,
    val isBackupLoadError: Boolean = false,
    val isBackupActionRunning: Boolean = false,
    val activeDialog: HomeDialog? = null,
    val activeSheet: HomeSheet? = null,
)

@Stable
data class HomeRecentBookUi(
    val bookUrl: String?,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
    val chapterTitle: String?,
    val chapterProgress: Float?,
)

@Stable
data class HomeMemoryUi(
    /** 笔记正文（书签里划出的那句）。 */
    val content: String,
    val bookName: String,
    val bookAuthor: String,
    val bookUrl: String,
    /** 详情页需要源与封面，取到书时一并带上；书已不在书架时为空。 */
    val origin: String? = null,
    val coverPath: String? = null,
) {
    fun toCarouselUi(): HomeCarouselBookUi = HomeCarouselBookUi(
        bookUrl = bookUrl,
        name = bookName,
        author = bookAuthor,
        origin = origin,
        coverPath = coverPath,
    )
}

@Stable
data class HomeCarouselBookUi(
    val bookUrl: String,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
    val tags: List<String> = emptyList(),
)

@Stable
data class HomeToReadBookUi(
    val bookUrl: String,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
    val wordCount: String?,
    /** 读到哪一章的章名；待读清单没有进度，为 null。 */
    val chapterTitle: String? = null,
    /** 当前章节下标（0 起）；用于章名缺失时回退成「第 N 章」。 */
    val chapterIndex: Int = 0,
) {
    fun toCarouselUi(): HomeCarouselBookUi = HomeCarouselBookUi(
        bookUrl = bookUrl,
        name = name,
        author = author,
        origin = origin,
        coverPath = coverPath,
    )
}

@Stable
data class HomeBackupUi(
    val name: String,
    val lastModify: Long,
)

/** 首页两类书列清单；「查看更多」进入的二级页按它决定标题、按钮文案与数据源。 */
enum class HomeBookListKind {
    ToRead,
    InProgress,
    Revisit,
}

sealed interface HomeIntent {
    data object RecentBookClick : HomeIntent
    data class RecentHistoryBookClick(
        val bookUrl: String,
        /** true = 点的是首页「待读清单」的开始按钮，阅读页从这颗按钮展开。 */
        val fromStartButton: Boolean = false,
    ) : HomeIntent
    data class SelectSourceSet(val sourceUrl: String) : HomeIntent
    data object DashboardSettingsClick : HomeIntent
    data object DashboardStyleClick : HomeIntent
    data class SetSectionOrder(val sections: List<HomeDashboardSection>) : HomeIntent
    data class SetSectionVisible(
        val section: HomeDashboardSection,
        val visible: Boolean,
    ) : HomeIntent

    /** 首页清单卡片「查看更多」：导航到独立二级页，不再用 sheet 展示。 */
    data class OpenBookList(val kind: HomeBookListKind) : HomeIntent

    /** [offset] -1 上移、+1 下移；越界时不做任何事。 */
    data class MoveSection(
        val section: HomeDashboardSection,
        val offset: Int,
    ) : HomeIntent

    data class SetHomepageModulesEnabled(val enabled: Boolean) : HomeIntent
    data class SetCarouselAutoPlay(val enabled: Boolean) : HomeIntent
    data class SetCarouselStyle(val style: Int) : HomeIntent
    data class SetRecentProgressStyle(val style: Int) : HomeIntent
    data class SetRecentBooksLayout(val layout: Int) : HomeIntent
    data class SetDashboardLongPressEditEnabled(val enabled: Boolean) : HomeIntent
    data class SetHomeHeaderVisible(val visible: Boolean) : HomeIntent
    data class SetRevisitMinRating(val rating: Float) : HomeIntent
    data object RevisitRatingRangeEdit : HomeIntent
    data object ReadingGoalClick : HomeIntent

    /** 「阅读目标」卡片里的继续阅读按钮：从按钮本身展开进入阅读页。 */
    data object ContinueReadingClick : HomeIntent
    data class UpdateReadingGoal(val minutes: Int) : HomeIntent
    data object BackupClick : HomeIntent
    data class BackupDestinationSelected(val destination: HomeBackupDestination) : HomeIntent
    data class BackupDirectorySelected(
        val destination: HomeBackupDestination,
        val path: String,
    ) : HomeIntent

    data object RestoreClick : HomeIntent
    data object RestoreFromLocal : HomeIntent
    data object RestoreFromNetwork : HomeIntent
    data class RestoreLocalFileSelected(val uri: String) : HomeIntent
    data object ConfirmRestore : HomeIntent
    data object BackupSettingsClick : HomeIntent
    data object RetryBackupInfo : HomeIntent
    data object DismissDialog : HomeIntent
    data object DismissSheet : HomeIntent
}

sealed interface HomeEffect {
    data class OpenBook(
        val book: Book,
        /** true = 从「阅读目标」卡片里的继续阅读按钮展开，共享元素锚点是那颗按钮。 */
        val fromContinueButton: Boolean = false,
        /** true = 从「待读清单」的开始按钮展开，使用独立 sourceId 的按钮锚点。 */
        val fromToReadButton: Boolean = false,
    ) : HomeEffect
    data object OpenBackupSettings : HomeEffect
    data class OpenBookList(val kind: HomeBookListKind) : HomeEffect
    data class SelectBackupDirectory(
        val destination: HomeBackupDestination,
    ) : HomeEffect

    data class RequestBackupStoragePermission(
        val destination: HomeBackupDestination,
        val path: String,
    ) : HomeEffect

    data object SelectRestoreFile : HomeEffect
    data class ShowMessage(
        @param:StringRes val messageRes: Int,
        val detail: String? = null,
    ) : HomeEffect
}

@Stable
sealed interface HomeDialog {
    data class SetReadingGoal(val currentMinutes: Int) : HomeDialog
    data class ConfirmRestore(val backupName: String) : HomeDialog
}

@Stable
sealed interface HomeSheet {
    data object DashboardSettings : HomeSheet
    data object DashboardStyle : HomeSheet
    data object RevisitRatingRange : HomeSheet
    data object BackupOptions : HomeSheet
    data object RestoreOptions : HomeSheet
}

enum class HomeBackupDestination(val mode: String) {
    Local("local"),
    WebDav("webdav"),
    LocalAndWebDav("both"),
}
