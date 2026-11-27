package io.legado.app.help.ambience

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import io.legado.app.R

/**
 * 沉浸阅读的内置音景目录（素材全部打进 `res/raw/ambience_*.ogg`）。
 *
 * 素材规格统一：57 秒无缝循环 / 48kHz / 立体声 / Opus 128kbps，所以每条都可以直接
 * `isLooping = true` 交给播放器循环，不需要在代码里做首尾拼接。
 *
 * 这里只放「数据」：id、文案资源、音频资源、分组。图标属于表现层，由界面按 id 映射，
 * 免得 help 层反向依赖 Compose。
 */
object AmbienceCatalog {

    /** 同时叠加的上限：三轨已经够铺满一个场景，再多只会互相糊住，也更费电解码。 */
    const val MAX_TRACKS = 3

    /** 自定义组合的条数上限与名字长度上限（与背景音乐池同一口径）。 */
    const val MAX_PRESETS = 24
    const val MAX_NAME = 12

    /** 新勾上一条音景时的默认单轨音量：留出叠加余量，三条相加也不会顶到削波。 */
    const val DEFAULT_TRACK_VOLUME = 0.6f

    /** 总音量默认值：环境音是垫在正文下面的，默认就要比人声轻。 */
    const val DEFAULT_MASTER_VOLUME = 0.7f

    enum class Group(@StringRes val titleRes: Int) {
        Rain(R.string.ambience_group_rain),
        Water(R.string.ambience_group_water),
        Nature(R.string.ambience_group_nature),
        Indoor(R.string.ambience_group_indoor),
        Noise(R.string.ambience_group_noise),
    }

    data class Scene(
        val id: String,
        @StringRes val titleRes: Int,
        @RawRes val rawRes: Int,
        val group: Group,
    )

    /** 雨按雨势分四档，用户可以直接选「小雨」而不是把暴雨的音量拖小。 */
    val scenes: List<Scene> = listOf(
        Scene("rain_light", R.string.ambience_scene_rain_light, R.raw.ambience_rain_light_drizzle, Group.Rain),
        Scene("rain_moderate", R.string.ambience_scene_rain_moderate, R.raw.ambience_rain_moderate, Group.Rain),
        Scene("rain_heavy", R.string.ambience_scene_rain_heavy, R.raw.ambience_rain_heavy_downpour, Group.Rain),
        Scene("rain_storm", R.string.ambience_scene_rain_storm, R.raw.ambience_rain_storm_torrential, Group.Rain),
        Scene("ocean", R.string.ambience_scene_ocean, R.raw.ambience_ocean_waves_shore, Group.Water),
        Scene("stream", R.string.ambience_scene_stream, R.raw.ambience_stream_forest, Group.Water),
        Scene("waterfall", R.string.ambience_scene_waterfall, R.raw.ambience_waterfall, Group.Water),
        Scene("birds", R.string.ambience_scene_birds, R.raw.ambience_forest_birds_dawn, Group.Nature),
        Scene("cicadas", R.string.ambience_scene_cicadas, R.raw.ambience_cicadas_summer, Group.Nature),
        Scene("crickets", R.string.ambience_scene_crickets, R.raw.ambience_night_forest_crickets, Group.Nature),
        Scene("fireplace", R.string.ambience_scene_fireplace, R.raw.ambience_fireplace_crackle, Group.Indoor),
        Scene("noise_pink", R.string.ambience_scene_noise_pink, R.raw.ambience_noise_pink_soft, Group.Noise),
        Scene("noise_brown", R.string.ambience_scene_noise_brown, R.raw.ambience_noise_brown_deep, Group.Noise),
        Scene("noise_white", R.string.ambience_scene_noise_white, R.raw.ambience_noise_white_mask, Group.Noise),
    )

    private val byId: Map<String, Scene> = scenes.associateBy { it.id }

    fun scene(id: String): Scene? = byId[id]

    val grouped: List<Pair<Group, List<Scene>>> =
        Group.entries.mapNotNull { group ->
            scenes.filter { it.group == group }.takeIf { it.isNotEmpty() }?.let { group to it }
        }

    /**
     * 内置预设：只是「预置好的一组勾选与音量」，点了之后照样能继续改，
     * 改完可以另存成自己的组合（内置预设本身不可改、不可删）。
     */
    val builtInPresets: List<AmbiencePreset> = listOf(
        AmbiencePreset(
            id = "builtin_focus",
            nameRes = R.string.ambience_preset_focus,
            builtIn = true,
            tracks = listOf(
                AmbienceTrack("noise_pink", 0.7f),
                AmbienceTrack("rain_light", 0.3f),
            ),
        ),
        AmbiencePreset(
            id = "builtin_rainy_night",
            nameRes = R.string.ambience_preset_rainy_night,
            builtIn = true,
            tracks = listOf(
                AmbienceTrack("rain_storm", 0.65f),
                AmbienceTrack("fireplace", 0.45f),
            ),
        ),
        AmbiencePreset(
            id = "builtin_morning_study",
            nameRes = R.string.ambience_preset_morning_study,
            builtIn = true,
            tracks = listOf(
                AmbienceTrack("birds", 0.55f),
                AmbienceTrack("stream", 0.5f),
            ),
        ),
        AmbiencePreset(
            id = "builtin_summer_noon",
            nameRes = R.string.ambience_preset_summer_noon,
            builtIn = true,
            tracks = listOf(AmbienceTrack("cicadas", 0.6f)),
        ),
        AmbiencePreset(
            id = "builtin_deep_mask",
            nameRes = R.string.ambience_preset_deep_mask,
            builtIn = true,
            tracks = listOf(
                AmbienceTrack("noise_brown", 0.4f),
                AmbienceTrack("noise_white", 0.4f),
            ),
        ),
        AmbiencePreset(
            id = "builtin_bedtime",
            nameRes = R.string.ambience_preset_bedtime,
            builtIn = true,
            tracks = listOf(
                AmbienceTrack("crickets", 0.5f),
                AmbienceTrack("ocean", 0.45f),
            ),
            timerMinutes = 30,
        ),
    )

    /** 定时档位（分钟）：0 = 不定时，其余与朗读定时的常用档位保持一致。 */
    val timerOptions: List<Int> = listOf(0, 10, 20, 30, 45, 60, 90)
}