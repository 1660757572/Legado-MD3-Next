package io.legado.app.ui.book.knowledge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.legado.app.R
import io.legado.app.ui.ai.AiReasoningModeButton
import io.legado.app.ui.ai.AiTaskResultSheet
import io.legado.app.ui.ai.chat.ReasoningCard
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.checkBox.CheckboxItem
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppFloatingActionButton
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.progressIndicator.AppCircularProgressIndicator
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import io.legado.app.ui.widget.components.text.AnimatedTextLine
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookEventListScreen(
    state: EventListUiState,
    onIntent: (EventListIntent) -> Unit,
    effects: Flow<EventListEffect>,
    onBack: () -> Unit,
    onOpenDetail: (eventId: String?) -> Unit,
    onRefresh: () -> Unit,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(effects) {
        effects.collectLatest { effect ->
            when (effect) {
                is EventListEffect.OpenEventDetail -> onOpenDetail(effect.eventId)
                is EventListEffect.ShowToast -> context.toastOnUi(effect.message)
            }
        }
    }

    DisposableEffect(lifecycleOwner, onRefresh) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.event_list),
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBack)
                },
                actions = {
                    TopBarActionButton(
                        onClick = { onIntent(EventListIntent.OpenAiIdentify) },
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = stringResource(R.string.ai_identify_events),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            AppFloatingActionButton(
                onClick = { onIntent(EventListIntent.AddEvent) },
                icon = Icons.Default.Add,
                tooltipText = stringResource(R.string.add_event),
            )
        },
    ) { paddingValues ->
        if (state.isLoading && state.entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                AppCircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = adaptiveContentPadding(
                    top = paddingValues.calculateTopPadding(),
                    bottom = 120.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.entries.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedTextLine(
                                text = stringResource(R.string.event_empty_hint),
                                style = LegadoTheme.typography.bodyMedium,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(
                    items = state.entries,
                    key = { it.id },
                ) { entry ->
                    EventEntryCard(
                        entry = entry,
                        onClick = { onIntent(EventListIntent.OpenEvent(entry.id)) },
                    )
                }
            }
        }
    }
    EventIdentifySheet(state.aiSheet, state.isAiSheetVisible, onIntent)
}

@Composable
private fun EventIdentifySheet(
    sheet: EventIdentifySheet?,
    visible: Boolean,
    onIntent: (EventListIntent) -> Unit,
) {
    AiTaskResultSheet(
        show = visible && sheet != null,
        onDismissRequest = { onIntent(EventListIntent.DismissAiIdentify) },
        title = stringResource(R.string.ai_identify_events),
        startAction = if (sheet != null) {
            {
                if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                    MochiIconButton(
                        onClick = { onIntent(EventListIntent.RunAiIdentify) },
                        enabled = !sheet.loading,
                        style = MochiButtonStyle.Outlined,
                    ) {
                        AppIcon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.retry),
                        )
                    }
                } else {
                    MediumTonalButton(
                        onClick = { onIntent(EventListIntent.RunAiIdentify) },
                        icon = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.retry),
                        enabled = !sheet.loading,
                    )
                }
            }
        } else null,
        endAction = if (sheet != null) {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 事件已识别出来后不再需要切换思考模式：只保留运行前的入口。
                    if (sheet.candidates.isEmpty()) {
                        AiReasoningModeButton(
                            level = sheet.reasoningLevel,
                            enabled = !sheet.loading,
                            onLevelChange = {
                                onIntent(EventListIntent.SetAiIdentifyReasoningLevel(it))
                            },
                            models = sheet.availableModels,
                            onSelectModel = { modelId ->
                                onIntent(EventListIntent.SelectAiIdentifyModel(modelId))
                            },
                            fixedHalfScreen = true,
                        )
                    }
                    if (sheet.candidates.isNotEmpty()) {
                        if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                            MochiIconButton(
                                onClick = { onIntent(EventListIntent.SaveAiCandidates) },
                                enabled = !sheet.loading,
                                style = MochiButtonStyle.Filled,
                            ) {
                                AppIcon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = stringResource(R.string.ai_identify_events_save),
                                )
                            }
                        } else {
                            MediumTonalButton(
                                onClick = { onIntent(EventListIntent.SaveAiCandidates) },
                                contentDescription = stringResource(R.string.ai_identify_events_save),
                                icon = Icons.Default.Save,
                                enabled = !sheet.loading,
                            )
                        }
                    }
                }
            }
        } else null,
    ) {
        when {
            sheet == null -> Unit
            sheet.loading -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) { AppCircularProgressIndicator() }
                sheet.toolNames.forEach { toolName ->
                    TextCard(text = toolName)
                }
                ReasoningCard(
                    text = sheet.reasoning,
                    isStreaming = true,
                    messageCreatedAt = sheet.startedAt,
                )
            }

            sheet.error != null -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimatedTextLine(sheet.error, color = LegadoTheme.colorScheme.error)
            }

            sheet.candidates.isEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimatedTextLine(
                    stringResource(R.string.ai_identify_events_hint),
                    color = LegadoTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sheet.candidates.forEach { candidate ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        CheckboxItem(
                            title = candidate.title,
                            checked = candidate.selected,
                            onCheckedChange = {
                                onIntent(EventListIntent.ToggleAiCandidate(candidate.id))
                            },
                        )
                        if (candidate.summary.isNotBlank()) {
                            AnimatedTextLine(
                                text = candidate.summary,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventEntryCard(
    entry: EventListItemUi,
    onClick: () -> Unit,
) {
    BookEventRecordCard(
        chapterTitle = entry.chapterTitle,
        characterName = entry.characterName,
        eventTimeText = entry.eventTimeText,
        content = entry.content,
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    )
}
