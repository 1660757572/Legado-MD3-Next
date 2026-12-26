package io.legado.app.ui.book.read.sheet

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.constant.PageAnim
import io.legado.app.help.sound.PageTurnSoundPlayer
import io.legado.app.model.ReadBook
import io.legado.app.ui.book.read.ConfigUpdate
import io.legado.app.ui.book.read.ReadBookIntent
import io.legado.app.ui.book.read.ReadBookStyleConfig
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppSlider
import io.legado.app.ui.widget.components.card.CompactCardCornerRadius
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.settingItem.LocalTinySettingCornerRadius
import io.legado.app.ui.widget.components.settingItem.LocalTinySettingPaddingScale
import io.legado.app.ui.widget.components.settingItem.TinySettingItem
import io.legado.app.ui.widget.components.tabRow.CardTabRow
import io.legado.app.ui.widget.components.text.AppText
import kotlin.math.roundToInt

/** 当前翻页动画 + 速度的简短摘要，例如「仿真 · 优雅」。 */
@Composable
fun pageTurnSummaryText(styleConfig: ReadBookStyleConfig): String {
    val animRes = when (styleConfig.pageAnim) {
        PageAnim.coverPageAnim -> R.string.page_anim_cover
        PageAnim.slidePageAnim -> R.string.page_anim_slide
        PageAnim.simulationPageAnim -> R.string.page_anim_simulation
        PageAnim.iosCurlPageAnim -> R.string.page_anim_ios_curl
        PageAnim.googleCurlPageAnim -> R.string.page_anim_google_curl
        PageAnim.parallaxPageAnim -> R.string.page_anim_parallax
        PageAnim.scrollPageAnim -> R.string.page_anim_scroll
        PageAnim.fadePageAnim -> R.string.page_anim_fade
        PageAnim.waterRipplePageAnim -> R.string.page_anim_water_ripple
        PageAnim.noAnim -> R.string.page_anim_none
        else -> R.string.page_anim_cover
    }
    val speedRes = when (styleConfig.pageAnimSpeed) {
        0 -> R.string.page_anim_speed_fastest
        1 -> R.string.page_anim_speed_fast
        2 -> R.string.page_anim_speed_moderate
        else -> R.string.page_anim_speed_elegant
    }
    return stringResource(animRes) + " · " + stringResource(speedRes)
}

/**
 * 翻页二级菜单：用分段选择器分开“动画”“速度”和“音效”，取代全局菜单里的两个下拉入口。
 */
