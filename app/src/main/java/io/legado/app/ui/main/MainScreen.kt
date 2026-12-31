package io.legado.app.ui.main

import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.data.repository.BookRepository
import io.legado.app.feature.explore.ExploreMainRoute
import io.legado.app.ui.book.readRecord.ReadRecordOverviewRouteScreen
import io.legado.app.ui.book.bookmark.AllBookmarkRouteScreen
import io.legado.app.ui.main.achievement.AchievementRouteScreen
import io.legado.app.ui.main.authors.AuthorListRouteScreen
import io.legado.app.ui.book.readaloud.ReadAloudBarCapsuleEndPadding
import io.legado.app.ui.book.readaloud.ReadAloudBarCapsuleSize
import io.legado.app.ui.book.readaloud.ReadAloudBarCapsuleSlot
import io.legado.app.ui.book.readaloud.ReadAloudPlayerOverlayBus
import io.legado.app.ui.book.readaloud.morph.ReadAloudMorphState
import io.legado.app.ui.main.bookshelf.BookShelfItem
import io.legado.app.ui.main.bookshelf.BookshelfRouteScreen
import io.legado.app.ui.main.bookshelf.BookshelfViewModel
import io.legado.app.ui.main.home.HomeRouteScreen
import io.legado.app.ui.main.my.MyRouteScreen
import io.legado.app.ui.main.my.PrefClickEvent
import io.legado.app.ui.main.rss.RssRouteScreen
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.theme.LocalMiuixBarBackdrop
import io.legado.app.ui.theme.LocalLegadoThemeColors
import io.legado.app.ui.theme.MiuixThemeWrapper
import io.legado.app.ui.theme.ProvideAppContentColor
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.widget.components.mochi.AppMochiNavigationBar
import kotlin.math.roundToInt
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.basic.rememberMochiTabBarScrollBehavior
import ui.feice.mochi.basic.Text as MochiText
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import ui.feice.mochi.effect.glass.mochiBackdropSource
import ui.feice.mochi.theme.LocalContentColor as LocalMochiContentColor
import ui.feice.mochi.theme.MochiTheme
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.FloatingBottomBar
import io.legado.app.ui.widget.components.FloatingBottomBarItem
import io.legado.app.ui.widget.components.GlassDefaults
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.coui.CouiFloatingNavigation
import io.legado.app.ui.widget.components.coui.LocalCouiFloatingNavigation
import io.legado.app.ui.widget.components.coui.rememberCouiCapsuleRenderer
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.image.cover.BookCoverImage
import io.legado.app.ui.widget.components.menu.AppAction
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.menu.AppActionMenu
import io.legado.app.ui.widget.components.navigation.AppNavigationBar
import io.legado.app.ui.widget.components.navigation.AppNavigationBarItem
import io.legado.app.ui.widget.components.pager.rememberPagerFlingPassThroughConnection
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.sendToClip
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.NavigationRailDefaults
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.basic.NavigationRail as MiuixNavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem as MiuixNavigationRailItem

private val MainNavigationTabMinWidth = 76.dp

private fun navAccessoryCoverKey(bookUrl: String): String =
    bookCoverSharedElementKey("$bookUrl:mochi-nav-accessory")

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class
)

@Composable

