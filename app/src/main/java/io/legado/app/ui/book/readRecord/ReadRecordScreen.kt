package io.legado.app.ui.book.readRecord

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import io.legado.app.ui.widget.components.MochiSnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.data.entities.readRecord.ReadRecord
import io.legado.app.data.entities.readRecord.ReadRecordDetail
import io.legado.app.data.entities.readRecord.ReadRecordSession
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.MochiGlow
import io.legado.app.ui.theme.adaptiveContentPaddingOnlyVertical
import io.legado.app.ui.theme.adaptiveHorizontalPadding
import io.legado.app.ui.theme.fadingEdge
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import coil3.ImageLoader
import io.legado.app.ui.theme.rememberImageSeedColor
import io.legado.app.ui.theme.forGlowTint
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.checkBox.CheckboxItem
import io.legado.app.ui.widget.components.heatmap.HeatmapCalendarEndAction
import io.legado.app.ui.widget.components.heatmap.HeatmapCalendarStartAction
import io.legado.app.ui.widget.components.heatmap.HeatmapConfig
import io.legado.app.ui.widget.components.heatmap.HeatmapLegend
import io.legado.app.ui.widget.components.heatmap.HeatmapMode
import io.legado.app.ui.widget.components.heatmap.HeatmapWeekColumn
import io.legado.app.ui.widget.components.heatmap.NoEarlierDataIndicator
import io.legado.app.ui.widget.components.heatmap.WeekdayLabelsColumn
import io.legado.app.ui.widget.components.heatmap.heatmapCalendarTitle
import io.legado.app.ui.widget.components.heatmap.rememberDateRange
import io.legado.app.ui.widget.components.heatmap.rememberDaysInRange
import io.legado.app.ui.widget.components.heatmap.rememberHeatmapScale
import io.legado.app.ui.widget.components.heatmap.rememberWeeks
import io.legado.app.ui.widget.components.image.cover.CoilBookCover
import io.legado.app.ui.widget.components.lazylist.FastScrollLazyColumn
import io.legado.app.ui.widget.components.list.TopFloatingStickyItem
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.privacy.PrivateLockedCover
import io.legado.app.ui.widget.components.privacy.PrivateRecordKey
import io.legado.app.ui.widget.components.privacy.rememberPrivateLockedRecords
import io.legado.app.ui.widget.components.settingItem.CompactClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactSwitchSettingItem
import io.legado.app.ui.widget.components.swipe.SwipeAction
import io.legado.app.ui.widget.components.swipe.SwipeActionContainer
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.theme.isMiuixHyperOs4Enabled
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.ui.widget.components.topbar.TopBarTitleAlignment
import io.legado.app.utils.StringUtils.formatFriendlyDate
import io.legado.app.utils.formatReadDuration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class TimelineItem(
    val session: ReadRecordSession,
    val showHeader: Boolean
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReadRecordRouteScreen(
    viewModel: ReadRecordViewModel = koinViewModel(),
    onBackClick: () -> Unit,
    onBookClick: (String, String) -> Unit,
    onSummaryClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReadRecordScreen(
        state = state,
        onIntent = viewModel::onIntent,
        loadBookCover = viewModel::getBookCover,
        loadChapterTitle = viewModel::getChapterTitle,
        loadMergeCandidates = viewModel::getMergeCandidates,
        onBackClick = onBackClick,
        onBookClick = onBookClick,
        onSummaryClick = onSummaryClick,
        onScanRepair = { viewModel.onIntent(ReadRecordIntent.ScanRepair) },
        onRepairDatabase = { viewModel.onIntent(ReadRecordIntent.RepairDatabase) },
        effects = viewModel.effects,
        onSetSkipDeleteConfirm = { enabled ->
            viewModel.onIntent(ReadRecordIntent.SetSkipDeleteConfirm(enabled))
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReadRecordScreen(
    state: ReadRecordUiState,
    onIntent: (ReadRecordIntent) -> Unit,
    loadBookCover: suspend (String, String) -> String?,
    loadChapterTitle: suspend (String, String, Long) -> String?,
    loadMergeCandidates: suspend (ReadRecord) -> List<ReadRecord>,
    onBackClick: () -> Unit,
    onBookClick: (String, String) -> Unit,
    onSummaryClick: () -> Unit,
    effects: Flow<ReadRecordEffect> = emptyFlow(),
    onScanRepair: () -> Unit = {},
    onRepairDatabase: () -> Unit = {},
    onSetSkipDeleteConfirm: (Boolean) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val noMergeCandidatesMessage = stringResource(R.string.no_merge_candidates)

    val displayMode = state.displayMode
    val readRecordEnabled = state.readRecordEnabled
    var showSearch by remember { mutableStateOf(false) }
    val alwaysShowSearch = isMiuixHyperOs4Enabled()
    var showCalendar by remember { mutableStateOf(false) }
    var showActionsSheet by remember { mutableStateOf(false) }
    var heatmapMode by remember { mutableStateOf(HeatmapMode.COUNT) }
    var selectedItemKeys by remember { mutableStateOf(emptySet<String>()) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val listState = rememberLazyListState()
    // 横屏双列改真瀑布流：各行日期卡高度不同，固定两两一行会在短卡下方留下大片空白。
    val gridState = rememberLazyStaggeredGridState()
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val inSelectionMode = selectedItemKeys.isNotEmpty()

    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is ReadRecordEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(context.getString(effect.messageRes))
                }
            }
        }
    }

    var skipDeleteConfirmForPage by remember { mutableStateOf(false) }
    var pendingDeleteAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingDeleteCount by remember { mutableStateOf(1) }
    var mergeDialogData by remember { mutableStateOf<Pair<ReadRecord, List<ReadRecord>>?>(null) }
    val onConfirmDelete: (Int, () -> Unit) -> Unit = { count, action ->
        if (skipDeleteConfirmForPage || state.skipDeleteConfirm) {
            action()
        } else {
            pendingDeleteCount = count
            pendingDeleteAction = action
        }
    }
    val stickyDate by remember(displayMode, listState, gridState, isLandscape) {
        derivedStateOf {
            if (displayMode == DisplayMode.LATEST) return@derivedStateOf null
            val visibleKeys = if (isLandscape) {
                gridState.layoutInfo.visibleItemsInfo.map { it.key.toString() }
            } else {
                listState.layoutInfo.visibleItemsInfo.map { it.key.toString() }
            }
            val stickyKey = visibleKeys.firstOrNull { key ->
                key.startsWith("header_") ||
                    key.startsWith("timeline_header_") ||
                    key.startsWith("agg_item_") ||
                    key.startsWith("timeline_item_")
            } ?: return@derivedStateOf null

            when {
                stickyKey.startsWith("header_") -> stickyKey.removePrefix("header_")
                stickyKey.startsWith("timeline_header_") -> stickyKey.removePrefix("timeline_header_")
                stickyKey.startsWith("agg_item_") -> stickyKey.removePrefix("agg_item_").substringBefore("|")
                stickyKey.startsWith("timeline_item_") -> stickyKey.removePrefix("timeline_item_").substringBefore("|")
                else -> null
            }
        }
    }
    val floatingDate by remember(stickyDate, listState, gridState, displayMode, isLandscape) {
        derivedStateOf {
            if (displayMode == DisplayMode.LATEST) return@derivedStateOf null
            if (stickyDate == null) return@derivedStateOf null
            val firstIndex = if (isLandscape) {
                gridState.firstVisibleItemIndex
            } else {
                listState.firstVisibleItemIndex
            }
            val firstOffset = if (isLandscape) {
                gridState.firstVisibleItemScrollOffset
            } else {
                listState.firstVisibleItemScrollOffset
            }
            val shouldStick = firstIndex > 1 || firstOffset > 24
            if (shouldStick) stickyDate else null
        }
    }

    LaunchedEffect(state.searchKey) {
        if (state.searchKey.isNullOrBlank()) {
            listState.animateScrollToItem(0)
        }
    }

    BackHandler(enabled = inSelectionMode) {
        selectedItemKeys = emptySet()
    }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { MochiSnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                GlassMediumFlexibleTopAppBar(
                    title = if (inSelectionMode) {
                        stringResource(R.string.selected_count, selectedItemKeys.size)
                    } else {
                        stringResource(R.string.read_record)
                    },
                    subtitle = run {
                        if (inSelectionMode) return@run stringResource(R.string.long_press_select_mode)
                        val subTitle = when (displayMode) {
                            DisplayMode.AGGREGATE -> stringResource(R.string.read_record_view_aggregate)
                            DisplayMode.TIMELINE -> stringResource(R.string.read_record_view_timeline)
                            DisplayMode.LATEST -> stringResource(R.string.read_record_view_latest)
                        }
                        subTitle
                    },
                    // 右侧动作多，居中折叠标题会被两侧预留挤没；折叠后固定贴在返回键右侧。
                    titleAlignment = TopBarTitleAlignment.Start,
                    navigationIcon = {
                        TopBarNavigationButton(
                            onClick = {
                                if (inSelectionMode) {
                                    selectedItemKeys = emptySet()
                                } else {
                                    onBackClick()
                                }
                            }
                        )
                        // 折叠标题贴在返回键右侧时留出呼吸间距，避免视觉上紧贴图标。
                        Spacer(modifier = Modifier.width(8.dp))
                    },
                    actions = {
                        if (inSelectionMode) {
                            TopBarActionButton(
                                onClick = {
                                    val action = {
                                        deleteSelectedReadRecords(
                                            state = state,
                                            selectedItemKeys = selectedItemKeys,
                                            onIntent = onIntent
                                        )
                                        selectedItemKeys = emptySet()
                                    }
                                    onConfirmDelete(selectedItemKeys.size, action)
                                },
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.delete_selected)
                            )
                        } else {
                            val (icon, description) = when (displayMode) {
                                DisplayMode.AGGREGATE -> Icons.Default.Timeline to
                                        stringResource(R.string.a11y_switch_to_timeline_view)

                                DisplayMode.TIMELINE -> Icons.Default.Schedule to
                                        stringResource(R.string.a11y_switch_to_latest_view)

                                DisplayMode.LATEST -> Icons.AutoMirrored.Filled.List to
                                        stringResource(R.string.a11y_switch_to_aggregate_view)
                            }
                            TopBarActionButton(
                                onClick = {
                                    val newMode = when (displayMode) {
                                        DisplayMode.AGGREGATE -> DisplayMode.TIMELINE
                                        DisplayMode.TIMELINE -> DisplayMode.LATEST
                                        DisplayMode.LATEST -> DisplayMode.AGGREGATE
                                    }
                                    onIntent(ReadRecordIntent.SetDisplayMode(newMode))
                                    selectedItemKeys = emptySet()
                                },
                                imageVector = icon,
                                contentDescription = description
                            )
                            if (!alwaysShowSearch) {
                                TopBarActionButton(
                                    onClick = { showSearch = !showSearch },
                                    imageVector = Icons.Default.Search,
                                    contentDescription = stringResource(R.string.search),
                                )
                            }
                            TopBarActionButton(
                                onClick = { showActionsSheet = true },
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.more_actions)
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )

                AnimatedVisibility(
                    modifier = Modifier.adaptiveHorizontalPadding(),
                    visible = alwaysShowSearch || showSearch
                ) {
                    SearchBar(
                        query = state.searchKey ?: "",
                        onQueryChange = { onIntent(ReadRecordIntent.Search(it)) },
                        autoFocus = !alwaysShowSearch,
                    )
                }
            }
        }
    ) { padding ->
        val contentState = when {
            state.isLoading -> "LOADING"
            (displayMode == DisplayMode.AGGREGATE && state.groupedRecords.isEmpty()) ||
                (displayMode == DisplayMode.TIMELINE && state.timelineRecords.isEmpty()) ||
                (displayMode == DisplayMode.LATEST && state.latestRecords.isEmpty()) -> "EMPTY"
            else -> "CONTENT"
        }
        AnimatedContent(
            targetState = contentState,
            label = "MainContentAnimation"
        ) { targetState ->
            when (targetState) {
                "LOADING" -> {
                    EmptyMessage(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = padding.calculateTopPadding(),
                                bottom = padding.calculateBottomPadding()
                            ),
                        message = stringResource(R.string.loading),
                        isLoading = true
                    )
                }

                "EMPTY" -> {
                    EmptyMessage(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = padding.calculateTopPadding(),
                                bottom = padding.calculateBottomPadding()
                            ),
                        message = stringResource(R.string.no_read_record)
                    )
                }

                "CONTENT" -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (isLandscape) {
                            // 横屏真正的两列瀑布流：日期卡按实测高度落到当前较短的一列，
                            // 不再两两配行，短卡下方不会空出半个屏。
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(2),
                                state = gridState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalItemSpacing = 0.dp,
                                contentPadding = adaptiveContentPaddingOnlyVertical(
                                    top = padding.calculateTopPadding(),
                                    bottom = padding.calculateBottomPadding() + 16.dp
                                )
                            ) {
                                item(
                                    key = "summary_card",
                                    span = StaggeredGridItemSpan.FullLine,
                                ) {
                                    SummarySection(
                                        state = state,
                                        loadBookCover = loadBookCover,
                                        onSummaryClick = onSummaryClick,
                                        applyHorizontalPadding = false,
                                    )
                                }
                                renderStaggeredGridByMode(
                                    displayMode = displayMode,
                                    state = state,
                                    onIntent = onIntent,
                                    loadBookCover = loadBookCover,
                                    loadChapterTitle = loadChapterTitle,
                                    onBookClick = onBookClick,
                                    onConfirmDelete = onConfirmDelete,
                                    selectedItemKeys = selectedItemKeys,
                                    inSelectionMode = inSelectionMode,
                                    onToggleSelection = { key ->
                                        selectedItemKeys = if (selectedItemKeys.contains(key)) {
                                            selectedItemKeys - key
                                        } else {
                                            selectedItemKeys + key
                                        }
                                    },
                                    onEnterSelection = { key ->
                                        selectedItemKeys = selectedItemKeys + key
                                    },
                                    onMergeClick = { record ->
                                        scope.launch {
                                            val candidates = loadMergeCandidates(record)
                                            if (candidates.isEmpty()) {
                                                snackbarHostState.showSnackbar(
                                                    noMergeCandidatesMessage
                                                )
                                            } else {
                                                mergeDialogData = record to candidates
                                            }
                                        }
                                    },
                                )
                            }
                        } else {
                        FastScrollLazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = adaptiveContentPaddingOnlyVertical(
                                top = padding.calculateTopPadding(),
                                bottom = padding.calculateBottomPadding() + 16.dp
                            )
                        ) {
                            item(key = "summary_card") {
                                SummarySection(state, loadBookCover, onSummaryClick)
                            }
                            renderListByMode(
                                displayMode = displayMode,
                                state = state,
                                onIntent = onIntent,
                                loadBookCover = loadBookCover,
                                loadChapterTitle = loadChapterTitle,
                                onBookClick = onBookClick,
                                onConfirmDelete = onConfirmDelete,
                                selectedItemKeys = selectedItemKeys,
                                inSelectionMode = inSelectionMode,
                                onToggleSelection = { key ->
                                    selectedItemKeys = if (selectedItemKeys.contains(key)) {
                                        selectedItemKeys - key
                                    } else {
                                        selectedItemKeys + key
                                    }
                                },
                                onEnterSelection = { key ->
                                    selectedItemKeys = selectedItemKeys + key
                                },
                                onMergeClick = { record ->
                                    scope.launch {
                                        val candidates = loadMergeCandidates(record)
                                        if (candidates.isEmpty()) {
                                            snackbarHostState.showSnackbar(
                                                noMergeCandidatesMessage
                                            )
                                        } else {
                                            mergeDialogData = record to candidates
                                        }
                                    }
                                },
                                twoColumns = false,
                            )
                        }
                        }

                        TopFloatingStickyItem(
                            item = floatingDate,
                            modifier = Modifier.padding(
                                top = padding.calculateTopPadding() + 4.dp,
                                start = 8.dp
                            )
                        ) { date ->
                            val text = buildString {
                                append(formatFriendlyDate(date))
                                if (displayMode == DisplayMode.AGGREGATE) {
                                    val dailyTotal = state.groupedRecords[date]?.sumOf { it.readTime } ?: 0L
                                    append(" · ")
                                    append(formatDuring(dailyTotal))
                                }
                            }
                            TextCard(
                                text = text,
                                textStyle = LegadoTheme.typography.labelLarge,
                                backgroundColor = LegadoTheme.colorScheme.cardContainer,
                                contentColor = LegadoTheme.colorScheme.onCardContainer,
                                cornerRadius = 8.dp,
                                horizontalPadding = 8.dp,
                                verticalPadding = 8.dp
                            )
                        }
                    }
                }
            }
        }
    }

    ReadRecordActionsSheet(
        show = showActionsSheet,
        showCalendar = showCalendar,
        readRecordEnabled = readRecordEnabled,
        skipDeleteConfirm = state.skipDeleteConfirm,
        onDismissRequest = { showActionsSheet = false },
        onToggleCalendar = {
            showCalendar = !showCalendar
            showActionsSheet = false
        },
        onReadRecordEnabledChange = { checked ->
            onIntent(ReadRecordIntent.SetEnabled(checked))
        },
        onClearReadRecords = {
            showActionsSheet = false
            onConfirmDelete(-1) {
                onIntent(ReadRecordIntent.ClearRecords)
                selectedItemKeys = emptySet()
            }
        },
        onScanRepair = { showActionsSheet = false; onScanRepair() },
        onRepairDatabase = { showActionsSheet = false; onRepairDatabase() },
        onResetDeleteConfirm = {
            showActionsSheet = false
            skipDeleteConfirmForPage = false
            onIntent(ReadRecordIntent.RestoreDeleteConfirmation)
        }
    )

    state.repairReport?.let { report ->
        AppAlertDialog(
            show = true,
            onDismissRequest = { onIntent(ReadRecordIntent.DismissRepairReport) },
            title = stringResource(R.string.read_record_repair_title),
            text = stringResource(
                R.string.read_record_repair_message,
                report.mergedCount,
                report.exceptionCount,
                report.duplicateSessionCount,
            ),
            confirmText = stringResource(R.string.ok),
            onConfirm = { onIntent(ReadRecordIntent.DismissRepairReport) },
        )
    }

    var skipDeleteConfirmTemp by remember(pendingDeleteAction != null) { mutableStateOf(false) }
    var skipDeleteConfirmLongTermTemp by remember(pendingDeleteAction != null) { mutableStateOf(false) }

    AppAlertDialog(
        data = pendingDeleteAction,
        onDismissRequest = {
            pendingDeleteAction = null
        },
        title = stringResource(R.string.confirm_delete_read_record),
        content = { _ ->
            Column {
                AppText(
                    if (pendingDeleteCount == -1) {
                        stringResource(R.string.clear_read_records_message)
                    } else if (pendingDeleteCount == 0) {
                        stringResource(R.string.delete_reading_period_message)
                    } else if (pendingDeleteCount > 1) {
                        stringResource(R.string.delete_selected_read_records_message, pendingDeleteCount)
                    } else {
                        stringResource(R.string.delete_read_record_message)
                    }
                )
                if (pendingDeleteCount != -1) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CheckboxItem(
                        title = stringResource(R.string.do_not_remind_again_this_page),
                        checked = skipDeleteConfirmTemp,
                        onCheckedChange = { checked ->
                            skipDeleteConfirmTemp = checked
                            if (checked) skipDeleteConfirmLongTermTemp = false
                        },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CheckboxItem(
                        title = stringResource(R.string.do_not_remind_again_long_term),
                        checked = skipDeleteConfirmLongTermTemp,
                        onCheckedChange = { checked ->
                            skipDeleteConfirmLongTermTemp = checked
                            if (checked) skipDeleteConfirmTemp = false
                        },
                    )
                }
            }
        },
        confirmText = stringResource(R.string.delete),
        onConfirm = { action ->
            action.invoke()
            pendingDeleteAction = null
            if (pendingDeleteCount != -1) {
                skipDeleteConfirmForPage = skipDeleteConfirmTemp || skipDeleteConfirmLongTermTemp
                if (skipDeleteConfirmLongTermTemp) {
                    onSetSkipDeleteConfirm(true)
                }
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = {
            pendingDeleteAction = null
        }
    )

    AppModalBottomSheet(
        show = showCalendar,
        onDismissRequest = { showCalendar = false },
        title = heatmapCalendarTitle(),
        startAction = {
            HeatmapCalendarStartAction(
                currentMode = heatmapMode,
                onModeChanged = { heatmapMode = it }
            )
        },
        endAction = {
            HeatmapCalendarEndAction(
                onClearDate = {
                    onIntent(ReadRecordIntent.SelectDate(null))
                    showCalendar = false
                }
            )
        }
    ) {
        HeatmapCalendarSection(
            dailyReadCounts = state.dailyReadCounts,
            dailyReadTimes = state.dailyReadTimes,
            currentMode = heatmapMode,
            selectedDate = state.selectedDate,
            onDateSelected = { date ->
                onIntent(ReadRecordIntent.SelectDate(date))
                showCalendar = false
            }
        )
    }

    var selectedMergeKeys by remember(mergeDialogData != null) {
        mutableStateOf(
            mergeDialogData?.let { (targetRecord, candidates) ->
                candidates
                    .filter { it.bookName == targetRecord.bookName }
                    .map { it.mergeKey() }
                    .toSet()
            } ?: emptySet()
        )
    }
    var mergeCandidateQuery by rememberSaveable(mergeDialogData != null) { mutableStateOf("") }

    AppAlertDialog(
        data = mergeDialogData,
        onDismissRequest = { mergeDialogData = null },
        title = stringResource(R.string.merge_read_records),
        content = { (targetRecord, candidates) ->
            val unknownAuthor = stringResource(R.string.unknown_author)
            Column {
                AppText(
                    stringResource(
                        R.string.merge_read_records_message,
                        targetRecord.bookName,
                        targetRecord.bookAuthor.ifBlank { unknownAuthor }
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))

                SearchBar(
                    query = mergeCandidateQuery,
                    onQueryChange = { mergeCandidateQuery = it },
                    autoFocus = false,
                    placeholder = stringResource(R.string.search_placeholder),
                )
                Spacer(modifier = Modifier.height(8.dp))

                FastScrollLazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val filteredCandidates = candidates.filter { candidate ->
                        mergeCandidateQuery.isBlank() ||
                            candidate.bookName.contains(mergeCandidateQuery, ignoreCase = true) ||
                            candidate.bookAuthor.contains(mergeCandidateQuery, ignoreCase = true)
                    }
                    items(filteredCandidates, key = { it.mergeKey() }) { candidate ->
                        val author = candidate.bookAuthor.ifBlank { unknownAuthor }
                        val candidateKey = candidate.mergeKey()
                        val isChecked = selectedMergeKeys.contains(candidateKey)

                        CheckboxItem(
                            title = candidate.bookName,
                            description = "$author · ${formatDuring(candidate.readTime)}",
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                selectedMergeKeys = if (checked) {
                                    selectedMergeKeys + candidateKey
                                } else {
                                    selectedMergeKeys - candidateKey
                                }
                            },
                        )
                    }
                }
            }
        },
        confirmText = stringResource(R.string.merge),
        onConfirm = { (targetRecord, candidates) ->
            onIntent(
                ReadRecordIntent.MergeRecords(
                    targetRecord,
                    candidates.filter { selectedMergeKeys.contains(it.mergeKey()) },
                )
            )
            mergeDialogData = null
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { mergeDialogData = null }
    )
}

