package io.legado.app.help.achievement

import io.legado.app.data.entities.readRecord.ReadRecord
import io.legado.app.data.entities.readRecord.ReadRecordDetail
import io.legado.app.data.entities.readRecord.ReadRecordSession
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar

/**
 * 成就与等级的唯一判定口径。
 *
 * 「我的-成就」页面和全局等级/成就提醒都必须走这里：两边各算一套会让浮层提示和页面上的
 * 进度对不上（比如页面显示已解锁、提醒却说还差一点），也难以解释数据来源。
 */
object AchievementRules {

    const val HOURS_PER_LEVEL = 50L

    val LEVEL_NAMES: List<String> = listOf(
        "初识书页", "灯下初读", "静读十时", "书页生香", "半日书客",
        "博览群书", "书卷渐厚", "百时书痴", "书海行者", "挑灯夜读",
        "书山有路", "墨香长伴", "半千书友", "灯下书痴", "字里行间",
        "千时不倦", "藏书大家", "书海灯塔", "万卷归心", "书香传世",
    )

    private const val HOUR_MILLIS = 3_600_000L
    private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    data class Counters(
        val totalReadMillis: Long,
        val totalBooks: Int,
        val activeDays: Int,
        val maxStreakDays: Int,
        val longestSessionMillis: Long,
        val nightSessions: Int,
        val midnightSessions: Int,
        val morningSessions: Int,
        val weekendSessions: Int,
        val noteCount: Int,
        val bookmarkCount: Int,
    ) {
        val totalHours: Long get() = totalReadMillis / HOUR_MILLIS
    }

    data class Badge(
        val id: String,
        val title: String,
        val description: String,
        val iconName: String,
        val category: String,
        val unlocked: Boolean,
        val progress: Float,
        val progressText: String,
    )

    data class Evaluation(
        val level: Int,
        val levelName: String,
        val levelProgress: Float,
        val nextLevelHours: Long,
        val badges: List<Badge>,
    ) {
        val unlockedIds: Set<String> get() = badges.filter { it.unlocked }.map { it.id }.toSet()
    }

    /** 从原始记录汇总各项计数。阅读页、成就页与提醒都从这里取，避免不同页面口径漂移。 */
    fun counters(
        totalReadMillis: Long,
        records: List<ReadRecord>,
        details: List<ReadRecordDetail>,
        sessions: List<ReadRecordSession>,
        bookmarks: Int,
        notes: Int,
    ): Counters {
        val activeDates = details.mapNotNull {
            runCatching { LocalDate.parse(it.date, DATE_FORMAT) }.getOrNull()
        }.distinct().sorted()
        val maxStreak = run {
            var best = 0
            var current = 0
            var previous: LocalDate? = null
            activeDates.forEach { date ->
                current = if (previous != null && previous.plusDays(1) == date) current + 1 else 1
                if (current > best) best = current
                previous = date
            }
            best
        }
        val longestSession = sessions.maxOfOrNull {
            (it.endTime - it.startTime).coerceAtLeast(0L)
        } ?: 0L
        val nightCount = sessions.count { sessionHour(it) >= 22 || sessionHour(it) < 5 }
        val midnightCount = sessions.count { sessionHour(it) in 0..4 }
        val morningCount = sessions.count { sessionHour(it) in 5..7 }
        val weekendCount = sessions.count {
            val day = Calendar.getInstance().apply { timeInMillis = it.startTime }
                .get(Calendar.DAY_OF_WEEK)
            day == Calendar.SATURDAY || day == Calendar.SUNDAY
        }
        return Counters(
            totalReadMillis = totalReadMillis.coerceAtLeast(0L),
            totalBooks = records.size,
            activeDays = activeDates.size,
            maxStreakDays = maxStreak,
            longestSessionMillis = longestSession,
            nightSessions = nightCount,
            midnightSessions = midnightCount,
            morningSessions = morningCount,
            weekendSessions = weekendCount,
            noteCount = notes,
            bookmarkCount = bookmarks,
        )
    }

    fun evaluate(counters: Counters): Evaluation {
        val totalHours = counters.totalHours
        // 每满 50 小时升一级；等级不封顶，等级名超过预置文案后沿用“书香传世”。
        val levelIndex = (totalHours / HOURS_PER_LEVEL).toInt().coerceAtLeast(0)
        val level = levelIndex + 1
        val currentThreshold = levelIndex * HOURS_PER_LEVEL
        val nextHours = currentThreshold + HOURS_PER_LEVEL
        val levelProgress =
            ((totalHours - currentThreshold).toFloat() / HOURS_PER_LEVEL).coerceIn(0f, 1f)
        return Evaluation(
            level = level,
            levelName = LEVEL_NAMES.getOrElse(levelIndex) { LEVEL_NAMES.last() },
            levelProgress = levelProgress,
            nextLevelHours = nextHours,
            badges = badgesFor(counters),
        )
    }

