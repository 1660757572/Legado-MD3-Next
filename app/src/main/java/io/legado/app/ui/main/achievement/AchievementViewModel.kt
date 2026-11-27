package io.legado.app.ui.main.achievement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.repository.BookmarkRepository
import io.legado.app.data.repository.ReadRecordRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class AchievementViewModel(
    readRecordRepository: ReadRecordRepository,
    bookmarkRepository: BookmarkRepository,
) : ViewModel() {

    private val totalReadTime = readRecordRepository.getTotalReadTime()
    private val records = readRecordRepository.getLatestReadRecords()
    private val details = readRecordRepository.getAllRecordDetails()
    private val sessions = readRecordRepository.getAllSessions()
    private val bookmarks = bookmarkRepository.flowAll()

    val uiState = combine(totalReadTime, records, details, sessions, bookmarks) { total, books, days,
        sessionRows, bookmarkRows ->
        val totalMillis = total.coerceAtLeast(0L)
        val totalHours = totalMillis / HOUR_MILLIS
        val activeDates = days.mapNotNull { runCatching { LocalDate.parse(it.date, DATE_FORMAT) }.getOrNull() }
            .distinct()
            .sorted()
        val maxStreak = run {
            var best = 0
            var current = 0
            var previous: LocalDate? = null
            activeDates.forEach { date ->
                current = if (previous != null && previous!!.plusDays(1) == date) current + 1 else 1
                if (current > best) best = current
                previous = date
            }
            best
        }
        val longestSession = sessionRows.maxOfOrNull { (it.endTime - it.startTime).coerceAtLeast(0L) } ?: 0L
        val nightCount = sessionRows.count {
            val hour = java.util.Calendar.getInstance().apply { timeInMillis = it.startTime }
                .get(java.util.Calendar.HOUR_OF_DAY)
            hour >= 22 || hour < 5
        }
        val midnightCount = sessionRows.count {
            val hour = java.util.Calendar.getInstance().apply { timeInMillis = it.startTime }
                .get(java.util.Calendar.HOUR_OF_DAY)
            hour in 0..4
        }
        val morningCount = sessionRows.count {
            val hour = java.util.Calendar.getInstance().apply { timeInMillis = it.startTime }
                .get(java.util.Calendar.HOUR_OF_DAY)
            hour in 5..7
        }
        val weekendCount = sessionRows.count {
            val day = java.util.Calendar.getInstance().apply { timeInMillis = it.startTime }
                .get(java.util.Calendar.DAY_OF_WEEK)
            day == java.util.Calendar.SATURDAY || day == java.util.Calendar.SUNDAY
        }
        val noteCount = bookmarkRows.count { it.content.isNotBlank() }

        val levelNames = listOf(
            "初识书页", "灯下初读", "静读十时", "书页生香", "半日书客",
            "博览群书", "书卷渐厚", "百时书痴", "书海行者", "挑灯夜读",
            "书山有路", "墨香长伴", "半千书友", "灯下书痴", "字里行间",
            "千时不倦", "藏书大家", "书海灯塔", "万卷归心", "书香传世",
        )
        // 每满 50 小时升一级；等级不封顶，等级名超过预置文案后沿用“书香传世”。
        val levelIndex = (totalHours / HOURS_PER_LEVEL).toInt().coerceAtLeast(0)
        val level = levelIndex + 1
        val currentThreshold = levelIndex * HOURS_PER_LEVEL
        val nextHours = currentThreshold + HOURS_PER_LEVEL
        val levelProgress =
            ((totalHours - currentThreshold).toFloat() / HOURS_PER_LEVEL).coerceIn(0f, 1f)

        val badgeSpecs = listOf(
            BadgeSpec("first_hour", "第一束灯光", "累计阅读满 1 小时", "time", totalHours.toFloat(), 1f) { "$totalHours/1 小时" },
            BadgeSpec("ten_hours", "十时书友", "累计阅读满 10 小时", "library", totalHours.toFloat(), 10f) { "$totalHours/10 小时" },
            BadgeSpec("twenty_five_hours", "一日一夜", "累计阅读满 25 小时", "moon", totalHours.toFloat(), 25f) { "$totalHours/25 小时" },
            BadgeSpec("fifty_hours", "半百书页", "累计阅读满 50 小时", "book", totalHours.toFloat(), 50f) { "$totalHours/50 小时" },
            BadgeSpec("hundred_hours", "百时书痴", "累计阅读满 100 小时", "flame", totalHours.toFloat(), 100f) { "$totalHours/100 小时" },
            BadgeSpec("two_fifty_hours", "灯下长卷", "累计阅读满 250 小时", "hourglass", totalHours.toFloat(), 250f) { "$totalHours/250 小时" },
            BadgeSpec("five_hundred_hours", "五百时行者", "累计阅读满 500 小时", "planet", totalHours.toFloat(), 500f) { "$totalHours/500 小时" },
            BadgeSpec("thousand_hours", "千时灯明", "累计阅读满 1000 小时", "star", totalHours.toFloat(), 1000f) { "$totalHours/1000 小时" },
            BadgeSpec("fifteen_hundred_hours", "书海灯塔", "累计阅读满 1500 小时", "medal", totalHours.toFloat(), 1500f) { "$totalHours/1500 小时" },
            BadgeSpec("two_thousand_hours", "万卷归心", "累计阅读满 2000 小时", "ribbon", totalHours.toFloat(), 2000f) { "$totalHours/2000 小时" },
            BadgeSpec("first_book", "初次相遇", "读过 1 本书", "book", books.size.toFloat(), 1f) { "${books.size}/1 本" },
            BadgeSpec("ten_books", "书架初成", "读过 10 本书", "library", books.size.toFloat(), 10f) { "${books.size}/10 本" },
            BadgeSpec("fifty_books", "万卷在架", "读过 50 本书", "albums", books.size.toFloat(), 50f) { "${books.size}/50 本" },
            BadgeSpec("hundred_books", "百书之约", "读过 100 本书", "school", books.size.toFloat(), 100f) { "${books.size}/100 本" },
            BadgeSpec("streak_3", "三日不辍", "连续阅读 3 天", "flame", maxStreak.toFloat(), 3f) { "${maxStreak}/3 天" },
            BadgeSpec("streak_7", "七日灯下", "连续阅读 7 天", "moon", maxStreak.toFloat(), 7f) { "${maxStreak}/7 天" },
            BadgeSpec("streak_14", "半月书香", "连续阅读 14 天", "calendar", maxStreak.toFloat(), 14f) { "${maxStreak}/14 天" },
            BadgeSpec("streak_30", "月读不倦", "连续阅读 30 天", "calendar", maxStreak.toFloat(), 30f) { "${maxStreak}/30 天" },
            BadgeSpec("streak_60", "两月灯明", "连续阅读 60 天", "medal", maxStreak.toFloat(), 60f) { "${maxStreak}/60 天" },
            BadgeSpec("session_1h", "专注一时", "单次连续阅读满 1 小时", "hourglass", longestSession.toFloat() / HOUR_MILLIS, 1f) {
                "${formatHours(longestSession)}/1 小时"
            },
            BadgeSpec("session_2h", "沉浸两小时", "单次连续阅读满 2 小时", "hourglass", longestSession.toFloat() / HOUR_MILLIS, 2f) {
                "${formatHours(longestSession)}/2 小时"
            },
            BadgeSpec("session_5h", "五时忘我", "单次连续阅读满 5 小时", "star", longestSession.toFloat() / HOUR_MILLIS, 5f) {
                "${formatHours(longestSession)}/5 小时"
            },
            BadgeSpec("night_1", "初逢夜读", "夜间阅读 1 次", "moon", nightCount.toFloat(), 1f) { "${nightCount}/1 次" },
            BadgeSpec("night_10", "夜读新客", "夜间阅读 10 次", "moon", nightCount.toFloat(), 10f) { "${nightCount}/10 次" },
            BadgeSpec("night_30", "夜读常客", "夜间阅读 30 次", "moon", nightCount.toFloat(), 30f) { "${nightCount}/30 次" },
            BadgeSpec("night_100", "深夜书魂", "夜间阅读 100 次", "star", nightCount.toFloat(), 100f) { "${nightCount}/100 次" },
            BadgeSpec("note_1", "落笔成注", "写下 1 条笔记", "pencil", noteCount.toFloat(), 1f) { "${noteCount}/1 条" },
            BadgeSpec("note_50", "批注成章", "写下 50 条笔记", "pencil", noteCount.toFloat(), 50f) { "${noteCount}/50 条" },
            BadgeSpec("note_200", "注满书页", "写下 200 条笔记", "library", noteCount.toFloat(), 200f) { "${noteCount}/200 条" },
            BadgeSpec("bookmark_100", "书签满匣", "添加 100 个书签", "bookmark", bookmarkRows.size.toFloat(), 100f) {
                "${bookmarkRows.size}/100 个"
            },
            // 更长的旅程与趣味/特殊徽章
            BadgeSpec("three_thousand_hours", "学海无涯", "累计阅读满 3000 小时", "planet", totalHours.toFloat(), 3000f) {
                "$totalHours/3000 小时"
            },
            BadgeSpec("five_thousand_hours", "万卷通神", "累计阅读满 5000 小时", "ribbon", totalHours.toFloat(), 5000f) {
                "$totalHours/5000 小时"
            },
            BadgeSpec("hour_666", "六六六", "累计阅读 666 小时，一路顺遂", "star", totalHours.toFloat(), 666f) {
                "$totalHours/666 小时"
            },
            BadgeSpec("two_hundred_books", "百城书阁", "读过 200 本书", "school", books.size.toFloat(), 200f) {
                "${books.size}/200 本"
            },
            BadgeSpec("five_hundred_books", "藏书万卷", "读过 500 本书", "albums", books.size.toFloat(), 500f) {
                "${books.size}/500 本"
            },
            BadgeSpec("streak_100", "百日灯不熄", "连续达标 100 天", "calendar", maxStreak.toFloat(), 100f) {
                "${maxStreak}/100 天"
            },
            BadgeSpec("streak_365", "一年书灯", "连续达标 365 天", "medal", maxStreak.toFloat(), 365f) {
                "${maxStreak}/365 天"
            },
            BadgeSpec("session_8h", "长夜尽读", "单次连续阅读满 8 小时", "hourglass", longestSession.toFloat() / HOUR_MILLIS, 8f) {
                "${formatHours(longestSession)}/8 小时"
            },
            BadgeSpec("night_300", "夜航书海", "夜间阅读 300 次", "moon", nightCount.toFloat(), 300f) {
                "${nightCount}/300 次"
            },
            BadgeSpec("midnight_10", "子夜开卷", "凌晨 0–5 点阅读 10 次", "star", midnightCount.toFloat(), 10f) {
                "${midnightCount}/10 次"
            },
            BadgeSpec("morning_30", "晨光初读", "清晨 5–8 点阅读 30 次", "flame", morningCount.toFloat(), 30f) {
                "${morningCount}/30 次"
            },
            BadgeSpec("weekend_100", "周末书客", "周末阅读 100 次", "calendar", weekendCount.toFloat(), 100f) {
                "${weekendCount}/100 次"
            },
            BadgeSpec("note_500", "注疏等身", "写下 500 条笔记", "pencil", noteCount.toFloat(), 500f) {
                "${noteCount}/500 条"
            },
            BadgeSpec("bookmark_500", "书签盈箱", "添加 500 个书签", "bookmark", bookmarkRows.size.toFloat(), 500f) {
                "${bookmarkRows.size}/500 个"
            },
        )
        val badges = badgeSpecs.map { spec ->
            AchievementBadgeUi(
                id = spec.id,
                title = spec.title,
                description = spec.description,
                iconName = spec.icon,
                category = badgeCategoryOf(spec.id),
                unlocked = spec.value >= spec.target,
                progress = (spec.value / spec.target).coerceIn(0f, 1f),
                progressText = spec.progressText(),
            )
        }.toImmutableList()

        AchievementUiState(
            totalReadMillis = totalMillis,
            totalBooks = books.size,
            activeDays = activeDates.size,
            maxStreakDays = maxStreak,
            longestSessionMillis = longestSession,
            nightSessions = nightCount,
            bookmarks = bookmarkRows.size,
            notes = noteCount,
            levelName = levelNames.getOrElse(levelIndex) { levelNames.last() },
            level = level,
            levelProgress = levelProgress,
            nextLevelHours = nextHours,
            badges = badges,
            unlockedCount = badges.count { it.unlocked },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AchievementUiState(),
    )

    private data class BadgeSpec(
        val id: String,
        val title: String,
        val description: String,
        val icon: String,
        val value: Float,
        val target: Float,
        val progressText: () -> String,
    )

    private fun badgeCategoryOf(id: String): String = when {
        id.startsWith("streak") -> "streak"
        id.startsWith("session") -> "session"
        id.startsWith("night") || id.startsWith("midnight") -> "night"
        id.startsWith("morning") -> "morning"
        id.startsWith("weekend") -> "weekend"
        id.startsWith("note") -> "note"
        id.startsWith("bookmark") -> "bookmark"
        id.endsWith("_books") || id == "first_book" -> "books"
        else -> "time"
    }

    private fun formatHours(millis: Long): String {
        val hours = millis / HOUR_MILLIS
        return if (hours >= 1) "$hours" else String.format("%.1f", millis.toFloat() / HOUR_MILLIS)
    }

    companion object {
        private const val HOUR_MILLIS = 3_600_000L
        private const val HOURS_PER_LEVEL = 50L
        private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    }
}
