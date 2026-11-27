package io.legado.app.utils

fun formatReadDuration(millis: Long, alwaysShowSeconds: Boolean = false): String {
    val days = millis / (1000 * 60 * 60 * 24)
    val hours = millis % (1000 * 60 * 60 * 24) / (1000 * 60 * 60)
    val minutes = millis % (1000 * 60 * 60) / (1000 * 60)
    val seconds = millis % (1000 * 60) / 1000
    val d = if (days > 0) "${days}天" else ""
    val h = if (hours > 0) "${hours}小时" else ""
    val m = if (minutes > 0) "${minutes}分钟" else ""
    val s = if (seconds > 0 || (alwaysShowSeconds && millis > 0)) "${seconds}秒" else ""
    return if ("$d$h$m$s".isBlank()) "0秒" else "$d$h$m$s"
}

/** 阅读总时长累加显示：不折算成“天”，超过 24 小时仍按 25 小时展示。 */
fun formatReadDurationInHours(millis: Long): String {
    val totalHours = millis / (1000 * 60 * 60)
    val minutes = millis % (1000 * 60 * 60) / (1000 * 60)
    val seconds = millis % (1000 * 60) / 1000
    return "${totalHours}小时${minutes}分钟${seconds}秒"
}

/**
 * 单本书阅读时长：始终以累计小时为单位，不把 24 小时折成「1 天」，
 * 同时省略为 0 的高阶单位，避免短时长显示成「0小时0分钟3秒」。
 */
fun formatReadDurationTotalHours(millis: Long, alwaysShowSeconds: Boolean = false): String {
    val totalHours = millis / (1000 * 60 * 60)
    val minutes = millis % (1000 * 60 * 60) / (1000 * 60)
    val seconds = millis % (1000 * 60) / 1000
    val h = if (totalHours > 0) "${totalHours}小时" else ""
    val m = if (minutes > 0) "${minutes}分钟" else ""
    val s = if (seconds > 0 || (alwaysShowSeconds && millis > 0)) "${seconds}秒" else ""
    return (h + m + s).ifBlank { "0秒" }
}
