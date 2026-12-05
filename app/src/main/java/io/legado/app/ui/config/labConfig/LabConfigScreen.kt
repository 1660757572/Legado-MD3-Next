package io.legado.app.ui.config.labConfig

import io.legado.app.feature.settings.search.SearchableSetting
import io.legado.app.feature.settings.search.SearchableSettingsList
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.dialog.TimePickerDialog
import io.legado.app.ui.widget.components.settingItem.SwitchSettingItem
import io.legado.app.ui.widget.components.settingItem.TinySliderSettingItem
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel
import kotlinx.coroutines.flow.collectLatest
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.picker.MochiTime
import ui.feice.mochi.picker.MochiTimePicker
import ui.feice.mochi.theme.MochiHdr

@Composable
fun LabConfigRouteScreen(
    onBackClick: () -> Unit,
    viewModel: LabConfigViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.lab_page_estimate_diagnostics_share_title)
    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is LabConfigEffect.SharePageEstimateDiagnostics -> {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, effect.text)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, shareTitle))
                }
            }
        }
    }
    LabConfigScreen(
        state = viewModel.uiState.collectAsStateWithLifecycle().value,
        onIntent = viewModel::onIntent,
        onBackClick = onBackClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabConfigScreen(
    state: LabConfigUiState,
    onIntent: (LabConfigIntent) -> Unit,
    onBackClick: () -> Unit,
) {
    val settings = state.settings
    val context = LocalContext.current
    var showNightTimePicker by remember { mutableStateOf(false) }
    var mochiNightTime by remember {
        mutableStateOf(settings.nightRestReminderTime.toMochiTimeOr())
    }
    var showHdrWarning by remember { mutableStateOf(false) }
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    LaunchedEffect(settings.hdrHighlight, isMochi) {
        MochiHdr.enabled = isMochi && settings.hdrHighlight
    }
    LaunchedEffect(showNightTimePicker) {
        if (showNightTimePicker) {
            mochiNightTime = settings.nightRestReminderTime.toMochiTimeOr()
        }
    }
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.lab_setting),
                scrollBehavior = scrollBehavior,
                navigationIcon = { TopBarNavigationButton(onClick = onBackClick) },
            )
        },
    ) { paddingValues ->
        SearchableSettingsList(
            modifier = Modifier.fillMaxSize(),
            contentPadding = adaptiveContentPadding(
                top = paddingValues.calculateTopPadding(),
                bottom = 120.dp,
            ),
        ) {
            item {
                SplicedColumnGroup {
                    SearchableSetting("lab.lab_enabled_title") {
                        SwitchSettingItem(
                            title = stringResource(R.string.lab_enabled_title),
                            description = stringResource(R.string.lab_enabled_summary),
                            checked = settings.enabled,
                            onCheckedChange = { onIntent(LabConfigIntent.SetEnabled(it)) },
                        )
                    }
                }
                AnimatedVisibility(visible = settings.enabled) {
                    Column {
                    SplicedColumnGroup(title = stringResource(R.string.lab_display)) {
                        if (isMochi) {
                            SearchableSetting("lab.lab_hdr_title") {
                                SwitchSettingItem(
                                    title = stringResource(R.string.lab_hdr_title),
                                    description = stringResource(
                                        if (MochiHdr.supported) R.string.lab_hdr_summary
                                        else R.string.lab_hdr_unsupported
                                    ),
                                    checked = settings.hdrHighlight,
                                    onCheckedChange = { enabled ->
                                        if (enabled) {
                                            showHdrWarning = true
                                        } else {
                                            onIntent(LabConfigIntent.SetHdrHighlight(false))
                                        }
                                    },
                                )
                            }
                        }
                        SearchableSetting("lab.lab_eink_display_title") {
                            SwitchSettingItem(
                                title = stringResource(R.string.lab_eink_display_title),
                                description = stringResource(R.string.lab_eink_display_summary),
                                checked = settings.eInkDisplay,
                                onCheckedChange = { onIntent(LabConfigIntent.SetEInkDisplay(it)) },
                            )
                        }
                        if (settings.eInkDisplay) {
                            HintText(R.string.lab_eink_display_hint)
                        }
                    }
                    SplicedColumnGroup(title = stringResource(R.string.lab_read_rest_group)) {
                        SearchableSetting("lab.lab_read_rest_reminder_title") {
                            SwitchSettingItem(
                                title = stringResource(R.string.lab_read_rest_reminder_title),
                                checked = settings.readRestReminder,
                                onCheckedChange = {
                                    onIntent(LabConfigIntent.SetReadRestReminder(it))
                                },
                            )
                        }
                        if (settings.readRestReminder) {
                            TinySliderSettingItem(
                                title = stringResource(R.string.lab_read_rest_reminder_interval),
                                // 与本组其他行一致：容器用卡片本身的白色，不再单独铺一层
                                // surfaceContainerLow 灰底，否则整行看起来像另一个控件。
                                color = null,
                                // 改用 SettingItem 排版：标题字号与左边距跟上面的开关行对齐。
                                useSettingMetrics = true,
                                value = settings.readRestReminderMinutes.toFloat(),
                                valueRange = 10f..180f,
                                steps = 33,
                                stepSize = 5f,
                                valueFormat = {
                                    context.getString(
                                        R.string.lab_read_rest_reminder_minutes,
                                        it.toInt(),
                                    )
                                },
                                onValueChange = {
                                    onIntent(
                                        LabConfigIntent.SetReadRestReminderMinutes(it.toInt())
                                    )
                                },
                            )
                        }
                        SearchableSetting("lab.lab_night_rest_reminder_title") {
                            SwitchSettingItem(
                                title = stringResource(R.string.lab_night_rest_reminder_title),
                                checked = settings.nightRestReminder,
                                onCheckedChange = {
                                    onIntent(LabConfigIntent.SetNightRestReminder(it))
                                },
                            )
                        }
                        if (settings.nightRestReminder) {
                            ClickableSettingItem(
                                title = stringResource(R.string.lab_night_rest_reminder_time),
                                option = settings.nightRestReminderTime,
                                onClick = { showNightTimePicker = true },
                            )
                        }
                    }
                    SplicedColumnGroup(title = stringResource(R.string.lab_reading_group)) {
                        SearchableSetting("lab.lab_reading_live_activity_title") {
                            SwitchSettingItem(
                                title = stringResource(R.string.lab_reading_live_activity_title),
                                description = stringResource(
                                    R.string.lab_reading_live_activity_summary
                                ),
                                checked = settings.readingLiveActivity,
                                onCheckedChange = {
                                    onIntent(LabConfigIntent.SetReadingLiveActivity(it))
                                },
                            )
                        }
                        if (settings.readingLiveActivity) {
                            SwitchSettingItem(
                                title = stringResource(
                                    R.string.lab_reading_live_activity_compact_progress
                                ),
                                description = stringResource(
                                    R.string.lab_reading_live_activity_compact_progress_summary
                                ),
                                checked = settings.readingLiveActivityCompactProgress,
                                onCheckedChange = {
                                    onIntent(
                                        LabConfigIntent.SetReadingLiveActivityCompactProgress(it)
                                    )
                                },
                            )
                        }
                    }
                    }
                }
                SplicedColumnGroup(title = stringResource(R.string.lab_diagnostics)) {
                    SearchableSetting("lab.lab_page_estimate_diagnostics_title") {
                        ClickableSettingItem(
                            title = stringResource(R.string.lab_page_estimate_diagnostics_title),
                            description = stringResource(
                                R.string.lab_page_estimate_diagnostics_summary
                            ),
                            option = stringResource(
                                R.string.lab_page_estimate_diagnostics_count,
                                state.pageEstimateDiagnosticCount,
                            ),
                            onClick = {
                                onIntent(LabConfigIntent.ExportPageEstimateDiagnostics)
                            },
                        )
                    }
                }
            }
        }
    }
    if (showNightTimePicker) {
        if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
            MochiDialog(
                visible = true,
                onDismissRequest = { showNightTimePicker = false },
                title = stringResource(R.string.lab_night_rest_reminder_time),
                actions = persistentListOf(
                    MochiDialogAction(
                        label = stringResource(R.string.cancel),
                        role = MochiDialogActionRole.Cancel,
                    ),
                    MochiDialogAction(
                        label = stringResource(R.string.ok),
                        role = MochiDialogActionRole.Primary,
                        onClick = {
                            onIntent(
                                LabConfigIntent.SetNightRestReminderTime(
                                    "%02d:%02d".format(
                                        mochiNightTime.hour,
                                        mochiNightTime.minute,
                                    )
                                )
                            )
                        },
                    ),
                ),
            ) {
                MochiTimePicker(
                    time = mochiNightTime,
                    onTimeChange = { mochiNightTime = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                )
            }
        } else {
            TimePickerDialog(
                title = stringResource(R.string.lab_night_rest_reminder_time),
                currentValue = settings.nightRestReminderTime,
                onDismissRequest = { showNightTimePicker = false },
                onConfirm = {
                    showNightTimePicker = false
                    onIntent(LabConfigIntent.SetNightRestReminderTime(it))
                },
            )
        }
    }
    if (showHdrWarning && isMochi) {
        MochiDialog(
            visible = true,
            onDismissRequest = { showHdrWarning = false },
            title = stringResource(R.string.lab_hdr_warning_title),
            message = stringResource(R.string.lab_hdr_warning_message),
            actions = persistentListOf(
                MochiDialogAction(
                    label = stringResource(R.string.cancel),
                    role = MochiDialogActionRole.Cancel,
                ),
                MochiDialogAction(
                    label = stringResource(R.string.lab_hdr_warning_confirm),
                    role = MochiDialogActionRole.Primary,
                    onClick = {
                        showHdrWarning = false
                        onIntent(LabConfigIntent.SetHdrHighlight(true))
                    },
                ),
            ),
        )
    }
}

private fun String.toMochiTimeOr(
    fallback: MochiTime = MochiTime(hour = 23, minute = 0),
): MochiTime {
    val parts = split(':')
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return fallback
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: return fallback
    return if (hour in 0..23 && minute in 0..59) MochiTime(hour, minute) else fallback
}

@Composable
private fun HintText(textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = LegadoTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    )
}
