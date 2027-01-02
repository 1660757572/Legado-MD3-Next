package io.legado.app.ui.main.home

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.SearchBook
import io.legado.app.domain.model.HomeDashboardSection
import io.legado.app.domain.model.MAX_DAILY_READING_GOAL_MINUTES
import io.legado.app.lib.permission.Permissions
import io.legado.app.lib.permission.PermissionsCompat
import io.legado.app.ui.config.backupConfig.BackupIgnoreItemsSheetHost
import io.legado.app.ui.config.backupConfig.BackupIgnoreMode
import io.legado.app.ui.config.backupConfig.BackupOptionSheet
import io.legado.app.ui.config.backupConfig.RestoreOptionSheet
import io.legado.app.ui.book.readRecord.HeatmapCard
import io.legado.app.ui.book.readRecord.component.ReadingTimeOfDayCard
import io.legado.app.ui.book.readRecord.component.ShelfProgressCard
import io.legado.app.domain.model.HomepageModuleType
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.main.homeCarouselCardSharedElementKey
import io.legado.app.ui.main.readerStartButtonSharedElementKey
import io.legado.app.ui.main.homepage.HomepageFeedActions
import io.legado.app.ui.main.homepage.HomepageManageActions
import io.legado.app.ui.main.homepage.HomepageModuleFeed
import io.legado.app.ui.main.homepage.HomepageModuleManageSheet
import io.legado.app.ui.main.homepage.HomepageUiState
import io.legado.app.ui.main.homepage.HomepageViewModel
import io.legado.app.ui.main.homepage.modules.HomepageModuleSkeleton
import io.legado.app.ui.main.bookshelf.coverCornerShape
import io.legado.app.domain.model.settings.BookshelfHeaderStyle
import io.legado.app.ui.main.bookshelf.BookshelfHeader
import io.legado.app.help.config.LocalConfig
import io.legado.app.ui.main.bookshelf.BookshelfHeaderBook
import io.legado.app.ui.main.bookshelf.dimensional.DimensionalBookshelf
import io.legado.app.ui.main.bookshelf.dimensional.DimensionalShelfBook
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.extendIntoHorizontalPadding
import io.legado.app.ui.main.SplashRevealState
import io.legado.app.ui.main.MainNavRouteTracker
import io.legado.app.ui.main.MainRouteHome
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.MochiGlow
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import coil3.ImageLoader
import coil3.compose.AsyncImage
import io.legado.app.ui.theme.rememberImageSeedColor
import io.legado.app.ui.theme.forGlowTint
import org.koin.compose.koinInject
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.theme.AppThemeMode
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.book.BookRatingRangeSheet
import io.legado.app.ui.widget.components.book.SearchBookPreviewSheet
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.button.series.SmallPlainButton
import io.legado.app.ui.widget.components.button.series.SmallTonalButton
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.conflict.BookshelfConflictSheet
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.image.cover.BookshelfCover
import io.legado.app.ui.widget.components.image.cover.rememberSharedCoverSourceRadius
import io.legado.app.ui.widget.components.menu.AppAction
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.menu.AppActionMenu
import io.legado.app.ui.widget.components.menu.AppChoiceDropdown
import io.legado.app.ui.widget.components.menu.AppChoiceOption
import io.legado.app.ui.widget.components.menu.MochiListChoiceRow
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonColors
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.picker.MochiWheelPicker
import ui.feice.mochi.theme.MochiGraphics
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

