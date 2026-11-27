package io.legado.app.help.achievement

import android.content.Context
import android.content.SharedPreferences
import io.legado.app.data.repository.BookmarkRepository
import io.legado.app.data.repository.ReadRecordRepository
import io.legado.app.ui.theme.MochiToastBridge
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 全局成就/等级提醒。
 *
 * 成就页面的 [io.legado.app.ui.main.achievement.AchievementViewModel] 只在页面可见时收集数据，
 * 读者在阅读界面里的时候它根本不运行。这里在应用级作用域里常驻收集同一份数据，判定口径
 * 与成就页共用 [AchievementRules]，所以浮层提示和页面进度不会对不上。
 *
 * 首次启用只记录基线、不弹提示：否则升级到带此功能的第一版时，会把历史已解锁的成就全部
 * 播报一遍。
 */
class AchievementWatcher(
    private val context: Context,
    private val readRecordRepository: ReadRecordRepository,
    private val bookmarkRepository: BookmarkRepository,
) {

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val events = MutableSharedFlow<ToastEvent>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private var started = false

    fun start(scope: CoroutineScope) {
        if (started) return
        started = true
        scope.launch(Dispatchers.Main) { pump() }
        scope.launch {
            combine(
                readRecordRepository.getTotalReadTime(),
                readRecordRepository.getLatestReadRecords(),
                readRecordRepository.getAllRecordDetails(),
                readRecordRepository.getAllSessions(),
                bookmarkRepository.flowAll(),
            ) { totalTime, records, details, sessions, bookmarks ->
                AchievementRules.counters(
                    totalReadMillis = totalTime,
                    records = records,
                    details = details,
                    sessions = sessions,
                    bookmarks = bookmarks.size,
                    notes = bookmarks.count { it.content.isNotBlank() },
                )
            }.map(AchievementRules::evaluate)
                .collect { evaluation -> check(evaluation) }
        }
    }

    /** 顺序播放：Mochi 提示是替换式的，连续 show 会让前一条来不及看清。 */
    private suspend fun pump() {
        events.collect { event ->
            show(event)
            delay(event.holdMillis + 260)
        }
    }

    private suspend fun show(event: ToastEvent) {
        withContext(Dispatchers.Main) {
            val shown = MochiToastBridge.showAchievement(
                title = event.title,
                subtitle = event.subtitle,
                iconName = event.iconName,
                durationMillis = event.holdMillis,
            )
            if (!shown) {
                // 非 Mochi 主题没有胶囊宿主，退回普通 Toast，保证提醒仍然可见。
                context.toastOnUi("${event.title}  ${event.subtitle}")
            }
        }
    }

    private fun check(evaluation: AchievementRules.Evaluation) {
        if (!prefs.getBoolean(KEY_INITIALIZED, false)) {
            persist(evaluation, evaluation.unlockedIds)
            return
        }
        val lastLevel = prefs.getInt(KEY_LEVEL, evaluation.level)
        val lastUnlocked = prefs.getStringSet(KEY_UNLOCKED, emptySet())?.toSet() ?: emptySet()
        val newBadges = evaluation.badges.filter { it.unlocked && it.id !in lastUnlocked }

        if (evaluation.level > lastLevel) {
            events.tryEmit(
                ToastEvent(
                    title = "等级提升 · Lv.${evaluation.level}",
                    subtitle = evaluation.levelName,
                    iconName = "star",
                    holdMillis = 2_800L,
                )
            )
        }
        // 一次导入大量书时几十个徽章会同时解锁，逐条播报会盖住正文；只播前 3 条并汇总其余。
        newBadges.take(MAX_BADGE_TOASTS).forEach { badge ->
            events.tryEmit(
                ToastEvent(
                    title = "解锁成就 · ${badge.title}",
                    subtitle = badge.description,
                    iconName = badge.iconName,
                    holdMillis = 3_000L,
                )
            )
        }
        if (newBadges.size > MAX_BADGE_TOASTS) {
            val rest = newBadges.size - MAX_BADGE_TOASTS
            events.tryEmit(
                ToastEvent(
                    title = "又解锁 $rest 个成就",
                    subtitle = "可在「我的-成就」查看全部",
                    iconName = newBadges[MAX_BADGE_TOASTS].iconName,
                    holdMillis = 2_600L,
                )
            )
        }
        persist(evaluation, lastUnlocked + newBadges.map { it.id })
    }

    private fun persist(evaluation: AchievementRules.Evaluation, unlocked: Set<String>) {
        prefs.edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putInt(KEY_LEVEL, evaluation.level)
            .putStringSet(KEY_UNLOCKED, unlocked)
            .apply()
    }

    private data class ToastEvent(
        val title: String,
        val subtitle: String,
        val iconName: String,
        val holdMillis: Long,
    )

    private companion object {
        const val PREFS_NAME = "achievement_notify"
        const val KEY_INITIALIZED = "initialized"
        const val KEY_LEVEL = "level"
        const val KEY_UNLOCKED = "unlocked"
        const val MAX_BADGE_TOASTS = 3
    }
}
