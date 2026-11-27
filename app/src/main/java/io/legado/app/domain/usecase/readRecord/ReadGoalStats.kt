package io.legado.app.domain.usecase.readRecord

import java.time.LocalDate

/**
 * 阅读日目标统计的共享口径。首页成就卡与阅读总览必须读同一份算法，
 * 否则同一个「连续达标」在两处会出现不同数字。
 */
object ReadGoalStats {

    fun countGoalDays(dailyTimes: Map<LocalDate, Long>, goalMillis: Long): Int =
        dailyTimes.count { it.value >= goalMillis }

    /**
     * 连续达标按「历史最长连续达标天数」统计，而不是只看今天是否还在连击上。
     * 用户过几天再次打开统计页时，过去已经形成的连击不应该归零。
     */
    fun longestStreak(dailyTimes: Map<LocalDate, Long>, goalMillis: Long): Int {
        val days = dailyTimes.entries
            .filter { it.value >= goalMillis }
            .map { it.key }
            .sorted()
        var longest = 0
        var current = 0
        var previous: LocalDate? = null
        for (day in days) {
            current = if (previous != null && day == previous.plusDays(1)) {
                current + 1
            } else {
                1
            }
            if (current > longest) longest = current
            previous = day
        }
        return longest
    }
}
