package io.legado.app.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.legado.app.help.config.LocalConfig

/**
 * 全局「柔光效果」开关：首页组件、书列二级页、阅读记录等处的封面取色光晕都读这里。
 *
 * 用 Compose 快照状态存，切换后所有正在显示的页面立即重组；持久化落在 [LocalConfig]，
 * 重启后保持用户的选择。
 */
object MochiGlow {

    var enabled by mutableStateOf(LocalConfig.mochiGlowEnabled)
        private set

    fun setGlowEnabled(value: Boolean) {
        enabled = value
        LocalConfig.mochiGlowEnabled = value
    }
}
