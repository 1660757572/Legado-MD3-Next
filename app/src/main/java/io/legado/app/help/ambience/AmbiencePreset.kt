package io.legado.app.help.ambience

import androidx.annotation.StringRes

/** 一条在播的音景：场景 id + 这一轨自己的音量（0f–1f）。 */
data class AmbienceTrack(
    val sceneId: String,
    val volume: Float = AmbienceCatalog.DEFAULT_TRACK_VOLUME,
)

/**
 * 一份音景组合 = 勾选的几条音景 + 各自音量 + 总音量 + 定时。
 *
 * 内置预设用 [nameRes] 出文案（跟随语言切换），用户自存的用 [name]。
 * [builtIn] = true 的组合不落盘、不可改名、不可删。
 */
data class AmbiencePreset(
    val id: String,
    val name: String = "",
    @StringRes val nameRes: Int = 0,
    val builtIn: Boolean = false,
    val tracks: List<AmbienceTrack> = emptyList(),
    val masterVolume: Float = AmbienceCatalog.DEFAULT_MASTER_VOLUME,
    val timerMinutes: Int = 0,
)