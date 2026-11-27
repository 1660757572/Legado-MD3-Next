package io.legado.app.ui.main.home

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import io.legado.app.ui.widget.components.coui.appVerticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.SearchBook
import io.legado.app.domain.model.HomeDashboardSection
import io.legado.app.domain.model.MAX_DAILY_READING_GOAL_MINUTES
import io.legado.app.lib.permission.Permissions
import io.legado.app.lib.permission.PermissionsCompat
import io.legado.app.ui.config.backupConfig.BackupOptionSheet
import io.legado.app.ui.config.backupConfig.RestoreOptionSheet
import io.legado.app.ui.book.readRecord.HeatmapCard
import io.legado.app.ui.book.readRecord.component.ReadingTimeOfDayCard
import io.legado.app.domain.model.HomepageModuleType
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.main.homepage.HomepageFeedActions
import io.legado.app.ui.main.homepage.HomepageManageActions
import io.legado.app.ui.main.homepage.HomepageModuleFeed
import io.legado.app.ui.main.homepage.HomepageModuleManageSheet
import io.legado.app.ui.main.homepage.HomepageUiState
import io.legado.app.ui.main.homepage.HomepageViewModel
import io.legado.app.ui.main.homepage.modules.HomepageModuleSkeleton
import io.legado.app.ui.main.bookshelf.coverCornerShape
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.book.SearchBookPreviewSheet
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.button.series.SmallTonalButton
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.conflict.BookshelfConflictSheet
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.image.cover.BookshelfCover
import io.legado.app.ui.widget.components.menu.AppAction
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.menu.AppActionMenu
import io.legado.app.ui.widget.components.menu.AppChoiceDropdown
import io.legado.app.ui.widget.components.menu.AppChoiceOption
import io.legado.app.ui.widget.components.progressIndicator.AppContainedLoadingIndicator
import io.legado.app.ui.widget.components.settingItem.TinySwitchSettingItem
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import io.legado.app.utils.isContentScheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import io.legado.app.utils.sendToClip
import io.legado.app.utils.takePersistablePermissionSafely
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import ui.feice.mochi.basic.MochiProgressRing
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeRouteScreen(
    scrollToTopRequest: Long = 0L,
    onScrollToTopRequestHandled: (Long) -> Unit = {},
    onOpenBook: (Book) -> Unit,
    onNavigateToBookInfo: (
        name: String?,
        author: String?,
        bookUrl: String,
        origin: String?,
        coverPath: String?,
        sharedCoverKey: String?,
    ) -> Unit,
    onOpenExploreShow: (
        title: String?,
        sourceUrl: String,
        exploreUrl: String?,
    ) -> Unit,
    onOpenBackupSettings: () -> Unit,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: HomeViewModel = koinViewModel(),
    homepageViewModel: HomepageViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val homepageState by homepageViewModel.uiState.collectAsStateWithLifecycle()
    var previewBook by remember { mutableStateOf<SearchBook?>(null) }
    var previewSharedCoverKey by remember { mutableStateOf<String?>(null) }

    val feedActions = remember(homepageViewModel, onNavigateToBookInfo, onOpenExploreShow) {
        HomepageFeedActions(
            onModuleHeaderClick = { sourceUrl, exploreUrl, title ->
                onOpenExploreShow(title, sourceUrl, exploreUrl)
            },
            onRetryModule = homepageViewModel::retryModule,
            onLoadMoreModule = homepageViewModel::loadMoreModule,
            onBookClick = { book: SearchBook, sharedCoverKey: String? ->
                onNavigateToBookInfo(
                    book.name,
                    book.author,
                    book.bookUrl,
                    book.origin,
                    book.coverUrl,
                    sharedCoverKey,
                )
            },
            onKindUrlClick = homepageViewModel::onKindUrlClick,
            onRefreshButtonGroup = homepageViewModel::refreshButtonGroup,
        )
    }
    val manageActions = remember(homepageViewModel) {
        HomepageManageActions(
            onToggleSet = { url, isEnabled ->
                homepageViewModel.toggleSourceFilter(url, isEnabled)
            },
            onGetSourceModules = { url, setId ->
                homepageViewModel.getSourceModules(url, setId)
            },
            onSyncSourceModules = { homepageViewModel.syncSourceModules(it) },
            onToggleModule = { id, visible ->
                homepageViewModel.setModuleVisible(id, visible)
            },
            onJoinModule = { sourceUrl, targetSetId, def ->
                homepageViewModel.joinModule(sourceUrl, targetSetId, def)
            },
            onAddCustomModule = { sourceUrl, targetSetId, def ->
                homepageViewModel.addCustomModule(sourceUrl, targetSetId, def)
            },
            onAddButtonGroupFromKinds = { sourceUrl, targetSetId, title, kinds ->
                homepageViewModel.addButtonGroupFromKinds(sourceUrl, targetSetId, title, kinds)
            },
            onAddRankingFromKinds = { sourceUrl, targetSetId, title, type, kinds ->
                homepageViewModel.addRankingFromKinds(
                    sourceUrl,
                    targetSetId,
                    title,
                    type,
                    kinds
                )
            },
            onGetExploreKinds = { homepageViewModel.getSourceExploreKinds(it) },
            onUpdateModule = { globalId, def ->
                homepageViewModel.updateModule(globalId, def)
            },
            onDeleteModule = { homepageViewModel.deleteModule(it) },
            onReorderModules = { homepageViewModel.reorderJoinedModules(it) },
            onReorderSets = { homepageViewModel.reorderCustomSets(it) },
            onSetCustomSetTitle = { id, title ->
                homepageViewModel.setModuleCustomSetTitle(id, title)
            },
            onCreateCustomSet = { homepageViewModel.createCustomSet(it) },
            onRenameCustomSet = { id, name ->
                homepageViewModel.renameCustomSet(id, name)
            },
            onDeleteCustomSet = { homepageViewModel.deleteCustomSet(it) },
            onAssignModuleToCustomSet = { id, setId ->
                homepageViewModel.assignModuleToCustomSet(id, setId)
            },
        )
    }

    var pendingBackupDestination by remember {
        mutableStateOf<HomeBackupDestination?>(null)
    }
    val backupDirectoryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val destination = pendingBackupDestination
        pendingBackupDestination = null
        if (uri != null && destination != null) {
            uri.takePersistablePermissionSafely(context)
            val path = if (uri.isContentScheme()) {
                uri.toString()
            } else {
                uri.path.orEmpty()
            }
            if (path.isNotEmpty()) {
                viewModel.onIntent(
                    HomeIntent.BackupDirectorySelected(
                        destination = destination,
                        path = path,
                    )
                )
            }
        }
    }
    val restoreFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let {
            viewModel.onIntent(HomeIntent.RestoreLocalFileSelected(it.toString()))
        }
    }

    LaunchedEffect(viewModel, context) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is HomeEffect.OpenBook -> onOpenBook(effect.book)
                HomeEffect.OpenBackupSettings -> onOpenBackupSettings()
                is HomeEffect.SelectBackupDirectory -> {
                    pendingBackupDestination = effect.destination
                    runCatching { backupDirectoryLauncher.launch(null) }
                }

                is HomeEffect.RequestBackupStoragePermission -> {
                    PermissionsCompat.Builder()
                        .addPermissions(*Permissions.Group.STORAGE)
                        .rationale(R.string.tip_perm_request_storage)
                        .onGranted {
                            viewModel.onIntent(
                                HomeIntent.BackupDirectorySelected(
                                    destination = effect.destination,
                                    path = effect.path,
                                )
                            )
                        }
                        .request()
                }

                HomeEffect.SelectRestoreFile -> {
                    restoreFileLauncher.launch(arrayOf("application/zip"))
                }

                is HomeEffect.ShowMessage -> {
                    val message = buildString {
                        append(context.getString(effect.messageRes))
                        effect.detail?.takeIf { it.isNotBlank() }?.let {
                            append('\n')
                            append(it)
                        }
                    }
                    context.toastOnUi(message)
                }
            }
        }
    }

    LaunchedEffect(homepageViewModel) {
        homepageViewModel.effects.collectLatest { effect ->
            when (effect) {
                is io.legado.app.ui.main.homepage.HomepageEffect.NavigateToBookInfo ->
                    onNavigateToBookInfo(
                        effect.name,
                        effect.author,
                        effect.bookUrl,
                        effect.origin,
                        effect.coverPath,
                        effect.sharedCoverKey,
                    )

                is io.legado.app.ui.main.homepage.HomepageEffect.NavigateToExploreShow ->
                    onOpenExploreShow(effect.title, effect.sourceUrl, effect.exploreUrl)

                is io.legado.app.ui.main.homepage.HomepageEffect.ShowSnackbar -> {}
            }
        }
    }

    HomeScreen(
        state = state,
        homepageState = homepageState,
        scrollToTopRequest = scrollToTopRequest,
        onScrollToTopRequestHandled = onScrollToTopRequestHandled,
        homepageFeedActions = feedActions,
        homepageManageActions = manageActions,
        onIntent = viewModel::onIntent,
        onRefreshHomepage = homepageViewModel::onRefresh,
        onToggleHomepageManage = homepageViewModel::toggleManageMode,
        onNavigateToReadRecord = onNavigateToReadRecord,
        onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
        onOpenBookInfo = { book ->
            // 与阅读页同一个封面共享元素契约：点轮播进详情，不绕过详情直接开读
            onNavigateToBookInfo(
                book.name,
                book.author,
                book.bookUrl,
                book.origin,
                book.coverPath,
                homeCarouselCoverKey(book.bookUrl),
            )
        },
        onHomepageBookLongClick = { book, sharedCoverKey ->
            previewBook = book
            previewSharedCoverKey = sharedCoverKey
        },
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )

    SearchBookPreviewSheet(
        data = previewBook,
        shelfState = previewBook?.let { homepageViewModel.getCurrentBookShelfState(it) },
        sharedCoverKey = previewSharedCoverKey,
        onDismissRequest = { previewBook = null },
        onOpenDetail = { book, sharedCoverKey ->
            previewBook = null
            onNavigateToBookInfo(
                book.name,
                book.author,
                book.bookUrl,
                book.origin,
                book.coverUrl,
                sharedCoverKey,
            )
        },
        onAddToShelf = { book ->
            homepageViewModel.onAddToShelf(book)
        },
    )

    BookshelfConflictSheet(
        conflict = homepageState.bookshelfConflict,
        isResolving = homepageState.isResolvingBookshelfConflict,
        onDismissRequest = homepageViewModel::dismissBookshelfConflict,
        onOpenExistingBook = homepageViewModel::openBookshelfConflictBook,
        onCoexist = homepageViewModel::coexistWithBookshelfConflict,
        onMigrate = homepageViewModel::migrateBookshelfConflict,
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalSharedTransitionApi::class,
)
@Composable
fun HomeScreen(
    state: HomeUiState,
    homepageState: HomepageUiState,
    scrollToTopRequest: Long = 0L,
    onScrollToTopRequestHandled: (Long) -> Unit = {},
    homepageFeedActions: HomepageFeedActions,
    homepageManageActions: HomepageManageActions,
    onIntent: (HomeIntent) -> Unit,
    onRefreshHomepage: () -> Unit,
    onToggleHomepageManage: () -> Unit,
    onNavigateToReadRecord: () -> Unit = {},
    onNavigateToReadRecordOverview: () -> Unit = {},
    onOpenBookInfo: (HomeCarouselBookUi) -> Unit = {},
    onHomepageBookLongClick: (SearchBook, String?) -> Unit = { _, _ -> },
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val selectedSets = remember(homepageState.manageState.sets) {
        homepageState.manageState.sets.filter { it.isSelected }
    }
    // 首次进入时书源集和模块是异步加载的，不能让“未选择任何书源集”先闪一下。
    // 启动后的短窗口内先铺骨架；任一数据到达或 1.5s 兜底后立即切到真实内容。
    var homepageBootstrapping by remember { mutableStateOf(true) }
    LaunchedEffect(homepageState.modules, selectedSets) {
        if (homepageState.modules.isNotEmpty() || selectedSets.isNotEmpty()) {
            homepageBootstrapping = false
        }
    }
    LaunchedEffect(Unit) {
        delay(1500)
        homepageBootstrapping = false
    }
    val pagerState = rememberPagerState(pageCount = {
        selectedSets.size.coerceAtLeast(1)
    })

    var errorMessage by remember { mutableStateOf<String?>(null) }

    val currentPageSourceName by remember(selectedSets, pagerState) {
        derivedStateOf { selectedSets.getOrNull(pagerState.currentPage)?.sourceName }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                val url = selectedSets.getOrNull(page)?.sourceUrl ?: return@collect
                onIntent(HomeIntent.SelectSourceSet(url))
            }
    }

    LaunchedEffect(state.selectedSourceSetUrl, pagerState) {
        val targetUrl = state.selectedSourceSetUrl ?: return@LaunchedEffect
        val targetIndex = selectedSets.indexOfFirst { it.sourceUrl == targetUrl }
        if (targetIndex >= 0 && targetIndex != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetIndex)
        }
    }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.home),
                subtitle = currentPageSourceName,
                scrollBehavior = scrollBehavior,
                actions = {
                    // 「首页模块」在首页组件里关掉后，模块流与其管理入口一起隐藏。
                    if (state.homepageModulesEnabled) {
                        TopBarActionButton(
                            onClick = onToggleHomepageManage,
                            imageVector = AppIcons.Settings,
                            contentDescription = stringResource(R.string.homepage_module_manage),
                        )
                    }
                    AppActionMenu(
                        groups = persistentListOf(
                            AppActionGroup(
                                id = "home_actions",
                                actions = persistentListOf(
                                    AppAction(
                                        id = "refresh_homepage",
                                        label = stringResource(R.string.refresh),
                                        icon = Icons.Default.Refresh,
                                    ),
                                    AppAction(
                                        "dashboard_settings",
                                        stringResource(R.string.home_dashboard_settings),
                                    ),
                                ),
                            ),
                            AppActionGroup(
                                id = "home_pages",
                                actions = selectedSets.mapIndexed { index, source ->
                                    AppAction(
                                        id = "page:$index",
                                        label = source.sourceName,
                                        selected = index == pagerState.currentPage,
                                    )
                                }.toImmutableList(),
                            ),
                        ),
                        onAction = { id ->
                            when {
                                id == "refresh_homepage" -> onRefreshHomepage()
                                id == "dashboard_settings" ->
                                    onIntent(HomeIntent.DashboardSettingsClick)
                                id.startsWith("page:") -> {
                                    val index = id.removePrefix("page:").toIntOrNull()
                                    if (index != null && index in selectedSets.indices) {
                                        scope.launch { pagerState.animateScrollToPage(index) }
                                    }
                                }
                            }
                        },
                    ) {
                        AppIcon(
                            imageVector = AppIcons.MoreVert,
                            contentDescription = stringResource(R.string.more_menu),
                            modifier = this.modifier,
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        // 下拉刷新会和越界回弹抢手势，刷新入口改由右上角更多菜单提供。
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val dashboardScrollState = rememberScrollState()
                LaunchedEffect(scrollToTopRequest) {
                    if (scrollToTopRequest > 0L) {
                        dashboardScrollState.animateScrollTo(0)
                        onScrollToTopRequestHandled(scrollToTopRequest)
                    }
                }
                val moduleNestedScrollConnection = remember(dashboardScrollState) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            return if (available.y >= 0f) {
                                Offset.Zero
                            } else {
                                val consumed = dashboardScrollState.dispatchRawDelta(-available.y)
                                Offset(0f, -consumed)
                            }
                        }

                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            return if (available.y <= 0f) {
                                Offset.Zero
                            } else {
                                val c = dashboardScrollState.dispatchRawDelta(-available.y)
                                Offset(0f, -c)
                            }
                        }
                    }
                }
                val viewportHeight = maxHeight
                val hasDashboard = state.visibleSections.isNotEmpty()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .appVerticalScroll(dashboardScrollState),
                ) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(paddingValues.calculateTopPadding() + 8.dp),
                    )
                    if (hasDashboard) {
                        HomeDashboardContent(
                            state = state,
                            onIntent = onIntent,
                            onNavigateToReadRecord = onNavigateToReadRecord,
                            onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
                            onOpenBookInfo = onOpenBookInfo,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }

                    // 「首页模块」关闭时不显示模块流，首页只保留上面的组件区。
                    if (state.homepageModulesEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(viewportHeight),
                        ) {
                            if (homepageBootstrapping) {
                                HomepageStartupSkeleton(
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (selectedSets.isEmpty() && homepageState.modules.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AppText(
                                        stringResource(R.string.homepage_no_source_sets_selected)
                                    )
                                }
                            } else if (selectedSets.isEmpty()) {
                                // 书源集还没到、但模块已经加载：先直接展示全部模块，不再
                                // 让空态插在中间；等书源集到达后再切回按集分页。
                                HomepageModuleFeed(
                                    modules = homepageState.modules,
                                    actions = homepageFeedActions,
                                    modifier = Modifier.fillMaxSize(),
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    onBookLongClick = onHomepageBookLongClick,
                                    onErrorClick = { errorMessage = it },
                                )
                            } else {
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .nestedScroll(moduleNestedScrollConnection),
                                    key = { index ->
                                        selectedSets.getOrNull(index)?.sourceUrl ?: index
                                    },
                                ) { pageIndex ->
                                    val source = selectedSets.getOrNull(pageIndex)
                                    val sourceModules =
                                        remember(homepageState.modules, source) {
                                            homepageState.modules.filter { module ->
                                                if (source?.isCustomSet == true) {
                                                    val setId = HomepageViewModel
                                                        .customSetIdFromUrl(source.sourceUrl)
                                                    module.customSetId == setId
                                                } else {
                                                    module.sourceUrl == source?.sourceUrl
                                                }
                                            }
                                        }
                                    HomepageModuleFeed(
                                        modules = sourceModules,
                                        actions = homepageFeedActions,
                                        modifier = Modifier.fillMaxSize(),
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        onBookLongClick = onHomepageBookLongClick,
                                        onErrorClick = { errorMessage = it },
                                    )
                                }
                            }
                        }
                    }
                    // 「首页模块」关闭时下面没有模块流撑高度，必须自己补一段底部留白，
                    // 否则最后一个组件会被悬浮胶囊底栏压住。
                    if (!state.homepageModulesEnabled) {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp.coerceAtLeast(LocalBottomOverlayPadding.current)),
                        )
                    }
                }

            }
        }

        HomepageModuleManageSheet(
            data = if (homepageState.isManageMode) Unit else null,
            onDismissRequest = onToggleHomepageManage,
            state = homepageState.manageState,
            actions = homepageManageActions,
        )

        HomeDialogs(
            dialog = state.activeDialog,
            onIntent = onIntent,
        )
        HomeSheets(
            sheet = state.activeSheet,
            sections = state.visibleSections,
            homepageModulesEnabled = state.homepageModulesEnabled,
            carouselAutoPlay = state.carouselAutoPlay,
            carouselStyle = state.carouselStyle,
            recentProgressStyle = state.recentProgressStyle,
            dashboardLongPressEditEnabled = state.dashboardLongPressEditEnabled,
            onIntent = onIntent,
        )
        AppAlertDialog(
            data = errorMessage,
            onDismissRequest = { errorMessage = null },
            title = stringResource(R.string.error_details),
            confirmText = stringResource(R.string.copy_text),
            onConfirm = { message ->
                context.sendToClip(message)
                errorMessage = null
            },
            dismissText = stringResource(R.string.close),
            onDismiss = { errorMessage = null },
            content = { message ->
                SelectionContainer {
                    AppText(
                        text = message,
                        style = LegadoTheme.typography.bodyMedium,
                        modifier = Modifier
                            .heightIn(max = 400.dp)
                            .appVerticalScroll(rememberScrollState()),
                    )
                }
            },
        )
    }
}