@Composable
fun PageTurnConfigContent(
    styleConfig: ReadBookStyleConfig,
    onIntent: (ReadBookIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    // 打开翻页设置页就把 4 个音色的播放器异步准备好，点选音色时无需等待初始化。
    LaunchedEffect(Unit) { PageTurnSoundPlayer.preload() }
    val pageAnim = styleConfig.pageAnim
    val pageAnimSpeed = styleConfig.pageAnimSpeed
    val pageTurnSound = styleConfig.pageTurnSound
    val pageTurnVolume = styleConfig.pageTurnVolume
    val tabTitles = listOf(
        stringResource(R.string.page_turn_anim_tab),
        stringResource(R.string.page_turn_speed_tab),
        stringResource(R.string.page_turn_sound_tab),
    )
    val pageAnimOptions = listOf(
        R.string.page_anim_cover to PageAnim.coverPageAnim,
        R.string.page_anim_slide to PageAnim.slidePageAnim,
        R.string.page_anim_simulation to PageAnim.simulationPageAnim,
        R.string.page_anim_ios_curl to PageAnim.iosCurlPageAnim,
        R.string.page_anim_google_curl to PageAnim.googleCurlPageAnim,
        R.string.page_anim_parallax to PageAnim.parallaxPageAnim,
        R.string.page_anim_scroll to PageAnim.scrollPageAnim,
        R.string.page_anim_fade to PageAnim.fadePageAnim,
        R.string.page_anim_water_ripple to PageAnim.waterRipplePageAnim,
        R.string.page_anim_none to PageAnim.noAnim,
    )
    val pageAnimEntries = pageAnimOptions.map { stringResource(it.first) to it.second }
    val speedLabels = listOf(
        R.string.page_anim_speed_fastest,
        R.string.page_anim_speed_fast,
        R.string.page_anim_speed_moderate,
        R.string.page_anim_speed_elegant,
    ).map { stringResource(it) }
    val soundOptions = listOf(
        R.string.page_turn_sound_mute to PageTurnSoundPlayer.SOUND_MUTE,
        R.string.page_turn_sound_light_paper to PageTurnSoundPlayer.SOUND_LIGHT_PAPER,
        R.string.page_turn_sound_thin_paper to PageTurnSoundPlayer.SOUND_THIN_PAPER,
        R.string.page_turn_sound_thick_paper to PageTurnSoundPlayer.SOUND_THICK_PAPER,
        R.string.page_turn_sound_soft to PageTurnSoundPlayer.SOUND_SOFT,
    )
    val soundEntries = soundOptions.map { stringResource(it.first) to it.second }

    Column(modifier = modifier.fillMaxWidth()) {
        CardTabRow(
            tabTitles = tabTitles,
            selectedTabIndex = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
        CompositionLocalProvider(
            LocalTinySettingCornerRadius provides ReadMenuContainerCornerRadius,
        ) {
            // 与排版菜单一致：切换“动画 / 速度 / 音效”时水平平移，并让容器高度平滑过渡。
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    ) { width -> if (forward) width else -width } togetherWith
                        slideOutHorizontally(
                            animationSpec = tween(300, easing = FastOutSlowInEasing)
                        ) { width -> if (forward) -width else width }).using(
                        SizeTransform(clip = false)
                    )
                },
                label = "PageTurnConfigTabContent",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    when (tab) {
                        0 -> pageAnimEntries.forEach { (label, value) ->
                            ChoiceSettingRow(
                                label = label,
                                selected = value == pageAnim,
                                onClick = {
                                    if (value != pageAnim) {
                                        ReadBook.book?.setPageAnim(-1)
                                        onIntent(
                                            ReadBookIntent.UpdateConfig(
                                                ConfigUpdate.PageAnim(value)
                                            )
                                        )
                                    }
                                },
                            )
                        }

                        1 -> speedLabels.forEachIndexed { index, label ->
                            ChoiceSettingRow(
                                label = label,
                                selected = index == pageAnimSpeed,
                                onClick = {
                                    if (index != pageAnimSpeed) {
                                        onIntent(
                                            ReadBookIntent.UpdateConfig(
                                                ConfigUpdate.PageAnimSpeed(index)
                                            )
                                        )
                                    }
                                },
                            )
                        }

                        else -> {
                            // 音量条放在最前面（“静音”之前），选任何音色前都可以先调好音量
                            PageTurnVolumeSetting(
                                volume = pageTurnVolume,
                                onVolumeChange = { volume ->
                                    onIntent(
                                        ReadBookIntent.UpdateConfig(
                                            ConfigUpdate.PageTurnVolume(volume)
                                        )
                                    )
                                    // 旧配置可能仍是“静音”，只把音量拉大并不会出声；
                                    // 拖动音量时若仍处于静音则自动切到默认音色。
                                    if (volume > 0f && pageTurnSound == PageTurnSoundPlayer.SOUND_MUTE) {
                                        onIntent(
                                            ReadBookIntent.UpdateConfig(
                                                ConfigUpdate.PageTurnSound(
                                                    PageTurnSoundPlayer.SOUND_LIGHT_PAPER
                                                )
                                            )
                                        )
                                    }
                                },
                                onVolumeChangeFinished = {
                                    // 松手时按当前音量试听一次，方便确认音效确实可闻。
                                    val previewSound = pageTurnSound.takeIf {
                                        it != PageTurnSoundPlayer.SOUND_MUTE
                                    } ?: PageTurnSoundPlayer.SOUND_LIGHT_PAPER
                                    PageTurnSoundPlayer.play(previewSound, pageTurnVolume)
                                },
                            )
                            soundEntries.forEach { (label, value) ->
                                ChoiceSettingRow(
                                    label = label,
                                    selected = value == pageTurnSound,
                                    onClick = {
                                        if (value != pageTurnSound) {
                                            onIntent(
                                                ReadBookIntent.UpdateConfig(
                                                    ConfigUpdate.PageTurnSound(value)
                                                )
                                            )
                                            // 选中音色立即试听一次，方便确认音效与音量是否生效。
                                            if (value != PageTurnSoundPlayer.SOUND_MUTE) {
                                                PageTurnSoundPlayer.play(value, pageTurnVolume)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceSettingRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    TinySettingItem(
        title = label,
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        trailingContent = if (selected) {
            {
                AppIcon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            null
        },
    )
}

/** 翻页音效音量：常显的音量条卡片，样式与同页设置行容器一致。 */
@Composable
private fun PageTurnVolumeSetting(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val paddingScale = LocalTinySettingPaddingScale.current
    val label = stringResource(R.string.page_turn_sound_volume)
    val percentText = "${(volume.coerceIn(0f, 1f) * 100).roundToInt()}%"
    NormalCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
        cornerRadius = LocalTinySettingCornerRadius.current ?: CompactCardCornerRadius,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp * paddingScale),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp * paddingScale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = LegadoTheme.typography.titleSmallEmphasized,
                    color = LegadoTheme.colorScheme.onSurface,
                )
                AppText(
                    text = percentText,
                    style = LegadoTheme.typography.labelMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }
            AppSlider(
                value = volume.coerceIn(0f, 1f),
                onValueChange = { onVolumeChange(it.coerceIn(0f, 1f)) },
                onValueChangeFinished = onVolumeChangeFinished,
                modifier = Modifier.fillMaxWidth(),
                valueRange = 0f..1f,
                accessibilityLabel = label,
                accessibilityValue = percentText,
            )
        }
    }
}