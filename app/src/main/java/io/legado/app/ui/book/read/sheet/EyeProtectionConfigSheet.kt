package io.legado.app.ui.book.read.sheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppSlider
import io.legado.app.ui.widget.components.card.SettingCard
import io.legado.app.ui.widget.components.dialog.TimePickerDialog
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.SliderSettingItem
import io.legado.app.ui.widget.components.settingItem.SwitchSettingItem
import io.legado.app.ui.widget.components.text.AppText
import ui.feice.mochi.basic.MochiSlider

/**
 * 护眼模式设置。阅读菜单与阅读设置共用这一份，字段全部落在 ThemeSettings 上，
 * 与外观设置里的护眼分组是同一套值。
 *
 * 色温以 50 为中性原点：左冷右暖，滑杆从中点向两侧填充；淡彩、纸纹、通透都是
 * 独立开关 + 程度，默认关闭，不会改变原来的护眼行为。
 */
@Composable
fun EyeProtectionConfigSheet(
    show: Boolean,
    enabled: Boolean,
    intensity: Int,
    autoNight: Boolean,
    schedule: Boolean,
    startTime: String,
    endTime: String,
    onDismissRequest: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onIntensityChange: (Int) -> Unit,
    onAutoNightChange: (Boolean) -> Unit,
    onScheduleChange: (Boolean) -> Unit,
    onStartTimeChange: (String) -> Unit,
    onEndTimeChange: (String) -> Unit,
    softTintEnabled: Boolean = false,
    softTint: Int = 30,
    paperEnabled: Boolean = false,
    paperStrength: Int = 30,
    transparencyEnabled: Boolean = false,
    transparency: Int = 18,
    onSoftTintEnabledChange: (Boolean) -> Unit = {},
    onSoftTintChange: (Int) -> Unit = {},
    onPaperEnabledChange: (Boolean) -> Unit = {},
    onPaperStrengthChange: (Int) -> Unit = {},
    onTransparencyEnabledChange: (Boolean) -> Unit = {},
    onTransparencyChange: (Int) -> Unit = {},
) {
    var editingStartTime by remember { mutableStateOf(false) }
    var editingEndTime by remember { mutableStateOf(false) }
    val configured = enabled || autoNight
    val cardRadius = 18.dp

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.eye_protection),
        animateContentSize = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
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
                        SliderSettingItem(
                            title = stringResource(R.string.eye_protection_paper_strength),
                            description = "${paperStrength}%",
                            value = paperStrength.toFloat(),
                            defaultValue = 30f,
                            valueRange = 0f..100f,
                            cornerRadius = cardRadius,
                            onValueChange = { onPaperStrengthChange(it.toInt()) },
                        )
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
                                onClick = { editingStartTime = true },
                            )
                            ClickableSettingItem(
                                title = stringResource(R.string.eye_protection_end_time),
                                option = endTime,
                                onClick = { editingEndTime = true },
                            )
                        }
                    }
                }
            }
        }
    }

    if (editingStartTime) {
        TimePickerDialog(
            title = stringResource(R.string.eye_protection_start_time),
            currentValue = startTime,
            onDismissRequest = { editingStartTime = false },
            onConfirm = {
                onStartTimeChange(it)
                editingStartTime = false
            },
        )
    }
    if (editingEndTime) {
        TimePickerDialog(
            title = stringResource(R.string.eye_protection_end_time),
            currentValue = endTime,
            onDismissRequest = { editingEndTime = false },
            onConfirm = {
                onEndTimeChange(it)
                editingEndTime = false
            },
        )
    }
}

@Composable
private fun TemperatureCard(
    temperature: Int,
    onTemperatureChange: (Int) -> Unit,
    cornerRadius: androidx.compose.ui.unit.Dp,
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
                    value = temperature.toFloat(),
                    onValueChange = { onTemperatureChange(it.toInt().coerceIn(0, 100)) },
                    modifier = Modifier.fillMaxWidth(),
                    valueRange = 0f..100f,
                    origin = 50f,
                )
            } else {
                AppSlider(
                    value = temperature.toFloat(),
                    onValueChange = { onTemperatureChange(it.toInt().coerceIn(0, 100)) },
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
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
        }
    }
}
