package io.legado.app.ui.main.achievement

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class AchievementBadgeUi(
    val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    /** 分类筛选键：time / books / streak / session / night / morning / weekend / note / bookmark。 */
    val category: String = "time",
    val unlocked: Boolean,
    val progress: Float,
    val progressText: String,
)

@Immutable
data class AchievementUiState(
    val totalReadMillis: Long = 0L,
    val totalBooks: Int = 0,
    val activeDays: Int = 0,
    val maxStreakDays: Int = 0,
    val longestSessionMillis: Long = 0L,
    val nightSessions: Int = 0,
    val bookmarks: Int = 0,
    val notes: Int = 0,
    val levelName: String = "初识书页",
    val level: Int = 1,
    val levelProgress: Float = 0f,
    val nextLevelHours: Long = 10L,
    val badges: ImmutableList<AchievementBadgeUi> = persistentListOf(),
    val unlockedCount: Int = 0,
)