@Composable
private fun ReadRecordActionsSheet(
    show: Boolean,
    showCalendar: Boolean,
    readRecordEnabled: Boolean,
    skipDeleteConfirm: Boolean,
    onDismissRequest: () -> Unit,
    onToggleCalendar: () -> Unit,
    onReadRecordEnabledChange: (Boolean) -> Unit,
    onClearReadRecords: () -> Unit,
    onScanRepair: () -> Unit,
    onRepairDatabase: () -> Unit,
    onResetDeleteConfirm: () -> Unit,
) {
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.read_record_options)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactClickableSettingItem(
                title = stringResource(
                    if (showCalendar) R.string.hide_read_calendar else R.string.show_read_calendar
                ),
                imageVector = Icons.Default.CalendarMonth,
                cornerRadius = 20.dp,
                onClick = onToggleCalendar
            )
            CompactSwitchSettingItem(
                title = stringResource(R.string.enable_read_record),
                checked = readRecordEnabled,
                description = stringResource(R.string.enable_read_record_summary),
                imageVector = Icons.Default.Schedule,
                cornerRadius = 20.dp,
                onCheckedChange = onReadRecordEnabledChange
            )
            CompactClickableSettingItem(
                title = stringResource(R.string.read_record_scan_issues),
                description = stringResource(R.string.read_record_scan_issues_summary),
                imageVector = Icons.Default.Search,
                cornerRadius = 20.dp,
                onClick = onScanRepair
            )
            CompactClickableSettingItem(
                title = stringResource(R.string.read_record_repair),
                description = stringResource(R.string.read_record_repair_summary),
                imageVector = Icons.Default.Merge,
                cornerRadius = 20.dp,
                onClick = onRepairDatabase
            )
            if (skipDeleteConfirm) {
                CompactClickableSettingItem(
                    title = stringResource(R.string.restore_delete_confirmation),
                    description = stringResource(R.string.restore_delete_confirmation_summary),
                    imageVector = Icons.Default.Delete,
                    cornerRadius = 20.dp,
                    onClick = onResetDeleteConfirm,
                )
            }
            CompactClickableSettingItem(
                title = stringResource(R.string.clear_read_records),
                description = stringResource(R.string.clear_read_records_summary),
                imageVector = Icons.Default.Delete,
                cornerRadius = 20.dp,
                onClick = onClearReadRecords
            )
        }
    }
}

