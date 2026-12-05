package io.legado.app.ui.book.read.sheet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.config.eyeProtection.EyeProtectionSettingsContent
import io.legado.app.ui.widget.components.dialog.TimePickerDialog
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet

/**
 * 护眼模式设置。阅读菜单与阅读设置共用这一份，字段全部落在 ThemeSettings 上；
 * 「设置 → 护眼模式」二级页复用同一个 [EyeProtectionSettingsContent]。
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
    paperSoftText: Boolean = false,
    transparencyEnabled: Boolean = false,
    transparency: Int = 18,
    onSoftTintEnabledChange: (Boolean) -> Unit = {},
    onSoftTintChange: (Int) -> Unit = {},
    onPaperEnabledChange: (Boolean) -> Unit = {},
    onPaperStrengthChange: (Int) -> Unit = {},
    onPaperSoftTextChange: (Boolean) -> Unit = {},
    onTransparencyEnabledChange: (Boolean) -> Unit = {},
    onTransparencyChange: (Int) -> Unit = {},
) {
    var editingStartTime by remember { mutableStateOf(false) }
    var editingEndTime by remember { mutableStateOf(false) }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.eye_protection),
        animateContentSize = false,
    ) {
        EyeProtectionSettingsContent(
            enabled = enabled,
            autoNight = autoNight,
            intensity = intensity,
            softTintEnabled = softTintEnabled,
            softTint = softTint,
            paperEnabled = paperEnabled,
            paperStrength = paperStrength,
            paperSoftText = paperSoftText,
            transparencyEnabled = transparencyEnabled,
            transparency = transparency,
            schedule = schedule,
            startTime = startTime,
            endTime = endTime,
            onEnabledChange = onEnabledChange,
            onAutoNightChange = onAutoNightChange,
            onIntensityChange = onIntensityChange,
            onSoftTintEnabledChange = onSoftTintEnabledChange,
            onSoftTintChange = onSoftTintChange,
            onPaperEnabledChange = onPaperEnabledChange,
            onPaperStrengthChange = onPaperStrengthChange,
            onPaperSoftTextChange = onPaperSoftTextChange,
            onTransparencyEnabledChange = onTransparencyEnabledChange,
            onTransparencyChange = onTransparencyChange,
            onScheduleChange = onScheduleChange,
            onStartTimeClick = { editingStartTime = true },
            onEndTimeClick = { editingEndTime = true },
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        )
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