@Composable
private fun HomeDashboardContent(
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    // 统计卡两张并排，只占一个位置：用第一次出现的统计段代表整行。
    val slots = buildList {
        var statisticRowAdded = false
        state.visibleSections.forEach { section ->
            when (section) {
                in STATISTIC_DASHBOARD_SECTIONS -> if (!statisticRowAdded) {
                    statisticRowAdded = true
                    add(HomeDashboardSection.TotalReadBooks)
                }

                else -> add(section)
            }
        }
    }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    var dashboardEditMode by remember(isLandscape) { mutableStateOf(false) }

    if (isLandscape && slots.size > 1) {
        // 横屏按内容高度贪心分列：每个卡片放进当前较矮的一列，避免左右高度差过大。
        val columns = remember(slots) { dashboardColumns(slots) }
        val moveToColumn: (HomeDashboardSection, Boolean) -> Unit = { section, toLeft ->
            dashboardInsertionIndexForColumn(slots, section, toLeft)?.let { target ->
                val from = slots.indexOf(section)
                if (from >= 0 && target != from) {
                    onIntent(HomeIntent.MoveSection(section, target - from))
                }
            }
        }
        Column(modifier = modifier) {
            if (dashboardEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(LegadoTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = stringResource(R.string.home_dashboard_edit_mode),
                            style = LegadoTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        AppText(
                            text = stringResource(R.string.home_dashboard_edit_hint),
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AppText(
                        text = stringResource(R.string.home_dashboard_edit_done),
                        style = LegadoTheme.typography.bodyMedium,
                        color = LegadoTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { dashboardEditMode = false }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                HomeDashboardColumn(
                    slots = columns.first,
                    state = state,
                    onIntent = onIntent,
                    onNavigateToReadRecord = onNavigateToReadRecord,
                    onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
                    onOpenBookInfo = onOpenBookInfo,
                    modifier = Modifier.weight(1f),
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    editMode = dashboardEditMode,
                    longPressEditEnabled = state.dashboardLongPressEditEnabled,
                    onEnterEdit = { dashboardEditMode = true },
                    onMoveToColumn = moveToColumn,
                )
                HomeDashboardColumn(
                    slots = columns.second,
                    state = state,
                    onIntent = onIntent,
                    onNavigateToReadRecord = onNavigateToReadRecord,
                    onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
                    onOpenBookInfo = onOpenBookInfo,
                    modifier = Modifier.weight(1f),
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    editMode = dashboardEditMode,
                    longPressEditEnabled = state.dashboardLongPressEditEnabled,
                    onEnterEdit = { dashboardEditMode = true },
                    onMoveToColumn = moveToColumn,
                )
            }
        }
    } else {
        Column(modifier = modifier) {
            if (dashboardEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(LegadoTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = stringResource(R.string.home_dashboard_edit_mode),
                            style = LegadoTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        AppText(
                            text = stringResource(R.string.home_dashboard_edit_hint),
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AppText(
                        text = stringResource(R.string.home_dashboard_edit_done),
                        style = LegadoTheme.typography.bodyMedium,
                        color = LegadoTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { dashboardEditMode = false }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                slots.forEach { section ->
                    key(section) {
                        HomeDashboardEditableSlot(
                            section = section,
                            editMode = dashboardEditMode,
                            longPressEditEnabled = state.dashboardLongPressEditEnabled,
                            onEnterEdit = { dashboardEditMode = true },
                            onMove = { movedSection, offset ->
                                onIntent(HomeIntent.MoveSection(movedSection, offset))
                            },
                            onMoveToColumn = { _, _ -> },
                        ) {
                            HomeDashboardSlotContent(
                                section = section,
                                state = state,
                                onIntent = onIntent,
                                onNavigateToReadRecord = onNavigateToReadRecord,
                                onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
                                onOpenBookInfo = onOpenBookInfo,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDashboardColumn(
    slots: List<HomeDashboardSection>,
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    editMode: Boolean = false,
    longPressEditEnabled: Boolean = false,
    onEnterEdit: () -> Unit = {},
    onMoveToColumn: (HomeDashboardSection, Boolean) -> Unit = { _, _ -> },
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        slots.forEach { section ->
            key(section) {
                HomeDashboardEditableSlot(
                    section = section,
                    editMode = editMode,
                    longPressEditEnabled = longPressEditEnabled,
                    onEnterEdit = onEnterEdit,
                    onMove = { movedSection, offset ->
                        onIntent(HomeIntent.MoveSection(movedSection, offset))
                    },
                    onMoveToColumn = onMoveToColumn,
                ) {
                    HomeDashboardSlotContent(
                        section = section,
                        state = state,
                        onIntent = onIntent,
                        onNavigateToReadRecord = onNavigateToReadRecord,
                        onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
                        onOpenBookInfo = onOpenBookInfo,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                }
            }
        }
    }
}

/**
 * 横屏长按进入编辑态；编辑态下按垂直拖动距离整体换位，横向拖动则换到另一列。
 *
 * 位移在松手时一次提交（[HomeViewModel.moveSection] 本身支持任意 offset），
 * 避免每跨过一格就重新排列表导致手势被中断。
 */
@Composable
private fun HomeDashboardEditableSlot(
    section: HomeDashboardSection,
    editMode: Boolean,
    longPressEditEnabled: Boolean,
    onEnterEdit: () -> Unit,
    onMove: (HomeDashboardSection, Int) -> Unit,
    onMoveToColumn: (HomeDashboardSection, Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var accumulatedX by remember { mutableFloatStateOf(0f) }
    var accumulatedY by remember { mutableFloatStateOf(0f) }
    val verticalThresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    val horizontalThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
    val haptics = LocalHapticFeedback.current
    val currentEditMode by rememberUpdatedState(editMode)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (dragOffsetX != 0f || dragOffsetY != 0f) 1f else 0f)
            .graphicsLayer {
                translationX = dragOffsetX
                translationY = dragOffsetY
                val dragging = dragOffsetX != 0f || dragOffsetY != 0f
                scaleX = if (dragging) 1.02f else 1f
                scaleY = if (dragging) 1.02f else 1f
            }
            .pointerInput(longPressEditEnabled, section) {
                if (!longPressEditEnabled) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        if (!currentEditMode) {
                            // 不在拖动过程中切换编辑态：编辑头部和 Drag 徽标会触发整列重组，
                            // 进而取消当前 pointerInput 手势，第一次长按横拖就会丢事件。
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetX += dragAmount.x
                        dragOffsetY += dragAmount.y
                        accumulatedX += dragAmount.x
                        accumulatedY += dragAmount.y
                    },
                    onDragEnd = {
                        val horizontal = abs(accumulatedX)
                        val vertical = abs(accumulatedY)
                        if (horizontal > horizontalThresholdPx && horizontal > vertical) {
                            // 往左甩换到左列，往右甩换到右列；目标列与当前列相同时为空操作。
                            onMoveToColumn(section, accumulatedX < 0)
                        } else {
                            val steps = (accumulatedY / verticalThresholdPx).toInt()
                            if (steps != 0) onMove(section, steps)
                        }
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                        accumulatedX = 0f
                        accumulatedY = 0f
                        // 拖动结束后再进入编辑态；长按不拖动直接松手也会走到这里。
                        if (!currentEditMode) onEnterEdit()
                    },
                    onDragCancel = {
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                        accumulatedX = 0f
                        accumulatedY = 0f
                    },
                )
            },
    ) {
        content()
        if (editMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(LegadoTheme.colorScheme.primary.copy(alpha = 0.18f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                AppText(
                    text = stringResource(R.string.home_dashboard_edit_drag),
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun HomeDashboardSlotContent(
    section: HomeDashboardSection,
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    when (section) {
        HomeDashboardSection.RecentBook -> RecentBookCard(
            book = state.recentBook,
            progressStyle = state.recentProgressStyle,
            onClick = { onIntent(HomeIntent.RecentBookClick) },
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
        )

        HomeDashboardSection.BookCarousel -> if (state.carouselBooks.isNotEmpty()) {
            RandomBooksCarousel(
                books = state.carouselBooks,
                autoPlay = state.carouselAutoPlay,
                style = state.carouselStyle,
                // 轮播只做发现入口：点书进详情页，不直接跳阅读
                onBookClick = onOpenBookInfo,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
            )
        }

        HomeDashboardSection.TotalReadBooks,
        HomeDashboardSection.TotalReadTime,
        HomeDashboardSection.GoalStreak,
        HomeDashboardSection.GoalDays,
        HomeDashboardSection.FinishedBooks -> StatisticCardsRow(
            state = state,
            onNavigateToReadRecord = onNavigateToReadRecord,
            onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
        )

        HomeDashboardSection.ReadingTimeOfDay -> ReadingTimeOfDayCard(
            hourlyMillis = state.hourlyMillis,
            mostReadHour = state.mostReadHour,
            mostReadDayPart = state.mostReadDayPart,
            averageStartMinute = state.averageStartMinute,
            nightShare = state.nightShare,
            applyAdaptiveHorizontalPadding = false,
        )

        HomeDashboardSection.ReadingHeatmap -> HeatmapCard(
            dailyReadCounts = state.dailyReadCounts,
            dailyReadTimes = state.dailyReadTimes,
            applyAdaptiveHorizontalPadding = false,
        )

        HomeDashboardSection.RecentBooks -> if (state.recentBooks.isNotEmpty()) {
            RecentBooksSection(
                books = state.recentBooks,
                onBookClick = { url -> onIntent(HomeIntent.RecentHistoryBookClick(url)) },
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
            )
        }

        HomeDashboardSection.DailyGoal -> ReadingGoalCard(
            todayReadTimeMillis = state.todayReadTimeMillis,
            goalMinutes = state.dailyGoalMinutes,
            onClick = { onIntent(HomeIntent.ReadingGoalClick) },
        )

        HomeDashboardSection.WebDavBackup -> WebDavBackupCard(
            latestBackup = state.latestBackup,
            isLoading = state.isBackupLoading,
            isLoadError = state.isBackupLoadError,
            isActionRunning = state.isBackupActionRunning,
            onBackup = { onIntent(HomeIntent.BackupClick) },
            onRestore = { onIntent(HomeIntent.RestoreClick) },
            onOpenSettings = { onIntent(HomeIntent.BackupSettingsClick) },
            onRetry = { onIntent(HomeIntent.RetryBackupInfo) },
        )
    }
}

/** 首屏骨架：书源集/模块还没回来时先把首页模块区域占住，避免空态文案闪烁。 */
@Composable
private fun HomepageStartupSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomepageModuleSkeleton(
            type = HomepageModuleType.Banner,
            modifier = Modifier.fillMaxWidth(),
        )
        HomepageModuleSkeleton(
            type = HomepageModuleType.Grid,
            modifier = Modifier.fillMaxWidth(),
            columns = 3,
            rows = 2,
        )
        HomepageModuleSkeleton(
            type = HomepageModuleType.Card,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 横屏双列：按粗估高度贪心分配，返回值第一列在左、第二列在右。 */
private fun dashboardColumns(
    slots: List<HomeDashboardSection>,
): Pair<List<HomeDashboardSection>, List<HomeDashboardSection>> {
    val left = mutableListOf<HomeDashboardSection>()
    val right = mutableListOf<HomeDashboardSection>()
    var leftHeight = 0f
    var rightHeight = 0f
    slots.forEach { slot ->
        val height = slot.estimatedDashboardHeight().value
        if (leftHeight <= rightHeight) {
            left += slot
            leftHeight += height
        } else {
            right += slot
            rightHeight += height
        }
    }
    return left to right
}

/**
 * 横向拖动时，把 [section] 放到「最终会落在目标列」的插入位置。
 *
 * 列是按高度贪心算出来的，单纯和目标卡片交换顺序并不保证跨列；这里逐个尝试插入点，
 * 用同一套贪心算法模拟，筛出真正落到目标列的位置，再选视觉高度最接近原位置的那个，
 * 避免用户只横拖一下、卡片却在纵向跳很远。
 */
private fun dashboardInsertionIndexForColumn(
    slots: List<HomeDashboardSection>,
    section: HomeDashboardSection,
    toLeft: Boolean,
): Int? {
    if (slots.size <= 1) return null
    val columns = dashboardColumns(slots)
    val currentlyLeft = columns.first.contains(section)
    if (currentlyLeft == toLeft) return null

    val remaining = slots.filterNot { it == section }
    val originHeight = dashboardOffsetOf(slots, section, currentlyLeft)

    var bestIndex: Int? = null
    var bestDistance = Float.MAX_VALUE
    for (index in 0..remaining.size) {
        val candidate = remaining.toMutableList().apply { add(index, section) }
        val targetColumns = dashboardColumns(candidate)
        val landsLeft = targetColumns.first.contains(section)
        if (landsLeft != toLeft) continue
        val distance = abs(dashboardOffsetOf(candidate, section, toLeft) - originHeight)
        if (distance < bestDistance) {
            bestDistance = distance
            bestIndex = index
        }
    }
    return bestIndex
}

/** 某张卡片在指定列中的纵向偏移（用粗估高度累加）。 */
private fun dashboardOffsetOf(
    slots: List<HomeDashboardSection>,
    section: HomeDashboardSection,
    left: Boolean,
): Float {
    val column = if (left) dashboardColumns(slots).first else dashboardColumns(slots).second
    var offset = 0f
    column.forEach { item ->
        if (item == section) return offset
        offset += item.estimatedDashboardHeight().value
    }
    return offset
}

/** 横屏分列的粗估高度，只用于让左右两列尽量等高，不需要精确。 */
private val STATISTIC_DASHBOARD_SECTIONS = setOf(
    HomeDashboardSection.TotalReadBooks,
    HomeDashboardSection.TotalReadTime,
    HomeDashboardSection.GoalStreak,
    HomeDashboardSection.GoalDays,
    HomeDashboardSection.FinishedBooks,
)

private fun HomeDashboardSection.estimatedDashboardHeight(): Dp = when (this) {
    HomeDashboardSection.RecentBook -> 120.dp
    HomeDashboardSection.BookCarousel -> 250.dp
    HomeDashboardSection.TotalReadBooks -> 210.dp
    HomeDashboardSection.TotalReadTime,
    HomeDashboardSection.GoalStreak,
    HomeDashboardSection.GoalDays,
    HomeDashboardSection.FinishedBooks -> 140.dp
    HomeDashboardSection.ReadingTimeOfDay -> 220.dp
    HomeDashboardSection.ReadingHeatmap -> 210.dp
    HomeDashboardSection.RecentBooks -> 220.dp
    HomeDashboardSection.DailyGoal -> 130.dp
    HomeDashboardSection.WebDavBackup -> 180.dp
}


@Composable
private fun StatisticCardsRow(
    state: HomeUiState,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
) {
    val cards = buildList {
        if (HomeDashboardSection.TotalReadBooks in state.visibleSections) {
            add(
                HomeStatCardSpec(
                    icon = Icons.Default.Leaderboard,
                    title = R.string.home_total_read_books,
                    value = state.totalReadBooks.toString(),
                    unit = R.string.unit_books,
                    onClick = onNavigateToReadRecord,
                )
            )
        }
        if (HomeDashboardSection.TotalReadTime in state.visibleSections) {
            add(
                HomeStatCardSpec(
                    icon = Icons.Default.AccessTime,
                    title = R.string.home_total_reading_time,
                    value = String.format("%.1f", state.totalReadTimeMillis / 3_600_000.0),
                    unit = R.string.unit_hours,
                    onClick = onNavigateToReadRecordOverview,
                )
            )
        }
        if (HomeDashboardSection.GoalStreak in state.visibleSections) {
            add(
                HomeStatCardSpec(
                    icon = Icons.Default.TrackChanges,
                    title = R.string.home_reading_goal_streak,
                    value = state.goalStreak.toString(),
                    unit = R.string.unit_days,
                    onClick = onNavigateToReadRecord,
                )
            )
        }
        if (HomeDashboardSection.GoalDays in state.visibleSections) {
            add(
                HomeStatCardSpec(
                    icon = Icons.Default.Leaderboard,
                    title = R.string.home_reading_goal_days,
                    value = state.goalDays.toString(),
                    unit = R.string.unit_days,
                    onClick = onNavigateToReadRecordOverview,
                )
            )
        }
        if (HomeDashboardSection.FinishedBooks in state.visibleSections) {
            add(
                HomeStatCardSpec(
                    icon = Icons.Default.Book,
                    title = R.string.home_finished_books,
                    value = state.finishedBooks.toString(),
                    unit = R.string.unit_books,
                    onClick = onNavigateToReadRecord,
                )
            )
        }
    }
    if (cards.isEmpty()) return

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 竖屏/窄列两列；横屏内容列宽裕时让三张统计卡并排，五个组件刚好 3+2。
        val columns = if (maxWidth >= 520.dp && cards.size >= 3) 3 else 2
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            cards.chunked(columns).forEach { rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowCards.forEach { card ->
                        StatisticCard(
                            modifier = Modifier.weight(1f),
                            icon = card.icon,
                            title = stringResource(card.title),
                            value = card.value,
                            unit = stringResource(card.unit),
                            onClick = card.onClick,
                        )
                    }
                    repeat(columns - rowCards.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private data class HomeStatCardSpec(
    val icon: ImageVector,
    val title: Int,
    val value: String,
    val unit: Int,
    val onClick: () -> Unit,
)

/**
 * 随机推荐轮播：从书架里随机抽几本，自动轮播 + 手动横滑，点封面进书籍详情。
 */
@Composable
private fun RandomBooksCarousel(
    books: ImmutableList<HomeCarouselBookUi>,
    autoPlay: Boolean,
    style: Int,
    onBookClick: (HomeCarouselBookUi) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    if (books.isEmpty()) return
    val coverShape = LocalAppUiConfiguration.current.bookshelf.coverCornerShape()
    // 无限循环：页数设为极大值，用 page % books.size 映射回真实书目，
    // 首尾可直接继续滑动，自动轮播也不再回到第一页。
    val loopPageCount = Int.MAX_VALUE
    val initialPage = remember(books.size) {
        val middle = loopPageCount / 2
        middle - middle % books.size
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { loopPageCount }
    // 记录最后一次滑动（含手动拖动和自动翻页）的结束时间，计时从松手后重新开始，
    // 避免用户刚滑完、旧的自动播放计时就到点，看起来像被弹回原位。
    var lastScrollAt by remember { mutableStateOf(0L) }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }
            .filter { it }
            .collect { lastScrollAt = System.currentTimeMillis() }
    }
    LaunchedEffect(pagerState, books.size, autoPlay) {
        if (!autoPlay || books.size <= 1) return@LaunchedEffect
        while (true) {
            delay(CAROUSEL_INTERVAL_MILLIS)
            if (!pagerState.isScrollInProgress &&
                System.currentTimeMillis() - lastScrollAt >= CAROUSEL_INTERVAL_MILLIS
            ) {
                val next = pagerState.currentPage + 1
                pagerState.animateScrollToPage(next)
            }
        }
    }
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppIcon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                )
                AppText(
                    text = stringResource(R.string.home_random_recommend),
                    style = LegadoTheme.typography.titleMediumEmphasized,
                )
            }
            if (style == 1 && LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                // Mochi 轮播：整张封面做卡片，右上角再放一枚封面；作者在书名上方，左下角展示。
                // 用足够长的有限页数模拟循环：MochiCarousel 的缩放/透明度依赖当前页偏移，
                // 直接给 Int.MAX_VALUE 会让 Float 精度变粗，滑动和指示器都会跳。
                val mochiPageCount = remember(books.size) {
                    if (books.size <= 1) 1 else books.size * 1000
                }
                val mochiInitialPage = remember(mochiPageCount, books.size) {
                    val middle = mochiPageCount / 2
                    middle - middle % books.size
                }
                val mochiPagerState = rememberPagerState(initialPage = mochiInitialPage) {
                    mochiPageCount
                }
                var mochiLastScrollAt by remember { mutableStateOf(0L) }
                LaunchedEffect(mochiPagerState) {
                    snapshotFlow { mochiPagerState.isScrollInProgress }
                        .filter { it }
                        .collect { mochiLastScrollAt = System.currentTimeMillis() }
                }
                LaunchedEffect(mochiPagerState, books.size, autoPlay) {
                    if (!autoPlay || books.size <= 1) return@LaunchedEffect
                    while (true) {
                        delay(CAROUSEL_INTERVAL_MILLIS)
                        if (!mochiPagerState.isScrollInProgress &&
                            System.currentTimeMillis() - mochiLastScrollAt >= CAROUSEL_INTERVAL_MILLIS
                        ) {
                            mochiPagerState.animateScrollToPage(
                                mochiPagerState.currentPage + 1,
                                animationSpec = tween(
                                    durationMillis = 650,
                                    easing = FastOutSlowInEasing,
                                ),
                            )
                        }
                    }
                }
                HomeMochiCarousel(
                    pageCount = mochiPageCount,
                    height = 168.dp,
                    state = mochiPagerState,
                    showPageControl = true,
                    modifier = Modifier.fillMaxWidth(),
                ) { page ->
                    val book = books[page % books.size]
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                role = Role.Button,
                                onClick = { onBookClick(book) },
                            )
                            .semantics {
                                contentDescription = bookAccessibilityLabel(book.name, book.author)
                                role = Role.Button
                            },
                    ) {
                        BookshelfCover(
                            name = book.name,
                            author = book.author,
                            path = book.coverPath,
                            sourceOrigin = book.origin,
                            modifier = Modifier
                                .fillMaxSize()
                                // 底图做一层约 80% 强度的模糊，文字与右上封面才不会被底图细节吃掉。
                                .graphicsLayer {
                                    scaleX = 1.12f
                                    scaleY = 1.12f
                                }
                                .blur(20.dp),
                            coverModifier = Modifier.fillMaxSize(),
                        )
                        // 左下文字压暗，保证书名/作者在浅色封面上也清楚；两端再加一层很轻的横向渐隐。
                        // 遮罩透明度在上一版基础上降低约 60%，只留必要的可读性压暗。
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.38f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.33f),
                                    )
                                )
                                .background(
                                    Brush.horizontalGradient(
                                        0f to Color.Black.copy(alpha = 0.07f),
                                        0.18f to Color.Transparent,
                                        0.82f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.07f),
                                    )
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .width(58.dp)
                                .aspectRatio(5f / 7f)
                                .clip(coverShape),
                        ) {
                            BookshelfCover(
                                name = book.name,
                                author = book.author,
                                path = book.coverPath,
                                sourceOrigin = book.origin,
                                modifier = Modifier.fillMaxSize(),
                                coverModifier = Modifier.fillMaxSize(),
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                sharedCoverKey = homeCarouselCoverKey(book.bookUrl),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            AppText(
                                text = book.author,
                                style = LegadoTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            AppText(
                                text = book.name.wrapBookTitleAfterTenChars(),
                                style = LegadoTheme.typography.titleMediumEmphasized,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else if (style == CAROUSEL_STYLE_STACK) {
                CarouselBookStack(
                    books = books,
                    onBookClick = onBookClick,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                )
            } else {
            HorizontalPager(
                state = pagerState,
                // 页数有限，到边界后平台 stretch 过冲会在松手时反向回弹；轮播不需要越界反馈。
                overscrollEffect = null,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 12.dp,
            ) { page ->
                val book = books[page % books.size]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(coverShape)
                        .clickable(
                            role = Role.Button,
                            onClick = { onBookClick(book) },
                        )
                        .semantics {
                            contentDescription = bookAccessibilityLabel(book.name, book.author)
                            role = Role.Button
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .aspectRatio(5f / 7f)
                            .clip(coverShape),
                    ) {
                        BookshelfCover(
                            name = book.name,
                            author = book.author,
                            path = book.coverPath,
                            sourceOrigin = book.origin,
                            modifier = Modifier.fillMaxSize(),
                            coverModifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AppText(
                            text = book.name.wrapBookTitleAfterTenChars(),
                            style = LegadoTheme.typography.titleMediumEmphasized,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        AppText(
                            text = book.author,
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (books.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    val currentBookIndex = pagerState.currentPage % books.size
                    books.indices.forEach { index ->
                        val selected = currentBookIndex == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (selected) 16.dp else 6.dp, height = 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (selected) {
                                        LegadoTheme.colorScheme.primary
                                    } else {
                                        LegadoTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                    }
                                )
                                .animateContentSize(),
                        )
                    }
                }
            }
            }
        }
    }
}

/**
 * 「卡片堆叠」：借阅读记录累计成就右侧的书堆视觉。
 * 刻意用 40dp 步进而不是原版的 12dp，保证每张封面都留出足够大的独立点击区。
 */
@Composable
private fun CarouselBookStack(
    books: ImmutableList<HomeCarouselBookUi>,
    onBookClick: (HomeCarouselBookUi) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    val visible = books.take(CAROUSEL_STACK_LIMIT)
    val coverShape = LocalAppUiConfiguration.current.bookshelf.coverCornerShape()
    val coverWidth = 94.dp
    val step = 40.dp
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(146.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val stackWidth = coverWidth + step * (visible.size - 1).coerceAtLeast(0)
        val start = ((maxWidth - stackWidth) / 2).coerceAtLeast(0.dp)
        visible.forEachIndexed { index, book ->
            Box(
                modifier = Modifier
                    .offset(x = start + step * index)
                    .zIndex(index.toFloat())
                    .rotate(if (index % 2 == 0) -3f else 3f)
                    .width(coverWidth)
                    .aspectRatio(5f / 7f)
                    .shadow(6.dp, coverShape)
                    .clip(coverShape)
                    .clickable(
                        role = Role.Button,
                        onClick = { onBookClick(book) },
                    )
                    .semantics {
                        contentDescription = bookAccessibilityLabel(book.name, book.author)
                        role = Role.Button
                    },
            ) {
                BookshelfCover(
                    name = book.name,
                    author = book.author,
                    path = book.coverPath,
                    sourceOrigin = book.origin,
                    bookUrl = book.bookUrl,
                    modifier = Modifier.fillMaxSize(),
                    coverModifier = Modifier.fillMaxSize(),
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    sharedCoverKey = homeCarouselCoverKey(book.bookUrl),
                )
            }
        }
    }
}

private const val CAROUSEL_STYLE_STACK = 2
private const val CAROUSEL_STACK_LIMIT = 6
private const val CAROUSEL_INTERVAL_MILLIS = 4_000L
private const val RECENT_PROGRESS_RING = 1

/** 首页随机推荐自己的共享元素命名空间：同一本书也可能同时出现在最近阅读卡片里。 */
private fun homeCarouselCoverKey(bookUrl: String): String =
    bookCoverSharedElementKey(bookUrl, "home-carousel")

@Composable
private fun StatisticCard(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    unit: String,
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    top = 10.dp,
                    end = 16.dp,
                    bottom = 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIcon(
                imageVector = icon,
                contentDescription = null,
                tint = LegadoTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column {
                AppText(
                    text = title,
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                    AppText(
                        text = value,
                        style = LegadoTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        modifier = Modifier
                            .alignBy(FirstBaseline)
                            .basicMarquee(),
                    )
                    AppText(
                        text = unit,
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .alignBy(FirstBaseline)
                            .padding(start = 2.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun RecentBookCard(
    book: HomeRecentBookUi?,
    progressStyle: Int,
    onClick: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    val progress = book?.chapterProgress?.coerceIn(0f, 1f)
    val coverShape = LocalAppUiConfiguration.current.bookshelf.coverCornerShape()
    val percent = progress?.let { (it * 100f).roundToInt().coerceIn(0, 100) }
    val showRing = progressStyle == RECENT_PROGRESS_RING && progress != null
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = if (book?.bookUrl != null) onClick else null,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (progress != null && !showRing) {
                RecentReadingProgress(
                    progress = progress,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                )
            }
            if (showRing) {
                MochiProgressRing(
                    progress = progress,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .size(56.dp),
                    strokeWidth = 5.dp,
                    color = LegadoTheme.colorScheme.primary,
                    trackColor = LegadoTheme.colorScheme.primary.copy(alpha = 0.16f),
                ) {
                    AppText(
                        text = "$percent%",
                        style = LegadoTheme.typography.labelMedium,
                        color = LegadoTheme.colorScheme.onSurface,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = if (showRing) 84.dp else 16.dp,
                    top = 16.dp,
                    bottom = 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppIcon(
                        imageVector = Icons.Default.Book,
                        contentDescription = null,
                        tint = LegadoTheme.colorScheme.primary,
                    )
                    AppText(
                        text = stringResource(R.string.home_recent_reading),
                        style = LegadoTheme.typography.titleMediumEmphasized,
                    )
                }

                if (book == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        AppText(
                            text = stringResource(R.string.home_no_recent_reading),
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BookshelfCover(
                            name = book.name,
                            author = book.author,
                            path = book.coverPath,
                            sourceOrigin = book.origin,
                            modifier = Modifier
                                .width(RECENT_BOOK_COVER_WIDTH)
                                .aspectRatio(5f / 7f)
                                .clip(coverShape),
                            coverModifier = Modifier.fillMaxSize(),
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            sharedCoverKey = book.bookUrl?.let(::bookCoverSharedElementKey),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AppText(
                                text = book.name,
                                style = LegadoTheme.typography.titleMediumEmphasized,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            AppText(
                                text = book.author,
                                style = LegadoTheme.typography.bodySmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val chapterTitle = book.chapterTitle?.takeIf { it.isNotBlank() }
                            if (chapterTitle != null || book.chapterProgress != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    chapterTitle?.let { chapter ->
                                        AppText(
                                            text = chapter,
                                            modifier = Modifier
                                                .weight(1f)
                                                .basicMarquee(),
                                            style = LegadoTheme.typography.bodySmall,
                                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip,
                                        )
                                    } ?: Spacer(modifier = Modifier.weight(1f))
                                    if (!showRing && percent != null) {
                                        TextCard(
                                            text = "$percent%",
                                            backgroundColor = LegadoTheme.colorScheme.secondaryContainer,
                                            contentColor = LegadoTheme.colorScheme.onSecondaryContainer,
                                            cornerRadius = 6.dp,
                                            horizontalPadding = 6.dp,
                                            verticalPadding = 2.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentReadingProgress(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "RecentReadingProgress",
    )
    val progressColor = LegadoTheme.colorScheme.primary
    val trackColor = LegadoTheme.colorScheme.onSurface.copy(alpha = 0.10f)

    Canvas(
        modifier = modifier.height(48.dp),
    ) {
        val progressWidth = size.width * animatedProgress
        val barHeight = 3.dp.toPx()
        val glowHeight = size.height - barHeight
        val stripHeight = 1.dp.toPx().coerceAtLeast(1f)
        val maxDiffusion = 48.dp.toPx()

        if (progressWidth > 0f) {
            var y = 0f
            while (y < glowHeight) {
                val distanceFromTop = (y / glowHeight).coerceIn(0f, 1f)
                val alpha = 0.18f * distanceFromTop * distanceFromTop
                val diffusion = maxDiffusion * (1f - distanceFromTop)
                val fadeStart = (progressWidth - diffusion * 0.15f)
                    .coerceAtLeast(0f)
                val fadeEnd = (progressWidth + diffusion)
                    .coerceAtMost(size.width)
                val height = stripHeight.coerceAtMost(glowHeight - y)

                if (alpha > 0.001f && fadeEnd > fadeStart) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                progressColor.copy(alpha = alpha),
                                progressColor.copy(alpha = 0f),
                            ),
                            startX = fadeStart,
                            endX = fadeEnd,
                        ),
                        topLeft = Offset(0f, y),
                        size = Size(fadeEnd, height),
                    )
                }
                y += stripHeight
            }
        }
        drawRect(
            color = trackColor,
            topLeft = Offset(0f, size.height - barHeight),
            size = Size(size.width, barHeight),
        )
        drawRect(
            color = progressColor,
            topLeft = Offset(0f, size.height - barHeight),
            size = Size(progressWidth, barHeight),
        )
    }
}

@Composable
private fun RecentBooksSection(
    books: List<HomeRecentBookUi>,
    onBookClick: (String) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val maxItems = if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        RECENT_BOOKS_LANDSCAPE_LIMIT
    } else {
        RECENT_BOOKS_PORTRAIT_LIMIT
    }
    val visibleBooks = if (books.size > maxItems) books.take(maxItems) else books

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppIcon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                )
                AppText(
                    text = stringResource(R.string.home_recent_books),
                    style = LegadoTheme.typography.titleMediumEmphasized,
                )
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(
                    visibleBooks,
                    key = { index, book -> "${book.bookUrl}_$index" },
                ) { _, book ->
                    RecentHistoryBookCard(
                        book = book,
                        onClick = { book.bookUrl?.let(onBookClick) },
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentHistoryBookCard(
    book: HomeRecentBookUi,
    onClick: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier,
) {
    val coverShape = LocalAppUiConfiguration.current.bookshelf.coverCornerShape()
    Box(
        modifier = modifier
            .width(RECENT_BOOK_COVER_WIDTH)
            .aspectRatio(5f / 7f)
            .clip(coverShape)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = bookAccessibilityLabel(book.name, book.author)
                role = Role.Button
            },
    ) {
        BookshelfCover(
            name = book.name,
            author = book.author,
            path = book.coverPath,
            sourceOrigin = book.origin,
            modifier = Modifier.fillMaxSize(),
            coverModifier = Modifier.fillMaxSize(),
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            sharedCoverKey = book.bookUrl?.let(::bookCoverSharedElementKey),
        )
    }
}

@Composable
private fun ReadingGoalCard(
    todayReadTimeMillis: Long,
    goalMinutes: Int,
    onClick: () -> Unit,
) {
    val todayMinutes = (todayReadTimeMillis / 60_000L).toInt()
    val progress = (todayReadTimeMillis / 60_000f / goalMinutes)
        .coerceIn(0f, 1f)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppIcon(
                    imageVector = Icons.Default.TrackChanges,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                )
                AppText(
                    text = stringResource(R.string.home_today_reading_goal),
                    style = LegadoTheme.typography.titleMediumEmphasized,
                )
                Spacer(modifier = Modifier.weight(1f))
                MediumTonalButton(
                    onClick = onClick,
                    icon = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.home_set_goal),
                )
            }

            SemiCircleProgress(
                progress = progress,
                modifier = Modifier
                    .width(240.dp)
                    .padding(vertical = 8.dp)
                    .aspectRatio(2f),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppText(
                        text = stringResource(
                            R.string.home_today_goal_value,
                            todayMinutes,
                            goalMinutes,
                        ),
                        style = LegadoTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    AppText(
                        text = stringResource(R.string.home_minutes),
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** 随机推荐书名超过 10 个字时在第十个字后强制换行，避免按容器宽度随意折行。 */
private fun String.wrapBookTitleAfterTenChars(): String {
    val count = codePointCount(0, length)
    if (count <= 10) return this
    val split = offsetByCodePoints(0, 10)
    return substring(0, split) + "\n" + substring(split)
}

@Composable
private fun SemiCircleProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        label = "DailyReadingProgress",
    )
    val trackColor = LegadoTheme.colorScheme.surfaceContainerHighest
    val progressColor = LegadoTheme.colorScheme.primary

    Box(
        // 装饰性进度环不暴露 progressBarRangeInfo：裸的进度语义会在 TalkBack 里
        // 形成一个朗读“进度条”却无任何交互的空焦点；进度已由环内文本表达，
        // 合并成一个节点即可。
        modifier = modifier.semantics(mergeDescendants = true) {},
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val arcSize = size.width - strokeWidth
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            val boundingSize = Size(arcSize, arcSize)
            drawArc(
                color = trackColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = boundingSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                color = progressColor,
                startAngle = 180f,
                sweepAngle = 180f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = boundingSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

@Composable
private fun WebDavBackupCard(
    latestBackup: HomeBackupUi?,
    isLoading: Boolean,
    isLoadError: Boolean,
    isActionRunning: Boolean,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
) {
    val lastBackupText = when {
        isLoading -> stringResource(R.string.home_loading_webdav_backup)
        latestBackup != null -> {
            val date = remember(latestBackup.lastModify) {
                DateFormat.getDateTimeInstance(
                    DateFormat.MEDIUM,
                    DateFormat.SHORT,
                ).format(Date(latestBackup.lastModify))
            }
            stringResource(R.string.home_latest_backup_value, date)
        }

        isLoadError -> stringResource(R.string.home_webdav_backup_load_error)
        else -> stringResource(R.string.home_no_webdav_backup)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppIcon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                    modifier = Modifier.offset(y = 1.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = stringResource(R.string.home_webdav_backup),
                        style = LegadoTheme.typography.titleMediumEmphasized,
                    )
                    AppText(
                        text = lastBackupText,
                        style = LegadoTheme.typography.bodySmall,
                        color = if (isLoadError) {
                            LegadoTheme.colorScheme.error
                        } else {
                            LegadoTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (isLoading || isActionRunning) {
                    AppContainedLoadingIndicator(
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (isLoadError && !isLoading) {
                SmallTonalButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onRetry,
                    icon = Icons.Default.Refresh,
                    text = stringResource(R.string.retry),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallTonalButton(
                        modifier = Modifier.weight(1f),
                        onClick = onBackup,
                        enabled = !isActionRunning,
                        icon = Icons.Default.CloudUpload,
                        text = stringResource(R.string.backup),
                    )
                    SmallTonalButton(
                        modifier = Modifier.weight(1f),
                        onClick = onRestore,
                        enabled = !isActionRunning,
                        icon = Icons.Default.CloudDownload,
                        text = stringResource(R.string.restore),
                    )
                    SmallTonalButton(
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSettings,
                        enabled = !isActionRunning,
                        icon = Icons.Default.Settings,
                        text = stringResource(R.string.setting),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeDashboardSettingsSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    sections: List<HomeDashboardSection>,
    homepageModulesEnabled: Boolean,
    carouselAutoPlay: Boolean,
    carouselStyle: Int,
    recentProgressStyle: Int,
    dashboardLongPressEditEnabled: Boolean,
    onSectionVisibilityChanged: (HomeDashboardSection, Boolean) -> Unit,
    onSectionMove: (HomeDashboardSection, Int) -> Unit,
    onHomepageModulesEnabledChanged: (Boolean) -> Unit,
    onCarouselAutoPlayChanged: (Boolean) -> Unit,
    onCarouselStyleChanged: (Int) -> Unit,
    onRecentProgressStyleChanged: (Int) -> Unit,
    onDashboardLongPressEditChanged: (Boolean) -> Unit,
) {
    if (!show) return
    // 开启的组件按当前顺序排在前面，关闭的组件按默认顺序排在后面。
    val orderedSections = remember(sections) {
        sections + HomeDashboardSection.entries.filterNot { it in sections }
    }
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.home_dashboard_settings),
        mochiLayout = MochiSheetLayout.FitContent,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            orderedSections.forEach { section ->
                val visible = section in sections
                val index = sections.indexOf(section)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        TinySwitchSettingItem(
                            title = stringResource(section.labelRes()),
                            checked = visible,
                            onCheckedChange = { checked ->
                                onSectionVisibilityChanged(section, checked)
                            },
                        )
                    }
                    if (visible) {
                        IconButton(
                            onClick = { onSectionMove(section, -1) },
                            enabled = index > 0,
                        ) {
                            AppIcon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.a11y_move_up),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { onSectionMove(section, 1) },
                            enabled = index in 0 until sections.lastIndex,
                        ) {
                            AppIcon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.a11y_move_down),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                // 随机推荐开着时给出自动轮播开关，关掉后只保留手动横滑。
                if (visible && section == HomeDashboardSection.BookCarousel) {
                    TinySwitchSettingItem(
                        title = stringResource(R.string.home_carousel_autoplay),
                        checked = carouselAutoPlay,
                        onCheckedChange = onCarouselAutoPlayChanged,
                    )
                    val classicStyleLabel = stringResource(R.string.home_carousel_style_classic)
                    val mochiStyleLabel = stringResource(R.string.home_carousel_style_mochi)
                    val stackStyleLabel = stringResource(R.string.home_carousel_style_stack)
                    val styleOptions = remember(classicStyleLabel, mochiStyleLabel, stackStyleLabel) {
                        persistentListOf(
                            AppChoiceOption("0", classicStyleLabel),
                            AppChoiceOption("1", mochiStyleLabel),
                            AppChoiceOption("2", stackStyleLabel),
                        )
                    }
                    AppChoiceDropdown(
                        options = styleOptions,
                        selectedId = carouselStyle.toString(),
                        onSelect = { id -> onCarouselStyleChanged(id.toIntOrNull() ?: 0) },
                        title = stringResource(R.string.home_carousel_style),
                        modifier = Modifier.fillMaxWidth(),
                        compact = true,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = stringResource(R.string.home_carousel_style),
                                style = LegadoTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            AppText(
                                text = when (carouselStyle) {
                                    1 -> mochiStyleLabel
                                    2 -> stackStyleLabel
                                    else -> classicStyleLabel
                                },
                                style = LegadoTheme.typography.bodyMedium,
                                color = LegadoTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                if (visible && section == HomeDashboardSection.RecentBook) {
                    val barLabel = stringResource(R.string.home_recent_progress_bar)
                    val ringLabel = stringResource(R.string.home_recent_progress_ring)
                    val progressStyleOptions = remember(barLabel, ringLabel) {
                        persistentListOf(
                            AppChoiceOption("0", barLabel),
                            AppChoiceOption("1", ringLabel),
                        )
                    }
                    AppChoiceDropdown(
                        options = progressStyleOptions,
                        selectedId = recentProgressStyle.toString(),
                        onSelect = { id ->
                            onRecentProgressStyleChanged(id.toIntOrNull() ?: 0)
                        },
                        title = stringResource(R.string.home_recent_progress_style),
                        modifier = Modifier.fillMaxWidth(),
                        compact = true,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = stringResource(R.string.home_recent_progress_style),
                                style = LegadoTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            // 首页模块是独立的整屏区块，固定在组件区之后，所以只有开关、没有排序箭头。
            TinySwitchSettingItem(
                title = stringResource(R.string.home_dashboard_long_press_edit),
                checked = dashboardLongPressEditEnabled,
                onCheckedChange = onDashboardLongPressEditChanged,
            )
            TinySwitchSettingItem(
                title = stringResource(R.string.home_dashboard_homepage_modules),
                checked = homepageModulesEnabled,
                onCheckedChange = onHomepageModulesEnabledChanged,
            )
        }
    }
}

@Composable
private fun HomeDialogs(
    dialog: HomeDialog?,
    onIntent: (HomeIntent) -> Unit,
) {
    val goalDialog = dialog as? HomeDialog.SetReadingGoal
    var goalInput by remember(goalDialog?.currentMinutes) {
        mutableStateOf(goalDialog?.currentMinutes?.toString().orEmpty())
    }
    val goalMinutes = goalInput.toIntOrNull()
    val isGoalValid = goalMinutes != null &&
            goalMinutes in 1..MAX_DAILY_READING_GOAL_MINUTES

    AppAlertDialog(
        show = goalDialog != null,
        onDismissRequest = { onIntent(HomeIntent.DismissDialog) },
        title = stringResource(R.string.home_set_reading_goal),
        content = {
            OutlinedTextField(
                value = goalInput,
                onValueChange = { value ->
                    goalInput = value.filter(Char::isDigit)
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    AppText(stringResource(R.string.home_goal_minutes_label))
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmText = stringResource(R.string.ok),
        onConfirm = if (isGoalValid) {
            {
                onIntent(HomeIntent.UpdateReadingGoal(goalMinutes))
            }
        } else {
            null
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(HomeIntent.DismissDialog) },
    )

    val restoreDialog = dialog as? HomeDialog.ConfirmRestore
    AppAlertDialog(
        show = restoreDialog != null,
        onDismissRequest = { onIntent(HomeIntent.DismissDialog) },
        title = stringResource(R.string.restore_confirmation),
        text = restoreDialog?.let {
            stringResource(R.string.home_webdav_restore_confirmation, it.backupName)
        },
        confirmText = stringResource(R.string.ok),
        onConfirm = { onIntent(HomeIntent.ConfirmRestore) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { onIntent(HomeIntent.DismissDialog) },
    )
}

@Composable
private fun HomeSheets(
    sheet: HomeSheet?,
    sections: List<HomeDashboardSection>,
    homepageModulesEnabled: Boolean,
    carouselAutoPlay: Boolean,
    carouselStyle: Int,
    recentProgressStyle: Int,
    dashboardLongPressEditEnabled: Boolean,
    onIntent: (HomeIntent) -> Unit,
) {
    HomeDashboardSettingsSheet(
        show = sheet is HomeSheet.DashboardSettings,
        onDismissRequest = { onIntent(HomeIntent.DismissSheet) },
        sections = sections,
        homepageModulesEnabled = homepageModulesEnabled,
        carouselAutoPlay = carouselAutoPlay,
        carouselStyle = carouselStyle,
        recentProgressStyle = recentProgressStyle,
        dashboardLongPressEditEnabled = dashboardLongPressEditEnabled,
        onSectionVisibilityChanged = { section, visible ->
            onIntent(HomeIntent.SetSectionVisible(section, visible))
        },
        onSectionMove = { section, offset ->
            onIntent(HomeIntent.MoveSection(section, offset))
        },
        onHomepageModulesEnabledChanged = { enabled ->
            onIntent(HomeIntent.SetHomepageModulesEnabled(enabled))
        },
        onCarouselAutoPlayChanged = { enabled ->
            onIntent(HomeIntent.SetCarouselAutoPlay(enabled))
        },
        onCarouselStyleChanged = { style ->
            onIntent(HomeIntent.SetCarouselStyle(style))
        },
        onRecentProgressStyleChanged = { style ->
            onIntent(HomeIntent.SetRecentProgressStyle(style))
        },
        onDashboardLongPressEditChanged = { enabled ->
            onIntent(HomeIntent.SetDashboardLongPressEditEnabled(enabled))
        },
    )
    BackupOptionSheet(
        show = sheet is HomeSheet.BackupOptions,
        onDismissRequest = { onIntent(HomeIntent.DismissSheet) },
        onBackupToLocal = {
            onIntent(
                HomeIntent.BackupDestinationSelected(HomeBackupDestination.Local)
            )
        },
        onBackupToNetwork = {
            onIntent(
                HomeIntent.BackupDestinationSelected(HomeBackupDestination.WebDav)
            )
        },
        onBackupToLocalAndNetwork = {
            onIntent(
                HomeIntent.BackupDestinationSelected(HomeBackupDestination.LocalAndWebDav)
            )
        },
    )
    RestoreOptionSheet(
        show = sheet is HomeSheet.RestoreOptions,
        onDismissRequest = { onIntent(HomeIntent.DismissSheet) },
        onRestoreFromLocal = { onIntent(HomeIntent.RestoreFromLocal) },
        onRestoreFromNetwork = { onIntent(HomeIntent.RestoreFromNetwork) },
    )
}

@Composable
private fun AppModalBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    mochiLayout: io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout =
        io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout.HalfScreen,
    content: @Composable () -> Unit,
) {
    io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = title,
        mochiLayout = mochiLayout,
    ) {
        content()
    }
}

@StringRes
private fun HomeDashboardSection.labelRes(): Int = when (this) {
    HomeDashboardSection.RecentBook -> R.string.home_recent_reading
    HomeDashboardSection.BookCarousel -> R.string.home_random_recommend
    HomeDashboardSection.TotalReadBooks -> R.string.home_total_read_books
    HomeDashboardSection.TotalReadTime -> R.string.home_total_reading_time
    HomeDashboardSection.GoalStreak -> R.string.home_reading_goal_streak
    HomeDashboardSection.GoalDays -> R.string.home_reading_goal_days
    HomeDashboardSection.FinishedBooks -> R.string.home_finished_books
    HomeDashboardSection.ReadingTimeOfDay -> R.string.home_reading_time_of_day
    HomeDashboardSection.ReadingHeatmap -> R.string.home_reading_heatmap
    HomeDashboardSection.RecentBooks -> R.string.home_recent_books
    HomeDashboardSection.DailyGoal -> R.string.home_today_reading_goal
    HomeDashboardSection.WebDavBackup -> R.string.home_webdav_backup
}

private fun bookAccessibilityLabel(
    name: String,
    author: String,
): String {
    return if (author.isBlank()) name else "$name, $author"
}

private const val RECENT_BOOKS_PORTRAIT_LIMIT = 8
private const val RECENT_BOOKS_LANDSCAPE_LIMIT = 10
private val RECENT_BOOK_COVER_WIDTH = 72.dp