private fun ReadRecord.mergeKey(): String {
    return "$deviceId|$bookName|$bookAuthor"
}

private fun ReadRecordDetail.selectionKey(): String {
    return "detail|$deviceId|$bookName|$bookAuthor|$date"
}

private fun ReadRecordSession.selectionKey(): String {
    return "session|$id"
}

private fun ReadRecord.selectionKey(): String {
    return "record|$deviceId|$bookName|$bookAuthor"
}

private fun deleteSelectedReadRecords(
    state: ReadRecordUiState,
    selectedItemKeys: Set<String>,
    onIntent: (ReadRecordIntent) -> Unit,
) {
    state.groupedRecords.values.flatten()
        .filter { selectedItemKeys.contains(it.selectionKey()) }
        .forEach { onIntent(ReadRecordIntent.DeleteDetail(it)) }
    state.timelineRecords.values.flatten()
        .filter { selectedItemKeys.contains(it.selectionKey()) }
        .forEach { onIntent(ReadRecordIntent.DeleteSession(it)) }
    state.latestRecords
        .filter { selectedItemKeys.contains(it.selectionKey()) }
        .forEach { onIntent(ReadRecordIntent.DeleteRecord(it)) }
}

@Composable
private fun Modifier.selectionBackground(isSelected: Boolean): Modifier {
    return if (isSelected) {
        background(LegadoTheme.colorScheme.primary.copy(alpha = 0.12f))
    } else {
        this
    }
}

