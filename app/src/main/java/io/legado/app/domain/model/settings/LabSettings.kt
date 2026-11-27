package io.legado.app.domain.model.settings

data class LabSettings(
    val enabled: Boolean = false,
    val hdrHighlight: Boolean = false,
    val eInkDisplay: Boolean = false,
    val eyeProtection: Boolean = false,
    val readRestReminder: Boolean = false,
    val readRestReminderMinutes: Int = 60,
    val nightRestReminder: Boolean = false,
    val nightRestReminderTime: String = "23:00",
    /** 阅读实时活动：进入阅读页后常驻进度通知。 */
    val readingLiveActivity: Boolean = false,
    /** 实时活动收起时显示整书阅读进度而不是书名。 */
    val readingLiveActivityCompactProgress: Boolean = false,
)
