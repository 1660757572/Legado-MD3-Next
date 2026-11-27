package io.legado.app.ui.book.read.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.help.ambience.AmbienceCatalog
import io.legado.app.help.ambience.AmbienceController
import io.legado.app.help.ambience.AmbiencePreset
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppSlider
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.icon.AppIcon
import ui.feice.mochi.basic.MochiChip
import ui.feice.mochi.basic.MochiChipGroup
import ui.feice.mochi.basic.MochiSlider
import ui.feice.mochi.basic.MochiStepSlider
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.theme.LocalContentColor
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.button.series.MediumPlainButton
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.TinySwitchSettingItem
import io.legado.app.ui.widget.components.settingItem.SwitchSettingItem
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.toastOnUi

/**
 * 沉浸阅读音景面板（阅读页「更多操作 → 沉浸音景」）。
 *
 * 三段结构，顺序按「先控制、再选料」排：
 * 1. 播放/停止 + 总音量 + 已选音景的逐轨滑杆 —— 正在听的东西永远在最上面；
 * 2. 预设组合 / 我的组合 / 定时 —— 一键换整套，或把当前这套存下来；
 * 3. 按雨势、流水、自然、室内、噪音分组的音景开关 —— 自由搭配，最多三条。
 *
 * 本屏不持有业务状态：全部读写 [AmbienceController]，关掉面板声音继续，
 * 重新打开还是同一套（与朗读背景音乐同一口径）。
 */
