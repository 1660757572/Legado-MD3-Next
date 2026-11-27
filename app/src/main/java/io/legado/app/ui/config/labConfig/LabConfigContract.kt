package io.legado.app.ui.config.labConfig

import androidx.compose.runtime.Stable
import io.legado.app.domain.model.settings.LabSettings

@Stable
data class LabConfigUiState(
    val settings: LabSettings = LabSettings(),
    val pageEstimateDiagnosticCount: Int = 0,
)

sealed interface LabConfigIntent {
    data class SetEnabled(val value: Boolean) : LabConfigIntent
    data class SetHdrHighlight(val value: Boolean) : LabConfigIntent
    data class SetEInkDisplay(val value: Boolean) : LabConfigIntent
    data class SetReadRestReminder(val value: Boolean) : LabConfigIntent
    data class SetReadRestReminderMinutes(val value: Int) : LabConfigIntent
    data class SetNightRestReminder(val value: Boolean) : LabConfigIntent
    data class SetNightRestReminderTime(val value: String) : LabConfigIntent
    data class SetReadingLiveActivity(val value: Boolean) : LabConfigIntent
    data class SetReadingLiveActivityCompactProgress(val value: Boolean) : LabConfigIntent
    data object ExportPageEstimateDiagnostics : LabConfigIntent
}

sealed interface LabConfigEffect {
    data class SharePageEstimateDiagnostics(val text: String) : LabConfigEffect
}
