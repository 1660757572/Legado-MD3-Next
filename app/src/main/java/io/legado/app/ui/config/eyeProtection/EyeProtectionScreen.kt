package io.legado.app.ui.config.eyeProtection

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.domain.model.settings.ThemeSettings
import io.legado.app.ui.book.read.EyeProtection
import io.legado.app.ui.config.themeConfig.ThemeConfigIntent
import io.legado.app.ui.config.themeConfig.ThemeConfigViewModel
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.AppSlider
import io.legado.app.ui.widget.components.card.SettingCard
import io.legado.app.ui.widget.components.dialog.TimePickerDialog
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.SliderSettingItem
import io.legado.app.ui.widget.components.settingItem.SwitchSettingItem
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import org.koin.androidx.compose.koinViewModel
import ui.feice.mochi.basic.MochiSlider

/**
 * 护眼模式设置内容。阅读菜单、阅读设置原先共用一份 sheet，现在「设置 → 护眼模式」
 * 二级页也复用同一份，保证三处字段和选项一致（色温、淡彩、纸纹、通透、定时）。
 *
 * 色温以 50 为中性原点：左冷右暖，滑杆从中点向两侧填充。
 */
@Composable
fun EyeProtectionSettingsContent(
    enabled: Boolean,
    autoNight: Boolean,
    intensity: Int,
    softTintEnabled: Boolean,
    softTint: Int,
    paperEnabled: Boolean,
    paperStrength: Int,
    paperSoftText: Boolean,
    transparencyEnabled: Boolean,
    transparency: Int,
    schedule: Boolean,
    startTime: String,
    endTime: String,
    /** 非空时显示「仅在阅读时启用」；阅读菜单 sheet 不传，避免出现一个点了没反应的开关。 */
    onlyInReader: Boolean? = null,
    onOnlyInReaderChange: (Boolean) -> Unit = {},
    onEnabledChange: (Boolean) -> Unit,
    onAutoNightChange: (Boolean) -> Unit,
    onIntensityChange: (Int) -> Unit,
    onSoftTintEnabledChange: (Boolean) -> Unit,
    onSoftTintChange: (Int) -> Unit,
    onPaperEnabledChange: (Boolean) -> Unit,
    onPaperStrengthChange: (Int) -> Unit,
    onPaperSoftTextChange: (Boolean) -> Unit,
    onTransparencyEnabledChange: (Boolean) -> Unit,
    onTransparencyChange: (Int) -> Unit,
    onScheduleChange: (Boolean) -> Unit,
    onStartTimeClick: () -> Unit,
    onEndTimeClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardRadius: Dp = 18.dp,
) {
    val configured = enabled || autoNight

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SwitchSettingItem(
            title = stringResource(R.string.eye_protection_enabled),
            description = stringResource(R.string.eye_protection_enabled_summary),
            checked = enabled,
            cornerRadius = cardRadius,
            onCheckedChange = onEnabledChange,
        )
        SwitchSettingItem(
            title = stringResource(R.string.eye_protection_auto_night),
            description = stringResource(R.string.eye_protection_auto_night_summary),
            checked = autoNight,
            cornerRadius = cardRadius,
            onCheckedChange = onAutoNightChange,
        )
        if (onlyInReader != null) {
            SwitchSettingItem(
                title = stringResource(R.string.eye_protection_only_in_reader),
                description = stringResource(R.string.eye_protection_only_in_reader_summary),
                checked = onlyInReader,
                cornerRadius = cardRadius,
                onCheckedChange = onOnlyInReaderChange,
            )
        }
        AnimatedVisibility(visible = configured) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TemperatureCard(
                    temperature = intensity,
                    onTemperatureChange = onIntensityChange,
                    cornerRadius = cardRadius,
                )
                SwitchSettingItem(
                    title = stringResource(R.string.eye_protection_soft_tint),
                    description = stringResource(R.string.eye_protection_soft_tint_summary),
                    checked = softTintEnabled,
                    cornerRadius = cardRadius,
                    onCheckedChange = onSoftTintEnabledChange,
                )
                AnimatedVisibility(visible = softTintEnabled) {
                    SliderSettingItem(
                        title = stringResource(R.string.eye_protection_soft_tint_strength),
                        description = "${softTint}%",
                        value = softTint.toFloat(),
                        defaultValue = 30f,
                        valueRange = 0f..100f,
                        cornerRadius = cardRadius,
                        onValueChange = { onSoftTintChange(it.toInt()) },
                    )
                }
                SwitchSettingItem(
                    title = stringResource(R.string.eye_protection_paper),
                    description = stringResource(R.string.eye_protection_paper_summary),
                    checked = paperEnabled,
                    cornerRadius = cardRadius,
                    onCheckedChange = onPaperEnabledChange,
                )
                AnimatedVisibility(visible = paperEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SliderSettingItem(
                            title = stringResource(R.string.eye_protection_paper_strength),
                            description = "${paperStrength}%",
                            value = paperStrength.toFloat(),
                            defaultValue = 30f,
                            valueRange = 0f..100f,
                            cornerRadius = cardRadius,
                            onValueChange = { onPaperStrengthChange(it.toInt()) },
                        )
                        SwitchSettingItem(
                            title = stringResource(R.string.eye_protection_paper_soft_text),
                            description = stringResource(R.string.eye_protection_paper_soft_text_summary),
                            checked = paperSoftText,
                            cornerRadius = cardRadius,
                            onCheckedChange = onPaperSoftTextChange,
                        )
                    }
                }
                SwitchSettingItem(
                    title = stringResource(R.string.eye_protection_transparency),
                    description = stringResource(R.string.eye_protection_transparency_summary),
                    checked = transparencyEnabled,
                    cornerRadius = cardRadius,
                    onCheckedChange = onTransparencyEnabledChange,
                )
                AnimatedVisibility(visible = transparencyEnabled) {
                    SliderSettingItem(
                        title = stringResource(R.string.eye_protection_transparency_strength),
                        description = "${transparency}%",
                        value = transparency.toFloat(),
                        defaultValue = 18f,
                        valueRange = 0f..100f,
                        cornerRadius = cardRadius,
                        onValueChange = { onTransparencyChange(it.toInt()) },
                    )
                }
                SwitchSettingItem(
                    title = stringResource(R.string.eye_protection_schedule),
                    description = stringResource(R.string.eye_protection_schedule_summary),
                    checked = schedule,
                    cornerRadius = cardRadius,
                    onCheckedChange = onScheduleChange,
                )
                AnimatedVisibility(visible = schedule) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ClickableSettingItem(
                            title = stringResource(R.string.eye_protection_start_time),
                            option = startTime,
                            onClick = onStartTimeClick,
                        )
                        ClickableSettingItem(
                            title = stringResource(R.string.eye_protection_end_time),
                            option = endTime,
                            onClick = onEndTimeClick,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 「设置 → 护眼模式」二级页：紧贴外观设置下面，选项与阅读界面的护眼 sheet 完全一致。
 * 独立成页也顺带修掉外观页里那种展开再收起、容器高度不跟着回收的问题。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EyeProtectionRouteScreen(
    onBackClick: () -> Unit,
    viewModel: ThemeConfigViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val theme = state.theme
    var editingStartTime by remember { mutableStateOf(false) }
    var editingEndTime by remember { mutableStateOf(false) }
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()

    fun updateTheme(transform: (ThemeSettings) -> ThemeSettings) =
        viewModel.onIntent(ThemeConfigIntent.UpdateTheme(transform))

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.eye_protection),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBackClick)
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    adaptiveContentPadding(
                        top = paddingValues.calculateTopPadding(),
                        bottom = 120.dp,
                    )
                ),
        ) {
            EyeProtectionSettingsContent(
                enabled = theme.eyeProtectionEnabled,
                autoNight = theme.eyeProtectionAutoNight,
                intensity = theme.colorTemperature,
                softTintEnabled = theme.eyeProtectionSoftTintEnabled,
                softTint = theme.eyeProtectionSoftTint,
                paperEnabled = theme.eyeProtectionPaperEnabled,
                paperStrength = theme.eyeProtectionPaperStrength,
                paperSoftText = theme.eyeProtectionPaperSoftText,
                transparencyEnabled = theme.eyeProtectionTransparencyEnabled,
                transparency = theme.eyeProtectionTransparency,
                schedule = theme.eyeProtectionSchedule,
                startTime = theme.eyeProtectionStartTime,
                endTime = theme.eyeProtectionEndTime,
                onlyInReader = theme.eyeProtectionOnlyInReader,
                onOnlyInReaderChange = { value ->
                    updateTheme { it.copy(eyeProtectionOnlyInReader = value) }
                },
                onEnabledChange = { value ->
                    updateTheme { it.copy(eyeProtectionEnabled = value) }
                },
                onAutoNightChange = { value ->
                    updateTheme { it.copy(eyeProtectionAutoNight = value) }
                },
                onIntensityChange = { value ->
                    updateTheme { it.copy(colorTemperature = value) }
                },
                onSoftTintEnabledChange = { value ->
                    updateTheme { it.copy(eyeProtectionSoftTintEnabled = value) }
                },
                onSoftTintChange = { value ->
                    updateTheme { it.copy(eyeProtectionSoftTint = value) }
                },
                onPaperEnabledChange = { value ->
                    updateTheme { it.copy(eyeProtectionPaperEnabled = value) }
                },
                onPaperStrengthChange = { value ->
                    updateTheme { it.copy(eyeProtectionPaperStrength = value) }
                },
                onPaperSoftTextChange = { value ->
                    updateTheme { it.copy(eyeProtectionPaperSoftText = value) }
                },
                onTransparencyEnabledChange = { value ->
                    updateTheme { it.copy(eyeProtectionTransparencyEnabled = value) }
                },
                onTransparencyChange = { value ->
                    updateTheme { it.copy(eyeProtectionTransparency = value) }
                },
                onScheduleChange = { value ->
                    updateTheme { it.copy(eyeProtectionSchedule = value) }
                },
                onStartTimeClick = { editingStartTime = true },
                onEndTimeClick = { editingEndTime = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (editingStartTime) {
        TimePickerDialog(
            title = stringResource(R.string.eye_protection_start_time),
            currentValue = theme.eyeProtectionStartTime,
            onDismissRequest = { editingStartTime = false },
            onConfirm = { value ->
                updateTheme { it.copy(eyeProtectionStartTime = value) }
                editingStartTime = false
            },
        )
    }
    if (editingEndTime) {
        TimePickerDialog(
            title = stringResource(R.string.eye_protection_end_time),
            currentValue = theme.eyeProtectionEndTime,
            onDismissRequest = { editingEndTime = false },
            onConfirm = { value ->
                updateTheme { it.copy(eyeProtectionEndTime = value) }
                editingEndTime = false
            },
        )
    }
}

@Composable
private fun TemperatureCard(
    temperature: Int,
    onTemperatureChange: (Int) -> Unit,
    cornerRadius: Dp,
) {
    val label = when {
        temperature <= 45 -> stringResource(R.string.eye_protection_cool)
        temperature >= 55 -> stringResource(R.string.eye_protection_warm)
        else -> stringResource(R.string.eye_protection_neutral)
    }
    val valueText = when {
        temperature <= 45 -> "$label ${50 - temperature}"
        temperature >= 55 -> "$label ${temperature - 50}"
        else -> label
    }
    SettingCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = cornerRadius,
        colors = CardDefaults.cardColors(
            containerColor = LegadoTheme.colorScheme.surfaceContainer,
            contentColor = LegadoTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(
                    text = stringResource(R.string.eye_protection_temperature),
                    modifier = Modifier.weight(1f),
                    style = LegadoTheme.typography.titleSmall,
                )
                AppText(
                    text = valueText,
                    style = LegadoTheme.typography.labelMedium,
                    color = LegadoTheme.colorScheme.primary,
                )
            }
            AppText(
                text = stringResource(R.string.eye_protection_temperature_summary),
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
            )
            if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                MochiSlider(
                    value = EyeProtection.colorTemperatureToSliderPosition(temperature),
                    onValueChange = {
                        onTemperatureChange(EyeProtection.sliderPositionToColorTemperature(it))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    valueRange = 0f..100f,
                    origin = 50f,
                )
            } else {
                AppSlider(
                    value = EyeProtection.colorTemperatureToSliderPosition(temperature),
                    onValueChange = {
                        onTemperatureChange(EyeProtection.sliderPositionToColorTemperature(it))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    valueRange = 0f..100f,
                )
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                AppText(
                    text = stringResource(R.string.eye_protection_cool),
                    modifier = Modifier.weight(1f),
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
                AppText(
                    text = stringResource(R.string.eye_protection_neutral),
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
                AppText(
                    text = stringResource(R.string.eye_protection_warm),
                    modifier = Modifier.weight(1f),
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}