@Composable
fun ReaderAmbienceSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val state by AmbienceController.state.collectAsStateWithLifecycle()

    LaunchedEffect(show) {
        if (show) AmbienceController.ensureLoaded()
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }
    var managingPreset by remember { mutableStateOf<AmbiencePreset?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deletingPreset by remember { mutableStateOf<AmbiencePreset?>(null) }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.ambience),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            SwitchSettingItem(
                title = stringResource(R.string.ambience_enable),
                description = stringResource(R.string.ambience_enable_summary),
                checked = state.playing,
                enabled = state.canPlay,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        if (!state.playing) AmbienceController.togglePlay()
                    } else {
                        AmbienceController.stop()
                    }
                },
                color = LegadoTheme.colorScheme.surfaceContainer,
                cornerRadius = 18.dp,
            )
            val statusHint = when {
                state.timerRemainingMs > 0 -> stringResource(
                    R.string.ambience_timer_remaining,
                    formatRemaining(state.timerRemainingMs),
                )

                state.ducked -> stringResource(R.string.ambience_ducked)
                else -> ""
            }
            if (statusHint.isNotEmpty()) {
                AppText(
                    text = statusHint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(12.dp))
            VolumeSlider(
                label = stringResource(R.string.ambience_master_volume),
                value = state.masterVolume,
                onValueChange = { AmbienceController.setMasterVolume(it) },
            )

            if (state.tracks.isEmpty()) {
                AppText(
                    text = stringResource(R.string.ambience_empty_hint, AmbienceCatalog.MAX_TRACKS),
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                )
            } else {
                state.tracks.forEach { track ->
                    val scene = AmbienceCatalog.scene(track.sceneId) ?: return@forEach
                    val title = stringResource(scene.titleRes)
                    VolumeSlider(
                        label = stringResource(R.string.ambience_track_volume, title),
                        value = track.volume,
                        onValueChange = { AmbienceController.setTrackVolume(track.sceneId, it) },
                    )
                }
            }

            SectionTitle(stringResource(R.string.ambience_presets))
            PresetFlow(
                presets = state.presets.filter { it.builtIn },
                activeId = state.activePresetId,
                onApply = { AmbienceController.applyPreset(it) },
                onManage = null,
            )

            val mine = state.presets.filter { !it.builtIn }
            SectionTitle(stringResource(R.string.ambience_my_presets))
            if (mine.isNotEmpty()) {
                PresetFlow(
                    presets = mine,
                    activeId = state.activePresetId,
                    onApply = { AmbienceController.applyPreset(it) },
                    onManage = {
                        managingPreset = it
                        renameDraft = it.name
                    },
                )
            }
            MediumPlainButton(
                onClick = {
                    if (!state.canPlay) {
                        context.toastOnUi(R.string.ambience_combo_empty)
                    } else {
                        saveName = ""
                        showSaveDialog = true
                    }
                },
                icon = Icons.Default.Save,
                text = stringResource(R.string.ambience_save_combo),
                contentDescription = stringResource(R.string.ambience_save_combo),
            )

            val timerValueLabel = if (state.timerMinutes <= 0) {
                stringResource(R.string.ambience_timer_off)
            } else {
                stringResource(R.string.ambience_timer_minutes, state.timerMinutes)
            }
            SectionTitle(stringResource(R.string.ambience_timer), trailing = timerValueLabel)
            TimerSlider(
                minutes = state.timerMinutes,
                onSelect = { AmbienceController.setTimer(it) },
            )
            TinySwitchSettingItem(
                title = stringResource(R.string.ambience_auto_start),
                checked = state.autoStart,
                onCheckedChange = { AmbienceController.setAutoStart(it) },
                modifier = Modifier.padding(top = 4.dp),
            )

            SectionTitle(
                text = stringResource(R.string.ambience_scenes),
                trailing = stringResource(
                    R.string.ambience_selected,
                    state.trackCount,
                    AmbienceCatalog.MAX_TRACKS,
                ),
            )
            AmbienceCatalog.grouped.forEach { (group, scenes) ->
                AppText(
                    text = stringResource(group.titleRes),
                    style = LegadoTheme.typography.labelMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                )
                SceneFlow(
                    scenes = scenes,
                    selectedIds = state.tracks.map { it.sceneId }.toSet(),
                    onToggle = { id ->
                        if (!AmbienceController.toggleScene(id)) {
                            context.toastOnUi(
                                context.getString(
                                    R.string.ambience_max_tracks,
                                    AmbienceCatalog.MAX_TRACKS,
                                ),
                            )
                        }
                    },
                )
            }
        }
    }

    AppAlertDialog(
        show = showSaveDialog,
        onDismissRequest = { showSaveDialog = false },
        title = stringResource(R.string.ambience_save_combo),
        content = {
            AppTextField(
                value = saveName,
                onValueChange = { saveName = it },
                label = stringResource(R.string.ambience_combo_name),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmText = stringResource(R.string.ok),
        confirmEnabled = saveName.trim().isNotEmpty(),
        onConfirm = {
            val saved = AmbienceController.saveCurrent(saveName)
            showSaveDialog = false
            if (saved == null) {
                context.toastOnUi(R.string.ambience_combo_name_invalid)
            } else {
                context.toastOnUi(context.getString(R.string.ambience_combo_saved, saved.name))
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { showSaveDialog = false },
    )

    val managing = managingPreset
    AppAlertDialog(
        show = managing != null,
        onDismissRequest = { managingPreset = null },
        title = stringResource(R.string.ambience_rename),
        content = {
            Column {
                AppTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = stringResource(R.string.ambience_combo_name),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                MediumPlainButton(
                    onClick = {
                        deletingPreset = managing
                        managingPreset = null
                    },
                    text = stringResource(R.string.ambience_delete_combo),
                    contentDescription = stringResource(R.string.ambience_delete_combo),
                )
            }
        },
        confirmText = stringResource(R.string.ok),
        confirmEnabled = renameDraft.trim().isNotEmpty(),
        onConfirm = {
            val target = managing
            if (target != null && !AmbienceController.renamePreset(target.id, renameDraft)) {
                context.toastOnUi(R.string.ambience_combo_name_invalid)
            }
            managingPreset = null
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { managingPreset = null },
    )

    val deleting = deletingPreset
    AppAlertDialog(
        show = deleting != null,
        onDismissRequest = { deletingPreset = null },
        title = stringResource(R.string.ambience_delete_combo),
        text = deleting?.name?.let { stringResource(R.string.ambience_delete_combo_confirm, it) },
        confirmText = stringResource(R.string.ok),
        onConfirm = {
            deleting?.let { AmbienceController.deletePreset(it.id) }
            deletingPreset = null
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { deletingPreset = null },
    )
}

@Composable
private fun VolumeSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    val percent = "${(value * 100).toInt()}%"
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(
                text = label,
                modifier = Modifier.weight(1f),
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AppText(
                text = percent,
                style = LegadoTheme.typography.labelSmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
            MochiSlider(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            AppSlider(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                accessibilityLabel = label,
                accessibilityValue = percent,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String, trailing: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(
            text = text,
            modifier = Modifier.weight(1f),
            style = LegadoTheme.typography.titleSmall,
        )
        if (trailing != null) {
            AppText(
                text = trailing,
                style = LegadoTheme.typography.labelSmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetFlow(
    presets: List<AmbiencePreset>,
    activeId: String?,
    onApply: (AmbiencePreset) -> Unit,
    onManage: ((AmbiencePreset) -> Unit)?,
) {
    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        MochiChipGroup(
            modifier = Modifier.fillMaxWidth(),
            wrap = true,
            contentPadding = PaddingValues(0.dp),
            spacing = 8.dp,
        ) {
            presets.forEach { preset ->
                val label = if (preset.nameRes != 0) stringResource(preset.nameRes) else preset.name
                MochiChip(
                    label = label,
                    selected = activeId == preset.id,
                    onClick = { onApply(preset) },
                )
            }
        }
    } else {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presets.forEach { preset ->
                val label = if (preset.nameRes != 0) stringResource(preset.nameRes) else preset.name
                MediumTonalButton(
                    onClick = { onApply(preset) },
                    onLongClick = onManage?.let { manage -> { manage(preset) } },
                    selected = activeId == preset.id,
                    text = label,
                    contentDescription = label,
                )
            }
        }
    }
}

@Composable
private fun TimerSlider(minutes: Int, onSelect: (Int) -> Unit) {
    val step = 5
    val maxMinutes = 120
    Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp)) {
        if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
            MochiStepSlider(
                value = (minutes / step).coerceIn(0, maxMinutes / step),
                onValueChange = { onSelect((it * step).coerceIn(0, maxMinutes)) },
                count = maxMinutes / step + 1,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            val valueLabel = if (minutes <= 0) stringResource(R.string.ambience_timer_off)
            else stringResource(R.string.ambience_timer_minutes, minutes)
            AppSlider(
                value = minutes.toFloat(),
                onValueChange = { raw ->
                    val rounded = ((raw / step).toInt() * step).coerceIn(0, maxMinutes)
                    onSelect(rounded)
                },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 0f..maxMinutes.toFloat(),
                steps = maxMinutes / step - 1,
                accessibilityLabel = stringResource(R.string.ambience_timer),
                accessibilityValue = valueLabel,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SceneFlow(
    scenes: List<AmbienceCatalog.Scene>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
) {
    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        MochiChipGroup(
            modifier = Modifier.fillMaxWidth(),
            wrap = true,
            contentPadding = PaddingValues(0.dp),
            spacing = 8.dp,
        ) {
            scenes.forEach { scene ->
                val title = stringResource(scene.titleRes)
                val selected = scene.id in selectedIds
                MochiChip(
                    label = title,
                    selected = selected,
                    onClick = { onToggle(scene.id) },
                    leadingIcon = {
                        if (scene.group == AmbienceCatalog.Group.Rain) {
                            MochiIonicon(
                                name = "rainy",
                                style = MochiIconStyle.Filled,
                                tint = LocalContentColor.current,
                                size = 18.dp,
                            )
                        } else {
                            AppIcon(
                                imageVector = groupIcon(scene.group),
                                contentDescription = null,
                                tint = LocalContentColor.current,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )
            }
        }
        return
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        scenes.forEach { scene ->
            val title = stringResource(scene.titleRes)
            val selected = scene.id in selectedIds
            val isRain = scene.group == AmbienceCatalog.Group.Rain
            MediumTonalButton(
                onClick = { onToggle(scene.id) },
                selected = selected,
                icon = if (isRain) null else groupIcon(scene.group),
                leadingContent = if (isRain) {
                    { color ->
                        AppIcon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    null
                },
                text = title,
                contentDescription = stringResource(
                    if (selected) R.string.ambience_remove_scene else R.string.ambience_add_scene,
                    title,
                ),
            )
        }
    }
}

/** 分组图标：走 AppIcon，Mochi 引擎下会自动换成对应的 Ionicons filled 图标。 */
private fun groupIcon(group: AmbienceCatalog.Group): ImageVector = when (group) {
    AmbienceCatalog.Group.Rain -> Icons.Default.WaterDrop
    AmbienceCatalog.Group.Water -> Icons.Default.Waves
    AmbienceCatalog.Group.Nature -> Icons.Default.Forest
    AmbienceCatalog.Group.Indoor -> Icons.Default.LocalFireDepartment
    AmbienceCatalog.Group.Noise -> Icons.Default.GraphicEq
}

private fun formatRemaining(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val minutes = total / 60
    val seconds = total % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}