    private fun badgesFor(counters: Counters): List<Badge> {
        val h = counters.totalHours.toFloat()
        val books = counters.totalBooks.toFloat()
        val streak = counters.maxStreakDays.toFloat()
        val sessionHours = counters.longestSessionMillis.toFloat() / HOUR_MILLIS
        val nightly = counters.nightSessions.toFloat()
        val midnight = counters.midnightSessions.toFloat()
        val morning = counters.morningSessions.toFloat()
        val weekend = counters.weekendSessions.toFloat()
        val notes = counters.noteCount.toFloat()
        val bookmarkCount = counters.bookmarkCount.toFloat()

        val specs = listOf(
            Spec("first_hour", "第一束灯光", "累计阅读满 1 小时", "time", h, 1f) { "${counters.totalHours}/1 小时" },
            Spec("ten_hours", "十时书友", "累计阅读满 10 小时", "library", h, 10f) { "${counters.totalHours}/10 小时" },
            Spec("twenty_five_hours", "一日一夜", "累计阅读满 25 小时", "moon", h, 25f) { "${counters.totalHours}/25 小时" },
            Spec("fifty_hours", "半百书页", "累计阅读满 50 小时", "book", h, 50f) { "${counters.totalHours}/50 小时" },
            Spec("hundred_hours", "百时书痴", "累计阅读满 100 小时", "flame", h, 100f) { "${counters.totalHours}/100 小时" },
            Spec("two_fifty_hours", "灯下长卷", "累计阅读满 250 小时", "hourglass", h, 250f) { "${counters.totalHours}/250 小时" },
            Spec("five_hundred_hours", "五百时行者", "累计阅读满 500 小时", "planet", h, 500f) { "${counters.totalHours}/500 小时" },
            Spec("thousand_hours", "千时灯明", "累计阅读满 1000 小时", "star", h, 1000f) { "${counters.totalHours}/1000 小时" },
            Spec("fifteen_hundred_hours", "书海灯塔", "累计阅读满 1500 小时", "medal", h, 1500f) { "${counters.totalHours}/1500 小时" },
            Spec("two_thousand_hours", "万卷归心", "累计阅读满 2000 小时", "ribbon", h, 2000f) { "${counters.totalHours}/2000 小时" },
            Spec("first_book", "初次相遇", "读过 1 本书", "book", books, 1f) { "${counters.totalBooks}/1 本" },
            Spec("ten_books", "书架初成", "读过 10 本书", "library", books, 10f) { "${counters.totalBooks}/10 本" },
            Spec("fifty_books", "万卷在架", "读过 50 本书", "albums", books, 50f) { "${counters.totalBooks}/50 本" },
            Spec("hundred_books", "百书之约", "读过 100 本书", "school", books, 100f) { "${counters.totalBooks}/100 本" },
            Spec("streak_3", "三日不辍", "连续阅读 3 天", "flame", streak, 3f) { "${counters.maxStreakDays}/3 天" },
            Spec("streak_7", "七日灯下", "连续阅读 7 天", "moon", streak, 7f) { "${counters.maxStreakDays}/7 天" },
            Spec("streak_14", "半月书香", "连续阅读 14 天", "calendar", streak, 14f) { "${counters.maxStreakDays}/14 天" },
            Spec("streak_30", "月读不倦", "连续阅读 30 天", "calendar", streak, 30f) { "${counters.maxStreakDays}/30 天" },
            Spec("streak_60", "两月灯明", "连续阅读 60 天", "medal", streak, 60f) { "${counters.maxStreakDays}/60 天" },
            Spec("session_1h", "专注一时", "单次连续阅读满 1 小时", "hourglass", sessionHours, 1f) {
                "${formatHours(counters.longestSessionMillis)}/1 小时"
            },
            Spec("session_2h", "沉浸两小时", "单次连续阅读满 2 小时", "hourglass", sessionHours, 2f) {
                "${formatHours(counters.longestSessionMillis)}/2 小时"
            },
            Spec("session_5h", "五时忘我", "单次连续阅读满 5 小时", "star", sessionHours, 5f) {
                "${formatHours(counters.longestSessionMillis)}/5 小时"
            },
            Spec("night_1", "初逢夜读", "夜间阅读 1 次", "moon", nightly, 1f) { "${counters.nightSessions}/1 次" },
            Spec("night_10", "夜读新客", "夜间阅读 10 次", "moon", nightly, 10f) { "${counters.nightSessions}/10 次" },
            Spec("night_30", "夜读常客", "夜间阅读 30 次", "moon", nightly, 30f) { "${counters.nightSessions}/30 次" },
            Spec("night_100", "深夜书魂", "夜间阅读 100 次", "star", nightly, 100f) { "${counters.nightSessions}/100 次" },
            Spec("note_1", "落笔成注", "写下 1 条笔记", "pencil", notes, 1f) { "${counters.noteCount}/1 条" },
            Spec("note_50", "批注成章", "写下 50 条笔记", "pencil", notes, 50f) { "${counters.noteCount}/50 条" },
            Spec("note_200", "注满书页", "写下 200 条笔记", "library", notes, 200f) { "${counters.noteCount}/200 条" },
            Spec("bookmark_100", "书签满匣", "添加 100 个书签", "bookmark", bookmarkCount, 100f) {
                "${counters.bookmarkCount}/100 个"
            },
            // 更长的旅程与趣味/特殊徽章
            Spec("three_thousand_hours", "学海无涯", "累计阅读满 3000 小时", "planet", h, 3000f) {
                "${counters.totalHours}/3000 小时"
            },
            Spec("five_thousand_hours", "万卷通神", "累计阅读满 5000 小时", "ribbon", h, 5000f) {
                "${counters.totalHours}/5000 小时"
            },
            Spec("hour_666", "六六六", "累计阅读 666 小时，一路顺遂", "star", h, 666f) {
                "${counters.totalHours}/666 小时"
            },
            Spec("two_hundred_books", "百城书阁", "读过 200 本书", "school", books, 200f) { "${counters.totalBooks}/200 本" },
            Spec("five_hundred_books", "藏书万卷", "读过 500 本书", "albums", books, 500f) { "${counters.totalBooks}/500 本" },
            Spec("streak_100", "百日灯不熄", "连续达标 100 天", "calendar", streak, 100f) { "${counters.maxStreakDays}/100 天" },
            Spec("streak_365", "一年书灯", "连续达标 365 天", "medal", streak, 365f) { "${counters.maxStreakDays}/365 天" },
            Spec("session_8h", "长夜尽读", "单次连续阅读满 8 小时", "hourglass", sessionHours, 8f) {
                "${formatHours(counters.longestSessionMillis)}/8 小时"
            },
            Spec("night_300", "夜航书海", "夜间阅读 300 次", "moon", nightly, 300f) { "${counters.nightSessions}/300 次" },
            Spec("midnight_10", "子夜开卷", "凌晨 0–5 点阅读 10 次", "star", midnight, 10f) {
                "${counters.midnightSessions}/10 次"
            },
            Spec("morning_30", "晨光初读", "清晨 5–8 点阅读 30 次", "flame", morning, 30f) {
                "${counters.morningSessions}/30 次"
            },
            Spec("weekend_100", "周末书客", "周末阅读 100 次", "calendar", weekend, 100f) {
                "${counters.weekendSessions}/100 次"
            },
            Spec("note_500", "注疏等身", "写下 500 条笔记", "pencil", notes, 500f) { "${counters.noteCount}/500 条" },
            Spec("bookmark_500", "书签盈箱", "添加 500 个书签", "bookmark", bookmarkCount, 500f) {
                "${counters.bookmarkCount}/500 个"
            },
        )
        return specs.map { spec ->
            Badge(
                id = spec.id,
                title = spec.title,
                description = spec.description,
                iconName = spec.icon,
                category = categoryOf(spec.id),
                unlocked = spec.value >= spec.target,
                progress = (spec.value / spec.target).coerceIn(0f, 1f),
                progressText = spec.progressText(),
            )
        }
    }

    private fun sessionHour(session: ReadRecordSession): Int =
        Calendar.getInstance().apply { timeInMillis = session.startTime }.get(Calendar.HOUR_OF_DAY)

    private fun formatHours(millis: Long): String {
        val hours = millis / HOUR_MILLIS
        return if (hours >= 1) "$hours" else String.format("%.1f", millis.toFloat() / HOUR_MILLIS)
    }

    private fun categoryOf(id: String): String = when {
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

    private data class Spec(
        val id: String,
        val title: String,
        val description: String,
        val icon: String,
        val value: Float,
        val target: Float,
        val progressText: () -> String,
    )
}
