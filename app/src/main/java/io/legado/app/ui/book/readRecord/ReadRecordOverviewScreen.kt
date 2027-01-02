package io.legado.app.ui.book.readRecord

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowLeft
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.utils.formatReadDurationInHours
import io.legado.app.ui.book.readRecord.component.ReadFavoriteBookUi
import io.legado.app.ui.book.readRecord.component.ReadingCategoryRankingCard
import io.legado.app.ui.book.readRecord.component.ReadingPeriodShareCard
import io.legado.app.ui.book.readRecord.component.ReadingTimeBarChartCard
import io.legado.app.ui.book.readRecord.component.ReadingTimeOfDayCard
import io.legado.app.ui.book.readRecord.component.StatItem
import io.legado.app.ui.book.readRecord.component.ShelfProgressCard
import io.legado.app.ui.book.readRecord.component.MyFavoriteBooksCard
import io.legado.app.ui.book.readRecord.component.StatsGridCard
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.MochiGlow
import io.legado.app.ui.theme.adaptiveContentPaddingOnlyVertical
import io.legado.app.ui.theme.adaptiveHorizontalPadding
import io.legado.app.ui.theme.forGlowTint
import ui.feice.mochi.picker.MochiDate
import ui.feice.mochi.picker.MochiDatePicker
import ui.feice.mochi.picker.toLocalDate
import io.legado.app.ui.theme.rememberImageSeedColor
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.widget.components.button.series.MediumPlainButton
import io.legado.app.ui.widget.components.button.series.SmallPlainButton
import io.legado.app.ui.widget.components.reorderAccessibility
import io.legado.app.ui.widget.components.topbar.TopBarTextActionButton
import io.legado.app.help.config.ReadRecordOverviewCardKey
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout
import io.legado.app.ui.widget.components.book.BookRatingRangeSheet
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.heatmap.HeatmapMode
import io.legado.app.ui.widget.components.image.cover.CoilBookCover
import io.legado.app.ui.widget.components.privacy.PrivateLockedCover
import io.legado.app.ui.widget.components.privacy.PrivateRecordKey
import io.legado.app.ui.widget.components.privacy.rememberPrivateLockedRecords
import io.legado.app.ui.widget.components.tabRow.CardTabRow
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import coil3.ImageLoader
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import io.legado.app.ui.widget.components.icon.AppIcon
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiSkeleton
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import ui.feice.mochi.shape.MochiRoundedRectangle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadRecordOverviewRouteScreen(
    viewModel: ReadRecordOverviewViewModel = koinViewModel(),
    onBackClick: () -> Unit,
    showBackButton: Boolean = true,
    onBookClick: (String, String) -> Unit,
    onFavoriteBookClick: (ReadFavoriteBookUi) -> Unit = {},
    onOpenFavoriteBooks: (ReadPeriod, LocalDate) -> Unit = { _, _ -> },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReadRecordOverviewScreen(
        state = state,
        onIntent = viewModel::onIntent,
        loadBookCover = viewModel::getBookCover,
        onBackClick = onBackClick,
        showBackButton = showBackButton,
        onBookClick = onBookClick,
        onFavoriteBookClick = onFavoriteBookClick,
        onOpenFavoriteBooks = onOpenFavoriteBooks,
        initialListIndex = viewModel.overviewListIndex,
        initialListOffset = viewModel.overviewListOffset,
        initialGridIndex = viewModel.overviewGridIndex,
        initialGridOffset = viewModel.overviewGridOffset,
        onScrollPositionChanged = viewModel::saveOverviewScroll,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadRecordOverviewScreen(
    state: ReadRecordOverviewUiState,
    onIntent: (ReadRecordOverviewIntent) -> Unit,
    loadBookCover: suspend (String, String) -> String?,
    onBackClick: () -> Unit,
    showBackButton: Boolean = true,
    onBookClick: (String, String) -> Unit,
    onFavoriteBookClick: (ReadFavoriteBookUi) -> Unit = {},
    onOpenFavoriteBooks: (ReadPeriod, LocalDate) -> Unit = { _, _ -> },
    initialListIndex: Int = 0,
    initialListOffset: Int = 0,
    initialGridIndex: Int = 0,
    initialGridOffset: Int = 0,
    onScrollPositionChanged: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val listState = rememberLazyListState(initialListIndex, initialListOffset)
    val gridState = rememberLazyStaggeredGridState(initialGridIndex, initialGridOffset)
    var showFavoriteRatingSheet by remember { mutableStateOf(false) }
    var showCardOrderSheet by remember { mutableStateOf(false) }
    DisposableEffect(listState, gridState) {
        onDispose {
            onScrollPositionChanged(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                gridState.firstVisibleItemIndex,
                gridState.firstVisibleItemScrollOffset,
            )
        }
    }
    // 不在这里无条件重置滚动位置：从书籍详情等二级页返回时保留用户原来的位置。
    // 不要用 rememberSaveable 记已处理周期：从详情页返回时导航会恢复首次进入页面时的
    // 旧周期值，导致首次组合误判为“切换了周期”而把刚恢复的滚动位置重置回顶部。
    // 这里以当前 state.period 作为初始值，只有同一页面存活期间用户真的切换周期才回顶。
    var lastScrolledPeriod by remember { mutableStateOf(state.period) }
    LaunchedEffect(state.period) {
        if (lastScrolledPeriod != state.period) {
            listState.scrollToItem(0)
            gridState.scrollToItem(0)
            onScrollPositionChanged(0, 0, 0, 0)
            lastScrolledPeriod = state.period
        }
    }
    LaunchedEffect(listState, gridState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                onScrollPositionChanged(
                    index,
                    offset,
                    gridState.firstVisibleItemIndex,
                    gridState.firstVisibleItemScrollOffset,
                )
            }
    }
    LaunchedEffect(listState, gridState) {
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                onScrollPositionChanged(
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                    index,
                    offset,
                )
            }
    }
    val navigationBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    // 总览是带底部悬浮导航栏的主页签页：Scaffold 的 bottom padding 只包含系统栏，
    // 不含那层自绘悬浮底栏，必须用宿主下发的 LocalBottomOverlayPadding 才对得上。
    val bottomOverlay = LocalBottomOverlayPadding.current
    val visibleCards = buildList {
        if (state.period == ReadPeriod.ALL && state.shelfProgress.total > 0) {
            add(ReadRecordOverviewCardKey.ShelfProgress)
        }
        if (
            state.period == ReadPeriod.ALL ||
            state.period == ReadPeriod.MONTH ||
            state.period == ReadPeriod.YEAR
        ) {
            add(ReadRecordOverviewCardKey.FavoriteBooks)
        }
        if (state.period == ReadPeriod.DAY) {
            if (state.hasTimeOfDayData) add(ReadRecordOverviewCardKey.TimeOfDay)
        } else if (state.dailyTimeData.isNotEmpty()) {
            add(ReadRecordOverviewCardKey.DailyBarChart)
        }
        if (state.period != ReadPeriod.DAY && state.hasTimeOfDayData) {
            add(ReadRecordOverviewCardKey.TimeOfDay)
        }
        add(ReadRecordOverviewCardKey.Stats)
        if (state.hasTimeOfDayData) add(ReadRecordOverviewCardKey.PeriodShare)
        add(ReadRecordOverviewCardKey.Heatmap)
        if (state.topBooks.isNotEmpty()) add(ReadRecordOverviewCardKey.TopBooks)
        if (state.categoryRankings.isNotEmpty()) add(ReadRecordOverviewCardKey.CategoryRanking)
        add(ReadRecordOverviewCardKey.Calendar)
    }
    val cardOrderIndex = state.cardOrder.withIndex().associate { it.value to it.index }
    val cards = visibleCards.sortedBy { cardOrderIndex[it] ?: Int.MAX_VALUE }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.read_record_overview),
                scrollBehavior = scrollBehavior,
                isContentScrolled = !isLandscape && listState.canScrollBackward,
                navigationIcon = {
                    if (showBackButton) TopBarNavigationButton(onClick = onBackClick)
                },
                actions = {
                    SmallPlainButton(
                        onClick = { showCardOrderSheet = true },
                        icon = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.read_record_edit_card_order),
                    )
                },
                // 周期/日期切换必须留在顶栏槽位：Miuix 的 AppScaffold 把 `LocalMiuixBarBackdrop`
                // 提供给整棵树，正文所在的 Box 就是这份 layer backdrop 的录制源。`AppTabRow`
                // 的玻璃胶囊会采样该 backdrop，一旦落在正文里就成了自己的子节点，hwui 在
                // prepareTree 阶段无限递归直到 RenderThread 栈溢出（native 闪退）。
                // 同理，正文不能整体 `.padding(顶栏高度)`，否则顶栏后面没有内容可采样。
                bottomContent = {
                    PeriodSelector(
                        selectedPeriod = state.period,
                        onPeriodSelected = { onIntent(ReadRecordOverviewIntent.SetPeriod(it)) }
                    )
                    DateNavigator(
                        period = state.period,
                        referenceDate = state.referenceDate,
                        onPrevClick = { onIntent(ReadRecordOverviewIntent.PreviousDate) },
                        onNextClick = { onIntent(ReadRecordOverviewIntent.NextDate) },
                        onDateSelected = {
                            onIntent(ReadRecordOverviewIntent.SetReferenceDate(it))
                        },
                        onJumpToToday = { onIntent(ReadRecordOverviewIntent.JumpToToday) },
                    )
                }
            )
        }
    ) { padding ->
        val contentAlpha = remember { Animatable(1f) }
        var lastAnimatedPeriod by remember { mutableStateOf<ReadPeriod?>(null) }
        LaunchedEffect(state.period) {
            val previous = lastAnimatedPeriod
            lastAnimatedPeriod = state.period
            if (previous != null && previous != state.period) {
                contentAlpha.snapTo(0f)
                contentAlpha.animateTo(1f, animationSpec = tween(durationMillis = 560))
            } else {
                // 首次进入已经在走页面转场，再叠一层整页 alpha 动画会让整页每帧多一次
                // 离屏图层合成（首帧掉帧的主要来源之一）；只有用户主动切换周期才播淡入。
                contentAlpha.snapTo(1f)
            }
        }
        if (state.isLoading) {
            ReadRecordOverviewSkeleton(
                isLandscape = isLandscape,
                padding = padding,
                navigationBottom = navigationBottom,
                bottomOverlay = bottomOverlay,
            )
        } else if (isLandscape) {
            // 横屏总览改双列瀑布流：各卡片高度天然不齐，固定网格会在短卡下方留大片空白。
            // 卡片自身在双列里不再保留整页边距，改由网格统一给 16dp 外边距 + 8dp 列间距，
            // 否则两侧 12/16dp 内边距会把中间缝扩大到 30dp 以上。
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                state = gridState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .graphicsLayer { alpha = contentAlpha.value },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = adaptiveContentPaddingOnlyVertical(
                    top = padding.calculateTopPadding(),
                    // 三处取最大值：Scaffold bottom、系统导航栏、悬浮底栏；再留 24dp 呼吸位，
                    // 滚到底时最后一张卡不会压在底栏下面。
                    bottom = maxOf(
                        padding.calculateBottomPadding(),
                        navigationBottom,
                        bottomOverlay,
                        120.dp,
                    ) + 24.dp
                )
            ) {
                items(cards.size, key = { cards[it].name }) { index ->
                    OverviewCardContent(
                        type = cards[index],
                        state = state,
                        onIntent = onIntent,
                        loadBookCover = loadBookCover,
                        onBookClick = onBookClick,
                        onFavoriteBookClick = onFavoriteBookClick,
                        onOpenFavoriteBooks = onOpenFavoriteBooks,
                        onEditFavoriteRating = { showFavoriteRatingSheet = true },
                        horizontalPadding = 0.dp,
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = contentAlpha.value },
                contentPadding = adaptiveContentPaddingOnlyVertical(
                    top = padding.calculateTopPadding(),
                    // 同上：系统导航栏 / 悬浮底栏取最大，再留 24dp 呼吸位。
                    bottom = maxOf(
                        padding.calculateBottomPadding(),
                        navigationBottom,
                        bottomOverlay,
                        120.dp,
                    ) + 24.dp
                )
            ) {
                items(cards.size, key = { cards[it].name }) { index ->
                    OverviewCardContent(
                        type = cards[index],
                        state = state,
                        onIntent = onIntent,
                        loadBookCover = loadBookCover,
                        onBookClick = onBookClick,
                        onFavoriteBookClick = onFavoriteBookClick,
                        onOpenFavoriteBooks = onOpenFavoriteBooks,
                        onEditFavoriteRating = { showFavoriteRatingSheet = true },
                    )
                }
            }
        }
    }
    BookRatingRangeSheet(
        show = showFavoriteRatingSheet,
        selectedMinRating = state.favoriteMinRating,
        onDismissRequest = { showFavoriteRatingSheet = false },
        onSelect = { rating ->
            onIntent(ReadRecordOverviewIntent.SetFavoriteMinRating(rating))
        },
    )
    OverviewCardOrderSheet(
        show = showCardOrderSheet,
        cards = cards,
        cardOrder = state.cardOrder,
        onDismissRequest = { showCardOrderSheet = false },
        onReorder = { visibleOrder ->
            val merged = state.cardOrder.toMutableList()
            val positions = merged.indices.filter { merged[it] in cards }
            if (positions.size == visibleOrder.size) {
                positions.forEachIndexed { i, pos -> merged[pos] = visibleOrder[i] }
                onIntent(ReadRecordOverviewIntent.SetCardOrder(merged))
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun OverviewCardOrderSheet(
    show: Boolean,
    cards: List<ReadRecordOverviewCardKey>,
    cardOrder: List<ReadRecordOverviewCardKey>,
    onDismissRequest: () -> Unit,
    onReorder: (List<ReadRecordOverviewCardKey>) -> Unit,
) {
    var orderedCards by remember(show, cards) { mutableStateOf(cards) }
    val listState = rememberLazyListState()
    val hapticFeedback = LocalHapticFeedback.current
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        orderedCards = orderedCards.toMutableList().apply {
            add(to.index, removeAt(from.index))
        }
        onReorder(orderedCards)
    }
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.read_record_card_order_title),
        endAction = {
            TopBarTextActionButton(
                onClick = onDismissRequest,
                text = stringResource(R.string.confirm),
                contentDescription = stringResource(R.string.confirm),
            )
        },
        animateContentSize = false,
        mochiLayout = MochiSheetLayout.FitContent,
        mochiLargeAllowed = false,
        mochiHalfScreenOnly = true,
        mochiFixedBodyHeight = 340.dp,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(orderedCards, key = { _, key -> key.name }) { index, key ->
                ReorderableItem(state = reorderableState, key = key.name) { isDragging ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .reorderAccessibility(
                                index = index,
                                itemCount = orderedCards.size,
                                onMove = { from, to ->
                                    orderedCards = orderedCards.toMutableList().apply {
                                        add(to, removeAt(from))
                                    }
                                    onReorder(orderedCards)
                                },
                            )
                            .zIndex(if (isDragging) 1f else 0f)
                            .longPressDraggableHandle(
                                onDragStarted = {
                                    hapticFeedback.performHapticFeedback(
                                        HapticFeedbackType.GestureThresholdActivate
                                    )
                                },
                                onDragStopped = {
                                    hapticFeedback.performHapticFeedback(
                                        HapticFeedbackType.GestureEnd
                                    )
                                },
                            )
                            .animateItem()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isDragging) LegadoTheme.colorScheme.secondaryContainer
                                else LegadoTheme.colorScheme.surfaceContainerLow
                            )
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppText(
                            text = stringResource(overviewCardTitleRes(key)),
                            style = LegadoTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        AppIcon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun overviewCardTitleRes(key: ReadRecordOverviewCardKey): Int = when (key) {
    ReadRecordOverviewCardKey.ShelfProgress -> R.string.shelf_progress_title
    ReadRecordOverviewCardKey.FavoriteBooks -> R.string.read_record_my_favorites
    ReadRecordOverviewCardKey.DailyBarChart -> R.string.reading_time_distribution
    ReadRecordOverviewCardKey.TimeOfDay -> R.string.reading_time_of_day
    ReadRecordOverviewCardKey.Stats -> R.string.reading_data
    ReadRecordOverviewCardKey.PeriodShare -> R.string.reading_period_share
    ReadRecordOverviewCardKey.Heatmap -> R.string.reading_heatmap
    ReadRecordOverviewCardKey.TopBooks -> R.string.reading_time_ranking
    ReadRecordOverviewCardKey.CategoryRanking -> R.string.reading_category_ranking
    ReadRecordOverviewCardKey.Calendar -> R.string.reading_calendar
}

@Composable
private fun ReadRecordOverviewSkeleton(
    isLandscape: Boolean,
    padding: PaddingValues,
    navigationBottom: Dp,
    bottomOverlay: Dp,
) {
    val contentPadding = adaptiveContentPaddingOnlyVertical(
        top = padding.calculateTopPadding(),
        bottom = maxOf(
            padding.calculateBottomPadding(),
            navigationBottom,
            bottomOverlay,
            120.dp,
        ) + 24.dp
    )
    val heights = remember { listOf(188.dp, 224.dp, 176.dp, 208.dp) }

    if (isLandscape) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = contentPadding,
        ) {
            items(heights.size) { index ->
                OverviewSkeletonCard(heights[index])
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            items(heights.size) { index ->
                OverviewSkeletonCard(heights[index])
            }
        }
    }
}

@Composable
private fun OverviewSkeletonCard(height: Dp) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .adaptiveHorizontalPadding(vertical = 8.dp)
            .height(height)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MochiSkeleton(
                    loading = true,
                    modifier = Modifier.size(22.dp),
                    shape = MochiRoundedRectangle(7.dp),
                ) {}
                MochiSkeleton(
                    loading = true,
                    modifier = Modifier
                        .width(112.dp)
                        .height(18.dp),
                    shape = MochiRoundedRectangle(6.dp),
                ) {}
            }
            MochiSkeleton(
                loading = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = MochiRoundedRectangle(16.dp),
            ) {}
            MochiSkeleton(
                loading = true,
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(12.dp),
                shape = MochiRoundedRectangle(6.dp),
            ) {}
        }
    }
}

