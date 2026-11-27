package io.legado.app.help.storage

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 备份 / 恢复的粗粒度进度（0f..1f）。只在当前进程内有效：
 * 备份或恢复结束时清空，其他 Loading 弹窗不会误显示进度条。
 */
object BackupProgress {

    private val _progress = MutableStateFlow<Float?>(null)
    val progress = _progress.asStateFlow()

    fun begin() {
        _progress.value = 0f
    }

    fun update(value: Float) {
        _progress.value = value.coerceIn(0f, 1f)
    }

    fun finish() {
        _progress.value = 1f
    }

    fun clear() {
        _progress.value = null
    }
}