fun MainScreen(
    mainUiState: MainUiState,
    onIntent: (MainUiIntent) -> Unit,
    effects: kotlinx.coroutines.flow.Flow<MainEffect>,
    useRail: Boolean,
    /** 听书胶囊的形变状态：胶囊要排在悬浮底栏同一行，需要把锚点上报给同一个进度源。 */
    readAloudMorph: ReadAloudMorphState?,
    homePlaybackCapsuleEnabled: Boolean,
    capsuleAnchorPreview: io.legado.app.domain.model.PlaybackCapsuleState?,
    onOpenSettings: () -> Unit,
    onNavigateToChat: () -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToScopedSearch: (String) -> Unit,
    onNavigateToRemoteImport: () -> Unit,
    onNavigateToLocalImport: () -> Unit,
    onNavigateToCache: (Long) -> Unit,
    onNavigateToBookCacheManage: () -> Unit,
    onOpenBookshelfBook: (BookShelfItem, String?) -> Unit,
    onOpenBook: (Book, String?) -> Unit,
    onNavigateToBackupSettings: () -> Unit,
    onNavigateToBookInfo: (name: String, author: String, bookUrl: String, origin: String?, coverPath: String?, sharedCoverKey: String?) -> Unit,
    onNavigateToExploreShow: (title: String?, sourceUrl: String, exploreUrl: String?) -> Unit,
    onNavigateToSourceLogin: (type: io.legado.app.ui.login.SourceLoginType, sourceUrl: String) -> Unit,
    onNavigateToBookSourceManage: () -> Unit,
    onNavigateToReplaceRules: () -> Unit,
    onNavigateToBookSourceEdit: (String?) -> Unit,
    onNavigateToRssSourceManage: () -> Unit,
    onNavigateToRssSourceEdit: (String?) -> Unit,
    onNavigateToRssSort: (sourceUrl: String, sortUrl: String?, key: String?) -> Unit,
    onNavigateToRssRead: (
        title: String?,
        origin: String,
        link: String?,
        openUrl: String?,
        startPage: Boolean
    ) -> Unit,
    onNavigateToRssFavorites: () -> Unit,
    onNavigateToRuleSub: () -> Unit,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
    onNavigateToHomeBookList: (
        io.legado.app.ui.main.home.HomeBookListKind,
    ) -> Unit = {},
    onNavigateToFavoriteBooks: (
        io.legado.app.ui.book.readRecord.ReadPeriod,
        java.time.LocalDate,
    ) -> Unit = { _, _ -> },
    onOpenAuthors: () -> Unit = {},
    onOpenAuthorDetail: (String) -> Unit = {},
    onNavigateToHighlightTagRule: () -> Unit,
    onNavigateToTagLibrary: () -> Unit,
    onNavigateToDictRule: () -> Unit,
    onNavigateToTxtTocRule: () -> Unit,
    onNavigateToAllBookmark: () -> Unit,
    onNavigateToAchievement: () -> Unit,
    onNavigateToRss: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onMainDestinationChanged: () -> Unit = {},
    onNavigationRailWidthChanged: (androidx.compose.ui.unit.Dp) -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val bookRepository = koinInject<BookRepository>()
    val readerSharedElementEnabled =
        LocalAppUiConfiguration.current.appShell.readerSharedElementEnabled

    LaunchedEffect(effects, context) {
        effects.collectLatest { effect ->
            when (effect) {
                is MainEffect.OpenBook -> onOpenBook(
                    effect.book,
                    navAccessoryCoverKey(effect.book.bookUrl).takeIf {
                        readerSharedElementEnabled
                    },
                )
                is MainEffect.OpenUrl -> {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, effect.url.toUri())
                    )
                }

                is MainEffect.CopyUrl -> context.sendToClip(effect.url)
                is MainEffect.StartActivity -> {
                    context.startActivity(Intent(context, effect.destination).apply {
                        effect.configTag?.let { putExtra("configTag", it) }
                    })
                }

                MainEffect.ExitApp -> (context as? ComponentActivity)?.finish()
                MainEffect.NavigateToReadRecord -> onNavigateToReadRecord()
                MainEffect.NavigateToHighlightTagRule -> onNavigateToHighlightTagRule()
                MainEffect.NavigateToTagLibrary -> onNavigateToTagLibrary()
                MainEffect.NavigateToAbout -> onNavigateToAbout()
            }
        }
    }

    val customSecondaryColor = if (LegadoTheme.isDark) {
        mainUiState.secondaryThemeColorNight.takeIf { it != 0 }
            ?: mainUiState.secondaryThemeColor
    } else {
        mainUiState.secondaryThemeColor
    }
    val floatingBarSurfaceColor = if (mainUiState.deepPersonalizationActive && customSecondaryColor != 0) {
        Color(customSecondaryColor)
    } else {
        LegadoTheme.colorScheme.surface
    }
    val destinations = mainUiState.destinations

    val initialPage = remember(destinations, mainUiState.defaultHomePage) {
        val index = destinations.indexOfFirst {
            it.route == mainUiState.defaultHomePage
        }
        if (index != -1) index else 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { destinations.size }
    var lastSettledMainPage by remember(pagerState) { mutableIntStateOf(pagerState.settledPage) }
    val currentOnMainDestinationChanged by rememberUpdatedState(onMainDestinationChanged)
    LaunchedEffect(pagerState.settledPage) {
        if (lastSettledMainPage != pagerState.settledPage) {
            lastSettledMainPage = pagerState.settledPage
            currentOnMainDestinationChanged()
        }
    }
    val pagerNestedScrollConnection = rememberPagerFlingPassThroughConnection(
        state = pagerState,
        orientation = Orientation.Horizontal,
    )
    var bookshelfScrollToTopRequest by remember { mutableLongStateOf(0L) }
    var homeScrollToTopRequest by remember { mutableLongStateOf(0L) }
    var exploreScrollToTopRequest by remember { mutableLongStateOf(0L) }
    // 跨页跳转的渐显系数：整页位移动画会把中间几页依次组合并重采玻璃背景（Mochi 下明显掉帧），
    // 所以远距离跳转直接落位，再用这个 alpha 让新页面渐显，避免硬切。
    val pageFadeAlpha = remember { Animatable(1f) }
    // 连续点底部导航时，上一段跨页切换必须先取消并让出；否则多个协程同时改同一个
    // Animatable，旧协程的 finally 会在新渐显中途把 alpha 还原成 1，造成闪烁甚至卡在半透明。
    val mainTabSwitchMutex = remember { MutatorMutex() }

    fun handleMainDestinationClick(index: Int, destination: MainDestination) {
        if (pagerState.currentPage == index && pagerState.targetPage == index) {
            // 多栏下第三列可能还停在设置/外观等页面：此时再点当前 tab 不会改
            // settledPage，也就不会走下面的退出多栏回调，三栏会一直残留。
            currentOnMainDestinationChanged()
            when (destination) {
                MainDestination.Home -> homeScrollToTopRequest++
                MainDestination.Explore -> exploreScrollToTopRequest++
                MainDestination.Bookshelf -> bookshelfScrollToTopRequest++
                else -> Unit
            }
            return
        }
        coroutineScope.launch {
            mainTabSwitchMutex.mutate {
                val distance = kotlin.math.abs(index - pagerState.currentPage)
                // 跨 3 页及以上「回到首页」不再渐显：首页首帧组合本身最重，再叠一层 260ms 渐显
                // 反而让人看到「先亮一半再亮完」，观感上更卡。这种情况直接落位、立即全不透明。
                val jumpHomeWithoutFade = destination == MainDestination.Home && distance >= 3
                if (jumpHomeWithoutFade) {
                    pageFadeAlpha.snapTo(1f)
                    pagerState.scrollToPage(index)
                } else if (distance >= 1) {
                    pagerState.scrollToPage(index)
                    pageFadeAlpha.snapTo(0f)
                    try {
                        pageFadeAlpha.animateTo(1f, animationSpec = tween(durationMillis = 260))
                    } finally {
                        // 被下一次点击取消时也先还原，下一次切换随后会重新 snapTo(0) 渐显；
                        // 用 NonCancellable 保证取消路径下也能执行。
                        withContext(NonCancellable) {
                            if (pageFadeAlpha.value < 1f) pageFadeAlpha.snapTo(1f)
                        }
                    }
                } else {
                    pagerState.animateScrollToPage(index)
                }
            }
        }
    }
    LaunchedEffect(destinations) {
        if (destinations.isNotEmpty() && pagerState.currentPage !in destinations.indices) {
            pagerState.scrollToPage(destinations.lastIndex)
        }
    }
    val labelVisibilityMode = mainUiState.labelVisibilityMode
    val isUnlabeled = labelVisibilityMode == "unlabeled"
    // 外观设置里的「Mochi 导航栏高度」：仅 Mochi 引擎生效，52–72dp。
    val engine = LegadoTheme.composeEngine
    val isCoui = engine == ComposeEngine.Coui
    val useFloatingBottomBar =
        shouldUseHomePlaybackCapsule(
            onMainRoute = true, showBottomView = mainUiState.showBottomView,
            useFloatingBottomBar = ThemeResolver.useFloatingBottomBar(engine, mainUiState.useFloatingBottomBar),
            useRail = useRail,
        )
    val useLiquidGlass = useFloatingBottomBar &&
            mainUiState.useFloatingBottomBarLiquidGlass &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    var floatingFooterHeight by remember { mutableStateOf(0.dp) }
    val alwaysShowLabel = labelVisibilityMode == "labeled"
    val isLandscape = LocalWindowInfo.current.containerSize.let { it.width > it.height }
    val showLabel = !isUnlabeled
    val isMochi = engine == ComposeEngine.Mochi
    val mochiNavScrollBehavior =
        if (isMochi && useFloatingBottomBar && mainUiState.mochiNavCollapseOnScroll) {
            rememberMochiTabBarScrollBehavior()
        } else null
    val themeSettings = LocalAppUiConfiguration.current.theme
    val useMiuixGlassNavigation = engine == ComposeEngine.Miuix && useLiquidGlass &&
        themeSettings.useHyperOs4Components
    val mochiPageBackdrop = if (isMochi && useLiquidGlass) rememberMochiBackdrop(LegadoTheme.colorScheme.background) else null
    val pageBackground = LegadoTheme.colorScheme.background
    val couiNavigation = if (isCoui && useLiquidGlass &&
        pageBackground.alpha == 1f && ThemeResolver.isCouiSupported()
    ) {
        val renderer = rememberCouiCapsuleRenderer()
        if (renderer != null) {
            val pageBackdrop = rememberCouiBackdrop {
                drawRect(pageBackground)
                drawContent()
            }
            remember(pageBackdrop, renderer) { CouiFloatingNavigation(pageBackdrop, renderer) }
        } else null
    } else null
    val miuixPageBackdrop = if (engine == ComposeEngine.Miuix && useLiquidGlass) {
        rememberMiuixLayerBackdrop {
            drawRect(floatingBarSurfaceColor)
            drawContent()
        }
    } else null
    val floatingBarBackdrop = if (engine == ComposeEngine.Material && useLiquidGlass) {
        rememberLayerBackdrop {
            drawRect(floatingBarSurfaceColor)
            drawContent()
        }
    } else null
    val mochiTabs = destinations.map { destination ->
        val label = stringResource(destination.labelId)
        val iconPath = mainUiState.customIconPath(destination)
        val selectedPath = mainUiState.selectedCustomIconPath(destination).ifEmpty { iconPath }
        // 每次切页都会重组 MainScreen，remember 让 tab 项与图标 lambda 保持同一实例，
        // 避免 MochiTabBar 每帧重建所有 cell。
        remember(destination, label, iconPath, selectedPath) {
            MochiTabItem(
                label = label,
                selectedIcon = { tint -> ProvideAppContentColor(tint) {
                    NavigationIcon(destination, true, selectedPath, tint = tint)
                } },
                icon = { tint -> ProvideAppContentColor(tint) {
                    NavigationIcon(destination, false, iconPath, tint = tint)
                } },
            )
        }
    }.toImmutableList()
    val onMochiTabSelect: (Int) -> Unit = { index ->
        mochiNavScrollBehavior?.expand()
        destinations.getOrNull(index)?.let { handleMainDestinationClick(index, it) }
    }
    val recentBook = mainUiState.recentBook
    // Mochi 标签栏高度可在「导航设置」里调（52–72dp，基准 64）。
    // 附件条内容（封面、圆环、文字、左右内边距）按同一比例等比缩放，
    // 让附件条看起来和标签栏一起长高/变矮；它与标签栏的间距由库内固定，
    // 因此缩放只作用在附件条内部，不额外改上下外边距。
    val mochiNavBarHeight = mainUiState.mochiNavBarHeight
    val mochiNavScale = mochiNavBarHeight / 64f
    // 附件条只保留书架、发现、订阅；首页已有最近阅读组件，我的页也不需要。
    val accessoryDestination = destinations.getOrNull(pagerState.targetPage)
    val showNavAccessory = accessoryDestination == MainDestination.Bookshelf ||
        accessoryDestination == MainDestination.Explore ||
        accessoryDestination == MainDestination.Rss
    val mochiAccessory: (@Composable (Boolean) -> Unit)? =
        if (isMochi && mainUiState.mochiNavAccessory && recentBook != null && showNavAccessory) {
            val sharedCoverKey = navAccessoryCoverKey(recentBook.bookUrl).takeIf {
                readerSharedElementEnabled
            }
            val recentDescription = stringResource(R.string.home_recent_reading) + " " + recentBook.name
            { _ ->
                // 书名/作者按「整条附件条」居中，而不是按封面右侧的剩余空间居中；
                // 用一层 Box 叠放：封面靠左、进度环靠右、中间文字绝对居中。
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics(mergeDescendants = true) {
                            contentDescription = recentDescription
                        }
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.home_recent_reading),
                            onLongClickLabel = stringResource(R.string.book_info),
                            onClick = { onIntent(MainUiIntent.OpenRecentBook) },
                            onLongClick = {
                                onNavigateToBookInfo(
                                    recentBook.name,
                                    recentBook.author,
                                    recentBook.bookUrl,
                                    recentBook.origin,
                                    recentBook.coverPath,
                                    sharedCoverKey,
                                )
                            },
                        )
                        .padding(
                            start = (8 * mochiNavScale).dp,
                            end = (14 * mochiNavScale).dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    BookCoverImage(
                        name = recentBook.name,
                        author = recentBook.author,
                        path = recentBook.coverPath,
                        sourceOrigin = recentBook.origin,
                        bookUrl = recentBook.bookUrl,
                        preferCache = true,
                        showLoadingPlaceholder = false,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        sharedCoverKey = sharedCoverKey,
                        // 退回附件条时 overlay 里那块封面要跟着收缩一起长圆角，
                        // 否则只有尺寸变化，最后一眼仍是直角封面。
                        sharedClipRadius = (24 * mochiNavScale).dp,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size((48 * mochiNavScale).dp)
                            .clip(CircleShape),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = (60 * mochiNavScale).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MochiText(
                            text = recentBook.name,
                            // 用户要求：中间书名 + 作者字号整体放大 15%（11 → 12.6，9 → 10.4）。
                            style = MochiTheme.textStyles.navTitle.copy(
                                fontSize = (12.6 * mochiNavScale).sp,
                                lineHeight = (16 * mochiNavScale).sp,
                                textAlign = TextAlign.Center,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MochiText(
                            text = recentBook.author,
                            style = MochiTheme.textStyles.footnote.copy(
                                fontSize = (10.4 * mochiNavScale).sp,
                                lineHeight = (13 * mochiNavScale).sp,
                                textAlign = TextAlign.Center,
                            ),
                            color = LocalMochiContentColor.current.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    AppAccessoryProgressRing(
                        progress = recentBook.progress,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            // 附件条 end 内边距是 14dp，圆环比上下留白更靠外一点才看着居中。
                            .offset(x = (4 * mochiNavScale).dp)
                            .size((48 * mochiNavScale).dp),
                    )
                }
            }
        } else null

    val navState = rememberWideNavigationRailState(
        initialValue = if (mainUiState.navExtended)
            WideNavigationRailValue.Expanded
        else
            WideNavigationRailValue.Collapsed
    )

    // 侧栏始终使用页面底色：Miuix Rail 会以内层 surface 兜底，透明或取色都容易出现
    // 独立白色色块，设置项已移除，行为固定为与页面连成一片。
    val railContainerColor = pageBackground

    Row(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(mainAdaptiveInsets.only(WindowInsetsSides.Horizontal))
    ) {
        if (useRail && mainUiState.showBottomView) {
            // 侧栏一律走 Miuix NavigationRail，与当前主题引擎无关；主题差异只由外层颜色适配。
            val forceMiuixRail = true
            if (LegadoTheme.composeEngine == ComposeEngine.Miuix || forceMiuixRail) {
                val miuixNavState = rememberNavigationRailState(
                    initialValue = if (mainUiState.navExtended) {
                        NavigationRailValue.Expanded
                    } else {
                        NavigationRailValue.Collapsed
                    }
                )
                LaunchedEffect(miuixNavState.currentValue) {
                    onIntent(MainUiIntent.SetNavigationRailExpanded(miuixNavState.isExpanded))
                }
                MiuixThemeWrapper(
                    themeColors = LocalLegadoThemeColors.current,
                    customFontFamily = null,
                    applyBackground = false,
                ) {
                    MiuixNavigationRail(
                        modifier = Modifier.onSizeChanged {
                            onNavigationRailWidthChanged(with(density) { it.width.toDp() })
                        },
                        state = miuixNavState,
                        color = railContainerColor,
                        // 展开宽度从 240dp 收到 144dp：留白更少，导航项仍放得下图标 + 标签。
                        expandedWidth = 144.dp,
                        header = {
                        FloatingActionButton(
                            modifier = Modifier
                                .align(Alignment.Start)
                                .padding(start = NavigationRailDefaults.ExpandedItemHorizontalMargin),
                            containerColor = LegadoTheme.colorScheme.primary,
                            onClick = { onNavigateToSearch(null) },
                        ) {
                            AppIcon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = LegadoTheme.colorScheme.onPrimary
                            )
                        }
                    }
                ) {
                    destinations.forEachIndexed { index, destination ->
                        val selected = pagerState.targetPage == index
                        var showGroupMenu by remember { mutableStateOf(false) }
                        val haptic = LocalHapticFeedback.current
                        val destinationLabel = stringResource(destination.labelId)
                        val railCustomIconPath = mainUiState.customIconPath(destination)
                        val railSelectedCustomIconPath =
                            mainUiState.selectedCustomIconPath(destination)
                        val railIconContent: (@Composable (Modifier, Color) -> Unit)? =
                            if (railCustomIconPath.isEmpty() &&
                                railSelectedCustomIconPath.isEmpty()
                            ) {
                                null
                            } else {
                                { iconModifier, tint ->
                                    NavigationIcon(
                                        destination = destination,
                                        customIconPath = if (selected) {
                                            railSelectedCustomIconPath.ifEmpty {
                                                railCustomIconPath
                                            }
                                        } else railCustomIconPath,
                                        selected = selected,
                                        modifier = iconModifier,
                                        tint = tint,
                                        useCouiIcons = isCoui,
                                    )
                                }
                            }
                        Box {
                            // 标签文本由 MiuixNavigationRailItem 自行渲染并随合并语义读出；
                            // 这里再写 contentDescription 会让 TalkBack 把同一名称念两遍。
                            MiuixNavigationRailItem(
                                modifier = Modifier.semantics(mergeDescendants = true) {}
                                    .then(
                                        if (destination == MainDestination.Bookshelf) {
                                            Modifier.combinedClickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    handleMainDestinationClick(
                                                        index,
                                                        destination
                                                    )
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showGroupMenu = true
                                                }
                                            )
                                        } else Modifier
                                    ),
                                selected = selected,
                                onClick = { handleMainDestinationClick(index, destination) },
                                icon = AppIcons.mainDestination(destination, selected),
                                label = destinationLabel,
                                iconContent = railIconContent,
                            )
                            if (destination == MainDestination.Bookshelf && showGroupMenu) {
                                BookshelfRailGroupMenuRoute(
                                    scope = coroutineScope,
                                    modifier = Modifier.matchParentSize(),
                                    onDismissRequest = { showGroupMenu = false },
                                    onBeforeSelectGroup = {
                                        if (pagerState.currentPage != index) {
                                            pagerState.scrollToPage(index)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                }
            } else WideNavigationRail(
                modifier = Modifier.onSizeChanged {
                    onNavigationRailWidthChanged(with(density) { it.width.toDp() })
                },
                state = navState,
                header = {
                    val expanded = navState.targetValue == WideNavigationRailValue.Expanded

                    Column {
                        MediumTonalButton(
                            modifier = Modifier.padding(start = 24.dp),
                            onClick = {
                                coroutineScope.launch {
                                    val targetExpanded = !expanded
                                    if (targetExpanded) navState.expand()
                                    else navState.collapse()
                                    onIntent(MainUiIntent.SetNavigationRailExpanded(targetExpanded))
                                }
                            },
                            icon = if (expanded) {
                                Icons.AutoMirrored.Filled.MenuOpen
                            } else {
                                Icons.Default.Menu
                            },
                            contentDescription = stringResource(
                                if (expanded) R.string.collapse else R.string.expand
                            ),
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        ExtendedFloatingActionButton(
                            modifier = Modifier.padding(start = 20.dp),
                            onClick = { onNavigateToSearch(null) },
                            expanded = expanded,
                            icon = { AppIcon(Icons.Default.Search, contentDescription = null) },
                            text = { AppText(stringResource(R.string.search)) }
                        )
                    }
                }
            ) {
                destinations.forEachIndexed { index, destination ->
                    val selected = pagerState.targetPage == index
                    var showGroupMenu by remember { mutableStateOf(false) }
                    val haptic = LocalHapticFeedback.current
                    val destinationLabel = stringResource(destination.labelId)

                    // 同 Miuix rail：标签文本已由 label 槽渲染，重复描述会被朗读两遍。
                    WideNavigationRailItem(
                        modifier = Modifier.semantics(mergeDescendants = true) {},
                        railExpanded = navState.targetValue == WideNavigationRailValue.Expanded,
                        selected = selected,
                        onClick = {
                            handleMainDestinationClick(index, destination)
                        },
                        icon = {
                            Box {
                                NavigationIcon(
                                    destination = destination,
                                    selected = selected,
                                    customIconPath = mainUiState.customIconPath(destination),
                                    modifier = if (destination == MainDestination.Bookshelf) {
                                        Modifier.combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                handleMainDestinationClick(index, destination)
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                showGroupMenu = true
                                            }
                                        )
                                    } else Modifier
                                )

                                if (destination == MainDestination.Bookshelf && showGroupMenu) {
                                    BookshelfRailGroupMenuRoute(
                                        scope = coroutineScope,
                                        modifier = Modifier.matchParentSize(),
                                        onDismissRequest = { showGroupMenu = false },
                                        onBeforeSelectGroup = {
                                            if (pagerState.currentPage != index) {
                                                pagerState.scrollToPage(index)
                                            }
                                        }
                                    )
                                }
                            }
                        },
                        label = if (labelVisibilityMode != "unlabeled") {
                            { AppText(stringResource(destination.labelId)) }
                        } else null
                    )
                }
            }
        }

        AppScaffold(
            modifier = Modifier.weight(1f),
            bottomBar = if (!useRail && mainUiState.showBottomView && !useFloatingBottomBar) {
                {
                    val nonFloatingNavigationWidth =
                        if (isMochi) 78.dp * destinations.size + 16.dp
                        else MainNavigationTabMinWidth * destinations.size + 8.dp
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                    if (isMochi) AppMochiNavigationBar(
                        mochiTabs, pagerState.targetPage, onMochiTabSelect,
                        modifier = if (isLandscape) {
                            Modifier.width(nonFloatingNavigationWidth)
                        } else Modifier,
                        showLabel = showLabel, alwaysShowLabel = alwaysShowLabel,
                        selectedLabelLayout = mainUiState.mochiSelectedLabelLayout,
                        accessory = mochiAccessory,
                        height = mochiNavBarHeight.dp,
                    ) else {
                        AppNavigationBar(
                            modifier = if (isLandscape) {
                                Modifier.width(nonFloatingNavigationWidth)
                            } else Modifier,
                            showLabel = showLabel,
                            alwaysShowLabel = alwaysShowLabel
                        ) {
                            destinations.forEachIndexed { index, destination ->
                                val selected = pagerState.targetPage == index
                                val customIconPath = mainUiState.customIconPath(destination)
                                val selectedCustomIconPath =
                                    mainUiState.selectedCustomIconPath(destination)
                                val destinationLabel = stringResource(destination.labelId)
                                // 标签可见时交给合并的文本节点朗读；只有标签被隐藏
                                // （unlabeled / 未选中不带标签）时才用 contentDescription 兜底，
                                // 否则 TalkBack 会把同一名称念两遍。
                                val labelShown = labelVisibilityMode != "unlabeled" &&
                                        showLabel && (alwaysShowLabel || selected)
                                AppNavigationBarItem(
                                    modifier = Modifier.semantics(mergeDescendants = true) {
                                        role = Role.Tab
                                        this.selected = selected
                                        if (!labelShown) contentDescription = destinationLabel
                                    },
                                    selected = selected,
                                    onClick = {
                                        handleMainDestinationClick(index, destination)
                                    },
                                    labelString = stringResource(destination.labelId),
                                    iconVector = AppIcons.mainDestination(destination, selected),
                                    m3Icon = {
                                        NavigationIcon(
                                            destination = destination,
                                            selected = selected,
                                            customIconPath = if (selected) {
                                                selectedCustomIconPath.ifEmpty { customIconPath }
                                            } else customIconPath,
                                        )
                                    },
                                    m3IndicatorColor = GlassDefaults.glassColor(
                                        noBlurColor = LegadoTheme.colorScheme.secondaryContainer,
                                        blurAlpha = GlassDefaults.ThickBlurAlpha
                                    ),
                                    m3ShowLabel = showLabel,
                                    m3AlwaysShowLabel = alwaysShowLabel,
                                    useCustomIcon =
                                        customIconPath.isNotEmpty() || selectedCustomIconPath.isNotEmpty(),
                                )
                            }
                        }
                    }
                    }
                }
            } else null,
            // Floating content draws to the window edge; only scrollable content's end padding
            // reserves the measured overlay (including the system inset it actually handles).
            contentWindowInsets =
                if (useFloatingBottomBar) WindowInsets(0)
                else mainAdaptiveInsets.only(WindowInsetsSides.Bottom)
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
            ) {
                Box(
                    modifier = Modifier.mochiBackdropSource(mochiPageBackdrop).then(
                        when {
                            floatingBarBackdrop != null -> Modifier.layerBackdrop(floatingBarBackdrop)
                            miuixPageBackdrop != null -> Modifier.miuixLayerBackdrop(miuixPageBackdrop)
                            couiNavigation != null -> Modifier.couiBackdrop(couiNavigation.backdrop)
                            else -> Modifier
                        },
                    ),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        pageNestedScrollConnection = pagerNestedScrollConnection,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                mochiNavScrollBehavior?.let {
                                    Modifier.nestedScroll(it.nestedScrollConnection)
                                } ?: Modifier
                            )
                            .graphicsLayer { alpha = pageFadeAlpha.value }
                            .then(
                                with(sharedTransitionScope) {
                                    if (this != null) Modifier.skipToLookaheadSize() else Modifier
                                }
                            ),
                        userScrollEnabled = mainUiState.pagerSwipeEnabled,
                        // 只预加载相邻一页：原先 4 页会把 5 个完整页面（含玻璃层和封面图）同时留在
                        // 组合里，在大屏 + 256MB 堆的设备上很容易顶到 OOM。左右各一页足够跟手。
                        beyondViewportPageCount = 1
                    ) { page ->
                        val destination = destinations.getOrNull(page) ?: return@HorizontalPager
                        val pageLifecycleOwner = rememberMainPageLifecycleOwner(
                            isActive = page == pagerState.currentPage
                        )
                        CompositionLocalProvider(
                            LocalLifecycleOwner provides pageLifecycleOwner,
                            LocalBottomOverlayPadding provides
                                if (useFloatingBottomBar) floatingFooterHeight + 12.dp else 0.dp,
                        ) {
                            when (destination) {
                            MainDestination.Home -> HomeRouteScreen(
                                scrollToTopRequest = homeScrollToTopRequest,
                                onScrollToTopRequestHandled = { handledRequest ->
                                    if (homeScrollToTopRequest == handledRequest) {
                                        homeScrollToTopRequest = 0L
                                    }
                                },
                                onOpenBook = { book, sharedKey ->
                                    onOpenBook(
                                        book,
                                        (sharedKey ?: bookCoverSharedElementKey(book.bookUrl))
                                            .takeIf { readerSharedElementEnabled },
                                    )
                                },
                                onNavigateToBookInfo = { name, author, bookUrl, origin, coverPath, sharedCoverKey ->
                                    onNavigateToBookInfo(
                                        name ?: "",
                                        author ?: "",
                                        bookUrl,
                                        origin,
                                        coverPath,
                                        sharedCoverKey,
                                    )
                                },
                                onOpenExploreShow = onNavigateToExploreShow,
                                onOpenBackupSettings = onNavigateToBackupSettings,
                                onNavigateToReadRecord = onNavigateToReadRecord,
                                onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
                                onNavigateToHomeBookList = onNavigateToHomeBookList,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                            )

                            MainDestination.Bookshelf -> BookshelfRouteScreen(
                                scrollToTopRequest = bookshelfScrollToTopRequest,
                                onScrollToTopRequestHandled = { handledRequest ->
                                    if (bookshelfScrollToTopRequest == handledRequest) {
                                        bookshelfScrollToTopRequest = 0L
                                    }
                                },
                                onBookClick = { book, sharedCoverKey ->
                                    onOpenBookshelfBook(book, sharedCoverKey)
                                },
                                onBookLongClick = { book, sharedCoverKey ->
                                    onNavigateToBookInfo(
                                        book.name,
                                        book.author,
                                        book.bookUrl,
                                        book.origin,
                                        book.getDisplayCover(),
                                        sharedCoverKey
                                    )
                                },
                                onNavigateToSearch = { query -> onNavigateToSearch(query) },
                                onNavigateToRemoteImport = onNavigateToRemoteImport,
                                onNavigateToLocalImport = onNavigateToLocalImport,
                                onNavigateToCache = onNavigateToCache,
                                onNavigateToSettings = onOpenSettings,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                            )

                                MainDestination.Explore -> ExploreMainRoute(
                                    scrollToTopRequest = exploreScrollToTopRequest,
                                    onScrollToTopRequestHandled = { handledRequest ->
                                        if (exploreScrollToTopRequest == handledRequest) {
                                            exploreScrollToTopRequest = 0L
                                        }
                                    },
                                onOpenExploreShow = onNavigateToExploreShow,
                                    onBookClick = { book, sharedCoverKey ->
                                        onNavigateToBookInfo(
                                            book.name,
                                            book.author,
                                            book.bookUrl,
                                            book.origin,
                                            book.coverUrl,
                                            sharedCoverKey,
                                        )
                                    },
                                onOpenLogin = { sourceUrl ->
                                    onNavigateToSourceLogin(
                                        io.legado.app.ui.login.SourceLoginType.BookSource,
                                        sourceUrl,
                                    )
                                },
                                onOpenEdit = onNavigateToBookSourceEdit,
                                onOpenSearch = onNavigateToScopedSearch,
                            )
                            MainDestination.Rss -> RssRouteScreen(
                                onOpenSort = { sourceUrl, sortUrl, key ->
                                    onNavigateToRssSort(sourceUrl, sortUrl, key)
                                },
                                onOpenRead = { title, origin, link, openUrl, startPage ->
                                    onNavigateToRssRead(title, origin, link, openUrl, startPage)
                                },
                                onOpenFavorites = onNavigateToRssFavorites,
                                onOpenRuleSub = onNavigateToRuleSub,
                                onOpenLogin = { sourceUrl ->
                                    onNavigateToSourceLogin(
                                        io.legado.app.ui.login.SourceLoginType.RssSource,
                                        sourceUrl,
                                    )
                                },
                                onOpenSourceEdit = onNavigateToRssSourceEdit,
                                onOpenSourceManage = onNavigateToRssSourceManage,
                            )
                            MainDestination.Statistics -> ReadRecordOverviewRouteScreen(
                                onBackClick = {},
                                showBackButton = false,
                                onBookClick = { name, author ->
                                    coroutineScope.launch {
                                        val book = withContext(Dispatchers.IO) {
                                            bookRepository.findBookForReadingRecord(name, author)
                                        }
                                        if (book != null) {
                                            onNavigateToBookInfo(
                                                book.name,
                                                book.author,
                                                book.bookUrl,
                                                book.origin,
                                                book.getDisplayCover(),
                                                null
                                            )
                                        } else {
                                            // 书架里确实找不到时去搜索页，不能带空 bookUrl 进详情页
                                            // 触发「没有源」的误导提示。
                                            onNavigateToSearch(name)
                                        }
                                    }
                                },
                                onFavoriteBookClick = { favorite ->
                                    onNavigateToBookInfo(
                                        favorite.name,
                                        favorite.author,
                                        favorite.bookUrl,
                                        favorite.origin,
                                        favorite.coverPath,
                                        null,
                                    )
                                },
                                onOpenFavoriteBooks = onNavigateToFavoriteBooks,
                            )
                            MainDestination.Achievement -> AchievementRouteScreen(
                                onBackClick = {},
                                showBackButton = false,
                            )
                            MainDestination.Notes -> AllBookmarkRouteScreen(
                                onBack = {},
                                showBackButton = false,
                            )
                            MainDestination.Authors -> AuthorListRouteScreen(
                                onBackClick = {},
                                showBackButton = false,
                                onAuthorClick = onOpenAuthorDetail,
                            )
                            MainDestination.My -> MyRouteScreen(
                                onOpenSettings = onOpenSettings,
                                onNavigateToChat = onNavigateToChat,
                                onOpenAchievement = onNavigateToAchievement,
                                onOpenRss = onNavigateToRss,
                                onNavigate = { event ->
                                    when (event) {
                                        PrefClickEvent.OpenBookCacheManage -> onNavigateToBookCacheManage()
                                        PrefClickEvent.OpenBookSourceManage -> onNavigateToBookSourceManage()
                                        PrefClickEvent.OpenReplaceRules -> onNavigateToReplaceRules()
                                        PrefClickEvent.OpenReadRecord -> onNavigateToReadRecord()
                                        PrefClickEvent.OpenDictRule -> onNavigateToDictRule()
                                        PrefClickEvent.OpenTxtTocRule -> onNavigateToTxtTocRule()
                                        PrefClickEvent.OpenAllBookmark -> onNavigateToAllBookmark()
                                        PrefClickEvent.OpenAchievement -> onNavigateToAchievement()
                                        PrefClickEvent.OpenAuthors -> onOpenAuthors()
                                        else -> onIntent(MainUiIntent.HandlePreferenceClick(event))
                                    }
                                }
                            )
                        }
                        }
                    }
                }

                if (useFloatingBottomBar) {
                    var readAloudCapsuleShown by remember { mutableStateOf(false) }
                    var playbackControlsExpanded by rememberSaveable { mutableStateOf(false) }
                    val expansion by animateFloatAsState(
                        targetValue = if (playbackControlsExpanded && readAloudCapsuleShown) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = 1f,
                            stiffness = 260f,
                            visibilityThreshold = 0.0001f
                        ),
                        label = "homePlaybackControls",
                    )
                    CompositionLocalProvider(
                        LocalMochiBackdrop provides mochiPageBackdrop,
                        LocalMiuixBarBackdrop provides miuixPageBackdrop,
                        LocalCouiFloatingNavigation provides couiNavigation,
                    ) {
                        FloatingNavigationContainer(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            onHeightChanged = { floatingFooterHeight = it },
                        ) {
                            val gap = ReadAloudBarCapsuleEndPadding
                            val capsuleReserve by animateDpAsState(
                                targetValue = if (readAloudCapsuleShown) ReadAloudBarCapsuleSize + gap else 0.dp,
                                // 入场前立即留出空间；退场后逐步归还，避免停播时导航宽度跳变。
                                animationSpec = if (readAloudCapsuleShown) snap() else spring(
                                    dampingRatio = 1f,
                                    stiffness = 260f
                                ),
                                label = "homePlaybackReserve",
                            )
                            val navigationAvailableWidth =
                                (maxWidth - capsuleReserve).coerceAtLeast(0.dp)
                            // 保留原导航项的自然宽度和居中位置，不把没有胶囊的底栏拉满。
                            val normalNavigationWidth = (if (isCoui) {
                                78.dp * destinations.size + 16.dp
                            } else {
                                MainNavigationTabMinWidth * destinations.size + 8.dp
                            }).coerceAtMost(navigationAvailableWidth)
                            val navigationStartInset = if (isLandscape) {
                                // 横屏且没有侧栏时，导航条靠左而不是居中；竖屏保持居中。
                                // 8dp 叠加上容器的 16dp 水平内边距，使左侧留白与底部安全区更接近。
                                8.dp
                            } else {
                                (navigationAvailableWidth - normalNavigationWidth) / 2
                            }
                            val expandedCapsuleWidth = (maxWidth - ReadAloudBarCapsuleSize - gap)
                                .coerceAtLeast(ReadAloudBarCapsuleSize)
                            val capsuleWidth = ReadAloudBarCapsuleSize +
                                    (expandedCapsuleWidth - ReadAloudBarCapsuleSize) * expansion
                            val navigationWidth = normalNavigationWidth +
                                    (ReadAloudBarCapsuleSize.coerceAtMost(maxWidth) - normalNavigationWidth) * expansion
                            val hasCustomIcons = destinations.any { destination ->
                                mainUiState.customIconPath(destination).isNotEmpty() ||
                                    mainUiState.selectedCustomIconPath(destination).isNotEmpty()
                            }
                            if (isMochi && !playbackControlsExpanded && expansion <= 0f) {
                                AppMochiNavigationBar(
                                    mochiTabs, pagerState.targetPage, onMochiTabSelect,
                                    Modifier.align(Alignment.BottomStart)
                                        .offset(x = navigationStartInset).width(navigationWidth),
                                    showLabel = showLabel, alwaysShowLabel = alwaysShowLabel,
                                    selectedLabelLayout = mainUiState.mochiSelectedLabelLayout,
                                    floating = true, glass = useLiquidGlass,
                                    accessory = mochiAccessory,
                                    scrollBehavior = mochiNavScrollBehavior,
                                    height = mochiNavBarHeight.dp,
                                    )
                            } else if (useMiuixGlassNavigation && !hasCustomIcons &&
                                !playbackControlsExpanded && expansion <= 0f
                            ) {
                                val selectedIndex = pagerState.targetPage
                                GlassNavigationBar(
                                    items = destinations.mapIndexed { index, destination ->
                                        val label = stringResource(destination.labelId)
                                        val selected = selectedIndex == index
                                        GlassNavigationItem(
                                            icon = AppIcons.mainDestination(destination, selected),
                                            label = label.takeIf { showLabel && (alwaysShowLabel || selected) },
                                            contentDescription = label,
                                        )
                                    },
                                    selectedIndex = selectedIndex,
                                    onSelect = { index ->
                                        destinations.getOrNull(index)?.let { handleMainDestinationClick(index, it) }
                                    },
                                    backdrop = miuixPageBackdrop,
                                    modifier = Modifier.align(Alignment.BottomStart)
                                        .offset(x = navigationStartInset).width(navigationWidth),
                                    defaultWindowInsetsPadding = false,
                                    height = 64.dp,
                                    alpha = themeSettings.bottomBarBlurAlpha.coerceIn(0, 100) / 100f,
                                    material = GlassNavigationBarDefaults.material().copy(
                                        blurRadius = themeSettings.bottomBarBlurRadius.coerceAtLeast(0).dp,
                                    ),
                                    selectedColor = LegadoTheme.colorScheme.primary,
                                )
                            } else FloatingBottomBar(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .offset {
                                        IntOffset(
                                            x = (navigationStartInset * (1f - expansion)).roundToPx(),
                                            y = if (isCoui && readAloudCapsuleShown) {
                                                (-4.dp * (1f - expansion)).roundToPx()
                                            } else 0,
                                        )
                                    }
                                    .width(navigationWidth),
                                compactProgress = expansion,
                                expandedWidth = normalNavigationWidth,
                                onRestoreNavigation = { playbackControlsExpanded = false },
                                selectedIndex = { pagerState.targetPage },
                                onSelected = { index ->
                                    destinations.getOrNull(index)?.let { destination ->
                                        handleMainDestinationClick(index, destination)
                                    }
                                },
                                onReselected = { index ->
                                    destinations.getOrNull(index)?.let { destination ->
                                        handleMainDestinationClick(index, destination)
                                    }
                                },
                                backdrop = floatingBarBackdrop,
                                tabsCount = destinations.size,
                                isBlurEnabled = useLiquidGlass,
                                hasCustomIcons = hasCustomIcons,
                            ) {
                                destinations.forEachIndexed { index, destination ->
                                    val selected = pagerState.targetPage == index
                                    val customIconPath = mainUiState.customIconPath(destination)
                                    val selectedCustomIconPath =
                                        mainUiState.selectedCustomIconPath(destination)
                                    val destinationLabel = stringResource(destination.labelId)
                                    val tint = if (isCoui) {
                                        (if (LegadoTheme.isDark) Color.White else Color.Black)
                                            .copy(alpha = if (selected) 230f / 255f else 184f / 255f)
                                    } else Color.Unspecified
                                    FloatingBottomBarItem(
                                        enabled = !playbackControlsExpanded && expansion <= 0.05f,
                                        selected = selected,
                                        onClick = {
                                            handleMainDestinationClick(index, destination)
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(
                                                minWidth = if (isCoui) 48.dp else MainNavigationTabMinWidth
                                            )
                                            .semantics(mergeDescendants = true) {
                                                contentDescription = destinationLabel
                                            }
                                    ) {
                                        NavigationIcon(
                                            destination = destination,
                                            customIconPath = if (selected) {
                                                selectedCustomIconPath.ifEmpty { customIconPath }
                                            } else customIconPath,
                                            selected = selected,
                                            tint = tint,
                                            useCouiIcons = isCoui,
                                        )
                                        if (
                                            showLabel && (alwaysShowLabel || selected)
                                        ) {
                                            AppText(
                                                text = destinationLabel,
                                                color = tint,
                                                style = if (isCoui) LegadoTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    lineHeight = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                ) else LegadoTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            // 打开听书播放页：与阅读器共用同一条全局请求通道。
                            ReadAloudBarCapsuleSlot(
                                enabled = homePlaybackCapsuleEnabled,
                                onOpenPlayer = { ReadAloudPlayerOverlayBus.request(it) },
                                morph = readAloudMorph,
                                anchorPreview = capsuleAnchorPreview,
                                // 与悬浮底栏共用同一份 backdrop，液态玻璃开关一致。
                                backdrop = floatingBarBackdrop,
                                isBlurEnabled = useLiquidGlass,
                                controlsExpanded = playbackControlsExpanded,
                                expansion = expansion,
                                width = capsuleWidth,
                                expandedWidth = expandedCapsuleWidth,
                                onControlsExpandedChange = { playbackControlsExpanded = it },
                                onOccupiedWidthChanged = { readAloudCapsuleShown = it > 0 },
                                modifier = Modifier.align(Alignment.BottomEnd),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable

private fun rememberMainPageLifecycleOwner(isActive: Boolean): LifecycleOwner {
    val parentLifecycle = LocalLifecycleOwner.current.lifecycle
    val currentActive by rememberUpdatedState(isActive)
    val owner = remember(parentLifecycle) { MainPageLifecycleOwner() }

    DisposableEffect(parentLifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            owner.update(parentLifecycle.currentState, currentActive)
        }
        parentLifecycle.addObserver(observer)
        owner.update(parentLifecycle.currentState, currentActive)
        onDispose {
            parentLifecycle.removeObserver(observer)
            owner.destroy()
        }
    }

    LaunchedEffect(isActive, parentLifecycle) {
        owner.update(parentLifecycle.currentState, isActive)
    }

    return owner
}

private class MainPageLifecycleOwner : LifecycleOwner {

    private val registry = LifecycleRegistry(this)

    override val lifecycle: Lifecycle = registry

    fun update(parentState: Lifecycle.State, isActive: Boolean) {
        registry.currentState = when {
            parentState == Lifecycle.State.DESTROYED -> Lifecycle.State.DESTROYED
            parentState == Lifecycle.State.INITIALIZED -> Lifecycle.State.INITIALIZED
            parentState == Lifecycle.State.CREATED -> Lifecycle.State.CREATED
            isActive -> parentState
            else -> Lifecycle.State.STARTED
        }
    }

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}

@Composable

private fun BookshelfRailGroupMenuRoute(
    scope: CoroutineScope,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
    onBeforeSelectGroup: suspend () -> Unit,
    viewModel: BookshelfViewModel = koinViewModel()
) {
    val groupState by viewModel.groupSelectorState.collectAsStateWithLifecycle()
    BookshelfRailGroupMenu(
        state = groupState,
        scope = scope,
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        onSelectGroup = { groupId ->
            onBeforeSelectGroup()
            viewModel.onIntent(
                io.legado.app.ui.main.bookshelf.BookshelfIntent.ChangeGroup(groupId)
            )
        },
    )
}

private const val BookshelfRailGroupMenuIdPrefix = "group:"
/**
 * 书架图标长按弹出的分组菜单（窄底栏与宽导轨两处共用）。
 *
 * 受控模式：开合完全由调用方那次长按写入的 `showGroupMenu` 持有——两处入口都用
 * `if (… && showGroupMenu)` 决定是否组合本组件，所以这里不再接收 `expanded`，
 * 恒以 `embeddedExpanded = true` 渲染弹层；关闭经 `onDismissRequest` 回到调用方。
 * 锚点取两处各自给定的 `Modifier.matchParentSize()` 容器（导航项）；当前分组用
 * `AppAction.selected` 表达，替代原来的 `trailingIcon = Check`。
 *
 * 两处 `showGroupMenu` 是互斥布局分支（Miuix 底栏 / 宽导轨）内的局部状态，
 * 与 `BookshelfScreen` 的 `BookshelfOverlay.GroupMenu` 无关，不合并到 ViewModel。
 *
 * 选中项的 `ChangeGroup` 必须跑在调用方 [scope] 上：各引擎受控弹层都先 `onDismissRequest`
 * 再 `onAction`，页面随即把本组件移出组合，若用 `rememberCoroutineScope()` 自己的 scope，
 * 那个协程会在 `onBeforeSelectGroup()` 挂起（`scrollToPage`）时被一起取消，分组就白点了。
 */

@Composable

private fun BookshelfRailGroupMenu(
    state: io.legado.app.ui.main.bookshelf.BookshelfGroupSelectorState,
    scope: CoroutineScope,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
    onSelectGroup: suspend (Long) -> Unit,
) {
    val groups = state.groups
    AppActionMenu(
        groups = persistentListOf(
            AppActionGroup(
                id = "bookshelf_rail_groups",
                actions = groups.map { group ->
                    AppAction(
                        id = "$BookshelfRailGroupMenuIdPrefix${group.groupId}",
                        label = group.groupName,
                        selected = state.selectedGroupId == group.groupId,
                    )
                }.toImmutableList(),
            ),
        ),
        onAction = { id ->
            val groupId = id.removePrefix(BookshelfRailGroupMenuIdPrefix).toLongOrNull()
            if (groupId != null) {
                scope.launch { onSelectGroup(groupId) }
            }
        },
        modifier = modifier,
        embeddedExpanded = true,
        onDismissRequest = onDismissRequest,
        trigger = {},
    )
}

@Composable

private fun NavigationIcon(
    destination: MainDestination,
    selected: Boolean,
    customIconPath: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    useCouiIcons: Boolean = false,
) {
    if (customIconPath.isNotEmpty()) {
        AsyncImage(
            model = customIconPath,
            contentDescription = null,
            modifier = modifier.size(if (useCouiIcons) 24.dp else 40.dp)
        )
    } else if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        // 直接按选中态切 Mochi 图标画法：未选中必须描边，不能沿用 Filled。
        val mochiName = when (destination) {
            MainDestination.Home -> "home"
            MainDestination.Bookshelf -> "library"
            MainDestination.Explore -> "compass"
            MainDestination.Rss -> "newspaper"
            MainDestination.Notes -> "bookmark"
            MainDestination.My -> "person"
            MainDestination.Statistics -> "stats-chart"
            MainDestination.Achievement -> "medal"
            MainDestination.Authors -> "people"
        }
        MochiIonicon(
            name = mochiName,
            style = if (selected) MochiIconStyle.Filled else MochiIconStyle.Outline,
            tint = tint,
            size = 24.dp,
        )
    } else {
        AppIcon(
            AppIcons.mainDestination(destination, selected),
            contentDescription = null,
            modifier = if (useCouiIcons) modifier.size(24.dp) else modifier,
            tint = tint,
        )
    }
}

/**
 * 附件条右侧的整本书进度圆环：环径与封面一致（48dp），中间百分比字号跟书名一致。
 *
 * 换掉了原来的播放三角：那一格和点整条进入阅读的语义重复，而「读了多少」这里一直空着。
 * 轨道用当前内容色的低透明度，进度用主色；起点在 12 点方向顺时针。
 */
@Composable
private fun AppAccessoryProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val contentColor = LocalMochiContentColor.current
    val trackColor = contentColor.copy(alpha = 0.22f)
    val percent = (progress.coerceIn(0f, 1f) * 100f).roundToInt()
    val description = stringResource(R.string.accessory_reading_progress, percent)
    Box(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = description
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (percent > 0) {
                drawArc(
                    color = contentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        MochiText(
            text = "$percent%",
            style = MochiTheme.textStyles.navTitle.copy(
                fontSize = 12.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            color = contentColor,
        )
    }
}
