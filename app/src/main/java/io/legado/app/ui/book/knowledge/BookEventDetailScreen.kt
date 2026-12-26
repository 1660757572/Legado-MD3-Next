package io.legado.app.ui.book.knowledge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.checkBox.CheckboxItem
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout
import io.legado.app.ui.widget.components.progressIndicator.AppCircularProgressIndicator
import io.legado.app.ui.widget.components.text.AnimatedTextLine
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookEventDetailScreen(
    state: EventDetailUiState,
    onIntent: (EventDetailIntent) -> Unit,
    effects: Flow<EventDetailEffect>,
    onBack: () -> Unit,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val context = LocalContext.current

    LaunchedEffect(effects) {
        effects.collectLatest { effect ->
            when (effect) {
                is EventDetailEffect.ShowToast -> context.toastOnUi(effect.message)
            }
        }
    }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.event_detail),
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBack)
                },
                actions = {
                    TopBarActionButton(
                        onClick = { onIntent(EventDetailIntent.Save) },
                        imageVector = Icons.Default.Save,
                        contentDescription = stringResource(R.string.save),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                AppCircularProgressIndicator()
            }
        } else {
            EventDetailContent(
                state = state,
                onIntent = onIntent,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(paddingValues)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    // 手势小白条沉浸：insets 放进滚动内容内部，正文可滚到小白条下面。
                    .padding(paddingValues)
                    .padding(bottom = 24.dp),
            )
        }
    }
}

@Composable
private fun EventDetailContent(
    state: EventDetailUiState,
    onIntent: (EventDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCharacterPicker by remember { mutableStateOf(false) }
    var showChapterPicker by remember { mutableStateOf(false) }
    val selectedNames = state.selectedCharacterIds
        .mapNotNull { id -> state.characterOptions.firstOrNull { it.id == id }?.name }
        .distinct()
    val characterDisplay = selectedNames.joinToString("、").ifBlank { state.characterName }

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.characterOptions.isNotEmpty()) {
            KnowledgeSelectFieldCard(
                label = stringResource(R.string.event_character_name),
                value = characterDisplay,
                onClick = { showCharacterPicker = true },
            )
        } else {
            KnowledgeEditFieldCard(
                label = stringResource(R.string.event_character_name),
                value = state.characterName,
                onValueChange = { onIntent(EventDetailIntent.SetCharacterName(it)) },
                forceMochiInput = true,
            )
        }
        if (state.chapterOptions.isNotEmpty()) {
            KnowledgeSelectFieldCard(
                label = stringResource(R.string.event_chapter_title),
                value = state.chapterTitle,
                onClick = { showChapterPicker = true },
            )
        } else {
            KnowledgeEditFieldCard(
                label = stringResource(R.string.event_chapter_title),
                value = state.chapterTitle,
                onValueChange = { onIntent(EventDetailIntent.SetChapterTitle(it)) },
                forceMochiInput = true,
            )
        }
        KnowledgeEditFieldCard(
            label = stringResource(R.string.event_time_text),
            value = state.eventTimeText,
            onValueChange = { onIntent(EventDetailIntent.SetEventTimeText(it)) },
            forceMochiInput = true,
        )
        KnowledgeEditFieldCard(
            label = stringResource(R.string.event_content),
            value = state.content,
            onValueChange = { onIntent(EventDetailIntent.SetContent(it)) },
            multiline = true,
            forceMochiInput = true,
        )
        if (state.characterOptions.isEmpty()) {
            AnimatedTextLine(
                text = stringResource(R.string.event_character_pool_empty),
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.chapterOptions.isEmpty()) {
            AnimatedTextLine(
                text = stringResource(R.string.event_chapter_empty),
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showCharacterPicker) {
        EventCharacterMultiPickerSheet(
            show = showCharacterPicker,
            options = state.characterOptions,
            selectedIds = state.selectedCharacterIds,
            onConfirm = {
                onIntent(EventDetailIntent.SetSelectedCharacters(it))
                showCharacterPicker = false
            },
            onDismiss = { showCharacterPicker = false },
        )
    }
    if (showChapterPicker) {
        EventChapterPickerSheet(
            show = showChapterPicker,
            options = state.chapterOptions,
            selectedIndex = state.chapterIndex,
            onConfirm = { option ->
                onIntent(EventDetailIntent.SetChapter(option.index, option.title))
                showChapterPicker = false
            },
            onDismiss = { showChapterPicker = false },
        )
    }
}

@Composable
private fun EventPickerHeaderButton(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    filled: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        MochiIconButton(
            onClick = onClick,
            enabled = enabled,
            style = if (filled) MochiButtonStyle.Filled else MochiButtonStyle.Outlined,
        ) {
            AppIcon(
                imageVector = imageVector,
                contentDescription = contentDescription,
            )
        }
    } else {
        MediumTonalButton(
            onClick = onClick,
            icon = imageVector,
            contentDescription = contentDescription,
            enabled = enabled,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventCharacterMultiPickerSheet(
    show: Boolean,
    options: List<EventCharacterOption>,
    selectedIds: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var pending by remember(show) { mutableStateOf(selectedIds.toSet()) }
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.event_select_characters),
        // MochiSheet 已给导航栏留出底部安全区，业务侧再叠一层会形成白块挡住列表尾部。
        contentWindowInsets = {
            if (isMochi) WindowInsets(0) else BottomSheetDefaults.modalWindowInsets
        },
        mochiLayout = MochiSheetLayout.Compact,
        startAction = {
            EventPickerHeaderButton(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.cancel),
                filled = false,
                onClick = onDismiss,
            )
        },
        endAction = {
            EventPickerHeaderButton(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.apply),
                filled = true,
                onClick = { onConfirm(pending.toList()) },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            options.forEach { option ->
                val checked = option.id in pending
                CheckboxItem(
                    title = option.name,
                    checked = checked,
                    onCheckedChange = {
                        pending = if (checked) pending - option.id else pending + option.id
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventChapterPickerSheet(
    show: Boolean,
    options: List<EventChapterOption>,
    selectedIndex: Int?,
    onConfirm: (EventChapterOption) -> Unit,
    onDismiss: () -> Unit,
) {
    var pending by remember(show) { mutableStateOf(options.firstOrNull { it.index == selectedIndex }) }
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.event_select_chapter),
        contentWindowInsets = {
            if (isMochi) WindowInsets(0) else BottomSheetDefaults.modalWindowInsets
        },
        mochiLayout = MochiSheetLayout.Compact,
        startAction = {
            EventPickerHeaderButton(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.cancel),
                filled = false,
                onClick = onDismiss,
            )
        },
        endAction = {
            EventPickerHeaderButton(
                imageVector = Icons.Default.Check,
                contentDescription = stringResource(R.string.apply),
                filled = true,
                enabled = pending != null,
                onClick = { pending?.let(onConfirm) },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        ) {
            options.forEach { option ->
                CheckboxItem(
                    title = option.title,
                    checked = pending?.index == option.index,
                    onCheckedChange = { pending = option },
                )
            }
        }
    }
}