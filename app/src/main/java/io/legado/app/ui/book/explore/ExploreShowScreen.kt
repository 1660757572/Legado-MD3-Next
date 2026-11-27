package io.legado.app.ui.book.explore

import android.annotation.SuppressLint
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.text.AppText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.data.entities.SearchBook
import io.legado.app.domain.model.BookShelfState
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.widget.components.AppPullToRefresh
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.LoadMoreFooter
import io.legado.app.ui.widget.components.book.SearchBookGridItem
import io.legado.app.ui.widget.components.book.SearchBookListItem
import io.legado.app.ui.widget.components.book.SearchBookPreviewSheet
import io.legado.app.ui.widget.components.conflict.BookshelfConflictSheet
import io.legado.app.ui.widget.components.explore.ExploreKindSelectSheet
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.CompactClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactSliderSettingItem
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarScrollBehavior
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.ui.widget.components.topbar.TopBarTextActionButton
import io.legado.app.utils.toastOnUi
import org.koin.androidx.compose.koinViewModel
import splitties.init.appCtx

private enum class BookFilterState(val id: Int) {
    SHOW_ALL(0),
    HIDE_IN_SHELF(1),
    HIDE_SAME_NAME_AUTHOR(2),
    SHOW_NOT_IN_SHELF_ONLY(3);

    companion object {
        fun fromId(id: Int) = entries.getOrElse(id) { SHOW_ALL }
    }
}

@SuppressLint("LocalContextConfigurationRead", "ConfigurationScreenWidthHeight")
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class
)
@Composable
fun ExploreShowRouteScreen(
    viewModel: ExploreShowViewModel = koinViewModel(),
    scrollToTopRequest: Long = 0L,
    onScrollToTopRequestHandled: (Long) -> Unit = {},
    title: String = "",
    onBack: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    embeddedInMain: Boolean = false,
    embeddedPadding: PaddingValues = PaddingValues(0.dp),
    embeddedScrollBehavior: GlassTopAppBarScrollBehavior? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ExploreShowEffect.OpenBookInfo -> onBookClick(
                    SearchBook(
                        name = effect.name,
                        author = effect.author,
                        bookUrl = effect.bookUrl,
                        origin = effect.origin ?: "",
                        coverUrl = effect.coverPath,
                    ),
                    effect.sharedCoverKey,
                )

                is ExploreShowEffect.ShowMessage -> appCtx.toastOnUi(effect.message)
            }
        }
    }

    ExploreShowScreen(
        state = state,
        scrollToTopRequest = scrollToTopRequest,
        onScrollToTopRequestHandled = onScrollToTopRequestHandled,
        onIntent = viewModel::onIntent,
        title = title,
        onBack = onBack,
        onBookClick = onBookClick,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        embeddedInMain = embeddedInMain,
        embeddedPadding = embeddedPadding,
        embeddedScrollBehavior = embeddedScrollBehavior,
    )
}

