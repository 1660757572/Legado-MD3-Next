package io.legado.app.domain.model

data class HomeDashboard(
    val totalReadBooks: Int,
    val totalReadTimeMillis: Long,
    val todayReadTimeMillis: Long,
    val dailyGoalMinutes: Int,
    val recentBooks: List<HomeReadingBook>,
)

data class HomeReadingBook(
    val bookUrl: String?,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
    val chapterTitle: String?,
    val chapterProgress: Float?,
)

/**
 * 首页卡片组件。[storageValue] 是偏好里的持久化标识；偏好串的先后顺序就是首页渲染顺序。
 */
enum class HomeDashboardSection(val storageValue: String) {
    /** 立体书架：横向可滑动的 3D 书脊陈列。 */
    DimensionalBookshelf("dimensional_bookshelf"),
    /** 斜向封面：整面倾斜、可独立滑动的封面墙。 */
    DiagonalCovers("diagonal_covers"),
    RecentBook("recent_book"),
    /** 待读清单：用户自己排的下一本想读的书。 */
    ToReadList("to_read_list"),
    /** 在读清单：书架「在读」分组里已开始、还没读完的书。 */
    ReadingList("reading_list"),
    /** 好书重温：书架上评分达到所选范围的书。 */
    RevisitList("revisit_list"),
    BookCarousel("book_carousel"),
    TotalReadBooks("total_read_books"),
    TotalReadTime("total_read_time"),
    GoalStreak("goal_streak"),
    GoalDays("goal_days"),
    FinishedBooks("finished_books"),
    ReadingTimeOfDay("reading_time_of_day"),
    ReadingHeatmap("reading_heatmap"),
    RecentBooks("recent_books"),
    /** 书架完成进度：已读 / 在读 / 未读 占比。 */
    ShelfProgress("shelf_progress"),
    DailyGoal("daily_goal"),
    /** 回忆：每次启动从笔记里随机取一条。 */
    Memory("memory"),
    WebDavBackup("webdav_backup");

    companion object {
        /** 顺序即默认顺序；未知标识忽略，重复项只保留第一次出现的位置。 */
        fun fromStorage(value: String): List<HomeDashboardSection> {
            val stored = value.split(',').map(String::trim)
            // 新版写入口会带上这个标记：带了就说明这份顺序是用户自己排过的，
            // 关掉的组件不能再被「补齐新增组件」逻辑加回来，也不能把空列表当默认。
            val userOrdered = stored.any { it == HOME_SECTIONS_VERSION_TOKEN }
            val sections = stored
                .mapNotNull { s -> entries.firstOrNull { it.storageValue == s } }
                .distinct()
            if (userOrdered) return sections
            if (value.isBlank()) return DEFAULT_HOME_DASHBOARD_SECTION_ORDER
            if (sections.isEmpty() || sections == LEGACY_DEFAULT_ORDER ||
                sections == PREVIOUS_DEFAULT_ORDER || sections == READING_DASHBOARD_DEFAULT_ORDER
            ) {
                return DEFAULT_HOME_DASHBOARD_SECTION_ORDER
            }
            return mergeIntroducedSections(sections)
        }

        /**
         * 新版本引入的组件：老用户存的是自己排过的顺序，里面没有它们。
         * 直接追加到末尾会让「书架完成进度」排到备份卡后面，所以按默认顺序插到
         * 它前面最近的那个已存在组件之后。
         */
        private val SECTIONS_INTRODUCED_AFTER_ORDER = setOf(
            HomeDashboardSection.DiagonalCovers,
            HomeDashboardSection.ShelfProgress,
            HomeDashboardSection.Memory,
            HomeDashboardSection.ToReadList,
            HomeDashboardSection.ReadingList,
            HomeDashboardSection.RevisitList,
        )

        private fun mergeIntroducedSections(
            sections: List<HomeDashboardSection>,
        ): List<HomeDashboardSection> {
            val missing = SECTIONS_INTRODUCED_AFTER_ORDER.filterNot { it in sections }
            if (missing.isEmpty()) return sections
            val result = sections.toMutableList()
            missing.forEach { section ->
                val defaultIndex = DEFAULT_HOME_DASHBOARD_SECTION_ORDER.indexOf(section)
                val anchor = if (defaultIndex > 0) {
                    DEFAULT_HOME_DASHBOARD_SECTION_ORDER
                        .subList(0, defaultIndex)
                        .lastOrNull { it in result }
                } else {
                    null
                }
                val insertAt = anchor?.let { result.indexOf(it) + 1 } ?: result.size
                result.add(insertAt, section)
            }
            return result
        }

        /**
         * 旧版本默认全开时存下的顺序。新增 [BookCarousel] 之前用户没可能主动关掉它，
         * 所以这类「老默认」值直接升级成新默认，避免老用户看不到新组件。
         */
        private val LEGACY_DEFAULT_ORDER = listOf(
            RecentBook,
            TotalReadBooks,
            TotalReadTime,
            RecentBooks,
            DailyGoal,
            WebDavBackup,
        )

        /** 加入阅读时段 / 热力图之前、已经包含轮播的默认顺序；同样升级成新默认。 */
        private val PREVIOUS_DEFAULT_ORDER = listOf(
            RecentBook,
            BookCarousel,
            TotalReadBooks,
            TotalReadTime,
            RecentBooks,
            DailyGoal,
            WebDavBackup,
        )

        /** 加入连续达标 / 累计达标 / 已读完之前、包含阅读时段与热力图的默认顺序。 */
        private val READING_DASHBOARD_DEFAULT_ORDER = listOf(
            RecentBook,
            BookCarousel,
            TotalReadBooks,
            TotalReadTime,
            ReadingTimeOfDay,
            ReadingHeatmap,
            RecentBooks,
            DailyGoal,
            WebDavBackup,
        )

        fun toStorage(sections: List<HomeDashboardSection>): String =
            sections.map { it.storageValue }.joinToString(",")
    }
}

/** 默认顺序（也用于偏好未写入时的兜底）。 */
val DEFAULT_HOME_DASHBOARD_SECTION_ORDER: List<HomeDashboardSection> =
    HomeDashboardSection.entries.toList()

val DEFAULT_HOME_DASHBOARD_SECTIONS: Set<HomeDashboardSection> =
    HomeDashboardSection.entries.toSet()

const val DEFAULT_DAILY_READING_GOAL_MINUTES = 30
const val MAX_DAILY_READING_GOAL_MINUTES = 24 * 60

/**
 * 「首页模块」关闭时追加在 [HomeDashboardSection] 持久化串尾部的标记。
 * [HomeDashboardSection.fromStorage] 只认识组件标识，会忽略这个 token，所以组件顺序不受影响。
 */
const val HOMEPAGE_MODULES_DISABLED_TOKEN = "homepage_modules_disabled"

/**
 * 组件顺序串的版本标记：带它表示「这份顺序就是用户当前的选择」，读取时不再补回缺失的新增组件。
 * 旧版本写下的串没有它，仍走一次升级/补齐逻辑。
 */
const val HOME_SECTIONS_VERSION_TOKEN = "home_sections_v2"
