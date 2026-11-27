package io.legado.app.ui.book.read

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringArrayResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.legado.app.R
import io.legado.app.utils.toastOnUi
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalTime

/** 夜间提醒跨阅读页重进也要保持冷却，避免每次打开阅读页都立刻弹一次。 */
private object ReadRestReminderState {
    var lastNightReminderWallClock: Long = 0L
}

/**
 * 阅读页内的实验室健康提醒：
 * - 连续阅读达到设定分钟数后随机弹一条「该休息了」的 Mochi Toast，并重新计时；
 * - 夜间提醒在每个夜间窗口内最多触发一次，进入阅读页时已经过了设定时间也会提示。
 */
@Composable
internal fun ReadRestReminderEffect(
    enabled: Boolean,
    intervalMinutes: Int,
    nightEnabled: Boolean,
    nightTime: String,
    active: Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val readMessages = stringArrayResource(R.array.read_rest_reminder_messages)
    val nightMessages = stringArrayResource(R.array.night_rest_reminder_messages)
    val nightThresholdMinutes = remember(nightTime) {
        runCatching {
            val parts = nightTime.split(':')
            parts[0].toInt().coerceIn(0, 23) * 60 + parts[1].toInt().coerceIn(0, 59)
        }.getOrDefault(23 * 60)
    }

    LaunchedEffect(enabled, intervalMinutes, nightEnabled, nightThresholdMinutes, active) {
        if (!enabled && !nightEnabled) return@LaunchedEffect
        val intervalMillis = intervalMinutes.coerceIn(10, 180) * 60_000L
        var accumulatedReadingMillis = 0L
        var lastTick = SystemClock.elapsedRealtime()
        while (isActive) {
            delay(1_000L)
            val now = SystemClock.elapsedRealtime()
            val tick = (now - lastTick).coerceIn(0L, 2_000L)
            lastTick = now
            if (!active || !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                continue
            }

            if (enabled) {
                accumulatedReadingMillis += tick
                if (accumulatedReadingMillis >= intervalMillis) {
                    accumulatedReadingMillis = 0L
                    context.toastOnUi(readMessages.random())
                }
            }

            if (nightEnabled) {
                val nowWallClock = System.currentTimeMillis()
                val sinceLastNightReminder = nowWallClock - ReadRestReminderState.lastNightReminderWallClock
                if (sinceLastNightReminder >= 8 * 60 * 60_000L) {
                    val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
                    val inNightWindow =
                        ((nowMinutes - nightThresholdMinutes + 24 * 60) % (24 * 60)) < 6 * 60
                    if (inNightWindow) {
                        ReadRestReminderState.lastNightReminderWallClock = nowWallClock
                        context.toastOnUi(nightMessages.random())
                    }
                }
            }
        }
    }
}
