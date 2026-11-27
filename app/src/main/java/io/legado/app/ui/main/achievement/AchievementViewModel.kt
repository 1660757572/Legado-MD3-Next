package io.legado.app.ui.main.achievement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.repository.BookmarkRepository
import io.legado.app.data.repository.ReadRecordRepository
import io.legado.app.help.achievement.AchievementRules
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class AchievementViewModel(
    readRecordRepository: ReadRecordRepository,
    bookmarkRepository: BookmarkRepository,
) : ViewModel() {

    private val totalReadTime = readRecordRepository.getTotalReadTime()
    private val records = readRecordRepository.getLatestReadRecords()
    private val details = readRecordRepository.getAllRecordDetails()
    private val sessions = readRecordRepository.getAllSessions()
    private val bookmarks = bookmarkRepository.flowAll()

    // 计数与等级/徽章判定都交给 AchievementRules：全局提醒用的是同一份口径，
    // 两边各算一套会出现「提示说解锁了、页面上还是未解锁」。
    val uiState = combine(totalReadTime, records, details, sessions, bookmarks) { total, books, days,
        sessionRows, bookmarkRows ->
        val counters = AchievementRules.counters(
            totalReadMillis = total,
            records = books,
            details = days,
            sessions = sessionRows,
            bookmarks = bookmarkRows.size,
            notes = bookmarkRows.count { it.content.isNotBlank() },
        )
        val evaluation = AchievementRules.evaluate(counters)
        AchievementUiState(
            totalReadMillis = counters.totalReadMillis,
            totalBooks = counters.totalBooks,
            activeDays = counters.activeDays,
            maxStreakDays = counters.maxStreakDays,
            longestSessionMillis = counters.longestSessionMillis,
            nightSessions = counters.nightSessions,
            bookmarks = counters.bookmarkCount,
            notes = counters.noteCount,
            levelName = evaluation.levelName,
            level = evaluation.level,
            levelProgress = evaluation.levelProgress,
            nextLevelHours = evaluation.nextLevelHours,
            badges = evaluation.badges.map { badge ->
                AchievementBadgeUi(
                    id = badge.id,
                    title = badge.title,
                    description = badge.description,
                    iconName = badge.iconName,
                    category = badge.category,
                    unlocked = badge.unlocked,
                    progress = badge.progress,
                    progressText = badge.progressText,
                )
            }.toImmutableList(),
            unlockedCount = evaluation.badges.count { it.unlocked },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AchievementUiState(),
    )
}
