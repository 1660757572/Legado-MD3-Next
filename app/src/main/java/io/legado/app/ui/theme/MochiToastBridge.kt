package io.legado.app.ui.theme

import ui.feice.mochi.basic.MochiToastState

/**
 * 把全局的 Toast 调用接到当前 Mochi 页面根上的 ToastHost。
 *
 * ToastUtils 是非 Compose 的集中入口，拿不到 CompositionLocal；这里只保存当前
 * [ProvideMochiTheme] 注册的 state，页面销毁时清掉，避免把提示发到已经离开的窗口。
 */
object MochiToastBridge {
    /**
     * 宿主栈，最后注册的在最上层。
     *
     * 之前只存单个 state：sheet / dialog 通过 ProvideColorSchemeOverride 也会走
     * ProvideMochiTheme，打开时覆盖主宿主，关闭时 detach 又把 state 清成 null，
     * 于是「开过一次弹窗之后全局 Mochi toast 就失效、退回系统 Toast」。
     * 改成栈后，弹层关闭只弹掉自己，主宿主自动恢复。
     */
    private val hosts = mutableListOf<MochiToastState>()

    /**
     * 书源相关页面（书源/RSS 源管理、编辑、调试）置为 true，提示退回系统 Toast。
     * 书源调试输出和书源 JS 的 toast 依赖旧样式，不能换成 Mochi 卡片。
     */
    @Volatile
    var suppress: Boolean = false

    fun attach(value: MochiToastState) {
        synchronized(hosts) {
            hosts.removeAll { it === value }
            hosts.add(value)
        }
    }

    fun detach(value: MochiToastState) {
        synchronized(hosts) { hosts.removeAll { it === value } }
    }

    private fun currentHost(): MochiToastState? = synchronized(hosts) { hosts.lastOrNull() }

    /** @return true 表示已经交给 Mochi Toast 显示；false 时调用方应回退到系统 Toast。 */
    fun show(message: CharSequence, long: Boolean): Boolean {
        if (suppress) return false
        val host = currentHost() ?: return false
        host.show(
            title = message.toString(),
            durationMillis = if (long) 3_200L else 1_900L,
        )
        return true
    }

    /**
     * 带图标与副标题的提示（成就、等级提醒用）。
     *
     * @param iconName Mochi 图标名，必须是 MochiIonicons 里存在的那一套（和成就页共用）。
     * @return true 表示已经交给 Mochi Toast 显示；false 时调用方应回退到系统 Toast。
     */
    fun showAchievement(
        title: String,
        subtitle: String?,
        iconName: String,
        durationMillis: Long = 2_800L,
    ): Boolean {
        if (suppress) return false
        val host = currentHost() ?: return false
        host.show(
            title = title,
            subtitle = subtitle,
            icon = { tint -> MochiAchievementToastIcon(iconName, tint) },
            durationMillis = durationMillis,
        )
        return true
    }
}