@Composable
private fun SelectionCheckmark(
    inSelectionMode: Boolean,
    isSelected: Boolean
) {
    AnimatedVisibility(visible = inSelectionMode) {
        AppText(
            text = if (isSelected) "✓" else "",
            modifier = Modifier.width(24.dp),
            color = LegadoTheme.colorScheme.primary,
            style = LegadoTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SummarySection(
    state: ReadRecordUiState,
    loadBookCover: suspend (String, String) -> String?,
    onSummaryClick: () -> Unit,
    applyHorizontalPadding: Boolean = true,
) {
    val selectedDate = state.selectedDate

    if (selectedDate != null) {
        val dateKey = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val dailyDetails = state.groupedRecords[dateKey] ?: emptyList()

        if (dailyDetails.isNotEmpty()) {
            val distinctBooks = dailyDetails.map { it.bookName to it.bookAuthor }.distinct()
            val dailyTime = dailyDetails.sumOf { it.readTime }

            ReadingSummaryCard(
                title = stringResource(
                    R.string.read_record_date_overview,
                    selectedDate.monthValue,
                    selectedDate.dayOfMonth
                ),
                bookCount = distinctBooks.size,
                totalTimeMillis = dailyTime,
                bookNamesForCover = distinctBooks.take(3),
                loadBookCover = loadBookCover,
                onClick = onSummaryClick,
                applyHorizontalPadding = applyHorizontalPadding,
            )
        }
    } else {
        // 「已读 X 本书」按书架「已读」系统分组统计（私密分组已排除），
        // 不再取阅读记录条数：两者语义不同，记录里可能含只读了开头的书。
        val finishedShelfCount = state.finishedShelfBooks
        val totalTime = state.totalReadTime

        if (finishedShelfCount > 0 || state.latestRecords.isNotEmpty()) {
            ReadingSummaryCard(
                title = stringResource(R.string.read_record_total_achievement),
                bookCount = finishedShelfCount,
                totalTimeMillis = totalTime,
                // 宽屏（横屏双列）时右侧装饰书脊排 8 本，竖屏仍为 5 本。
                bookNamesForCover = state.latestRecords
                    .take(if (applyHorizontalPadding) 5 else 8)
                    .map { it.bookName to it.bookAuthor },
                loadBookCover = loadBookCover,
                onClick = onSummaryClick,
                applyHorizontalPadding = applyHorizontalPadding,
                showGlow = true,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HeatmapCalendarSection(
    modifier: Modifier = Modifier,
    dailyReadCounts: Map<LocalDate, Int>,
    dailyReadTimes: Map<LocalDate, Long>,
    currentMode: HeatmapMode,
    selectedDate: LocalDate?,
    onDateSelected: ((LocalDate) -> Unit)?,
    config: HeatmapConfig = HeatmapConfig(),
    /** 首页卡片压缩上下留白，让下面的 WebDAV 卡片能和左侧最近阅读对齐。 */
    compact: Boolean = false,
    /** 底部留白覆盖（首页卡片用更小的值，避免日历下面空出一大块）。 */
    contentBottomPadding: Dp? = null,
) {
    val (startDate, endDate) = rememberDateRange(dailyReadCounts, dailyReadTimes)
    val days = rememberDaysInRange(startDate, endDate)
    val weeks = rememberWeeks(days, startDate)
    val scale = rememberHeatmapScale(dailyReadCounts, dailyReadTimes)

    val listState = rememberLazyListState()

    LaunchedEffect(weeks) {
        if (weeks.isNotEmpty()) {
            listState.scrollToItem(weeks.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 8.dp)
            .padding(bottom = contentBottomPadding ?: if (compact) 24.dp else 32.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            WeekdayLabelsColumn(
                cellSize = config.interactiveCellSize,
                cellSpacing = config.cellSpacing
            )

            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(config.cellSpacing),
                modifier = Modifier
                    .weight(1f)
                    .fadingEdge(listState, config.gradientWidth)
            ) {
                val firstReadDate = listOfNotNull(
                    dailyReadCounts.filterValues { it > 0 }.keys.minOrNull(),
                    dailyReadTimes.filterValues { it > 0L }.keys.minOrNull()
                ).minOrNull()

                if (firstReadDate != null) {
                    item {
                        NoEarlierDataIndicator(
                            cellSize = config.cellSize,
                            touchTargetSize = config.interactiveCellSize,
                        )
                    }
                }

                items(weeks.size) { weekIndex ->
                    HeatmapWeekColumn(
                        week = weeks[weekIndex],
                        mode = currentMode,
                        scale = scale,
                        dailyReadCounts = dailyReadCounts,
                        dailyReadTimes = dailyReadTimes,
                        selectedDate = selectedDate,
                        config = config,
                        onDateSelected = onDateSelected
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 10.dp else 16.dp))

        HeatmapLegend(
            mode = currentMode,
            config = config
        )
    }
}

/**
 * 横屏双列的瀑布流版本：每个日期卡/记录卡是独立 item，由 StaggeredGrid 自己落到较短的一列。
 *
 * 竖屏仍走 [renderListByMode]，保持单列懒加载与快速滚动条。
 */
fun LazyStaggeredGridScope.renderStaggeredGridByMode(
    displayMode: DisplayMode,
    state: ReadRecordUiState,
    onIntent: (ReadRecordIntent) -> Unit,
    loadBookCover: suspend (String, String) -> String?,
    loadChapterTitle: suspend (String, String, Long) -> String?,
    onBookClick: (String, String) -> Unit,
    onConfirmDelete: (Int, () -> Unit) -> Unit,
    selectedItemKeys: Set<String>,
    inSelectionMode: Boolean,
    onToggleSelection: (String) -> Unit,
    onEnterSelection: (String) -> Unit,
    onMergeClick: (ReadRecord) -> Unit,
) {
    when (displayMode) {
        DisplayMode.AGGREGATE -> {
            state.groupedRecords.entries.forEach { (date, details) ->
                item(key = "header_$date") {
                    AggregateDateCard(
                        date = date,
                        details = details,
                        onIntent = onIntent,
                        onBookClick = onBookClick,
                        onConfirmDelete = onConfirmDelete,
                        selectedItemKeys = selectedItemKeys,
                        inSelectionMode = inSelectionMode,
                        onToggleSelection = onToggleSelection,
                        onEnterSelection = onEnterSelection,
                        loadBookCover = loadBookCover,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }

        DisplayMode.TIMELINE -> {
            state.timelineRecords.entries.forEach { (date, sessions) ->
                item(key = "timeline_header_$date") {
                    TimelineDateCard(
                        date = date,
                        sessions = sessions,
                        onIntent = onIntent,
                        onBookClick = onBookClick,
                        onConfirmDelete = onConfirmDelete,
                        selectedItemKeys = selectedItemKeys,
                        inSelectionMode = inSelectionMode,
                        onToggleSelection = onToggleSelection,
                        onEnterSelection = onEnterSelection,
                        loadBookCover = loadBookCover,
                        loadChapterTitle = loadChapterTitle,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }

        DisplayMode.LATEST -> {
            state.latestRecords.forEachIndexed { index, record ->
                item(key = "latest_${record.selectionKey()}") {
                    LatestRecordCell(
                        record = record,
                        index = index,
                        onIntent = onIntent,
                        onBookClick = onBookClick,
                        onConfirmDelete = onConfirmDelete,
                        onMergeClick = onMergeClick,
                        selectedItemKeys = selectedItemKeys,
                        inSelectionMode = inSelectionMode,
                        onToggleSelection = onToggleSelection,
                        onEnterSelection = onEnterSelection,
                        loadBookCover = loadBookCover,
                        modifier = Modifier.padding(vertical = 5.dp),
                    )
                }
            }
        }
    }
}

fun LazyListScope.renderListByMode(
    displayMode: DisplayMode,
    state: ReadRecordUiState,
    onIntent: (ReadRecordIntent) -> Unit,
    loadBookCover: suspend (String, String) -> String?,
    loadChapterTitle: suspend (String, String, Long) -> String?,
    onBookClick: (String, String) -> Unit,
    onConfirmDelete: (Int, () -> Unit) -> Unit,
    selectedItemKeys: Set<String>,
    inSelectionMode: Boolean,
    onToggleSelection: (String) -> Unit,
    onEnterSelection: (String) -> Unit,
    onMergeClick: (ReadRecord) -> Unit,
    twoColumns: Boolean = false,
) {

    when (displayMode) {
        DisplayMode.AGGREGATE -> {
            val groups = state.groupedRecords.entries.toList()
            if (twoColumns) {
                groups.chunked(2).forEach { pair ->
                    item(key = "header_${pair.first().key}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .adaptiveHorizontalPadding()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            pair.forEach { (date, details) ->
                                Box(modifier = Modifier.weight(1f)) {
                                    AggregateDateCard(
                                        date = date,
                                        details = details,
                                        onIntent = onIntent,
                                        onBookClick = onBookClick,
                                        onConfirmDelete = onConfirmDelete,
                                        selectedItemKeys = selectedItemKeys,
                                        inSelectionMode = inSelectionMode,
                                        onToggleSelection = onToggleSelection,
                                        onEnterSelection = onEnterSelection,
                                        loadBookCover = loadBookCover,
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                groups.forEach { (date, details) ->
                    item(key = "header_$date") {
                        AggregateDateCard(
                            date = date,
                            details = details,
                            onIntent = onIntent,
                            onBookClick = onBookClick,
                            onConfirmDelete = onConfirmDelete,
                            selectedItemKeys = selectedItemKeys,
                            inSelectionMode = inSelectionMode,
                            onToggleSelection = onToggleSelection,
                            onEnterSelection = onEnterSelection,
                            loadBookCover = loadBookCover,
                            modifier = Modifier
                                .animateItem()
                                .adaptiveHorizontalPadding()
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }

        DisplayMode.TIMELINE -> {
            val groups = state.timelineRecords.entries.toList()
            if (twoColumns) {
                groups.chunked(2).forEach { pair ->
                    item(key = "timeline_header_${pair.first().key}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .adaptiveHorizontalPadding()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            pair.forEach { (date, sessions) ->
                                Box(modifier = Modifier.weight(1f)) {
                                    TimelineDateCard(
                                        date = date,
                                        sessions = sessions,
                                        onIntent = onIntent,
                                        onBookClick = onBookClick,
                                        onConfirmDelete = onConfirmDelete,
                                        selectedItemKeys = selectedItemKeys,
                                        inSelectionMode = inSelectionMode,
                                        onToggleSelection = onToggleSelection,
                                        onEnterSelection = onEnterSelection,
                                        loadBookCover = loadBookCover,
                                        loadChapterTitle = loadChapterTitle,
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                groups.forEach { (date, sessions) ->
                    item(key = "timeline_header_$date") {
                        TimelineDateCard(
                            date = date,
                            sessions = sessions,
                            onIntent = onIntent,
                            onBookClick = onBookClick,
                            onConfirmDelete = onConfirmDelete,
                            selectedItemKeys = selectedItemKeys,
                            inSelectionMode = inSelectionMode,
                            onToggleSelection = onToggleSelection,
                            onEnterSelection = onEnterSelection,
                            loadBookCover = loadBookCover,
                            loadChapterTitle = loadChapterTitle,
                            modifier = Modifier
                                .animateItem()
                                .adaptiveHorizontalPadding()
                                .padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }

        DisplayMode.LATEST -> {
            val records = state.latestRecords
            if (twoColumns) {
                records.chunked(2).forEachIndexed { chunkIndex, pair ->
                    item(key = "latest_${pair.first().selectionKey()}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .adaptiveHorizontalPadding()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            pair.forEachIndexed { offset, record ->
                                Box(modifier = Modifier.weight(1f)) {
                                    LatestRecordCell(
                                        record = record,
                                        index = chunkIndex * 2 + offset,
                                        onIntent = onIntent,
                                        onBookClick = onBookClick,
                                        onConfirmDelete = onConfirmDelete,
                                        onMergeClick = onMergeClick,
                                        selectedItemKeys = selectedItemKeys,
                                        inSelectionMode = inSelectionMode,
                                        onToggleSelection = onToggleSelection,
                                        onEnterSelection = onEnterSelection,
                                        loadBookCover = loadBookCover,
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                records.forEachIndexed { index, record ->
                    item(key = "${record.deviceId}_${record.bookName}_${record.bookAuthor}") {
                        LatestRecordCell(
                            record = record,
                            index = index,
                            onIntent = onIntent,
                            onBookClick = onBookClick,
                            onConfirmDelete = onConfirmDelete,
                            onMergeClick = onMergeClick,
                            selectedItemKeys = selectedItemKeys,
                            inSelectionMode = inSelectionMode,
                            onToggleSelection = onToggleSelection,
                            onEnterSelection = onEnterSelection,
                            loadBookCover = loadBookCover,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AggregateDateCard(
    date: String,
    details: List<ReadRecordDetail>,
    onIntent: (ReadRecordIntent) -> Unit,
    onBookClick: (String, String) -> Unit,
    onConfirmDelete: (Int, () -> Unit) -> Unit,
    selectedItemKeys: Set<String>,
    inSelectionMode: Boolean,
    onToggleSelection: (String) -> Unit,
    onEnterSelection: (String) -> Unit,
    loadBookCover: suspend (String, String) -> String?,
    modifier: Modifier = Modifier,
) {
    // 与 Mochi 容器统一：不再写死 12dp + surfaceContainerLow，直接走 GlassCard 的
    // Mochi 默认圆角（连续曲率，基准 + 8dp）与容器色（浅色纯白 / 深色 surfaceContainer）。
    GlassCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        DateHeader(date, details.sumOf { it.readTime })
        HorizontalDivider(
            color = LegadoTheme.colorScheme.surface,
        )
        details.forEachIndexed { index, detail ->
            if (index > 0) {
                HorizontalDivider(
                    color = LegadoTheme.colorScheme.surface,
                )
            }
            key(detail.selectionKey()) {
                val itemKey = detail.selectionKey()
                val isSelected = selectedItemKeys.contains(itemKey)
                val itemContent: @Composable (Modifier) -> Unit = { contentModifier ->
                    ReadRecordItem(
                        detail,
                        loadBookCover,
                        onClick = {
                            if (inSelectionMode) {
                                onToggleSelection(itemKey)
                            } else {
                                onBookClick(detail.bookName, detail.bookAuthor)
                            }
                        },
                        onLongClick = { onEnterSelection(itemKey) },
                        inSelectionMode = inSelectionMode,
                        isSelected = isSelected,
                        modifier = contentModifier,
                    )
                }
                val deleteActionDescription = stringResource(R.string.del_read_record)
                if (inSelectionMode) {
                    itemContent(Modifier)
                } else {
                    SwipeActionContainer(
                        startAction = SwipeAction(
                            icon = Icons.Default.Delete,
                            background = LegadoTheme.colorScheme.error,
                            onSwipe = {
                                onConfirmDelete(1) {
                                    onIntent(ReadRecordIntent.DeleteDetail(detail))
                                }
                            },
                            contentDescription = deleteActionDescription,
                        )
                    ) {
                        itemContent(Modifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineDateCard(
    date: String,
    sessions: List<ReadRecordSession>,
    onIntent: (ReadRecordIntent) -> Unit,
    onBookClick: (String, String) -> Unit,
    onConfirmDelete: (Int, () -> Unit) -> Unit,
    selectedItemKeys: Set<String>,
    inSelectionMode: Boolean,
    onToggleSelection: (String) -> Unit,
    onEnterSelection: (String) -> Unit,
    loadBookCover: suspend (String, String) -> String?,
    loadChapterTitle: suspend (String, String, Long) -> String?,
    modifier: Modifier = Modifier,
) {
    // 与 [AggregateDateCard] 同一套 Mochi 容器：默认圆角 + 默认容器色。
    GlassCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        DateHeader(date)
        HorizontalDivider(
            color = LegadoTheme.colorScheme.surface,
        )
        sessions.forEach { session ->
            key(session.id) {
                val itemKey = session.selectionKey()
                val isSelected = selectedItemKeys.contains(itemKey)
                val itemContent: @Composable (Modifier) -> Unit = { contentModifier ->
                    TimelineSessionItem(
                        item = TimelineItem(session, true),
                        onBookClick = { bookName, bookAuthor ->
                            if (inSelectionMode) {
                                onToggleSelection(itemKey)
                            } else {
                                onBookClick(bookName, bookAuthor)
                            }
                        },
                        onLongClick = { onEnterSelection(itemKey) },
                        inSelectionMode = inSelectionMode,
                        isSelected = isSelected,
                        loadBookCover = loadBookCover,
                        loadChapterTitle = loadChapterTitle,
                        modifier = contentModifier,
                    )
                }
                val deleteActionDescription = stringResource(R.string.del_read_record)
                if (inSelectionMode) {
                    itemContent(Modifier)
                } else {
                    SwipeActionContainer(
                        startAction = SwipeAction(
                            icon = Icons.Default.Delete,
                            background = LegadoTheme.colorScheme.error,
                            onSwipe = {
                                onConfirmDelete(0) {
                                    onIntent(ReadRecordIntent.DeleteSession(session))
                                }
                            },
                            contentDescription = deleteActionDescription,
                        )
                    ) {
                        itemContent(Modifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestRecordCell(
    record: ReadRecord,
    index: Int,
    onIntent: (ReadRecordIntent) -> Unit,
    onBookClick: (String, String) -> Unit,
    onConfirmDelete: (Int, () -> Unit) -> Unit,
    onMergeClick: (ReadRecord) -> Unit,
    selectedItemKeys: Set<String>,
    inSelectionMode: Boolean,
    onToggleSelection: (String) -> Unit,
    onEnterSelection: (String) -> Unit,
    loadBookCover: suspend (String, String) -> String?,
    modifier: Modifier = Modifier,
) {
    val itemKey = record.selectionKey()
    val isSelected = selectedItemKeys.contains(itemKey)
    val itemContent: @Composable (Modifier) -> Unit = { contentModifier ->
        LatestReadItem(
            record = record,
            index = index,
            loadBookCover = loadBookCover,
            onClick = {
                if (inSelectionMode) {
                    onToggleSelection(itemKey)
                } else {
                    onBookClick(record.bookName, record.bookAuthor)
                }
            },
            onLongClick = { onEnterSelection(itemKey) },
            inSelectionMode = inSelectionMode,
            isSelected = isSelected,
            modifier = contentModifier,
        )
    }
    val deleteActionDescription = stringResource(R.string.del_read_record)
    val mergeActionDescription = stringResource(R.string.a11y_merge_same_name_read_records)
    if (inSelectionMode) {
        Box(modifier = modifier.fillMaxWidth()) { itemContent(Modifier) }
    } else {
        SwipeActionContainer(
            modifier = modifier.fillMaxWidth(),
            startAction = SwipeAction(
                icon = Icons.Default.Delete,
                background = LegadoTheme.colorScheme.error,
                onSwipe = {
                    onConfirmDelete(1) {
                        onIntent(ReadRecordIntent.DeleteRecord(record))
                    }
                },
                contentDescription = deleteActionDescription
            ),
            endAction = SwipeAction(
                icon = Icons.Default.Merge,
                background = LegadoTheme.colorScheme.primary,
                onSwipe = {
                    onMergeClick(record)
                },
                contentDescription = mergeActionDescription
            )
        ) {
            itemContent(Modifier)
        }
    }
}

@Composable
fun LatestReadItem(
    record: ReadRecord,
    index: Int,
    loadBookCover: suspend (String, String) -> String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    inSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    var coverPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(record.bookName, record.bookAuthor) {
        coverPath = loadBookCover(record.bookName, record.bookAuthor)
    }
    val unknownAuthor = stringResource(R.string.unknown_author)
    val author = record.bookAuthor.ifBlank { unknownAuthor }
    val lastReadText = Instant.ofEpochMilli(record.lastRead)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    val itemDescription = stringResource(
        R.string.a11y_read_record_latest_item,
        record.bookName,
        author,
        formatDuring(record.readTime),
        lastReadText
    )

    // 私密且未获准：书名、作者、封面全部脱敏（只留模糊封面，不留占位条与"已隐藏"字样）。
    // 记录表里没有 bookUrl，所以身份只能取"书名+作者"。
    val recordKey = PrivateRecordKey(record.bookName, record.bookAuthor)
    val locked = recordKey in rememberPrivateLockedRecords(listOf(recordKey))

    Column(
        modifier = modifier
            .fillMaxWidth()
            .selectionBackground(isSelected)
            .semantics(mergeDescendants = true) {
                // 脱敏时连读屏描述也不给：它拼的正是书名与作者
                contentDescription = if (locked) "" else itemDescription
                role = Role.Button
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .adaptiveHorizontalPadding(vertical = 11.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 序号列：与封面、文字一起构成图 1 的记录行结构。
            AppText(
                text = "${index + 1}",
                style = LegadoTheme.typography.titleMedium,
                color = LegadoTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.widthIn(min = 26.dp),
            )

            SelectionCheckmark(inSelectionMode, isSelected)

            Spacer(modifier = Modifier.width(if (inSelectionMode) 8.dp else 12.dp))

            if (locked) {
                PrivateLockedCover(
                    name = record.bookName,
                    author = record.bookAuthor,
                    path = coverPath,
                    radius = 5.29.dp,
                    modifier = Modifier
                        .width(56.dp)
                        .aspectRatio(5f / 7f),
                )
            } else {
                CoilBookCover(
                    name = record.bookName,
                    author = record.bookAuthor,
                    path = coverPath,
                    radius = 5.29.dp,
                    modifier = Modifier
                        .width(56.dp)
                        .aspectRatio(5f / 7f)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                AppText(
                    text = if (locked) "" else record.bookName,
                    style = LegadoTheme.typography.titleMediumEmphasized,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                AppText(
                    text = if (locked) "" else author,
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.outline,
                    fontSize = 12.8.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AppText(
                    text = if (locked) AnnotatedString("") else AnnotatedString(
                        formatDuring(record.readTime)
                    ),
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.outline,
                    fontSize = 12.8.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AppText(
                    text = if (locked) AnnotatedString("") else AnnotatedString(
                        "最后阅读 $lastReadText"
                    ),
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.primary,
                    fontSize = 12.8.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .align(Alignment.CenterHorizontally),
            thickness = 0.5.dp,
            color = LegadoTheme.colorScheme.outlineVariant.copy(
                alpha = if (LegadoTheme.isDark) 0.9f else 0.45f
            ),
        )
    }
}

@Composable
fun TimelineSessionItem(
    item: TimelineItem,
    loadBookCover: suspend (String, String) -> String?,
    loadChapterTitle: suspend (String, String, Long) -> String?,
    onBookClick: (String, String) -> Unit,
    onLongClick: () -> Unit = {},
    inSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val session = item.session
    var coverPath by remember { mutableStateOf<String?>(null) }
    val loadingText = stringResource(R.string.loading)
    val fallbackChapterTitle = stringResource(R.string.chapter_index_format, session.words)
    var chapterTitle by remember { mutableStateOf<String?>(loadingText) }

    LaunchedEffect(session.bookName, session.bookAuthor, session.words, fallbackChapterTitle) {
        coverPath = loadBookCover(session.bookName, session.bookAuthor)
        val title = loadChapterTitle(session.bookName, session.bookAuthor, session.words)
        chapterTitle = title ?: fallbackChapterTitle
    }

    val endTimeText = Instant.ofEpochMilli(session.endTime)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm"))
    val unknownAuthor = stringResource(R.string.unknown_author)
    val author = session.bookAuthor.ifBlank { unknownAuthor }
    val duration = formatDuring(session.endTime - session.startTime)
    val itemDescription = stringResource(
        R.string.a11y_read_record_timeline_item,
        session.bookName,
        author,
        chapterTitle.orEmpty(),
        duration,
        endTimeText
    )
    // 私密且未获准：封面走模糊、文字一律不渲染，读屏描述同样不给。
    // 时间（endTime）不是身份信息，保留
    val lockedKey = PrivateRecordKey(session.bookName, session.bookAuthor)
    val locked = lockedKey in rememberPrivateLockedRecords(listOf(lockedKey))

    val nodeRadius = 4.dp
    val lineWidth = 2.dp
    val timelineX = 16.dp
    val contentPaddingStart = 32.dp

    val lineColor = LegadoTheme.colorScheme.surface
    val nodeColor = LegadoTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .selectionBackground(isSelected)
            .combinedClickable(
                // 锁定态：点击与长按都只走解锁（目的是阅读器入口，那里进入即弹验证）；
                // 解锁之后这一条就是普通条目，长按恢复"选择模式"的原语义
                onClick = { onBookClick(session.bookName, session.bookAuthor) },
                onLongClick = if (locked) {
                    { onBookClick(session.bookName, session.bookAuthor) }
                } else {
                    onLongClick
                }
            )
            .semantics(mergeDescendants = true) {
                // 脱敏时连读屏描述也不给：它拼的正是书名与章节名
                contentDescription = if (locked) "" else itemDescription
                role = Role.Button
            }
            .drawBehind {
                val x = timelineX.toPx()
                val h = size.height
                val cy = h / 2f

                drawLine(
                    color = lineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = lineWidth.toPx()
                )

                drawCircle(
                    color = nodeColor,
                    radius = nodeRadius.toPx(),
                    center = Offset(x, cy)
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = contentPaddingStart, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(48.dp),
                verticalArrangement = Arrangement.Center
            ) {
                AppText(
                    text = endTimeText,
                    style = LegadoTheme.typography.labelSmallEmphasized
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (locked) {
                    PrivateLockedCover(
                        name = session.bookName,
                        author = session.bookAuthor,
                        path = coverPath,
                        radius = 5.29.dp,
                        modifier = Modifier
                            .width(51.dp)
                            .aspectRatio(5f / 7f),
                    )
                } else {
                    CoilBookCover(
                        name = session.bookName,
                        author = session.bookAuthor,
                        path = coverPath,
                        radius = 5.29.dp,
                        modifier = Modifier.width(51.dp)
                    )
                }
                SelectionCheckmark(inSelectionMode, isSelected)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    AppText(
                        text = if (locked) "" else session.bookName,
                        style = LegadoTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AppText(
                        text = if (locked) "" else author,
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AppText(
                        text = if (locked) "" else chapterTitle.orEmpty(),
                        style = LegadoTheme.typography.labelSmall,
                        color = LegadoTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ReadRecordItem(
    detail: ReadRecordDetail,
    loadBookCover: suspend (String, String) -> String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    inSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    var coverPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(detail.bookName, detail.bookAuthor) {
        coverPath = loadBookCover(detail.bookName, detail.bookAuthor)
    }
    val unknownAuthor = stringResource(R.string.unknown_author)
    val author = detail.bookAuthor.ifBlank { unknownAuthor }
    val itemDescription = stringResource(
        R.string.a11y_read_record_detail_item,
        detail.bookName,
        author,
        formatDuring(detail.readTime)
    )
    // 私密且未获准：封面走模糊、文字一律不渲染，读屏描述同样不给
    val lockedKey = PrivateRecordKey(detail.bookName, detail.bookAuthor)
    val locked = lockedKey in rememberPrivateLockedRecords(listOf(lockedKey))
    val displayName = if (detail.bookName.length > 12) {
        detail.bookName.take(12) + "…"
    } else {
        detail.bookName
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectionBackground(isSelected)
            .combinedClickable(
                // 锁定态：点击与长按都只走解锁（目的是阅读器入口，那里进入即弹验证）；
                // 解锁后这一条就是普通条目，长按恢复"选择模式"的原语义
                onClick = onClick,
                onLongClick = if (locked) onClick else onLongClick
            )
            .semantics(mergeDescendants = true) {
                // 脱敏时连读屏描述也不给：它拼的正是书名与作者
                contentDescription = if (locked) "" else itemDescription
                role = Role.Button
            }
            .padding(all = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (locked) {
            PrivateLockedCover(
                name = detail.bookName,
                author = detail.bookAuthor,
                path = coverPath,
                radius = 5.29.dp,
                modifier = Modifier
                    .width(53.dp)
                    .aspectRatio(5f / 7f),
            )
        } else {
            CoilBookCover(
                name = detail.bookName,
                author = detail.bookAuthor,
                path = coverPath,
                radius = 5.29.dp,
                modifier = Modifier.width(53.dp)
            )
        }

        SelectionCheckmark(inSelectionMode, isSelected)

        Spacer(modifier = Modifier.width(if (inSelectionMode) 8.dp else 16.dp))

        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = if (locked) "" else displayName,
                style = LegadoTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AppText(
                text = if (locked) "" else author,
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(8.dp))
            AppText(
                text = if (locked) "" else stringResource(
                    R.string.reading_time_with_value,
                    formatDuring(detail.readTime)
                ),
                color = LegadoTheme.colorScheme.primary,
                style = LegadoTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DateHeader(
    date: String,
    dailyTotalTime: Long? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(all = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(
            text = formatFriendlyDate(date),
            modifier = Modifier.weight(1f),
            style = LegadoTheme.typography.titleSmallEmphasized,
            color = LegadoTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        dailyTotalTime?.let { total ->
            TextCard(
                text = stringResource(R.string.read_duration_done, formatDuring(total))
            )
        }
    }
}

@Composable
fun ReadingSummaryCard(
    title: String,
    bookCount: Int,
    totalTimeMillis: Long,
    bookNamesForCover: List<Pair<String, String>>,
    loadBookCover: suspend (String, String) -> String?,
    onClick: () -> Unit,
    applyHorizontalPadding: Boolean = true,
    /** 「累计阅读成就」左上角补首页组件同款封面取色柔光；单日汇总不需要。 */
    showGlow: Boolean = false,
) {

    val coverPaths by produceState(initialValue = emptyList(), key1 = bookNamesForCover) {
        value = bookNamesForCover.map { (name, author) ->
            loadBookCover(name, author)
        }
    }

    // 柔光颜色取排在第一位那本书的封面，和首页书列卡片同一套取色与透明度参数。
    val imageLoader = koinInject<ImageLoader>()
    val glowCoverPath = coverPaths.firstOrNull()
    val glowSeed = if (showGlow && glowCoverPath != null) {
        rememberImageSeedColor(
            imageLoader = imageLoader,
            data = glowCoverPath,
            requestKey = glowCoverPath,
        )
    } else {
        null
    }
    val dark = LegadoTheme.isDark
    val glowTint = (glowSeed ?: LegadoTheme.colorScheme.primary).forGlowTint(dark)

    val totalDurationMinutes = totalTimeMillis / 60000
    val cardDescription = stringResource(
        R.string.a11y_reading_summary_card,
        title,
        bookCount,
        formatDuring(totalTimeMillis)
    )

    GlassCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = cardDescription
                role = Role.Button
            }
            .then(
                if (applyHorizontalPadding) Modifier.adaptiveHorizontalPadding(vertical = 8.dp)
                else Modifier
            ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (showGlow && MochiGlow.enabled) {
                Canvas(Modifier.matchParentSize()) {
                    val center = Offset(52.dp.toPx(), 62.dp.toPx())
                    val radius = 156.dp.toPx()
                    val strength = if (dark) 0.24375f else 0.192f
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to glowTint.copy(alpha = strength),
                            0.55f to glowTint.copy(alpha = strength * 0.45f),
                            1f to glowTint.copy(alpha = 0f),
                            center = center,
                            radius = radius,
                        ),
                        center = center,
                        radius = radius,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

            Column(modifier = Modifier.weight(1f)) {

                AppText(
                    text = title,
                    style = LegadoTheme.typography.labelLarge,
                    color = LegadoTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                AppText(
                    text = stringResource(R.string.read_books_prefix),
                        style = LegadoTheme.typography.titleMedium
                    )
                    AppText(
                        text = "$bookCount",
                        style = LegadoTheme.typography.headlineMedium,
                        color = LegadoTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                AppText(
                    text = stringResource(R.string.read_books_suffix),
                        style = LegadoTheme.typography.titleMedium
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val hours = totalDurationMinutes / 60
                val minutes = totalDurationMinutes % 60
                val timeString = if (hours > 0) {
                    stringResource(R.string.hours_minutes_format, hours, minutes)
                } else {
                    stringResource(R.string.minutes_format, minutes)
                }

                AppText(
                    text = stringResource(R.string.total_reading_time_format, timeString),
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant
                )
            }

            if (bookNamesForCover.isNotEmpty()) {
                val combined = bookNamesForCover.zip(coverPaths)
                BookStackView(books = combined)
            }
            }
        }
    }
}

@Composable
fun BookStackView(books: List<Pair<Pair<String, String>, String?>>) {
    // 8 本时稍微拉开间距，避免书脊挤成一片；5 本保持原间距。
    val xOffsetStep = if (books.size > 5) 14.dp else 12.dp
    val stackWidth = 44.dp + (xOffsetStep * (books.size - 1).coerceAtLeast(0))

    Box(
        modifier = Modifier
            .width(stackWidth)
            .height(64.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        books.forEachIndexed { index, (info, path) ->
            Box(
                modifier = Modifier
                    .padding(start = xOffsetStep * index)
                    .zIndex(index.toFloat())
                    .rotate(if (index % 2 == 0) 3f else -3f)
            ) {
                Surface(
                    shadowElevation = 4.dp,
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Transparent
                ) {
                    CoilBookCover(
                        name = info.first,
                        author = info.second,
                        path = path,
                        modifier = Modifier.width(44.dp)
                    )
                }
            }
        }
    }
}

fun formatDuring(mss: Long): String {
    return formatReadDuration(mss)
}