@SuppressLint("LocalContextConfigurationRead", "ConfigurationScreenWidthHeight")
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class
)
@Composable
fun ExploreShowScreen(
    state: ExploreShowUiState,
    scrollToTopRequest: Long = 0L,
    onScrollToTopRequestHandled: (Long) -> Unit = {},
    onIntent: (ExploreShowIntent) -> Unit,
    title: String = "",
    onBack: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    embeddedInMain: Boolean = false,
    embeddedPadding: PaddingValues = PaddingValues(0.dp),
    embeddedScrollBehavior: GlassTopAppBarScrollBehavior? = null,
) {

    var previewBook by remember { mutableStateOf<SearchBook?>(null) }
    var previewSharedCoverKey by remember { mutableStateOf<String?>(null) }
    var showJumpPageDialog by remember { mutableStateOf(false) }
    var jumpPageInput by remember { mutableStateOf("") }
    val isLandscape =
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val activeGridCount =
        if (isLandscape) state.landscapeGridCount else state.portraitGridCount
    LaunchedEffect(isLandscape) {
        onIntent(ExploreShowIntent.SetGridOrientation(isLandscape))
    }

    val filterStateId = state.filterStateId
    val books = remember(state.books, filterStateId) {
        val filter = BookFilterState.fromId(filterStateId)
        when (filter) {
            BookFilterState.SHOW_ALL -> state.books
            BookFilterState.HIDE_IN_SHELF -> state.books.filter { it.shelfState != BookShelfState.IN_SHELF }
            BookFilterState.HIDE_SAME_NAME_AUTHOR -> state.books.filter { it.shelfState != BookShelfState.SAME_NAME_AUTHOR }
            BookFilterState.SHOW_NOT_IN_SHELF_ONLY -> state.books.filter { it.shelfState == BookShelfState.NOT_IN_SHELF }
        }
    }
    val listState = rememberLazyListState()
    val gridState = rememberLazyStaggeredGridState()
    val defaultScrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val scrollBehavior = embeddedScrollBehavior ?: defaultScrollBehavior
    val isGridMode = state.layoutState == 1
    LaunchedEffect(scrollToTopRequest, isGridMode) {
        if (scrollToTopRequest > 0L) {
            if (isGridMode) {
                gridState.animateScrollToItem(0)
            } else {
                listState.animateScrollToItem(0)
            }
            onScrollToTopRequestHandled(scrollToTopRequest)
        }
    }
    val showLoadMoreFooter = !state.isRefreshing &&
        (state.isLoading || state.errorMsg != null || state.isEnd)
    val canLoadMore = state.books.isNotEmpty() &&
        !state.isLoading &&
        !state.isRefreshing &&
        !state.isEnd &&
        state.errorMsg == null
    val shouldLoadMore by remember(isGridMode) {
        derivedStateOf {
            if (isGridMode) {
                val total = gridState.layoutInfo.totalItemsCount
                val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                total > 0 && last >= total - 1
            } else {
                val total = listState.layoutInfo.totalItemsCount
                val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                total > 0 && last >= total - 3
            }
        }
    }

    LaunchedEffect(
        shouldLoadMore,
        isGridMode,
        canLoadMore,
        state.books.size,
    ) {
        if (shouldLoadMore && canLoadMore) {
            onIntent(ExploreShowIntent.LoadMore)
        }
    }

    // Auto-load next page when filter removes all books on the current page
    // but the ViewModel hasn't reached the end of data yet.
    LaunchedEffect(books.isEmpty(), state.isLoading, state.isEnd, state.books.size) {
        if (books.isEmpty() && !state.isLoading && !state.isEnd && state.books.isNotEmpty()) {
            onIntent(ExploreShowIntent.ForceLoadNext)
        }
    }

    LaunchedEffect(isGridMode) {
        if (isGridMode) {
            if (listState.firstVisibleItemIndex > 0) {
                gridState.scrollToItem(listState.firstVisibleItemIndex)
            }
        } else {
            if (gridState.firstVisibleItemIndex > 0) {
                listState.scrollToItem(gridState.firstVisibleItemIndex)
            }
        }
    }

    AppModalBottomSheet(
        show = state.sheet == ExploreShowSheet.GridCount,
        onDismissRequest = { onIntent(ExploreShowIntent.DismissSheet) }
    ) {
        CompactClickableSettingItem(
            title = stringResource(R.string.layout_mode),
            description = stringResource(
                if (isGridMode) R.string.layout_mode_grid else R.string.layout_mode_list
            ),
            imageVector = Icons.Default.GridView,
            onClick = { onIntent(ExploreShowIntent.ToggleLayout) }
        )
        if (isGridMode) {
            Spacer(modifier = Modifier.height(8.dp))
            CompactSliderSettingItem(
                title = stringResource(R.string.a11y_grid_columns),
                value = activeGridCount.toFloat(),
                valueRange = 1f..10f,
                steps = 8,
                imageVector = Icons.Default.GridView,
                onValueChange = {
                    onIntent(
                        ExploreShowIntent.SaveGridCount(
                            count = it.toInt().coerceIn(1, 10),
                            landscape = isLandscape,
                        )
                    )
                }
            )
            CompactClickableSettingItem(
                title = "封面样式",
                description = when (state.exploreGridStyle) {
                    1 -> "紧凑"
                    2 -> "仅封面"
                    else -> "封面 + 标题"
                },
                imageVector = Icons.Default.GridView,
                onClick = {
                    onIntent(
                        ExploreShowIntent.SaveGridVisual(
                            gridStyle = (state.exploreGridStyle + 1) % 3,
                        )
                    )
                }
            )
            if (state.exploreGridStyle != 2) {
                CompactClickableSettingItem(
                    title = "标题字号",
                    description = if (state.exploreTitleSmallFont) "小字号" else "标准",
                    imageVector = Icons.Default.GridView,
                    onClick = {
                        onIntent(
                            ExploreShowIntent.SaveGridVisual(
                                titleSmallFont = !state.exploreTitleSmallFont,
                            )
                        )
                    }
                )
                CompactClickableSettingItem(
                    title = "标题对齐",
                    description = if (state.exploreTitleCenter) "居中" else "靠左",
                    imageVector = Icons.Default.GridView,
                    onClick = {
                        onIntent(
                            ExploreShowIntent.SaveGridVisual(
                                titleCenter = !state.exploreTitleCenter,
                            )
                        )
                    }
                )
                CompactSliderSettingItem(
                    title = "标题行数",
                    value = state.exploreTitleMaxLines.toFloat(),
                    valueRange = 1f..3f,
                    steps = 1,
                    imageVector = Icons.Default.GridView,
                    onValueChange = {
                        onIntent(
                            ExploreShowIntent.SaveGridVisual(
                                titleMaxLines = it.toInt().coerceIn(1, 3),
                            )
                        )
                    }
                )
            }
            CompactClickableSettingItem(
                title = "封面阴影",
                description = if (state.exploreCoverShadow) "开启" else "关闭",
                imageVector = Icons.Default.GridView,
                onClick = {
                    onIntent(
                        ExploreShowIntent.SaveGridVisual(
                            coverShadow = !state.exploreCoverShadow,
                        )
                    )
                }
            )
            if (state.exploreCoverShadow) {
                CompactSliderSettingItem(
                    title = "阴影强度",
                    value = state.exploreCoverShadowStrength.toFloat(),
                    valueRange = 0f..80f,
                    steps = 7,
                    imageVector = Icons.Default.GridView,
                    onValueChange = {
                        onIntent(
                            ExploreShowIntent.SaveGridVisual(
                                coverShadowStrength = it.toInt(),
                            )
                        )
                    }
                )
            }
            CompactSliderSettingItem(
                title = "封面圆角",
                value = state.exploreCoverCorner,
                valueRange = 0f..24f,
                steps = 11,
                imageVector = Icons.Default.GridView,
                onValueChange = {
                    onIntent(
                        ExploreShowIntent.SaveGridVisual(
                            coverCorner = it,
                        )
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

    }

    ExploreKindSelectSheet(
        show = state.sheet == ExploreShowSheet.KindSelect,
        onDismissRequest = { onIntent(ExploreShowIntent.DismissSheet) },
        sourceUrl = state.sourceUrl,
        onSelected = { selectedKinds ->
            selectedKinds.firstOrNull()?.let { kind ->
                onIntent(ExploreShowIntent.SwitchKind(kind))
            }
        }
    )

    BookshelfConflictSheet(
        conflict = state.bookshelfConflict,
        isResolving = state.isResolvingBookshelfConflict,
        onDismissRequest = { onIntent(ExploreShowIntent.DismissBookshelfConflict) },
        onOpenExistingBook = { onIntent(ExploreShowIntent.OpenBookshelfConflictBook(it)) },
        onCoexist = { existingBookUrl, options ->
            onIntent(ExploreShowIntent.CoexistWithBookshelfConflict(existingBookUrl, options))
        },
        onMigrate = { existingBookUrl, options ->
            onIntent(ExploreShowIntent.MigrateBookshelfConflict(existingBookUrl, options))
        },
    )

    val resultContent: @Composable (PaddingValues) -> Unit = { paddingValues ->
        AppPullToRefresh(
            modifier = Modifier.fillMaxSize(),
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(ExploreShowIntent.Refresh) },
            topPadding = paddingValues.calculateTopPadding(),
            scrollBehavior = scrollBehavior
        ) {
            Crossfade(
                targetState = isGridMode,
                animationSpec = tween(250),
                label = "LayoutCrossfade"
            ) { isGrid ->
                if (isGrid) {
                    LazyVerticalStaggeredGrid(
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        columns = StaggeredGridCells.Fixed(activeGridCount),
                        contentPadding = PaddingValues(
                            top = paddingValues.calculateTopPadding() + 12.dp,
                            bottom = paddingValues.calculateBottomPadding() +
                                if (embeddedInMain) 108.dp.coerceAtLeast(LocalBottomOverlayPadding.current) else 12.dp,
                            start = 12.dp,
                            end = 12.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalItemSpacing = 8.dp
                    ) {
                        staggeredItemsIndexed(
                            items = books,
                            key = { index, item -> "${item.book.bookUrl}:$index" }
                        ) { index, item ->
                            val sharedCoverKey = bookCoverSharedElementKey(
                                item.book.bookUrl,
                                "explore:grid:$index"
                            )
                            ExploreBookGridItem(
                                book = item.book,
                                shelfState = item.shelfState,
                                onClick = {
                                    onIntent(
                                        ExploreShowIntent.OpenBook(
                                            item.book,
                                            sharedCoverKey
                                        )
                                    )
                                },
                                onLongClick = { book, coverKey ->
                                    previewBook = book
                                    previewSharedCoverKey = coverKey
                                },
                                modifier = Modifier.animateItem(),
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                sharedCoverKey = sharedCoverKey,
                                gridStyle = state.exploreGridStyle,
                                titleCenter = state.exploreTitleCenter,
                                titleSmallFont = state.exploreTitleSmallFont,
                                titleMaxLines = state.exploreTitleMaxLines,
                                coverShadow = state.exploreCoverShadow,
                                coverShadowStrength = state.exploreCoverShadowStrength,
                                coverCornerRadius = state.exploreCoverCorner.dp,
                            )
                        }

                        if (showLoadMoreFooter) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                ExploreShowLoadMoreFooter(
                                    state = state,
                                    onRetry = { onIntent(ExploreShowIntent.LoadMore) },
                                    onLoadMore = { onIntent(ExploreShowIntent.ForceLoadNext) },
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(
                            top = paddingValues.calculateTopPadding(),
                            bottom = paddingValues.calculateBottomPadding() +
                                if (embeddedInMain) 108.dp.coerceAtLeast(LocalBottomOverlayPadding.current) else 16.dp
                        )
                    ) {
                        itemsIndexed(
                            items = books,
                            key = { index, item -> "${item.book.bookUrl}:$index" }
                        ) { index, item ->
                            val sharedCoverKey = bookCoverSharedElementKey(
                                item.book.bookUrl,
                                "explore:list:$index"
                            )
                            ExploreBookItem(
                                book = item.book,
                                shelfState = item.shelfState,
                                onClick = {
                                    onIntent(
                                        ExploreShowIntent.OpenBook(
                                            item.book,
                                            sharedCoverKey
                                        )
                                    )
                                },
                                onLongClick = { book, coverKey ->
                                    previewBook = book
                                    previewSharedCoverKey = coverKey
                                },
                                modifier = Modifier.animateItem(),
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                sharedCoverKey = sharedCoverKey,
                            )
                        }

                        if (showLoadMoreFooter) {
                            item {
                                ExploreShowLoadMoreFooter(
                                    state = state,
                                    onRetry = { onIntent(ExploreShowIntent.LoadMore) },
                                    onLoadMore = { onIntent(ExploreShowIntent.ForceLoadNext) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (embeddedInMain) {
        resultContent(embeddedPadding)
    } else {
        AppScaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                GlassMediumFlexibleTopAppBar(
                    title = state.selectedKindTitle ?: title,
                    navigationIcon = { TopBarNavigationButton(onClick = onBack) },
                    actions = {
                        // 列表 / 网格切换与列数都收进同一个 sheet，顶栏只留一个入口。
                        TopBarActionButton(
                            onClick = {
                                onIntent(ExploreShowIntent.ShowSheet(ExploreShowSheet.GridCount))
                            },
                            imageVector = Icons.Default.GridView,
                            contentDescription = stringResource(R.string.a11y_switch_layout)
                        )
                        TopBarActionButton(
                            onClick = { onIntent(ExploreShowIntent.ShowSheet(ExploreShowSheet.KindSelect)) },
                            imageVector = AppIcons.Filter,
                            contentDescription = stringResource(R.string.select_or_search_category)
                        )
                        if (state.canJumpPage) {
                            TopBarTextActionButton(
                                onClick = {
                                    jumpPageInput = state.currentPage.toString()
                                    showJumpPageDialog = true
                                },
                                text = state.currentPage.toString(),
                                contentDescription = stringResource(R.string.explore_jump_page),
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            }
        ) { paddingValues -> resultContent(paddingValues) }
    }

    if (showJumpPageDialog) {
        val jumpPage = jumpPageInput.toIntOrNull()
        AppAlertDialog(
            show = true,
            onDismissRequest = { showJumpPageDialog = false },
            title = stringResource(R.string.explore_jump_page),
            content = {
                AppTextField(
                    value = jumpPageInput,
                    onValueChange = { input ->
                        jumpPageInput = input.filter(Char::isDigit).take(4)
                    },
                    placeholder = { AppText(stringResource(R.string.explore_jump_page_hint)) },
                    placeholderText = stringResource(R.string.explore_jump_page_hint),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmEnabled = jumpPage != null && jumpPage >= 1,
            onConfirm = {
                if (jumpPage != null && jumpPage >= 1) {
                    onIntent(ExploreShowIntent.JumpToPage(jumpPage))
                }
                showJumpPageDialog = false
            },
        )
    }

    val previewShelfState = previewBook?.let { book ->
        books.find { it.book.bookUrl == book.bookUrl }?.shelfState
            ?: BookShelfState.NOT_IN_SHELF
    }
    SearchBookPreviewSheet(
        data = previewBook,
        shelfState = previewShelfState,
        sharedCoverKey = previewSharedCoverKey,
        onDismissRequest = { previewBook = null },
        onOpenDetail = { book, sharedCoverKey ->
            previewBook = null
            onBookClick(book, sharedCoverKey)
        },
        onAddToShelf = { book ->
            onIntent(ExploreShowIntent.AddToShelf(book))
        },
    )
}

@Composable
private fun ExploreShowLoadMoreFooter(
    state: ExploreShowUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    LoadMoreFooter(
        isLoading = state.isLoading,
        errorMsg = state.errorMsg,
        isEnd = state.isEnd,
        onRetry = onRetry,
        onLoadMore = onLoadMore,
        autoLoad = false,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreBookItem(
    book: SearchBook,
    shelfState: BookShelfState,
    onClick: () -> Unit,
    onLongClick: ((SearchBook, String?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
) {
    SearchBookListItem(
        book = book,
        shelfState = shelfState,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        sharedCoverKey = sharedCoverKey,
        adaptCoverAspectRatio = true,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreBookGridItem(
    book: SearchBook,
    onClick: () -> Unit,
    shelfState: BookShelfState,
    onLongClick: ((SearchBook, String?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
    gridStyle: Int = 0,
    titleCenter: Boolean = true,
    titleSmallFont: Boolean = false,
    titleMaxLines: Int = 2,
    coverShadow: Boolean = false,
    coverShadowStrength: Int = 40,
    coverCornerRadius: Dp = 4.dp,
) {
    SearchBookGridItem(
        book = book,
        shelfState = shelfState,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.padding(4.dp),
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        sharedCoverKey = sharedCoverKey,
        adaptCoverAspectRatio = true,
        coverCornerRadius = coverCornerRadius,
        showTitle = gridStyle != 2,
        titleCenter = titleCenter,
        titleSmallFont = titleSmallFont || gridStyle == 1,
        titleMaxLines = titleMaxLines,
        coverShadow = coverShadow,
        coverShadowStrength = coverShadowStrength,
    )
}
