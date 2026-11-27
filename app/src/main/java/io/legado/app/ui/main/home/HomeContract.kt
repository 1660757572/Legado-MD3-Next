package io.legado.app.ui.main.home

import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import io.legado.app.data.entities.Book
import io.legado.app.domain.model.DEFAULT_DAILY_READING_GOAL_MINUTES
import io.legado.app.domain.model.HomeDashboardSection
import io.legado.app.ui.book.readRecord.ReadingDayPart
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
    val recentBook: HomeRecentBookUi? = null,
    val recentBooks: ImmutableList<HomeRecentBookUi> = persistentListOf(),
    val carouselBooks: ImmutableList<HomeCarouselBookUi> = persistentListOf(),
    /** 「随机推荐」是否自动轮播；关闭后只保留手动横滑。 */
    val carouselAutoPlay: Boolean = true,
    /** 「随机推荐」样式：0 = 经典横排，1 = Mochi 轮播，2 = 卡片堆叠。 */
    val carouselStyle: Int = 0,
    /** 「最近阅读」进度样式：0 = 横向进度条，1 = 右侧圆环。 */
    val recentProgressStyle: Int = 0,
    val selectedSourceSetUrl: String? = null,
    /**
     * 顺序即首页渲染顺序；不在列表里表示该组件已关闭。
     *
     * 初始值刻意留空：持久化配置要等 Repository/DataStore 第一次发射才可用，若这里先放全集，
     * 冷启动首帧会把「阅读时段」「热力图」等已关闭组件画出来，下一帧再消失。
     */
    val visibleSections: ImmutableList<HomeDashboardSection> = persistentListOf(),
    /** 关闭后隐藏首页模块流与右上角「首页模块管理」入口。 */
    val homepageModulesEnabled: Boolean = true,
    /** 横屏首页是否允许长按组件进入拖拽编辑模式。 */
    val dashboardLongPressEditEnabled: Boolean = true,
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
data class HomeCarouselBookUi(
    val bookUrl: String,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
)

@Stable
data class HomeBackupUi(
    val name: String,
    val lastModify: Long,
)

sealed interface HomeIntent {
    data object RecentBookClick : HomeIntent
    data class RecentHistoryBookClick(val bookUrl: String) : HomeIntent
    data class SelectSourceSet(val sourceUrl: String) : HomeIntent
    data object DashboardSettingsClick : HomeIntent
    data class SetSectionVisible(
        val section: HomeDashboardSection,
        val visible: Boolean,
    ) : HomeIntent

    /** [offset] -1 上移、+1 下移；越界时不做任何事。 */
    data class MoveSection(
        val section: HomeDashboardSection,
        val offset: Int,
    ) : HomeIntent

    data class SetHomepageModulesEnabled(val enabled: Boolean) : HomeIntent
    data class SetCarouselAutoPlay(val enabled: Boolean) : HomeIntent
    data class SetCarouselStyle(val style: Int) : HomeIntent
    data class SetRecentProgressStyle(val style: Int) : HomeIntent
    data class SetDashboardLongPressEditEnabled(val enabled: Boolean) : HomeIntent
    data object ReadingGoalClick : HomeIntent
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
    data class OpenBook(val book: Book) : HomeEffect
    data object OpenBackupSettings : HomeEffect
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
    data object BackupOptions : HomeSheet
    data object RestoreOptions : HomeSheet
}

enum class HomeBackupDestination(val mode: String) {
    Local("local"),
    WebDav("webdav"),
    LocalAndWebDav("both"),
}