@Composable
fun HomeRouteScreen(
    scrollToTopRequest: Long = 0L,
    onScrollToTopRequestHandled: (Long) -> Unit = {},
    onOpenBook: (Book, sharedCoverKey: String?) -> Unit,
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
    onNavigateToHomeBookList: (HomeBookListKind) -> Unit = {},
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
                is HomeEffect.OpenBook -> onOpenBook(
                    effect.book,
                    when {
                        effect.fromContinueButton ->
                            readerStartButtonSharedElementKey(effect.book.bookUrl)

                        effect.fromToReadButton ->
                            readerStartButtonSharedElementKey(effect.book.bookUrl, "home-to-read-list")

                        else -> null
                    },
                )
                HomeEffect.OpenBackupSettings -> onOpenBackupSettings()
                is HomeEffect.OpenBookList -> onNavigateToHomeBookList(effect.kind)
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
        onOpenBookInfo = { book, sharedKey ->
            // 与阅读页同一个封面共享元素契约：点轮播进详情，不绕过详情直接开读
            onNavigateToBookInfo(
                book.name,
                book.author,
                book.bookUrl,
                book.origin,
                book.coverPath,
                sharedKey ?: homeCarouselCoverKey(book.bookUrl),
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
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit = { _, _ -> },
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

    val homeBarActions: @Composable () -> Unit = {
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
                        AppAction(
                            "dashboard_style",
                            stringResource(R.string.home_dashboard_custom_style),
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
                    id == "dashboard_style" ->
                        onIntent(HomeIntent.DashboardStyleClick)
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
    }

    // 首页是自管滚动（dashboardScrollState + 首页模块的 nestedScroll），顶栏自身的
    // M3 折叠量在这里基本不动。直接把首页滚动进度喂给顶栏，渐进模糊/玻璃才会跟手：
    // 0 = 顶部未滚动（几乎不糊），1 = 滑过约 80dp 后完全糊住状态栏那一条。
    val homeScrollState = rememberScrollState()
    val homeBlurDistancePx = with(LocalDensity.current) { 80.dp.toPx() }
    val homeBlurProgress = { (homeScrollState.value / homeBlurDistancePx).coerceIn(0f, 1f) }
    // 「正在阅读」的柔光在滑动期间暂停，停手 3s 后继续漂移（详见 RecentBookCard）。
    // 首页是否还在屏幕上：切去书架等分页时首页的速度驱动不能继续写全局玻璃倍数，
    // 否则会把书架快滑刚调粗的采样又改回去，玻璃小图层反复重建反而更卡。
    val (homeOnScreenModifier, homeOnScreen) = rememberIsOnScreen()

    // 首页被二级页盖住（栈顶不是首页，如总览/阅读记录/待读清单二级页）时也算「不在屏幕上」：
    // 转场期间下层页每帧都要重录整页玻璃，柔光若继续推进，首页还在自我重绘抢帧，
    // 表现就是「只有从首页进二级页会卡一下、从我的进不会」。
    //
    // 这些状态**不在首页组合里读**：之前在组合里 collect 路由栈、读 isScrollInProgress，
    // 每次进出二级页 / 滚动启停都会把整个首页（十几张玻璃卡片）重组一遍，
    // 正好压在转场帧上。现在改成组合外观察，用 lambda 交给真正需要它的柔光卡片。
    val navRouteTracker = koinInject<MainNavRouteTracker>()
    val homeCoveredByRoute = remember { mutableStateOf(false) }
    // 揭开（退出二级页）后转场还要跑几百毫秒，这段时间首页既在参与转场、又要每帧重录整页玻璃。
    // 柔光若立刻恢复，首页会一边转场一边自我重绘，退出动画就会从头卡到尾。
    // 因此揭开后先等转场落定，再和玻璃解冻同一时刻恢复柔光。
    val homeTransitionSettling = remember { mutableStateOf(false) }
    val homeGlowPaused: () -> Boolean = remember(homeScrollState) {
        {
            homeScrollState.isScrollInProgress ||
                !SplashRevealState.revealFinished ||
                homeCoveredByRoute.value ||
                homeTransitionSettling.value
        }
    }
    // 转场时长随「动画速率」档位变化，解冻/恢复的等待时间跟着同一个倍率走。
    val navigationDurationScale =
        LocalAppUiConfiguration.current.appShell.navigationAnimationSpeed.durationScale

    // 快速滑动时把玻璃面色采样分辨率调粗（3→4 倍降采样），停手后调回：
    // 滑动期间模糊/折射的像素量降到约 56%，静止观感与原来完全一致。
    // 只在一次滑动的开始/结束各切一次（6 帧滞回）；逐帧调会让所有玻璃不停重建小图层，反而更卡。
    val fastGlassSpeedPxPerS = with(LocalDensity.current) { 600.dp.toPx() }
    DisposableEffect(homeScrollState) {
        onDispose { MochiGraphics.glassDownsample = 3 }
    }
    // 首页被二级页盖住的那几百毫秒里，下层页每帧都要重录整页玻璃（首页玻璃卡最多，是入场卡顿的主因）。
    // 期间把采样放到最粗（3→5，取样像素量约为原来的 36%），转场结束后立刻恢复；
    // 玻璃只在动的那几帧变糊一点点，静止观感和原来完全一致。
    LaunchedEffect(navRouteTracker) {
        var wasCovered = false
        snapshotFlow { navRouteTracker.backStack.value.lastOrNull() != MainRouteHome }
            .distinctUntilChanged()
            .collectLatest { covered ->
                homeCoveredByRoute.value = covered
                if (covered) {
                    wasCovered = true
                    // 3.27.71：转场期间**只冻结取样，不再改降采样档位**。
                    // 之前从 3 调到 6 会让 finishDown 从 1 变 2，所有玻璃卡在同一帧重录一次；
                    // 转场结束后再调回 3 又整体重录一次——两次都正好压在转场前后，
                    // 就是「进入卡一下 / 退出末尾卡一下」的来源。冻住取样本身就够用：
                    // 首页被盖住时玻璃不绘制，退出转场期间沿用同一份取样，观感完全一致。
                    MochiGraphics.glassHomeHold = true
                    MochiGraphics.glassBackdropFrozen = true
                    MochiGraphics.glassTransitionActive = true
                    // 进入二级页的转场结束后首页已经不可见：释放这层保护，避免其他页面继续导航
                    // 时被首页的全局冻结拖住。若期间立刻返回，collectLatest 会取消这里，改走下面的
                    // 退出分支重新接管。
                    delay((1000L * navigationDurationScale).toLong())
                    if (MochiGraphics.glassHomeHold) {
                        MochiGraphics.glassHomeHold = false
                        MochiGraphics.glassBackdropFrozen = false
                        MochiGraphics.glassTransitionActive = false
                    }
                } else if (wasCovered || MochiGraphics.glassTransitionActive) {
                    // 揭开/退出转场在真机上约 400–600ms（默认档 1.45× ≈ 900ms）。
                    // 转场结束后不立刻解除低清/冻结：落定瞬间恢复全分辨率会让整页玻璃同一帧
                    // 重录并跑全尺寸收尾着色器（实测单帧 600ms+）。这段时间先暂停柔光，
                    // 等动画走完只恢复柔光；玻璃的低清/冻结保护继续留着，等用户真正滚动首页
                    // 或首页离开组合时再释放（滚动路径本来就会切降采样，不会额外抖动）。
                    MochiGraphics.glassHomeHold = true
                    MochiGraphics.glassBackdropFrozen = true
                    MochiGraphics.glassTransitionActive = true
                    homeTransitionSettling.value = true
                    delay((1200L * navigationDurationScale).toLong())
                    homeTransitionSettling.value = false
                }
            }
    }
    DisposableEffect(Unit) {
        onDispose {
            MochiGraphics.glassHomeHold = false
            MochiGraphics.glassBackdropFrozen = false
            MochiGraphics.glassTransitionActive = false
        }
    }
    LaunchedEffect(homeScrollState, fastGlassSpeedPxPerS) {
        var prevValue = homeScrollState.value
        var prevNanos = 0L
        var fast = false
        var calmFrames = 0
        while (true) {
            withFrameNanos { now ->
                val value = homeScrollState.value
                if (!homeOnScreen) {
                    if (fast) {
                        fast = false
                        MochiGraphics.glassDownsample = 3
                    }
                    calmFrames = 0
                } else if (prevNanos != 0L) {
                    val dt = (now - prevNanos) / 1_000_000_000f
                    val speed = if (dt > 0f) kotlin.math.abs(value - prevValue) / dt else 0f
                    if (homeScrollState.isScrollInProgress && MochiGraphics.glassHomeHold) {
                        // 用户开始滚动：释放转场后的低清/冻结保护，同时立刻进入快速滑动档，
                        // 让 finishDown 继续留在 2，不产生一次全分辨率重录尖峰。
                        MochiGraphics.glassHomeHold = false
                        MochiGraphics.glassTransitionActive = false
                        MochiGraphics.glassBackdropFrozen = false
                        if (!fast) {
                            fast = true
                            MochiGraphics.glassDownsample = 4
                        }
                    }
                    if (speed > fastGlassSpeedPxPerS) {
                        calmFrames = 0
                        // 用户开始滚动就立刻解冻取样：不必等到转场后的等待计时结束，
                        // 也不会让「刚返回时滑动」看到冻结的旧背景。
                        MochiGraphics.glassBackdropFrozen = false
                        if (!fast) {
                            fast = true
                            MochiGraphics.glassDownsample = 4
                        }
                    } else {
                        calmFrames++
                        if (fast && calmFrames >= 6) {
                            fast = false
                            MochiGraphics.glassDownsample = 3
                        }
                    }
                }
                prevValue = value
                prevNanos = now
            }
        }
    }

    // 首页封面清单持续落盘：下次冷启动按它提前解码（等价于「退出前预备下次启动」，
    // 且不依赖 Android 并不可靠的退出回调）。防抖 1.5s，数据抖动时不频繁写盘。
    val homeCoverPreloader = koinInject<HomeCoverPreloader>()
    LaunchedEffect(
        state.recentBook,
        state.recentBooks,
        state.carouselBooks,
        state.toReadBooks,
        state.inProgressBooks,
    ) {
        delay(1_500L)
        val entries = buildList {
            fun offer(slot: String, bookUrl: String?, coverPath: String?, origin: String?) {
                if (!bookUrl.isNullOrBlank() && !coverPath.isNullOrBlank()) {
                    add(HomeCoverPreloader.Entry(slot, bookUrl, coverPath, origin))
                }
            }
            state.recentBook?.let {
                offer(HomeCoverPreloader.SLOT_RECENT, it.bookUrl, it.coverPath, it.origin)
            }
            state.recentBooks.forEach {
                offer(HomeCoverPreloader.SLOT_RECENT, it.bookUrl, it.coverPath, it.origin)
            }
            state.carouselBooks.forEach {
                offer(HomeCoverPreloader.SLOT_CAROUSEL, it.bookUrl, it.coverPath, it.origin)
            }
            state.toReadBooks.take(TO_READ_LIST_PREVIEW_COUNT).forEach {
                offer(HomeCoverPreloader.SLOT_TO_READ, it.bookUrl, it.coverPath, it.origin)
            }
            state.inProgressBooks.take(TO_READ_LIST_PREVIEW_COUNT).forEach {
                offer(HomeCoverPreloader.SLOT_IN_PROGRESS, it.bookUrl, it.coverPath, it.origin)
            }
        }
        homeCoverPreloader.updateManifest(entries)
    }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                // 「首页」大标题可在首页组件里关掉：关掉后顶栏只留操作按钮，
                // 展开区不画标题（空串），给内容让位。
                title = if (state.homeHeaderVisible) stringResource(R.string.home) else "",
                // 大标题下不再挂当前模块名：首页页签本身已经用一屏一模块表达，
                // 副标题只会和正文第一个区块抢位置。
                subtitle = null,
                scrollBehavior = scrollBehavior,
                scrollBlurProgress = homeBlurProgress,
                actions = { homeBarActions() },
            )
        },
    ) { paddingValues ->
        // 下拉刷新会和越界回弹抢手势，刷新入口改由右上角更多菜单提供。
        Box(modifier = Modifier.fillMaxSize().then(homeOnScreenModifier)) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val dashboardScrollState = homeScrollState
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
                // 组件区被全部关掉时没人发 contentWarm，这里兜底置位，
                // 否则下面的模块流和开屏握手都会一直等不到信号。
                // 必须等配置真正到达（dashboardSectionsReady）再判断，初始空列表不算「全关」。
                LaunchedEffect(hasDashboard, state.dashboardSectionsReady) {
                    if (state.dashboardSectionsReady && !hasDashboard) {
                        withFrameNanos { }
                        SplashRevealState.contentWarm = true
                        SplashRevealState.modulesWarm = true
                    }
                }
                // 模块流关闭时没人发 modulesWarm，这里兜底：组件区暖机完成即视为模块也就绪。
                LaunchedEffect(state.homepageModulesEnabled, SplashRevealState.contentWarm) {
                    if (!state.homepageModulesEnabled && SplashRevealState.contentWarm) {
                        withFrameNanos { }
                        SplashRevealState.modulesWarm = true
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .appVerticalScroll(dashboardScrollState),
                ) {
                    // 斜向封面排第一且关闭标题时，整块作为顶部内容区：连状态栏留白也不留，
                    // 让封面墙直接铺到屏幕最上方（和书架顶部展示的观感一致）。
                    val diagonalLeads =
                        !state.homeHeaderVisible &&
                            state.visibleSections.firstOrNull() ==
                            HomeDashboardSection.DiagonalCovers
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(
                                when {
                                    diagonalLeads -> 0.dp
                                    // 关掉首页大标题后顶栏只剩一条窄栏，正文再按原顶栏高度让位会空一大块，
                                    // 往上收 24dp 贴回去。
                                    !state.homeHeaderVisible ->
                                        (paddingValues.calculateTopPadding() - 24.dp)
                                            .coerceAtLeast(0.dp) + 8.dp

                                    else -> paddingValues.calculateTopPadding() + 8.dp
                                }
                            ),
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
                            // 开屏圆形展开完成前柔光也先停着：揭开动画期间界面保持静止才顺。
                            glowPaused = homeGlowPaused,
                        )
                    }

                    // 「首页模块」关闭时不显示模块流，首页只保留上面的组件区。
                    // 模块流（书源模块 + 整屏 Lazy 列表）也等组件区组合完再上：
                    // 冷启动时它在开屏遮罩后面组合，不和首屏抢主线程；返回热启动时信号早已置位，立即显示。
                    if (state.homepageModulesEnabled && SplashRevealState.contentWarm) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(viewportHeight),
                        ) {
                            // 模块流首帧真正画出来后通知开屏：圆形展开等这个信号再播，
                            // 整屏 Lazy 列表/Pager 的组合不再和揭开动画叠在一起抢主线程。
                            LaunchedEffect(Unit) {
                                withFrameNanos { }
                                withFrameNanos { }
                                SplashRevealState.modulesWarm = true
                            }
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
            recentBooksLayout = state.recentBooksLayout,
            dashboardLongPressEditEnabled = state.dashboardLongPressEditEnabled,
            homeHeaderVisible = state.homeHeaderVisible,
            revisitMinRating = state.revisitMinRating,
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
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    /** 首页正在滑动：动态柔光暂停推进。 */
    glowPaused: () -> Boolean = { false },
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
    // 冷启动渐进组合：首帧只组合前两个组件，之后每帧再补两个，其余等开屏遮罩还盖着的时候补完。
    // 十几张卡片一次性组合会同时触发封面解码、液态玻璃采样与着色器编译，开屏几秒明显掉帧；
    // 每帧只补两张把尖峰摊平，重活都在遮罩后面干，干完给开屏发 contentWarm 信号，圆形展开才开始。
    // 用 rememberSaveable：从书籍详情返回首页时不能退回「只有两个组件」的矮内容，
    // 否则滚动位置会被钳到顶部，回不到离开时的地方。
    var composedSlotCount by rememberSaveable { mutableIntStateOf(DASHBOARD_FIRST_FRAME_SLOT_COUNT) }
    // rememberSaveable 会在冷启动恢复上次「已补完」的数量，导致首帧又一次性组合十几张卡片——
    // 渐进削峰就只在安装后第一次启动生效。冷启动（开屏还没消费）回退到首帧数量重走渐进；
    // 同进程从详情返回（开屏已消费）保留恢复值，滚动位置才不会被钳回顶部。
    LaunchedEffect(Unit) {
        if (!SplashRevealState.consumed) {
            composedSlotCount = minOf(composedSlotCount, DASHBOARD_FIRST_FRAME_SLOT_COUNT)
        }
    }
    LaunchedEffect(slots.size) {
        withFrameNanos { }
        while (composedSlotCount < slots.size) {
            composedSlotCount = minOf(composedSlotCount + DASHBOARD_SLOT_STEP, slots.size)
            withFrameNanos { }
        }
        // 配置还没到（组件清单为空）时不能提前发信号：等清单确定后再补完剩下的组件；
        // 配置迟迟不到也有兜底超时，开屏握手不会挂死（清单后到由 effect 重跑继续补）。
        withTimeoutOrNull(1_500L) {
            snapshotFlow { state.dashboardSectionsReady }.first { it }
        }
        while (composedSlotCount < slots.size) {
            composedSlotCount = minOf(composedSlotCount + DASHBOARD_SLOT_STEP, slots.size)
            withFrameNanos { }
        }
        // 等补完的组件真正画出来两帧，再通知开屏可以揭开。
        withFrameNanos { }
        SplashRevealState.contentWarm = true
    }
    val visibleSlots = slots.take(composedSlotCount)

    if (isLandscape && visibleSlots.size > 1) {
        // 横屏按内容高度贪心分列：每个卡片放进当前较矮的一列，避免左右高度差过大。
        val columns = remember(visibleSlots) { dashboardColumns(visibleSlots) }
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
                    glowPaused = glowPaused,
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
                    glowPaused = glowPaused,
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
                visibleSlots.forEach { section ->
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
                                glowPaused = glowPaused,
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
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    editMode: Boolean = false,
    longPressEditEnabled: Boolean = false,
    onEnterEdit: () -> Unit = {},
    onMoveToColumn: (HomeDashboardSection, Boolean) -> Unit = { _, _ -> },
    glowPaused: () -> Boolean = { false },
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
                        glowPaused = glowPaused,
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
            // 滚出可视区（上下各留一屏余量）的卡片不画：首页不是 Lazy 列表，
            // 不画的话玻璃收尾着色器、阴影和柔光都白跑，滑动时省的是看不见的像素。
            .drawOnlyWhenNearViewport()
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
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    glowPaused: () -> Boolean = { false },
) {
    when (section) {
        HomeDashboardSection.DimensionalBookshelf -> if (state.dimensionalShelfBooks.isNotEmpty()) {
            HomeDimensionalShelf(
                books = state.dimensionalShelfBooks,
                onOpenBook = { url -> onIntent(HomeIntent.RecentHistoryBookClick(url)) },
                onOpenBookInfo = onOpenBookInfo,
            )
        }

        HomeDashboardSection.DiagonalCovers -> if (state.dimensionalShelfBooks.isNotEmpty()) {
            HomeDiagonalCovers(
                books = state.dimensionalShelfBooks,
                onOpenBook = { url -> onIntent(HomeIntent.RecentHistoryBookClick(url)) },
                onOpenBookInfo = onOpenBookInfo,
                // 斜向封面排第一且关闭标题时，封面顶到状态栏，顶部不再做渐隐遮罩。
                fadeTopEdge = state.homeHeaderVisible ||
                    state.visibleSections.firstOrNull() != HomeDashboardSection.DiagonalCovers,
            )
        }

        HomeDashboardSection.RecentBook -> RecentBookCard(
            book = state.recentBook,
            onClick = { onIntent(HomeIntent.RecentBookClick) },
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            glowPaused = glowPaused,
        )

        HomeDashboardSection.ToReadList -> ToReadListCard(
            books = state.toReadBooks,
            onOpenBook = { url ->
                onIntent(HomeIntent.RecentHistoryBookClick(url, fromStartButton = true))
            },
            onOpenBookInfo = onOpenBookInfo,
            onOpenMore = { onIntent(HomeIntent.OpenBookList(HomeBookListKind.ToRead)) },
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
        )

        HomeDashboardSection.ReadingList -> InProgressListCard(
            books = state.inProgressBooks,
            onOpenBook = { url ->
                onIntent(HomeIntent.RecentHistoryBookClick(url))
            },
            onOpenBookInfo = onOpenBookInfo,
            onOpenMore = { onIntent(HomeIntent.OpenBookList(HomeBookListKind.InProgress)) },
        )

        HomeDashboardSection.RevisitList -> RevisitListCard(
            books = state.revisitBooks,
            onOpenBook = { url ->
                onIntent(HomeIntent.RecentHistoryBookClick(url))
            },
            onOpenBookInfo = onOpenBookInfo,
            onOpenMore = { onIntent(HomeIntent.OpenBookList(HomeBookListKind.Revisit)) },
            onEdit = { onIntent(HomeIntent.RevisitRatingRangeEdit) },
        )

        HomeDashboardSection.BookCarousel -> if (state.carouselBooks.isNotEmpty()) {
            RandomBooksCarousel(
                books = state.carouselBooks,
                autoPlay = state.carouselAutoPlay,
                style = state.carouselStyle,
                // 轮播只做发现入口：点书进详情页，不直接跳阅读
                onBookClick = { book ->
                    onOpenBookInfo(
                        book,
                        if (state.carouselStyle == CAROUSEL_STYLE_LARGE) {
                            homeCarouselCardSharedElementKey(book.bookUrl)
                        } else {
                            homeCarouselCoverKey(book.bookUrl)
                        },
                    )
                },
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
            denseBottom = true,
        )

        HomeDashboardSection.RecentBooks -> if (state.recentBooks.isNotEmpty()) {
            RecentBooksSection(
                books = state.recentBooks,
                onBookClick = { url -> onIntent(HomeIntent.RecentHistoryBookClick(url)) },
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                layout = state.recentBooksLayout,
            )
        }

        HomeDashboardSection.ShelfProgress -> ShelfProgressCard(
            stat = state.shelfProgress,
            applyAdaptiveHorizontalPadding = false,
        )

        HomeDashboardSection.DailyGoal -> ReadingGoalCard(
            todayReadTimeMillis = state.todayReadTimeMillis,
            goalMinutes = state.dailyGoalMinutes,
            recentBookName = state.recentBook?.name,
            recentBookUrl = state.recentBook?.bookUrl,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            onClick = { onIntent(HomeIntent.ReadingGoalClick) },
            onContinueReading = { onIntent(HomeIntent.ContinueReadingClick) },
        )

        HomeDashboardSection.Memory -> state.memory?.let { memory ->
            MemoryCard(
                memory = memory,
                onOpenBookInfo = { onOpenBookInfo(memory.toCarouselUi(), null) },
            )
        }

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
    HomeDashboardSection.DimensionalBookshelf -> 230.dp
    HomeDashboardSection.DiagonalCovers -> 338.dp
    HomeDashboardSection.RecentBook -> 120.dp
    HomeDashboardSection.ToReadList -> 260.dp
    HomeDashboardSection.ReadingList -> 260.dp
    HomeDashboardSection.RevisitList -> 260.dp
    HomeDashboardSection.BookCarousel -> 250.dp
    HomeDashboardSection.TotalReadBooks -> 210.dp
    HomeDashboardSection.TotalReadTime,
    HomeDashboardSection.GoalStreak,
    HomeDashboardSection.GoalDays,
    HomeDashboardSection.FinishedBooks -> 140.dp
    HomeDashboardSection.ReadingTimeOfDay -> 220.dp
    HomeDashboardSection.ReadingHeatmap -> 210.dp
    HomeDashboardSection.RecentBooks -> 220.dp
    HomeDashboardSection.ShelfProgress -> 190.dp
    HomeDashboardSection.Memory -> 170.dp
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
    if (style == CAROUSEL_STYLE_LARGE) {
        CarouselLargeCards(
            books = books,
            pagerState = pagerState,
            onBookClick = onBookClick,
            modifier = modifier,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
        )
        return
    }
    // 经典横排也铺一层封面取色柔光，位置固定左上角不移动。
    val imageLoader = koinInject<ImageLoader>()
    val currentCarouselBook = books.getOrNull(pagerState.currentPage % books.size)
    val carouselSeed = rememberImageSeedColor(
        imageLoader = imageLoader,
        data = currentCarouselBook?.coverPath,
        requestKey = currentCarouselBook?.coverPath,
    )
    val carouselGlowTint = (carouselSeed ?: LegadoTheme.colorScheme.secondary)
        .forGlowTint(LegadoTheme.isDark)
    val carouselDark = LegadoTheme.isDark
    val classicGlow = if (style == 0 && MochiGlow.enabled) {
        Modifier.drawBehind {
            val strength = if (carouselDark) 0.24375f else 0.192f
            val center = Offset(52.dp.toPx(), 62.dp.toPx())
            val radius = 156.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    0f to carouselGlowTint.copy(alpha = strength),
                    0.55f to carouselGlowTint.copy(alpha = strength * 0.45f),
                    1f to carouselGlowTint.copy(alpha = 0f),
                    center = center,
                    radius = radius,
                ),
                center = center,
                radius = radius,
            )
        }
    } else {
        Modifier
    }
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(classicGlow)
                .padding(vertical = 12.6.dp),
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
                                crossfadeOnLoad = false,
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
                // 经典横排一次只露一本：左右内边距相等，下一页不再从右侧露边。
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 12.dp,
            ) { page ->
                val book = books[page % books.size]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 104.dp)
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
 * 「大卡片」随机推荐：封面居中、分割线、书名/作者/标签，整卡使用低饱和封面取色，
 * 进入详情页时由整张卡片做 sharedBounds 形变。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun CarouselLargeCards(
    books: ImmutableList<HomeCarouselBookUi>,
    pagerState: PagerState,
    onBookClick: (HomeCarouselBookUi) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val imageLoader = koinInject<ImageLoader>()
    val cardShape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier.fillMaxWidth(),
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
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            // 外层 HomeDashboardContent 已经统一给了 16dp 水平内边距，这里不能再加 start，
            // 否则大卡片左缘会比上下组件卡片多缩进 16dp。标题行保持自己的 16dp，
            // 与其它组件「卡片 16dp 外边距 + 内部标题 16dp」的视觉基线一致。
            val pageSpacing = 16.dp
            val cardWidth = (maxWidth - 64.dp).coerceAtLeast(200.dp)
            HorizontalPager(
                state = pagerState,
                overscrollEffect = null,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(start = 0.dp, end = 50.dp),
                pageSpacing = pageSpacing,
                pageSize = PageSize.Fixed(cardWidth),
            ) { page ->
                val book = books[page % books.size]
                val seed = rememberImageSeedColor(
                    imageLoader = imageLoader,
                    data = book.coverPath,
                    requestKey = book.coverPath ?: book.bookUrl,
                ) ?: LegadoTheme.colorScheme.secondary
                val hsl = FloatArray(3)
                ColorUtils.colorToHSL(seed.toArgb(), hsl)
                val saturation = (hsl[1] * 0.38f).coerceIn(0.05f, 0.24f)
                val hue = hsl[0] / 360f
                val cardBackground = if (LegadoTheme.isDark) {
                    Color.hsl(hue, saturation, 0.21f)
                } else {
                    Color.hsl(hue, saturation, 0.90f)
                }
                val useLightText = ColorUtils.calculateLuminance(seed.toArgb()) < 0.55f
                val contentColor = if (useLightText) {
                    Color.White.copy(alpha = 0.94f)
                } else {
                    Color(0xFF1D1B20)
                }
                val sharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                homeCarouselCardSharedElementKey(book.bookUrl)
                            ),
                            animatedVisibilityScope = animatedVisibilityScope,
                            clipInOverlayDuringTransition = OverlayClip(cardShape),
                        )
                    }
                } else {
                    Modifier
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(326.dp)
                        .then(sharedModifier)
                        .clip(cardShape)
                        .background(cardBackground)
                        .clickable(
                            role = Role.Button,
                            onClick = { onBookClick(book) },
                        )
                        .semantics {
                            contentDescription = bookAccessibilityLabel(book.name, book.author)
                            role = Role.Button
                        },
                ) {
                    val coverModel = book.coverPath
                    if (!coverModel.isNullOrBlank()) {
                        AsyncImage(
                            model = coverModel,
                            imageLoader = imageLoader,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    scaleX = 1.25f
                                    scaleY = 1.25f
                                }
                                .blur(90.dp),
                        )
                    }
                    // 20% 中性遮罩，压在模糊封面上保证文字可读性，不再用封面取色。
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                if (useLightText) Color.Black.copy(alpha = 0.20f)
                                else Color.White.copy(alpha = 0.20f)
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(148.dp)
                                    .aspectRatio(5f / 7f)
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = RoundedCornerShape(12.dp),
                                        clip = false,
                                    )
                                    .clip(RoundedCornerShape(12.dp)),
                            ) {
                                BookshelfCover(
                                    name = book.name,
                                    author = book.author,
                                    path = book.coverPath,
                                    sourceOrigin = book.origin,
                                    bookUrl = book.bookUrl,
                                    radius = 12.dp,
                                    modifier = Modifier.fillMaxSize(),
                                    coverModifier = Modifier.fillMaxSize(),
                                    crossfadeOnLoad = false,
                                    showSpine = false,
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            thickness = 0.5.dp,
                            color = contentColor.copy(alpha = 0.10f),
                        )
                        Spacer(Modifier.height(10.dp))
                        AppText(
                            text = book.name.wrapBookTitleAfterTenChars(),
                            style = LegadoTheme.typography.titleMediumEmphasized,
                            color = contentColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        AppText(
                            text = book.author,
                            style = LegadoTheme.typography.bodyMedium,
                            color = contentColor.copy(alpha = 0.66f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (book.tags.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                book.tags.take(4).forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(contentColor.copy(alpha = 0.07f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        AppText(
                                            text = tag,
                                            style = LegadoTheme.typography.labelSmall,
                                            color = contentColor.copy(alpha = 0.72f),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                                if (selected) LegadoTheme.colorScheme.primary
                                else LegadoTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                            ),
                    )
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
    // 容器尺寸（146dp 高）保持不变，内部堆叠卡整体缩小 15%：94 → 79.9dp，步进 40 → 34dp。
    val coverWidth = 80.dp
    val step = 34.dp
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
                    .shadow(5.dp, coverShape)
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
                    crossfadeOnLoad = false,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    sharedCoverKey = homeCarouselCoverKey(book.bookUrl),
                )
            }
        }
    }
}

private const val CAROUSEL_STYLE_STACK = 2
private const val CAROUSEL_STYLE_LARGE = 3
private const val CAROUSEL_STACK_LIMIT = 6
private const val CAROUSEL_INTERVAL_MILLIS = 4_000L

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
                    // 统计小卡上下内边距在上一版基础上再各加 25%。
                    top = 15.dp,
                    end = 16.dp,
                    bottom = 12.5.dp,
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

/**
 * 首页「立体书架」：复用书架页的 3D 书脊陈列。
 *
 * 点中间那本直接进阅读；长按/点两侧封面进详情页，和书架页立体书架的交互保持一致。
 */
@Composable
private fun HomeDimensionalShelf(
    books: ImmutableList<HomeCarouselBookUi>,
    onOpenBook: (String) -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
) {
    val shelfBooks = remember(books) {
        books.map { book ->
            DimensionalShelfBook(
                key = book.bookUrl,
                bookUrl = book.bookUrl,
                title = book.name,
                author = book.author,
                cover = book.coverPath,
                origin = book.origin,
            )
        }.toImmutableList()
    }
    DimensionalBookshelf(
        books = shelfBooks,
        onOpen = { index ->
            shelfBooks.getOrNull(index)?.let { onOpenBook(it.bookUrl) }
        },
        onPreview = { index ->
            books.getOrNull(index)?.let { onOpenBookInfo(it, null) }
        },
        // 首页内容整体有 16dp 水平边距；3D 书架要铺到屏幕两侧，
        // 用负边距抵掉，否则两端书脊会被裁掉一截。
        modifier = Modifier
            .fillMaxWidth()
            .extendIntoHorizontalPadding(16.dp),
        preferCache = true,
    )
}

@Composable
private fun HomeDiagonalCovers(
    books: ImmutableList<HomeCarouselBookUi>,
    onOpenBook: (String) -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
    fadeTopEdge: Boolean = true,
) {
    val headerBooks = remember(books) {
        books.map { book ->
            BookshelfHeaderBook(
                bookUrl = book.bookUrl,
                title = book.name,
                author = book.author,
                cover = book.coverPath,
                origin = book.origin,
            )
        }.toImmutableList()
    }
    // 关闭首页标题、斜向封面顶到最上方时，再把整块封面墙往上提 30dp：
    // 容器同步减高，下面的组件才会一起上移，而不是只在原地叠一层空白。
    val topLift = if (fadeTopEdge) 0.dp else 30.dp
    // 整块封面墙滚出屏幕后停掉自动滚动：不在屏幕上还在每帧滚一遍纯属白烧电。
    val (onScreenModifier, isOnScreen) = rememberIsOnScreen()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // 和立体书架一样铺满屏幕两侧，不受首页 16dp 内容边距影响。
            .extendIntoHorizontalPadding(16.dp)
            .height(338.dp - topLift)
            .then(onScreenModifier),
    ) {
        BookshelfHeader(
            style = BookshelfHeaderStyle.Diagonal,
            books = headerBooks,
            diagonalHeight = 338.dp,
            autoScroll = LocalConfig.homeDiagonalCoversAutoScroll && isOnScreen,
            fadeTopEdge = fadeTopEdge,
            // 顶部不做渐隐时，底部过渡加宽，封面和下方内容衔接更柔和。
            bottomFadeExtra = if (fadeTopEdge) 0.dp else 48.dp,
            onOpen = { index ->
                // 首页只做发现入口：点封面进详情页，不直接开始阅读。
                books.getOrNull(index)?.let { onOpenBookInfo(it, null) }
            },
            onPreview = { index ->
                books.getOrNull(index)?.let { onOpenBookInfo(it, null) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = -topLift),
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ToReadListCard(
    books: ImmutableList<HomeToReadBookUi>,
    onOpenBook: (String) -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
    onOpenMore: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    HomeBookListCard(
        books = books,
        titleRes = R.string.to_read_list,
        iconName = "list",
        startTextRes = R.string.start,
        sharedKeyPrefix = "home-to-read-list",
        emptyTextRes = R.string.reading_list_empty,
        onOpenBook = onOpenBook,
        onOpenBookInfo = onOpenBookInfo,
        onOpenMore = onOpenMore,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
}

/** 首页「在读清单」：书架「在读」分组，去掉当前正在阅读的那本。 */
@Composable
private fun InProgressListCard(
    books: ImmutableList<HomeToReadBookUi>,
    onOpenBook: (String) -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
    onOpenMore: () -> Unit,
) {
    HomeBookListCard(
        books = books,
        titleRes = R.string.reading_list_in_progress,
        iconName = "albums",
        startTextRes = R.string.continue_read,
        sharedKeyPrefix = "home-in-progress-list",
        emptyTextRes = R.string.reading_list_in_progress_empty,
        onOpenBook = onOpenBook,
        onOpenBookInfo = onOpenBookInfo,
        onOpenMore = onOpenMore,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun RevisitListCard(
    books: ImmutableList<HomeToReadBookUi>,
    onOpenBook: (String) -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
    onOpenMore: () -> Unit,
    onEdit: () -> Unit,
) {
    HomeBookListCard(
        books = books,
        titleRes = R.string.home_revisit_list,
        iconName = "star",
        startTextRes = R.string.home_revisit_start,
        sharedKeyPrefix = "home-revisit-list",
        emptyTextRes = R.string.home_revisit_list_empty,
        onOpenBook = onOpenBook,
        onOpenBookInfo = onOpenBookInfo,
        onOpenMore = onOpenMore,
        onEditClick = onEdit,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun HomeBookListCard(
    books: ImmutableList<HomeToReadBookUi>,
    @StringRes titleRes: Int,
    iconName: String,
    @StringRes startTextRes: Int,
    sharedKeyPrefix: String,
    @StringRes emptyTextRes: Int,
    onOpenBook: (String) -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
    onOpenMore: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val imageLoader = koinInject<ImageLoader>()
    val glowBook = books.firstOrNull()
    val glowSeed = rememberImageSeedColor(
        imageLoader = imageLoader,
        data = glowBook?.coverPath,
        requestKey = glowBook?.coverPath,
    ) ?: LegadoTheme.colorScheme.primary
    val dark = LegadoTheme.isDark
    val glowTint = glowSeed.forGlowTint(dark)
    // 卡片正文只列前几本，其余进「查看更多」二级页。
    val previewBooks = books.take(TO_READ_LIST_PREVIEW_COUNT)

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // 和「正在阅读」卡片同一套封面取色柔光；这里固定在左上角，
            // 颜色取待读清单第一本书的封面，让整张卡片和书列有颜色上的归属。
            Canvas(Modifier.matchParentSize()) {
                if (!MochiGlow.enabled) return@Canvas
                // 与「随机推荐」经典横排完全同一套柔光参数，只是颜色固定取第一本待读书的封面。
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
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MochiIonicon(
                    name = iconName,
                    contentDescription = null,
                    style = MochiIconStyle.Filled,
                    tint = LegadoTheme.colorScheme.primary,
                    size = 22.dp,
                )
                AppText(
                    text = stringResource(titleRes),
                    style = LegadoTheme.typography.titleMediumEmphasized,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (books.isNotEmpty()) {
                    TextCard(
                        text = books.size.toString(),
                        backgroundColor = LegadoTheme.colorScheme.secondaryContainer,
                        contentColor = LegadoTheme.colorScheme.onSecondaryContainer,
                        cornerRadius = 6.dp,
                        horizontalPadding = 6.dp,
                        verticalPadding = 2.dp,
                    )
                }
                if (onEditClick != null) {
                    SmallPlainButton(
                        onClick = onEditClick,
                        icon = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.rating_range),
                    )
                }
            }

            if (books.isEmpty()) {
                AppText(
                    text = stringResource(emptyTextRes),
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                previewBooks.forEachIndexed { index, book ->
                    val coverKey = bookCoverSharedElementKey(book.bookUrl, sharedKeyPrefix)
                    val startKey = readerStartButtonSharedElementKey(
                        book.bookUrl,
                        sharedKeyPrefix,
                    )
                    // 按钮是胶囊；阅读页据此从 20dp 圆角连续展开到整页屏幕圆角。
                    rememberSharedCoverSourceRadius(startKey, 20.dp)
                    val startSharedModifier = if (
                        sharedTransitionScope != null && animatedVisibilityScope != null
                    ) {
                        with(sharedTransitionScope) {
                            Modifier.sharedBounds(
                                rememberSharedContentState(startKey),
                                animatedVisibilityScope,
                            )
                        }
                    } else {
                        Modifier
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenBookInfo(book.toCarouselUi(), coverKey) }
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppText(
                            text = "${index + 1}",
                            style = LegadoTheme.typography.labelMedium,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(14.dp),
                        )
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .aspectRatio(5f / 7f),
                        ) {
                            BookshelfCover(
                                name = book.name,
                                author = book.author,
                                path = book.coverPath,
                                sourceOrigin = book.origin,
                                radius = 8.dp,
                                modifier = Modifier.fillMaxSize(),
                                coverModifier = Modifier.fillMaxSize(),
                                bookUrl = book.bookUrl,
                                crossfadeOnLoad = false,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                sharedCoverKey = coverKey,
                                sharedClipRadius = 8.dp,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            AppText(
                                text = book.name,
                                style = LegadoTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            AppText(
                                text = listOfNotNull(
                                    book.author.takeIf { it.isNotBlank() },
                                    book.wordCount,
                                ).joinToString(" · "),
                                style = LegadoTheme.typography.bodySmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        // 只有第一本给主操作按钮；其余行只作为打开入口，
                        // 一列重复按钮会把卡片挤成按钮墙。
                        if (index == 0) {
                            SmallTonalButton(
                                onClick = { onOpenBook(book.bookUrl) },
                                modifier = Modifier
                                    .width(84.dp)
                                    .height(40.dp)
                                    .then(startSharedModifier),
                                text = stringResource(startTextRes),
                                containerColor = LegadoTheme.colorScheme.onSurface,
                                contentColor = LegadoTheme.colorScheme.surface,
                            )
                        }
                    }
                }
                if (books.size > previewBooks.size) {
                    // 超过卡片容量时给一条整行长按钮；现代黑白下按底色明暗反色。
                    val monochrome =
                        ThemeResolver.resolveThemeMode(
                            LocalAppUiConfiguration.current.theme.appTheme
                        ) == AppThemeMode.Monochrome
                    val lightBackground =
                        LegadoTheme.colorScheme.background.luminance() > 0.5f
                    val moreContainer = when {
                        !monochrome -> LegadoTheme.colorScheme.primary
                        lightBackground -> Color.Black
                        else -> Color.White
                    }
                    val moreContent = when {
                        !monochrome -> LegadoTheme.colorScheme.onPrimary
                        lightBackground -> Color.White
                        else -> Color.Black
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(moreContainer)
                            .clickable { onOpenMore() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        AppText(
                            text = stringResource(R.string.to_read_list_view_more),
                            style = LegadoTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = moreContent,
                        )
                    }
                }
            }
            }
        }
    }
}

private const val TO_READ_LIST_PREVIEW_COUNT = 5

/** 「正在阅读」柔光在页面停手后多久恢复漂移（滑动期间一律暂停）。 */
private const val GLOW_RESUME_DELAY_MS = 3_000L

/** 柔光相位推进间隔：慢速漂移不需要逐帧刷新，14Hz 已足够平滑且省掉大半重绘。 */
private const val GLOW_TICK_MS = 70L

/** 柔光绕一圈的周期。 */
private const val GLOW_DRIFT_PERIOD_MS = 39_000f

/** 柔光呼吸的半周期（收缩 ↔ 扩张各 4.7s）。 */
private const val GLOW_BREATHE_HALF_MS = 4_700f

/** 冷启动首帧先组合几个首页组件，其余等首帧上屏后再补，避免开屏掉帧。 */
private const val DASHBOARD_FIRST_FRAME_SLOT_COUNT = 2

/** 渐进组合每帧补充的组件数：把十几张卡的组合尖峰摊到多帧，开屏遮罩盖着时看不出来。 */
private const val DASHBOARD_SLOT_STEP = 2

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun RecentBookCard(
    book: HomeRecentBookUi?,
    onClick: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    /** 首页正在滑动：柔光停在当前相位，停手 GLOW_RESUME_DELAY_MS 后才继续。 */
    glowPaused: () -> Boolean = { false },
) {
    // 「正在阅读」封面与「最近阅读」横向卡片统一：同一宽度常量、同一书架圆角。
    val coverShape = LocalAppUiConfiguration.current.bookshelf.coverCornerShape()
    val imageLoader = koinInject<ImageLoader>()
    val seedColor = rememberImageSeedColor(
        imageLoader = imageLoader,
        data = book?.coverPath,
        requestKey = book?.coverPath,
    )
    val tint = (seedColor ?: LegadoTheme.colorScheme.secondary)
        .forGlowTint(LegadoTheme.isDark)
    val dark = LegadoTheme.isDark
    val (onScreenModifier, isOnScreen) = rememberIsOnScreen()
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(onScreenModifier),
        onClick = if (book?.bookUrl != null) onClick else null,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            // 封面取色柔光：覆盖整张卡片缓慢漂移；起始相位和旋转方向都随机，
            // 不再固定从左半边逆时针绕圈。
            // 用可停的 Animatable 而不是 rememberInfiniteTransition：卡片滚出屏幕后
            // 停止推进，回来再接着走，避免看不见的卡片每帧都重绘。
            val phase = remember(book?.bookUrl) { kotlin.random.Random.nextFloat() * 6.2832f }
            val clockwise = remember(book?.bookUrl) { kotlin.random.Random.nextBoolean() }
            val direction = if (clockwise) 1f else -1f
            // 柔光是极慢的漂移（39s 一圈）和呼吸（4.7s 半周期），没必要按屏幕刷新率逐帧推进：
            // 每帧重绘会把整张玻璃卡片的面色/模糊/高光链整条重算一遍（模拟器实测 28ms/帧）。
            // 改成 ~14Hz 的定时器推进相位，肉眼分辨不出，重绘次数降到 1/4~1/6。
            val drift = remember { mutableFloatStateOf(phase) }
            val breathe = remember { mutableFloatStateOf(0f) }
            // isOnScreen = 卡片在可视范围内且应用在前台；任一不满足就停在当前相位，不在看不见时继续跑。
            // glowPaused = 首页正在滑动：滑动期间同样停在当前相位，停手 3s 后才继续漂移。
            LaunchedEffect(isOnScreen, book?.bookUrl) {
                if (!isOnScreen) return@LaunchedEffect
                snapshotFlow { glowPaused() }
                    .distinctUntilChanged()
                    .collectLatest { paused ->
                        if (paused) return@collectLatest
                        // 恢复前先静置 3s：手指停住但还在惯性滚动时不要立刻动起来。
                        delay(GLOW_RESUME_DELAY_MS)
                        val driftBase = drift.floatValue
                        val breatheBase = breathe.floatValue
                        val startNs = System.nanoTime()
                        while (isActive) {
                            delay(GLOW_TICK_MS)
                            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000f
                            drift.floatValue =
                                driftBase + direction * 6.2832f * (elapsedMs / GLOW_DRIFT_PERIOD_MS)
                            // 呼吸是 0→1→0 的三角波，按当前值反推出它在半个周期里的位置，暂停再继续时不会跳变。
                            val half = GLOW_BREATHE_HALF_MS
                            val t = (breatheBase * half + elapsedMs) % (2f * half)
                            breathe.floatValue = if (t < half) t / half else 1f - (t - half) / half
                        }
                    }
            }
            Canvas(Modifier.matchParentSize()) {
                if (!MochiGlow.enabled) return@Canvas
                val angle = drift.floatValue
                // 以卡片中心为圆心做椭圆轨道，横向覆盖到左右两侧，纵向覆盖上下大半张卡。
                val center = Offset(
                    x = size.width * (0.5f + 0.34f * cos(angle)),
                    y = size.height * (0.5f + 0.30f * sin(angle)),
                )
                val strength = if (dark) 0.24375f else 0.192f
                // 呼吸只改半径，不碰透明度，避免深色下忽明忽暗。
                val radius = 156.dp.toPx() * (0.92f + 0.16f * breathe.floatValue)
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to tint.copy(alpha = strength),
                        0.55f to tint.copy(alpha = strength * 0.45f),
                        1f to tint.copy(alpha = 0f),
                        center = center,
                        radius = radius,
                    ),
                    center = center,
                    radius = radius,
                )
            }
            Column(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 24.7.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                    Spacer(modifier = Modifier.weight(1f))
                    // 百分比标签移到标题行右侧，和「正在阅读」同一条基线。
                    book?.chapterProgress?.let { progress ->
                        val percent = remember(progress) {
                            (progress * 100f)
                                .roundToInt()
                                .coerceIn(0, 100)
                        }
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
                    // 封面高度决定右侧信息的排版高度：文字贴封面顶边，进度条贴封面底边。
                    val coverHeight = RECENT_BOOK_COVER_WIDTH * 7f / 5f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(RECENT_BOOK_COVER_WIDTH)
                                .aspectRatio(5f / 7f),
                        ) {
                            BookshelfCover(
                                name = book.name,
                                author = book.author,
                                path = book.coverPath,
                                sourceOrigin = book.origin,
                                // 圆角交给外层 Box 统一裁切，和「最近阅读」横向封面同一套圆角。
                                radius = 0.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(coverShape),
                                coverModifier = Modifier.fillMaxSize(),
                                crossfadeOnLoad = false,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                sharedCoverKey = book.bookUrl?.let(::bookCoverSharedElementKey),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = coverHeight),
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
                            book.chapterTitle?.takeIf { it.isNotBlank() }?.let { chapter ->
                                AppText(
                                    text = chapter,
                                    // 跑马灯本身只在文字溢出时才会跑；再叠加可视判断，
                                    // 卡片滚出屏幕或应用退到后台时立刻停，不再空转。
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (isOnScreen) Modifier.basicMarquee() else Modifier),
                                    style = LegadoTheme.typography.bodySmall,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            book.chapterProgress?.let { progress ->
                                RecentReadingProgress(
                                    progress = progress,
                                    modifier = Modifier.fillMaxWidth(0.85f),
                                )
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
    color: Color = LegadoTheme.colorScheme.primary,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "RecentReadingProgress",
    )
    val progressColor = color
    val trackColor = LegadoTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    Canvas(modifier.height(3.dp)) {
        val corners = CornerRadius(size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = corners)
        val filled = size.width * animatedProgress
        if (filled > 0f) {
            drawRoundRect(
                color = progressColor,
                topLeft = Offset(
                    if (layoutDirection == LayoutDirection.Rtl) size.width - filled else 0f,
                    0f,
                ),
                size = Size(filled, size.height),
                cornerRadius = corners,
            )
        }
    }
}

/**
 * 首页「最近阅读」：上游 5e439cba 的卡片改造落点。
 *
 * 横向 Pager 一次只放一本，后面两本用叠影封面露出一点边，底部按封面取色画一层柔光；
 * 页数在右上角用胶囊指示器表达，点击整页直接进阅读。
 */
/**
 * 首页「最近阅读」：横向封面列表 + 两端渐隐。
 */
@Composable
private fun RecentBooksSection(
    books: List<HomeRecentBookUi>,
    onBookClick: (String) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier,
    /** 0 = 横向封面卡片，1 = 竖向列表（和待读清单同一套排版）。 */
    layout: Int = 0,
) {
    if (layout == 1) {
        RecentBooksListCard(
            books = books,
            onBookClick = onBookClick,
            modifier = modifier,
        )
        return
    }
    val configuration = LocalConfiguration.current
    val maxItems = if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        RECENT_BOOKS_LANDSCAPE_LIMIT
    } else {
        RECENT_BOOKS_PORTRAIT_LIMIT
    }
    val visibleBooks = if (books.size > maxItems) books.take(maxItems) else books
    // 横向列表贴到卡片边缘时封面会被硬切掉，这里按「还能不能继续滚」在两端做渐隐遮罩。
    val rowState = rememberLazyListState()
    val canScrollBackward by remember { derivedStateOf { rowState.canScrollBackward } }
    val canScrollForward by remember { derivedStateOf { rowState.canScrollForward } }
    val edgeFadePx = with(LocalDensity.current) { 20.dp.toPx() }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 20.dp),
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
                state = rowState,
                modifier = Modifier
                    // 先离屏合成，再用 DstIn 把两端抹成渐隐：抹掉的是列表内容本身，
                    // 露出来的是下面的卡片底色，比盖一层白色渐变更干净。
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val fraction = (edgeFadePx / size.width)
                            .coerceIn(0.02f, 0.25f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to if (canScrollBackward) Color.Transparent else Color.Black,
                                fraction to Color.Black,
                                1f - fraction to Color.Black,
                                1f to if (canScrollForward) Color.Transparent else Color.Black,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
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

/**
 * 首页「最近阅读」的列表样式：和待读清单同一套排版——左上角封面取色柔光、行内序号+封面+书名，
 * 但最多 5 本，右上角不带数量胶囊。
 */
@Composable
private fun RecentBooksListCard(
    books: List<HomeRecentBookUi>,
    onBookClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageLoader = koinInject<ImageLoader>()
    val glowBook = books.firstOrNull()
    val glowSeed = rememberImageSeedColor(
        imageLoader = imageLoader,
        data = glowBook?.coverPath,
        requestKey = glowBook?.coverPath,
    ) ?: LegadoTheme.colorScheme.primary
    val dark = LegadoTheme.isDark
    val glowTint = glowSeed.forGlowTint(dark)
    val visibleBooks = books.take(TO_READ_LIST_PREVIEW_COUNT)

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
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
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                if (visibleBooks.isEmpty()) {
                    AppText(
                        text = stringResource(R.string.home_no_recent_reading),
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    visibleBooks.forEachIndexed { index, book ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { book.bookUrl?.let(onBookClick) }
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AppText(
                                text = "${index + 1}",
                                style = LegadoTheme.typography.labelMedium,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(14.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .aspectRatio(5f / 7f),
                            ) {
                                BookshelfCover(
                                    name = book.name,
                                    author = book.author,
                                    path = book.coverPath,
                                    sourceOrigin = book.origin,
                                    radius = 8.dp,
                                    modifier = Modifier.fillMaxSize(),
                                    coverModifier = Modifier.fillMaxSize(),
                                    bookUrl = book.bookUrl,
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                AppText(
                                    text = book.name,
                                    style = LegadoTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                AppText(
                                    text = book.chapterTitle
                                        ?: book.author.takeIf { it.isNotBlank() }
                                        ?: "",
                                    style = LegadoTheme.typography.bodySmall,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            book.chapterProgress?.let { progress ->
                                AppText(
                                    text = "${(progress * 100).roundToInt()}%",
                                    style = LegadoTheme.typography.labelSmall,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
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
            crossfadeOnLoad = false,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            sharedCoverKey = book.bookUrl?.let(::bookCoverSharedElementKey),
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ReadingGoalCard(
    todayReadTimeMillis: Long,
    goalMinutes: Int,
    recentBookName: String?,
    recentBookUrl: String?,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onClick: () -> Unit,
    onContinueReading: () -> Unit,
) {
    val progress = (todayReadTimeMillis / 60_000f / goalMinutes)
        .coerceIn(0f, 1f)
    val clockText = remember(todayReadTimeMillis) { formatReadingClock(todayReadTimeMillis) }
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    // 继续阅读按钮的共享元素 key：与阅读页 route 上的 sharedCoverKey 同一个值。
    val startKey = recentBookUrl
        ?.takeIf { it.isNotBlank() }
        ?.let(::readerStartButtonSharedElementKey)

    // 整卡不再响应点击：只有右上角的编辑按钮进入设定阅读目标，
    // 否则点空白处也会弹设定，和那颗按钮的语义重复。
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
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
                    text = stringResource(R.string.home_reading_goal),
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
                    .width(ReadingGoalRingWidth)
                    .padding(top = 8.dp)
                    .aspectRatio(2f),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AppText(
                        text = stringResource(R.string.home_today_reading_progress),
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                    // 已阅读时长精确到秒，字号在原 headlineSmall 基础上放大 40%，
                    // 让时间成为这块区域的视觉主体。
                    val valueStyle = LegadoTheme.typography.headlineSmall
                    AppText(
                        text = clockText,
                        style = valueStyle.copy(
                            fontSize = valueStyle.fontSize * 1.4f,
                            lineHeight = valueStyle.lineHeight * 1.2f,
                        ),
                        fontWeight = FontWeight.Bold,
                    )
                    AppText(
                        text = stringResource(R.string.home_goal_target, goalMinutes),
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!recentBookName.isNullOrBlank()) {
                // 按钮宽度和半圆环两端对齐（240dp），两行分别放动作和书名。
                val buttonModifier = Modifier
                    .width(ReadingGoalRingWidth)
                    .padding(top = 12.dp)
                // 按按钮本身做共享元素锚点：进阅读页时正文从这颗按钮长成整页，
                // 而不是从底部附件条/最近阅读封面飞出来。
                if (startKey != null && sharedTransitionScope != null && animatedVisibilityScope != null) {
                    with(sharedTransitionScope) {
                        Modifier.sharedBounds(
                            rememberSharedContentState(startKey),
                            animatedVisibilityScope,
                        )
                    }
                } else {
                    Modifier
                }.let { sharedModifier ->
                    if (isMochi) {
                        MochiButton(
                            onClick = onContinueReading,
                            modifier = buttonModifier.then(sharedModifier),
                            // 跟随种子色：和上方进度环同一个 primary，而不是 Tonal 的
                            // secondaryContainer（换种子后是一片和主题无关的粉/橙色）。
                            style = MochiButtonStyle.Filled,
                            // Mochi 自己的 colorScheme 在部分配比下和 Material 种子色不同步，
                            // 这里显式用 LegadoTheme 的 primary/onPrimary，保证按钮和圆环同色。
                            colors = MochiButtonColors(
                                container = LegadoTheme.colorScheme.primary,
                                content = LegadoTheme.colorScheme.onPrimary,
                                outline = Color.Transparent,
                                pressedContainer = Color.Transparent,
                                glow = Color.White.copy(
                                    alpha = if (LegadoTheme.isDark) 0.22f else 0.35f
                                ),
                                disabledContainer = LegadoTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                disabledContent = LegadoTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            ),
                            minHeight = 40.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AppText(
                                    text = stringResource(R.string.home_continue_reading),
                                    style = LegadoTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LegadoTheme.colorScheme.onPrimary,
                                )
                                AppText(
                                    text = "《$recentBookName》",
                                    style = LegadoTheme.typography.bodySmall,
                                    color = LegadoTheme.colorScheme.onPrimary
                                        .copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = onContinueReading,
                            modifier = buttonModifier.then(sharedModifier),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AppText(
                                    text = stringResource(R.string.home_continue_reading),
                                    style = LegadoTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LegadoTheme.colorScheme.onPrimary,
                                )
                                AppText(
                                    text = "《$recentBookName》",
                                    style = LegadoTheme.typography.bodySmall,
                                    color = LegadoTheme.colorScheme.onPrimary
                                        .copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 阅读目标半圆环的宽度；下方「继续阅读」按钮按同一宽度对齐圆环两端。 */
private val ReadingGoalRingWidth = 240.dp

/** 今日已读时长：不足一小时用 m:ss（如 1:47），超过一小时用 h:mm:ss。 */
private fun formatReadingClock(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val two = { value: Long -> value.toString().padStart(2, '0') }
    return if (hours > 0) "$hours:${two(minutes)}:${two(seconds)}" else "$minutes:${two(seconds)}"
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
    var ignoreMode by remember { mutableStateOf<BackupIgnoreMode?>(null) }

    Box(modifier = Modifier.fillMaxWidth()) {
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
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        onClick = onBackup,
                        onLongClick = { ignoreMode = BackupIgnoreMode.Backup },
                        enabled = !isActionRunning,
                        icon = Icons.Default.CloudUpload,
                        text = stringResource(R.string.backup),
                    )
                    SmallTonalButton(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        onClick = onRestore,
                        onLongClick = { ignoreMode = BackupIgnoreMode.Restore },
                        enabled = !isActionRunning,
                        icon = Icons.Default.CloudDownload,
                        text = stringResource(R.string.restore),
                    )
                    SmallTonalButton(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        onClick = onOpenSettings,
                        enabled = !isActionRunning,
                        icon = Icons.Default.Settings,
                        text = stringResource(R.string.setting),
                    )
                }
            }
        }
    }
    BackupIgnoreItemsSheetHost(
        mode = ignoreMode,
        onDismissRequest = { ignoreMode = null },
    )
    }
}

@Composable
private fun HomeDashboardSettingsSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    sections: List<HomeDashboardSection>,
    homepageModulesEnabled: Boolean,
    onSectionVisibilityChanged: (HomeDashboardSection, Boolean) -> Unit,
    onSectionMove: (HomeDashboardSection, Int) -> Unit,
    onSectionOrderChanged: (List<HomeDashboardSection>) -> Unit,
    onHomepageModulesEnabledChanged: (Boolean) -> Unit,
) {
    if (!show) return
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.home_dashboard_settings),
        animateContentSize = !isMochi,
        mochiLayout = MochiSheetLayout.FitContent,
        mochiFixedBodyHeight = if (isMochi) 540.dp else null,
    ) {
        if (isMochi) {
            MochiHomeDashboardSettingsContent(
                sections = sections,
                homepageModulesEnabled = homepageModulesEnabled,
                onSectionVisibilityChanged = onSectionVisibilityChanged,
                onSectionOrderChanged = onSectionOrderChanged,
                onHomepageModulesEnabledChanged = onHomepageModulesEnabledChanged,
            )
        } else {
            // 非 Mochi 引擎保留旧列表交互。
            val orderedSections = remember(sections) {
                sections + HomeDashboardSection.entries.filterNot { it in sections }
            }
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
                }
                TinySwitchSettingItem(
                    title = stringResource(R.string.home_dashboard_homepage_modules),
                    checked = homepageModulesEnabled,
                    onCheckedChange = onHomepageModulesEnabledChanged,
                )
            }
        }
    }
}

@Composable
private fun MochiHomeDashboardSettingsContent(
    sections: List<HomeDashboardSection>,
    homepageModulesEnabled: Boolean,
    onSectionVisibilityChanged: (HomeDashboardSection, Boolean) -> Unit,
    onSectionOrderChanged: (List<HomeDashboardSection>) -> Unit,
    onHomepageModulesEnabledChanged: (Boolean) -> Unit,
) {
    val orderedVisible = remember { mutableStateOf(sections) }
    LaunchedEffect(sections) {
        orderedVisible.value = sections
    }
    val hiddenSections = remember(sections) {
        HomeDashboardSection.entries.filterNot { it in sections }
    }
    val listState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val current = orderedVisible.value
        if (from.index in current.indices && to.index in current.indices) {
            orderedVisible.value = current.toMutableList().apply {
                add(to.index, removeAt(from.index))
            }
        }
    }
    var dragMoved by remember { mutableStateOf(false) }
    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging && dragMoved) {
            dragMoved = false
            onSectionOrderChanged(orderedVisible.value)
        }
    }
    val haptic = LocalHapticFeedback.current
    val cardColors = MochiListDefaults.colors()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MochiListCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp),
            showDividers = false,
            animateHeight = false,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(
                    items = orderedVisible.value,
                    key = { _, section -> "section_${section.name}" },
                ) { index, section ->
                    val title = stringResource(section.labelRes())
                    ReorderableItem(
                        state = reorderableState,
                        key = "section_${section.name}",
                    ) { isDragging ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 1f else 0f)
                                .background(
                                    if (isDragging) cardColors.container else Color.Transparent
                                ),
                        ) {
                            MochiListRow(
                                title = title,
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        MochiSwitch(
                                            checked = true,
                                            onCheckedChange = { checked ->
                                                onSectionVisibilityChanged(section, checked)
                                            },
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .longPressDraggableHandle(
                                                    onDragStarted = {
                                                        dragMoved = true
                                                        haptic.performHapticFeedback(
                                                            HapticFeedbackType.GestureThresholdActivate
                                                        )
                                                    },
                                                    onDragStopped = {
                                                        haptic.performHapticFeedback(
                                                            HapticFeedbackType.GestureEnd
                                                        )
                                                    },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            MochiIonicon(
                                                name = "reorder-three",
                                                contentDescription = stringResource(
                                                    R.string.a11y_reorder_named,
                                                    title,
                                                ),
                                                style = MochiIconStyle.Filled,
                                                tint = LegadoTheme.colorScheme.onSurfaceVariant,
                                                size = 22.dp,
                                            )
                                        }
                                    }
                                },
                            )
                            if (index != orderedVisible.value.lastIndex || hiddenSections.isNotEmpty()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp),
                                    thickness = 0.5.dp,
                                    color = cardColors.divider,
                                )
                            }
                        }
                    }
                }
                itemsIndexed(
                    items = hiddenSections,
                    key = { _, section -> "hidden_${section.name}" },
                ) { index, section ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        MochiListRow(
                            title = stringResource(section.labelRes()),
                            trailing = {
                                MochiSwitch(
                                    checked = false,
                                    onCheckedChange = { checked ->
                                        if (checked) onSectionVisibilityChanged(section, true)
                                    },
                                )
                            },
                        )
                        if (index != hiddenSections.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = cardColors.divider,
                            )
                        }
                    }
                }
            }
        }
        // 「首页模块」属于首页组件，固定在列表最后，不参与拖动排序。
        MochiListSection(animateHeight = false) {
            MochiListRow(
                title = stringResource(R.string.home_dashboard_homepage_modules),
                trailing = {
                    MochiSwitch(
                        checked = homepageModulesEnabled,
                        onCheckedChange = onHomepageModulesEnabledChanged,
                    )
                },
            )
        }
    }
}

@Composable
private fun HomeDashboardStyleSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    carouselStyle: Int,
    recentBooksLayout: Int,
    dashboardLongPressEditEnabled: Boolean,
    homeHeaderVisible: Boolean,
    onCarouselStyleChanged: (Int) -> Unit,
    onRecentBooksLayoutChanged: (Int) -> Unit,
    onDashboardLongPressEditChanged: (Boolean) -> Unit,
    onHomeHeaderVisibleChanged: (Boolean) -> Unit,
) {
    if (!show) return
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    val classicStyleLabel = stringResource(R.string.home_carousel_style_classic)
    val mochiStyleLabel = stringResource(R.string.home_carousel_style_mochi)
    val stackStyleLabel = stringResource(R.string.home_carousel_style_stack)
    val largeStyleLabel = stringResource(R.string.home_carousel_style_large)
    val styleOptions = remember(classicStyleLabel, mochiStyleLabel, stackStyleLabel, largeStyleLabel) {
        persistentListOf(
            AppChoiceOption("0", classicStyleLabel),
            AppChoiceOption("1", mochiStyleLabel),
            AppChoiceOption("2", stackStyleLabel),
            AppChoiceOption("3", largeStyleLabel),
        )
    }
    val cardLayoutLabel = stringResource(R.string.home_recent_books_layout_card)
    val listLayoutLabel = stringResource(R.string.home_recent_books_layout_list)
    val layoutOptions = remember(cardLayoutLabel, listLayoutLabel) {
        persistentListOf(
            AppChoiceOption("0", cardLayoutLabel),
            AppChoiceOption("1", listLayoutLabel),
        )
    }
    var diagonalAutoScroll by remember {
        mutableStateOf(LocalConfig.homeDiagonalCoversAutoScroll)
    }
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.home_dashboard_custom_style),
        mochiLayout = MochiSheetLayout.FitContent,
    ) {
        if (isMochi) {
            MochiListSection(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                animateHeight = false,
            ) {
                MochiListChoiceRow(
                    title = stringResource(R.string.home_carousel_style),
                    options = styleOptions,
                    selectedId = carouselStyle.toString(),
                    onSelect = { id -> onCarouselStyleChanged(id.toIntOrNull() ?: 0) },
                )
                MochiListChoiceRow(
                    title = stringResource(R.string.home_recent_books_layout),
                    options = layoutOptions,
                    selectedId = recentBooksLayout.toString(),
                    onSelect = { id -> onRecentBooksLayoutChanged(id.toIntOrNull() ?: 0) },
                )
                MochiListRow(
                    title = stringResource(R.string.home_diagonal_auto_scroll),
                    subtitle = stringResource(R.string.home_diagonal_auto_scroll_summary),
                    trailing = {
                        MochiSwitch(
                            checked = diagonalAutoScroll,
                            onCheckedChange = {
                                diagonalAutoScroll = it
                                LocalConfig.homeDiagonalCoversAutoScroll = it
                            },
                        )
                    },
                )
                MochiListRow(
                    title = stringResource(R.string.home_header_visible),
                    trailing = {
                        MochiSwitch(
                            checked = homeHeaderVisible,
                            onCheckedChange = onHomeHeaderVisibleChanged,
                        )
                    },
                )
                MochiListRow(
                    title = stringResource(R.string.home_dashboard_long_press_edit),
                    trailing = {
                        MochiSwitch(
                            checked = dashboardLongPressEditEnabled,
                            onCheckedChange = onDashboardLongPressEditChanged,
                        )
                    },
                )
                MochiListRow(
                    title = stringResource(R.string.home_dashboard_glow_effect),
                    trailing = {
                        MochiSwitch(
                            checked = MochiGlow.enabled,
                            onCheckedChange = { MochiGlow.setGlowEnabled(it) },
                        )
                    },
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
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
                            text = styleOptions.firstOrNull { it.id == carouselStyle.toString() }?.label.orEmpty(),
                            style = LegadoTheme.typography.bodyMedium,
                            color = LegadoTheme.colorScheme.primary,
                        )
                    }
                }
                AppChoiceDropdown(
                    options = layoutOptions,
                    selectedId = recentBooksLayout.toString(),
                    onSelect = { id -> onRecentBooksLayoutChanged(id.toIntOrNull() ?: 0) },
                    title = stringResource(R.string.home_recent_books_layout),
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
                            text = stringResource(R.string.home_recent_books_layout),
                            style = LegadoTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        AppText(
                            text = layoutOptions.firstOrNull { it.id == recentBooksLayout.toString() }?.label.orEmpty(),
                            style = LegadoTheme.typography.bodyMedium,
                            color = LegadoTheme.colorScheme.primary,
                        )
                    }
                }
                TinySwitchSettingItem(
                    title = stringResource(R.string.home_diagonal_auto_scroll),
                    description = stringResource(R.string.home_diagonal_auto_scroll_summary),
                    checked = diagonalAutoScroll,
                    onCheckedChange = {
                        diagonalAutoScroll = it
                        LocalConfig.homeDiagonalCoversAutoScroll = it
                    },
                )
                TinySwitchSettingItem(
                    title = stringResource(R.string.home_header_visible),
                    checked = homeHeaderVisible,
                    onCheckedChange = onHomeHeaderVisibleChanged,
                )
                TinySwitchSettingItem(
                    title = stringResource(R.string.home_dashboard_long_press_edit),
                    checked = dashboardLongPressEditEnabled,
                    onCheckedChange = onDashboardLongPressEditChanged,
                )
                TinySwitchSettingItem(
                    title = stringResource(R.string.home_dashboard_glow_effect),
                    checked = MochiGlow.enabled,
                    onCheckedChange = { MochiGlow.setGlowEnabled(it) },
                )
            }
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

    // Mochi 主题下用底部 sheet + 滚筒选分钟数；其他引擎保留原数字输入弹窗。
    val useMochiGoalSheet = LegadoTheme.composeEngine == ComposeEngine.Mochi
    if (useMochiGoalSheet) {
        ReadingGoalSheet(
            dialog = goalDialog,
            onDismiss = { onIntent(HomeIntent.DismissDialog) },
            onConfirm = { onIntent(HomeIntent.UpdateReadingGoal(it)) },
        )
    } else {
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
    }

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

/**
 * 「设定阅读目标」底部 sheet：Mochi 滚筒按 5 分钟一档滚动，
 * 替代原来靠键盘输入数字的弹窗。
 */
@Composable
private fun ReadingGoalSheet(
    dialog: HomeDialog.SetReadingGoal?,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val step = 5
    val items = remember {
        (step..MAX_DAILY_READING_GOAL_MINUTES step step)
            .map { it.toString() }
            .toImmutableList()
    }
    fun indexOfMinutes(minutes: Int?): Int =
        ((((minutes ?: 60) / step) - 1).coerceIn(0, items.lastIndex))

    // 滚轮位置不能在 sheet 关闭时按「dialog 变 null」重置：
    // 那会把选中项弹回 60 分钟，收起动画里滚轮跟着往下滚并一路触发刻度震动。
    // 这里只在拿到新的目标值时才更新选中项。
    var selectedIndex by remember { mutableIntStateOf(indexOfMinutes(dialog?.currentMinutes)) }
    LaunchedEffect(dialog?.currentMinutes) {
        dialog?.currentMinutes?.let { selectedIndex = indexOfMinutes(it) }
    }
    AppModalBottomSheet(
        show = dialog != null,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.home_set_reading_goal),
        // 滚轮 sheet 固定半屏：允许上拉全屏会把滚轮拉高、标题和按钮跟着飘。
        mochiLargeAllowed = false,
        // 取消 / 确认改成标题左右两侧的圆形按钮，和标签库快速添加 sheet 一致。
        startAction = {
            MochiIconButton(
                onClick = onDismiss,
                style = MochiButtonStyle.Tonal,
                // 左侧取消用中性灰底（和顶栏按钮同一套配色），强调色只留给右侧确认。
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
                    onConfirm(
                        ((selectedIndex + 1) * step)
                            .coerceIn(1, MAX_DAILY_READING_GOAL_MINUTES)
                    )
                },
                style = MochiButtonStyle.Filled,
                size = 44.dp,
            ) {
                AppIcon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.ok),
                    // AppIcon 默认用 onSurface；黑白主题下按钮底是纯黑/纯白，
                    // 不显式取 onPrimary 会和底色融在一起（深色模式尤其明显）。
                    tint = LegadoTheme.colorScheme.onPrimary,
                    // 确认勾比取消叉略大一点，填充按钮上更实、更像 iOS 的 ✓
                    modifier = Modifier.size(22.dp),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MochiWheelPicker(
                items = items,
                selectedIndex = selectedIndex,
                onSelectedIndexChange = { selectedIndex = it },
                modifier = Modifier.fillMaxWidth(0.6f),
                label = stringResource(R.string.home_minutes),
            )
        }
    }
}

@Composable
private fun HomeSheets(
    sheet: HomeSheet?,
    sections: List<HomeDashboardSection>,
    homepageModulesEnabled: Boolean,
    carouselAutoPlay: Boolean,
    carouselStyle: Int,
    recentProgressStyle: Int,
    recentBooksLayout: Int,
    dashboardLongPressEditEnabled: Boolean,
    homeHeaderVisible: Boolean,
    revisitMinRating: Float,
    onIntent: (HomeIntent) -> Unit,
) {
    BookRatingRangeSheet(
        show = sheet is HomeSheet.RevisitRatingRange,
        selectedMinRating = revisitMinRating,
        onDismissRequest = { onIntent(HomeIntent.DismissSheet) },
        onSelect = { onIntent(HomeIntent.SetRevisitMinRating(it)) },
    )
    HomeDashboardSettingsSheet(
        show = sheet is HomeSheet.DashboardSettings,
        onDismissRequest = { onIntent(HomeIntent.DismissSheet) },
        sections = sections,
        homepageModulesEnabled = homepageModulesEnabled,
        onSectionVisibilityChanged = { section, visible ->
            onIntent(HomeIntent.SetSectionVisible(section, visible))
        },
        onSectionMove = { section, offset ->
            onIntent(HomeIntent.MoveSection(section, offset))
        },
        onSectionOrderChanged = { ordered ->
            onIntent(HomeIntent.SetSectionOrder(ordered))
        },
        onHomepageModulesEnabledChanged = { enabled ->
            onIntent(HomeIntent.SetHomepageModulesEnabled(enabled))
        },
    )
    HomeDashboardStyleSheet(
        show = sheet is HomeSheet.DashboardStyle,
        onDismissRequest = { onIntent(HomeIntent.DismissSheet) },
        carouselStyle = carouselStyle,
        recentBooksLayout = recentBooksLayout,
        dashboardLongPressEditEnabled = dashboardLongPressEditEnabled,
        homeHeaderVisible = homeHeaderVisible,
        onCarouselStyleChanged = { style ->
            onIntent(HomeIntent.SetCarouselStyle(style))
        },
        onRecentBooksLayoutChanged = { layout ->
            onIntent(HomeIntent.SetRecentBooksLayout(layout))
        },
        onDashboardLongPressEditChanged = { enabled ->
            onIntent(HomeIntent.SetDashboardLongPressEditEnabled(enabled))
        },
        onHomeHeaderVisibleChanged = { visible ->
            onIntent(HomeIntent.SetHomeHeaderVisible(visible))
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
    /** Mochi 下是否允许上拉到全屏；false 时最高停在半屏。 */
    mochiLargeAllowed: Boolean = true,
    animateContentSize: Boolean = true,
    mochiFixedBodyHeight: androidx.compose.ui.unit.Dp? = null,
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = title,
        mochiLayout = mochiLayout,
        mochiLargeAllowed = mochiLargeAllowed,
        animateContentSize = animateContentSize,
        mochiFixedBodyHeight = mochiFixedBodyHeight,
        startAction = startAction,
        endAction = endAction,
    ) {
        content()
    }
}

/**
 * 观察某个节点是否还落在屏幕可视范围内、且应用在前台，用来暂停看不见的动画。
 *
 * 返回的 Modifier 要挂在被观察的根节点上；位置随滚动变化会重新回调，所以能及时发现离屏。
 * 退到后台时即使节点还在可视范围里也算「不可见」，否则看不见的卡片仍会逐帧重绘。
 */
@Composable
private fun rememberIsOnScreen(): Pair<Modifier, Boolean> {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    var onScreen by remember { mutableStateOf(true) }
    var foreground by remember { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        foreground = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> foreground = true
                Lifecycle.Event.ON_PAUSE -> foreground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val modifier = Modifier.onGloballyPositioned { coordinates ->
        val top = coordinates.positionInWindow().y
        val bottom = top + coordinates.size.height
        val visible = bottom > 0f && top < screenHeightPx
        if (onScreen != visible) onScreen = visible
    }
    return modifier to (onScreen && foreground)
}

@StringRes
private fun HomeDashboardSection.labelRes(): Int = when (this) {
    HomeDashboardSection.DimensionalBookshelf -> R.string.dimensional_bookshelf
    HomeDashboardSection.DiagonalCovers -> R.string.bookshelf_header_diagonal
    HomeDashboardSection.RecentBook -> R.string.home_recent_reading
    HomeDashboardSection.ToReadList -> R.string.to_read_list
    HomeDashboardSection.ReadingList -> R.string.reading_list_in_progress
    HomeDashboardSection.RevisitList -> R.string.home_revisit_list
    HomeDashboardSection.BookCarousel -> R.string.home_random_recommend
    HomeDashboardSection.TotalReadBooks -> R.string.home_total_read_books
    HomeDashboardSection.TotalReadTime -> R.string.home_total_reading_time
    HomeDashboardSection.GoalStreak -> R.string.home_reading_goal_streak
    HomeDashboardSection.GoalDays -> R.string.home_reading_goal_days
    HomeDashboardSection.FinishedBooks -> R.string.home_finished_books
    HomeDashboardSection.ReadingTimeOfDay -> R.string.home_reading_time_of_day
    HomeDashboardSection.ReadingHeatmap -> R.string.home_reading_heatmap
    HomeDashboardSection.RecentBooks -> R.string.home_recent_books
    HomeDashboardSection.ShelfProgress -> R.string.shelf_progress_title
    HomeDashboardSection.Memory -> R.string.home_memory_title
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