@Composable
private fun formatSessionRange(startMillis: Long?, endMillis: Long?): String {
    if (startMillis == null || endMillis == null || endMillis <= startMillis) return "—"
    val formatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val zone = remember { ZoneId.systemDefault() }
    val start = remember(startMillis, zone) { Instant.ofEpochMilli(startMillis).atZone(zone) }
    val end = remember(endMillis, zone) { Instant.ofEpochMilli(endMillis).atZone(zone) }
    return "${start.format(formatter)}-${end.format(formatter)}"
}

@Composable
fun PeriodSelector(
    selectedPeriod: ReadPeriod,
    onPeriodSelected: (ReadPeriod) -> Unit
) {
    val periods = remember {
        listOf(
            ReadPeriod.DAY to "日",
            ReadPeriod.WEEK to "周",
            ReadPeriod.MONTH to "月",
            ReadPeriod.YEAR to "年",
            ReadPeriod.ALL to "总"
        )
    }

    CardTabRow(
        tabTitles = periods.map { it.second },
        selectedTabIndex = periods.indexOfFirst { it.first == selectedPeriod },
        onTabSelected = { index -> onPeriodSelected(periods[index].first) },
        // 和下面的统计卡对齐左右边距，不要顶到屏幕边缘。
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DateNavigator(
    period: ReadPeriod,
    referenceDate: LocalDate,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    onDateSelected: (LocalDate) -> Unit = {},
    onJumpToToday: () -> Unit = {},
) {
    if (period == ReadPeriod.ALL) return

    // 年视图下分段选择器和下面的年份/卡片贴得太紧，单独放大 20% 的上下间距。
    val verticalPadding = if (period == ReadPeriod.YEAR) 10.dp else 8.dp
    var showDatePicker by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = verticalPadding, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediumPlainButton(
            onClick = onPrevClick,
            icon = Icons.AutoMirrored.Filled.ArrowLeft,
            contentDescription = stringResource(R.string.previous)
        )
        AnimatedContent(
            targetState = referenceDate,
            transitionSpec = {
                if (targetState.isAfter(initialState)) {
                    (slideInHorizontally { it / 2 } + fadeIn()).togetherWith(slideOutHorizontally { -it / 2 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 2 } + fadeIn()).togetherWith(slideOutHorizontally { it / 2 } + fadeOut())
                }.using(SizeTransform(clip = false))
            },
            label = "DateNavigator"
        ) { targetDate ->
            val text = when (period) {
                ReadPeriod.DAY -> targetDate.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
                ReadPeriod.WEEK -> {
                    val start = targetDate.with(java.time.DayOfWeek.MONDAY)
                    val end = targetDate.with(java.time.DayOfWeek.SUNDAY)
                    "${start.format(DateTimeFormatter.ofPattern("M.d"))} - ${
                        end.format(
                            DateTimeFormatter.ofPattern("M.d")
                        )
                    }"
                }

                ReadPeriod.MONTH -> targetDate.format(DateTimeFormatter.ofPattern("yyyy年M月"))
                ReadPeriod.YEAR -> targetDate.format(DateTimeFormatter.ofPattern("yyyy年"))
                ReadPeriod.ALL -> ""
            }
            // 单击弹出日期滚筒，双击回今天：日期标签本身就成了快速跳转入口。
            AppText(
                text = text,
                style = LegadoTheme.typography.titleMedium,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .combinedClickable(
                        onClickLabel = stringResource(R.string.select_date),
                        onLongClickLabel = null,
                        onLongClick = null,
                        onClick = { showDatePicker = true },
                        onDoubleClick = onJumpToToday,
                    )
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        MediumPlainButton(
            onClick = onNextClick,
            icon = Icons.AutoMirrored.Filled.ArrowRight,
            contentDescription = stringResource(R.string.next)
        )
    }

    if (showDatePicker) {
        // 表单式日期选择：和 Mochi 其它表单里的日期一致，用三列滚筒而不是月历网格。
        var picked by remember(referenceDate) {
            mutableStateOf(MochiDate.fromLocalDate(referenceDate))
        }
        AppModalBottomSheet(
            show = true,
            onDismissRequest = { showDatePicker = false },
            title = stringResource(R.string.select_date),
            mochiLayout = MochiSheetLayout.FitContent,
            // 日期滚筒固定半屏：不给上拉全屏，避免拖到全屏后滚筒被拉长、按钮跑位。
            mochiLargeAllowed = false,
            // 取消 / 确认和「设定阅读目标」sheet 一致：标题左右两端的圆形按钮，不再占底部一整行。
            startAction = {
                MochiIconButton(
                    onClick = { showDatePicker = false },
                    style = MochiButtonStyle.Tonal,
                    colors = MochiButtonDefaults.barColors(),
                    size = 44.dp,
                ) {
                    AppIcon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cancel),
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            endAction = {
                MochiIconButton(
                    onClick = {
                        onDateSelected(picked.toLocalDate())
                        showDatePicker = false
                    },
                    style = MochiButtonStyle.Filled,
                    size = 44.dp,
                ) {
                    AppIcon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.ok),
                        tint = LegadoTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MochiDatePicker(
                    date = picked,
                    onDateChange = { picked = it },
                    max = MochiDate.fromLocalDate(LocalDate.now()),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun OverviewCardContent(
    type: ReadRecordOverviewCardKey,
    state: ReadRecordOverviewUiState,
    onIntent: (ReadRecordOverviewIntent) -> Unit,
    loadBookCover: suspend (String, String) -> String?,
    onBookClick: (String, String) -> Unit,
    onFavoriteBookClick: (ReadFavoriteBookUi) -> Unit,
    onOpenFavoriteBooks: (ReadPeriod, LocalDate) -> Unit,
    onEditFavoriteRating: () -> Unit,
    horizontalPadding: Dp? = null,
) {
    when (type) {
        ReadRecordOverviewCardKey.ShelfProgress -> ShelfProgressCard(
            stat = state.shelfProgress,
            horizontalPadding = horizontalPadding,
        )

        ReadRecordOverviewCardKey.FavoriteBooks -> MyFavoriteBooksCard(
            books = state.favoriteBooks,
            minRating = state.favoriteMinRating,
            onBookClick = onFavoriteBookClick,
            onEditRating = onEditFavoriteRating,
            onOpenMore = { onOpenFavoriteBooks(state.period, state.referenceDate) },
            horizontalPadding = horizontalPadding,
        )

        ReadRecordOverviewCardKey.TimeOfDay -> ReadingTimeOfDayCard(
            hourlyMillis = state.hourlyMillis,
            mostReadHour = state.mostReadHour,
            mostReadDayPart = state.mostReadDayPart,
            averageStartMinute = state.averageStartMinute,
            nightShare = state.nightShare,
            horizontalPadding = horizontalPadding,
        )

        ReadRecordOverviewCardKey.DailyBarChart -> ReadingTimeBarChartCard(
            data = state.dailyTimeData,
            period = state.period,
            horizontalPadding = horizontalPadding,
        )

        ReadRecordOverviewCardKey.Stats -> {
            val stats = buildList {
                add(
                    StatItem(
                        label = stringResource(R.string.reading_time),
                        value = formatReadDurationInHours(state.totalTime),
                        fullWidth = true,
                    )
                )
                if (state.period != ReadPeriod.DAY) {
                    add(
                        StatItem(
                            label = stringResource(R.string.single_day_longest),
                            value = state.maxSingleDayTime.takeIf { it > 0L }
                                ?.let { formatReadDurationInHours(it) }
                                ?: "—",
                            fullWidth = true,
                        )
                    )
                }
                add(
                    StatItem(
                        stringResource(R.string.reading_days),
                        stringResource(R.string.days_format, state.readingDays),
                    )
                )
                if (state.period == ReadPeriod.DAY) {
                    add(
                        StatItem(
                            stringResource(R.string.longest_reading_session),
                            formatSessionRange(
                                startMillis = state.longestSessionStart,
                                endMillis = state.longestSessionEnd,
                            ),
                        )
                    )
                }
                add(
                    StatItem(
                        stringResource(R.string.total_read_books),
                        stringResource(R.string.books_format, state.totalBooks),
                    )
                )
                add(
                    StatItem(
                        stringResource(R.string.finished_books),
                        stringResource(R.string.books_format, state.finishedBooks),
                    )
                )
                if (state.period != ReadPeriod.DAY) {
                    add(
                        StatItem(
                            stringResource(R.string.goal_days),
                            stringResource(R.string.days_format, state.goalDays),
                        )
                    )
                }
            }
            StatsGridCard(
                title = stringResource(R.string.reading_data),
                items = stats,
                horizontalPadding = horizontalPadding,
            )
        }

        ReadRecordOverviewCardKey.PeriodShare -> ReadingPeriodShareCard(
            hourlyMillis = state.hourlyMillis,
            horizontalPadding = horizontalPadding,
        )

        ReadRecordOverviewCardKey.Heatmap -> HeatmapCard(state, horizontalPadding = horizontalPadding)

        ReadRecordOverviewCardKey.TopBooks -> TopReadingListCard(
            state.topBooks,
            loadBookCover,
            onBookClick,
            horizontalPadding = horizontalPadding,
        )

        ReadRecordOverviewCardKey.CategoryRanking -> ReadingCategoryRankingCard(
            items = state.categoryRankings,
            totalTime = state.totalTime,
            horizontalPadding = horizontalPadding,
            allItems = state.allCategoryRankings,
            onCategoryExcludedChange = { tag, excluded ->
                onIntent(ReadRecordOverviewIntent.SetCategoryExcluded(tag, excluded))
            },
        )

        ReadRecordOverviewCardKey.Calendar -> ReadingCalendarCard(
            state,
            loadBookCover,
            horizontalPadding = horizontalPadding,
        )
    }
}

@Composable
fun HeatmapCard(
    state: ReadRecordOverviewUiState,
    horizontalPadding: Dp? = null,
) {
    HeatmapCard(
        dailyReadCounts = state.allReadCounts,
        dailyReadTimes = state.allReadTimes,
        horizontalPadding = horizontalPadding,
        // 和首页「阅读热力图」组件保持同一张卡片高度：底部留白收一档。
        denseBottom = true,
    )
}

@Composable
fun HeatmapCard(
    dailyReadCounts: Map<LocalDate, Int>,
    dailyReadTimes: Map<LocalDate, Long>,
    modifier: Modifier = Modifier,
    applyAdaptiveHorizontalPadding: Boolean = true,
    /** 首页双列里空间更紧，压缩上下留白但保留格子尺寸。 */
    compact: Boolean = false,
    /** 首页卡片：日历与图例下面的留白再收一档，避免卡片底部空出一大块。 */
    denseBottom: Boolean = false,
    horizontalPadding: Dp? = null,
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (applyAdaptiveHorizontalPadding) {
                    Modifier.adaptiveHorizontalPadding(
                        vertical = if (compact) 4.dp else 8.dp,
                        horizontal = horizontalPadding,
                    )
                } else Modifier
            )
    ) {
        Column(
            modifier = Modifier.padding(
                start = if (compact) 12.dp else 16.dp,
                end = if (compact) 12.dp else 16.dp,
                top = if (compact) 12.dp else 16.dp,
                bottom = if (denseBottom) 8.dp else if (compact) 12.dp else 16.dp,
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(
                    imageVector = Icons.Default.GridOn,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AppText(stringResource(R.string.reading_heatmap), style = LegadoTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
            HeatmapCalendarSection(
                dailyReadCounts = dailyReadCounts,
                dailyReadTimes = dailyReadTimes,
                currentMode = HeatmapMode.TIME,
                selectedDate = null,
                onDateSelected = null,
                compact = compact,
                contentBottomPadding = if (denseBottom) 10.dp else null,
            )
        }
    }
}

@Composable
fun TopReadingListCard(
    topBooks: List<ReadBookRanking>,
    loadBookCover: suspend (String, String) -> String?,
    onBookClick: (String, String) -> Unit,
    horizontalPadding: Dp? = null,
) {
    val firstBook = topBooks.firstOrNull()
    var glowCoverPath by remember(firstBook?.bookName, firstBook?.bookAuthor) {
        mutableStateOf<String?>(null)
    }
    LaunchedEffect(firstBook?.bookName, firstBook?.bookAuthor) {
        glowCoverPath = firstBook?.let { loadBookCover(it.bookName, it.bookAuthor) }
    }
    val imageLoader = koinInject<ImageLoader>()
    val glowSeed = rememberImageSeedColor(
        imageLoader = imageLoader,
        data = glowCoverPath,
        requestKey = glowCoverPath,
    ) ?: LegadoTheme.colorScheme.primary
    val glowTint = glowSeed.forGlowTint(LegadoTheme.isDark)
    val dark = LegadoTheme.isDark

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .adaptiveHorizontalPadding(vertical = 8.dp, horizontal = horizontalPadding)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // 与首页「待读清单」同一套左上角柔光，颜色取榜单第一本书的封面。
            Canvas(Modifier.matchParentSize()) {
                if (!MochiGlow.enabled) return@Canvas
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
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(
                        imageVector = Icons.Default.Leaderboard,
                        contentDescription = null,
                        tint = LegadoTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AppText(
                        text = stringResource(R.string.reading_time_ranking),
                        style = LegadoTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                topBooks.forEachIndexed { index, book ->
                    var coverPath by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(book.bookName, book.bookAuthor) {
                        coverPath = loadBookCover(book.bookName, book.bookAuthor)
                    }
                    // 私密且未获准：封面走模糊、文字一律不渲染，读屏描述同样不给
                    val overviewKey = PrivateRecordKey(book.bookName, book.bookAuthor)
                    val overviewLocked =
                        overviewKey in rememberPrivateLockedRecords(listOf(overviewKey))
                    val rankingDescription = stringResource(
                        R.string.a11y_reading_ranking_item,
                        index + 1,
                        book.bookName,
                        book.bookAuthor,
                        ReadRecordFormatter.formatDuration(book.readTime)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onBookClick(book.bookName, book.bookAuthor) }
                            .semantics(mergeDescendants = true) {
                                contentDescription =
                                    if (overviewLocked) "" else rankingDescription
                                role = Role.Button
                            }
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.width(30.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppText(
                                text = "${index + 1}",
                                style = LegadoTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                                color = if (index < 3) LegadoTheme.colorScheme.primary else LegadoTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (overviewLocked) {
                            PrivateLockedCover(
                                name = book.bookName,
                                author = book.bookAuthor,
                                path = coverPath,
                                modifier = Modifier
                                    .width(40.dp)
                                    .aspectRatio(5f / 7f),
                            )
                        } else {
                            CoilBookCover(
                                name = book.bookName,
                                author = book.bookAuthor,
                                path = coverPath,
                                modifier = Modifier.width(40.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                modifier = Modifier.padding(end = 8.dp),
                                text = if (overviewLocked) "" else {
                                    ReadRecordFormatter.formatDuration(book.readTime)
                                },
                                style = LegadoTheme.typography.bodySmall,
                                color = LegadoTheme.colorScheme.primary
                            )
                            AppText(
                                text = if (overviewLocked) "" else book.bookName,
                                style = LegadoTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            AppText(
                                text = if (overviewLocked) "" else book.bookAuthor,
                                style = LegadoTheme.typography.labelSmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReadingCalendarCard(
    state: ReadRecordOverviewUiState,
    loadBookCover: suspend (String, String) -> String?,
    horizontalPadding: Dp? = null,
) {
    val currentMonth = YearMonth.from(state.referenceDate)
    val daysInMonth = currentMonth.lengthOfMonth()
    val firstDayOfMonth = currentMonth.atDay(1)
    val firstDayOfWeek = firstDayOfMonth.dayOfWeek.value % 7 // 0 for Sunday

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .adaptiveHorizontalPadding(vertical = 8.dp, horizontal = horizontalPadding)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AppText(stringResource(R.string.reading_calendar), style = LegadoTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth()) {
                val days = listOf("日", "一", "二", "三", "四", "五", "六")
                days.forEach { day ->
                    AppText(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = LegadoTheme.typography.labelSmall
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))

            val totalCells = ((daysInMonth + firstDayOfWeek + 6) / 7) * 7
            for (i in 0 until totalCells step 7) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (j in 0 until 7) {
                        val cellIndex = i + j
                        val dayOfMonth = cellIndex - firstDayOfWeek + 1
                        
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.75f)
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (dayOfMonth in 1..daysInMonth) {
                                val date = currentMonth.atDay(dayOfMonth)
                                CalendarDayCell(date, state, loadBookCover)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarDayCell(
    date: LocalDate,
    state: ReadRecordOverviewUiState,
    loadBookCover: suspend (String, String) -> String?,
) {
    val topBook = state.dailyTopBook[date]
    var coverPath by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(topBook) {
        topBook?.let { (name, author) ->
            coverPath = loadBookCover(name, author)
        }
    }
    val dayDescription = if (topBook != null) {
        stringResource(
            R.string.a11y_reading_calendar_day_with_book,
            date.toString(),
            topBook.first,
            topBook.second
        )
    } else {
        stringResource(R.string.a11y_reading_calendar_day_empty, date.toString())
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(LegadoTheme.colorScheme.surfaceVariant)
            .semantics {
                contentDescription = dayDescription
            },
        contentAlignment = Alignment.Center
    ) {
        if (topBook != null) {
            CoilBookCover(
                name = topBook.first,
                author = topBook.second,
                path = coverPath,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.4f)
            )
        }
        
        AppText(
            text = date.dayOfMonth.toString(),
            style = LegadoTheme.typography.bodySmall,
            fontWeight = if (topBook != null) FontWeight.Bold else FontWeight.Normal,
            color = if (topBook != null) LegadoTheme.colorScheme.primary else LegadoTheme.colorScheme.onSurface
        )
    }
}
