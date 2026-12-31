package io.legado.app.ui.book.info

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.MotionEvent
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.MochiSnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.size.Size
import io.legado.app.R
import io.legado.app.constant.BookType
import io.legado.app.domain.gateway.PrivateAccessGateway
import io.legado.app.domain.model.settings.PrivateAccessSettings
import io.legado.app.domain.model.settings.PrivateVerificationMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.data.entities.BaseSource
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookGroup
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.SearchBook
import io.legado.app.help.WebCacheManager
import io.legado.app.help.config.BookRatings
import io.legado.app.help.config.MemoryNoteExclusions
import io.legado.app.help.config.ToReadList
import io.legado.app.help.coil.CoverExtras
import io.legado.app.help.http.handleRenderProcessGone
import io.legado.app.help.webView.WebJsExtensions
import io.legado.app.ui.association.OnLineImportActivity
import io.legado.app.ui.main.homepage.modules.BannerModule
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.main.readerStartButtonSharedElementKey
import io.legado.app.ui.main.isHomeCarouselCardSharedElementKey
import io.legado.app.ui.book.knowledge.BookEventRecordCard
import io.legado.app.ui.book.read.ReaderAiChatRequest
import io.legado.app.ui.book.read.ReaderAiChatSheet
import io.legado.app.ui.widget.components.book.RatingStars
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalHazeState
import io.legado.app.ui.theme.LocalLegadoThemeColors
import io.legado.app.ui.theme.ProvideColorSchemeOverride
import io.legado.app.ui.theme.ThemeOverrideState
import io.legado.app.ui.theme.animateColorSchemeAsState
import io.legado.app.ui.theme.fadingEdge
import io.legado.app.ui.theme.rememberImageSeedColor
import io.legado.app.ui.theme.rememberThemeOverride
import io.legado.app.ui.theme.responsiveHazeEffectFixedStyle
import io.legado.app.ui.theme.MiuixBlurredTopBar
import io.legado.app.ui.widget.components.AppFloatingActionButtonMenu
import io.legado.app.ui.widget.components.FabMenuItem
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.WebViewContainerCompose
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.button.series.SmallTonalButton
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.card.HighlightTagRow
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.progressIndicator.AppContainedLoadingIndicator
import io.legado.app.ui.widget.components.changeSource.ChangeSourceSheet
import io.legado.app.ui.widget.components.conflict.BookshelfConflictSheet
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon
import io.legado.app.ui.widget.components.image.cover.BookCoverImage
import io.legado.app.ui.widget.components.image.cover.CoilBookCover
import io.legado.app.ui.widget.components.image.cover.buildCoverImageRequest
import io.legado.app.ui.widget.components.image.cover.cachedCoverAspectRatio
import io.legado.app.ui.widget.components.image.cover.usesDefaultBookCover
import io.legado.app.ui.widget.components.log.AppLogSheet
import io.legado.app.ui.widget.components.privacy.PrivateLockedCover
import io.legado.app.ui.widget.components.privacy.PrivatePasswordField
import io.legado.app.ui.widget.components.privacy.PrivateLockedHint
import io.legado.app.ui.widget.components.privacy.PrivateMaskLine
import io.legado.app.ui.widget.components.progressIndicator.AppCircularProgressIndicator
import io.legado.app.ui.widget.components.text.AnimatedTextLine
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.tabRow.CardTabRow
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.text.HtmlContent
import io.legado.app.ui.widget.components.text.MarkdownBlock
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarScrollBehavior
import io.legado.app.ui.widget.components.topbar.M3GlassScrollBehavior
import io.legado.app.ui.widget.components.topbar.MiuixGlassScrollBehavior
import io.legado.app.ui.widget.components.topbar.MiuixNativeTopBar
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarActionsRow
import io.legado.app.ui.widget.components.mochi.ProvideMochiScrollBlurProgress
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonGroup
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiRefreshIndicator
import ui.feice.mochi.basic.mochiRefreshHold
import ui.feice.mochi.basic.rememberMochiRefreshState
import ui.feice.mochi.effect.overscroll.rememberMochiOverscrollEffect
import ui.feice.mochi.effect.glass.LocalMochiGlassShadow
import ui.feice.mochi.effect.glass.MochiNoGlassShadow
import io.legado.app.ui.widget.components.variable.VariableEditorSheet
import io.legado.app.utils.ColorUtils
import io.legado.app.utils.HtmlFormatter
import io.legado.app.utils.openUrl
import kotlinx.collections.immutable.ImmutableList
import io.legado.app.ui.widget.components.menu.AppAction
import io.legado.app.ui.widget.components.ConfigListEntry
import io.legado.app.ui.widget.components.ReorderableConfigList
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.menu.AppActionMenu
import io.legado.app.ui.widget.components.topbar.TopBarActionMenu
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import kotlin.math.abs
import io.legado.app.model.BookCover as BookCoverModel
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookInfoScreen(
    state: BookInfoUiState,
    groups: ImmutableList<BookGroup>,
    onIntent: (BookInfoIntent) -> Unit,
    onBack: () -> Unit,
    onOpenExplore: (title: String, url: String) -> Unit = { _, _ -> },
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
) {
    val waitForSharedTransition = sharedCoverKey != null && animatedVisibilityScope != null
    val pageSharedKey = sharedCoverKey?.takeIf(::isHomeCarouselCardSharedElementKey)
    val coverSharedKey = sharedCoverKey?.takeIf { pageSharedKey == null }
    val transition = animatedVisibilityScope?.transition
    val transitionSettled = transition?.let {
        it.currentState == EnterExitState.Visible &&
                it.targetState == EnterExitState.Visible &&
                !it.isRunning
    } == true
    val sharedTransitionFinished = !waitForSharedTransition || transitionSettled
    var canApplyCoverTheme by remember(
        sharedCoverKey,
        state.book?.bookUrl,
        waitForSharedTransition,
    ) {
        mutableStateOf(!waitForSharedTransition)
    }
    LaunchedEffect(sharedTransitionFinished) {
        if (sharedTransitionFinished) {
            canApplyCoverTheme = true
        }
    }
    val initiallyUsesDefaultCover = state.book?.let { usesDefaultBookCover(it.coverPath) } ?: true
    var usesDefaultCover by remember(
        state.book?.bookUrl,
        state.book?.coverPath,
        initiallyUsesDefaultCover,
    ) {
        mutableStateOf(initiallyUsesDefaultCover)
    }
    val backdropStyle = state.book?.let {
        resolveBookInfoBackdropStyle(
            book = it,
            usesDefaultCover = usesDefaultCover,
            defaultCoverBackground = state.bookInfoDefaultCoverBackground,
            networkCoverBackground = state.bookInfoNetworkCoverBackground,
            overlayEnabled = LocalAppUiConfiguration.current.theme.bookInfoBackdropOverlay,
        )
    }
    val bookColorTheme = rememberBookInfoColorTheme(
        book = state.book,
        enabled = backdropStyle?.showCover == true,
        usesDefaultCover = usesDefaultCover,
        followCoverColor = state.bookInfoFollowCoverColor,
        defaultCover = state.defaultCover,
        defaultCoverDark = state.defaultCoverDark,
        loadCoverOnlyOnWifi = state.loadCoverOnlyOnWifi,
    )

    BookInfoColorTheme(theme = bookColorTheme.takeIf {
        canApplyCoverTheme && backdropStyle?.showCover == true
    }) {
        BookInfoScreenContent(
            state = state,
            groups = groups,
            onIntent = onIntent,
            onBack = onBack,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            sharedCoverKey = coverSharedKey,
            pageSharedKey = pageSharedKey,
            backdropStyle = backdropStyle,
            usesDefaultCover = usesDefaultCover,
            onOpenExplore = onOpenExplore,
            onNetworkCoverLoadError = { failedCoverPath ->
                if (failedCoverPath == state.book?.coverPath) {
                    usesDefaultCover = true
                }
            },
        )
    }

    if (state.showPrivatePasswordDialog) {
        var password by remember { mutableStateOf("") }
        val privateGateway: PrivateAccessGateway = koinInject()
        val privateSettings by privateGateway.settings.collectAsStateWithLifecycle(
            PrivateAccessSettings()
        )
        val numericMode = privateSettings.verificationMode == PrivateVerificationMode.Numeric
        AppAlertDialog(
            show = true,
            onDismissRequest = { onIntent(BookInfoIntent.DismissPrivatePassword) },
            title = stringResource(R.string.private_unlock_password_title),
            content = {
                PrivatePasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.private_unlock_password_title),
                    modifier = Modifier.fillMaxWidth(),
                    numeric = numericMode,
                    showNumericKeypad = numericMode,
                )
            },
            confirmText = stringResource(R.string.ok),
            onConfirm = { onIntent(BookInfoIntent.SubmitPrivatePassword(password)) },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { onIntent(BookInfoIntent.DismissPrivatePassword) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class,
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class
)
@Composable
private fun BookInfoScreenContent(
    state: BookInfoUiState,
    groups: ImmutableList<BookGroup>,
    onIntent: (BookInfoIntent) -> Unit,
    onBack: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    sharedCoverKey: String?,
    pageSharedKey: String? = null,
    backdropStyle: BookInfoBackdropStyle?,
    usesDefaultCover: Boolean,
    onNetworkCoverLoadError: (String?) -> Unit,
    onOpenExplore: (title: String, url: String) -> Unit,
) {
    val isMiuix = LegadoTheme.composeEngine == ComposeEngine.Miuix
    val configuration = LocalConfiguration.current
    // 用配置的 orientation 判断横竖屏：WindowInfo.containerSize 在页内状态变化时
    // 可能被重新读取成不稳定值，导致横屏分栏瞬间切成竖屏结构。
    val isLandscape =
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    // 横屏左右栏各占窗口一半。显式给出宽度，不再交给 Row weight 分配，
    // 避免某一栏内容重组时把整行宽度按内容固有宽度收缩。
    val landscapePaneWidth = configuration.screenWidthDp.dp / 2
    val scrollBehavior = if (isMiuix) {
        MiuixGlassScrollBehavior(MiuixScrollBehavior())
    } else {
        M3GlassScrollBehavior(TopAppBarDefaults.exitUntilCollapsedScrollBehavior())
    }
    val listState = rememberLazyListState()
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    val latestState by rememberUpdatedState(state)
    val latestOnIntent by rememberUpdatedState(onIntent)
    // 竖屏详情页接 Mochi 下拉刷新：横屏左栏是 verticalScroll 分栏，不接这套越界手势。
    val mochiOverscroll = if (isMochi && !isLandscape) rememberMochiOverscrollEffect() else null
    val mochiRefreshState = if (mochiOverscroll != null) {
        rememberMochiRefreshState(
            overscroll = mochiOverscroll,
            listState = listState,
        ) {
            latestOnIntent(BookInfoIntent.MenuAction(BookInfoMenuAction.Refresh))
            // 菜单刷新走 VM 的异步链，没有回调 Future；先等它真的进入 loading，再等退出。
            withTimeoutOrNull(4_000) {
                snapshotFlow { latestState.isTocLoading }.first { it }
            }
            withTimeoutOrNull(25_000) {
                snapshotFlow { latestState.isTocLoading }.first { !it }
            }
            // 网络很快时也给转圈留一个可感知的最短时长，避免一闪而过。
            delay(320)
        }
    } else {
        null
    }
    // 目录页的滚动/分卷/浮动按钮状态上提到页面层：目录列表不能再用 600dp 固定高度，
    // 否则下方会露出一块页面底色（截图里的大白块）；上提后列表可以铺满可视区，
    // 悬浮按钮也能稳定贴在屏幕右下角，而不是跟着目录项滚走。
    val tocChapters = state.tocChapters
    val tocListState = rememberLazyListState()
    var tocCollapsedVolumes by remember(tocChapters) { mutableStateOf(emptySet<Int>()) }
    var tocInitialScrollApplied by remember(tocChapters) { mutableStateOf(false) }
    var tocFabExpanded by remember { mutableStateOf(false) }
    var tocSelectedIndices by remember(tocChapters) { mutableStateOf(emptySet<Int>()) }
    val tocFocusRequester = remember { FocusRequester() }
    val tocVisibleItems = remember(tocChapters, tocCollapsedVolumes) {
        visibleTocRows(tocChapters, tocCollapsedVolumes)
    }
    // 分段选择器吸顶后下移，避开顶栏和右下角浮动按钮。
    // 横屏右栏没有头部两项，分段选择器本身就是第 0 项，所以不能用 >= 2 判断。
    val tabsStuck by remember(listState, isLandscape) {
        derivedStateOf { listState.firstVisibleItemIndex >= if (isLandscape) 1 else 2 }
    }
    // 竖屏吸顶高度必须覆盖「状态栏 + 折叠后的 MediumFlexible 顶栏」，否则分段会被顶栏压住。
    // 横屏分段不吸顶，维持原来的轻微呼吸间距。
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val stickyTabsTargetPadding = if (isLandscape) 25.dp else 64.dp + statusBarTopPadding
    val stickyTabsTopPadding by animateDpAsState(
        // 横屏右栏第一项就是分段选择器：进入页面即按吸顶位置摆放，
        // 只留一点顶部呼吸空间，不再像竖屏那样等列表滚动后才下移。
        targetValue = if (isLandscape || tabsStuck) stickyTabsTargetPadding else 0.dp,
        label = "book_info_tabs_sticky_top",
    )
    // 简介 / 目录 / 统计 / 笔记 / 知识五页：0 简介、1 目录、2 统计、3 笔记、4 知识。
    var infoContentTab by rememberSaveable { mutableIntStateOf(0) }
    val infoPagerState = rememberPagerState(initialPage = infoContentTab) { 5 }
    LaunchedEffect(infoPagerState, isLandscape) {
        if (!isLandscape) return@LaunchedEffect
        snapshotFlow { infoPagerState.currentPage }.collect { page ->
            if (infoContentTab != page) infoContentTab = page
        }
    }
    LaunchedEffect(infoContentTab, tocChapters, state.book?.durChapterIndex) {
        if (infoContentTab != 1 || tocInitialScrollApplied || tocChapters.isEmpty()) return@LaunchedEffect
        val current = state.book?.durChapterIndex ?: return@LaunchedEffect
        val target = tocVisibleItems.indexOfFirst {
            !it.chapter.isVolume && it.chapter.index == current
        }
        if (target >= 0) tocListState.scrollToItem(target)
        tocInitialScrollApplied = true
    }
    LaunchedEffect(infoContentTab) {
        if (infoContentTab != 1) tocSelectedIndices = emptySet()
    }
    LaunchedEffect(tocSelectedIndices.isNotEmpty()) {
        tocFabExpanded = false
    }
    BackHandler(enabled = infoContentTab == 1 && tocSelectedIndices.isNotEmpty()) {
        tocSelectedIndices = emptySet()
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // 资源串在 composable 作用域内解析：LocalContext.current.getString 不感知配置变化，
    // 语言/字体缩放切换后可能拿到过期值（LocalContextGetResourceValueCall）。
    val jumpToAnotherAppMessage = stringResource(R.string.jump_to_another_app)
    val confirmLabel = stringResource(R.string.confirm)
    val readingLabel = stringResource(R.string.reading)
    val jumpToAnotherApp: (Uri) -> Unit = { uri ->
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = jumpToAnotherAppMessage,
                actionLabel = confirmLabel,
            )
            if (result == SnackbarResult.ActionPerformed) {
                context.openUrl(uri)
            }
        }
    }

    // 详情页固定底色：白天用略低于纯白的纸色，避免大面积纯白刺眼；夜间保持纯黑。
    val fixedPageBackground = if (LegadoTheme.isDark) Color.Black else Color(0xFFF9F9F9)

    val pageSharedModifier = if (pageSharedKey != null && sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(pageSharedKey),
                animatedVisibilityScope = animatedVisibilityScope,
                clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(24.dp)),
            )
        }
    } else {
        Modifier
    }

    AppScaffold(
        modifier = Modifier
            .fillMaxSize()
            .then(pageSharedModifier)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BookInfoTransparentTopAppBar(
                state = state,
                onMenuAction = { onIntent(BookInfoIntent.MenuAction(it)) },
                onSaveMoreActionOrder = { onIntent(BookInfoIntent.SaveMoreActionOrder(it)) },
                onBackPressed = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { MochiSnackbarHost(hostState = snackbarHostState) },
        alwaysDrawBehindBars = true,
        // 详情页不跟随外观背景图：固定白/黑页面底色，避免封面与正文透出桌面背景。
        backgroundImageEnabled = false,
        backgroundColorOverride = fixedPageBackground,
    ) { paddingValues ->
        val book = state.book
        if (book == null) {
            Box(modifier = Modifier.fillMaxSize())
        } else {
            // 脱敏 ⇄ 解锁用交叉淡化过渡。
            // 刻意不在整页上加模糊：那会把脱敏封面的圆角与阴影一起糊掉，
            // 而且整页级别的大区域模糊在低端机上开销明显。
            Crossfade(
                targetState = state.privateLocked,
                modifier = Modifier.fillMaxSize(),
                animationSpec = tween(320),
            ) { locked ->
                // 过渡期间新旧两份内容会同时组合：共享元素 key 只交给与目标一致的那一份，
                // 否则同一个 sharedBounds key 会短暂出现两个持有者
                if (locked) {
                    BookInfoLockedContent(
                        book = book,
                        hasLocalPassword = state.privateAccess.hasPassword,
                        paddingValues = paddingValues,
                        usesDefaultCover = usesDefaultCover,
                        applySeedOverlay = backdropStyle?.applySeedOverlay == true,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        sharedCoverKey = sharedCoverKey.takeIf { state.privateLocked },
                        onVerify = { onIntent(BookInfoIntent.RequestPrivateUnlock) },
                    )
                } else {
                    val resolvedBackdropStyle = requireNotNull(backdropStyle)
                    val headerContent: @Composable () -> Unit = {
                        BookInfoHeader(
                            book = book,
                            highlightedTags = state.highlightedTags,
                            kindLabels = state.kindLabels,
                            groupNames = state.groupNames.takeIf { state.showGroupTag },
                            onKindClick = onOpenExplore,
                            onCoverClick = { onIntent(BookInfoIntent.CoverClick) },
                            onCoverLongClick = { onIntent(BookInfoIntent.CoverLongClick) },
                            onAuthorClick = { longClick, author ->
                                onIntent(BookInfoIntent.AuthorClick(longClick, author))
                            },
                            onBookNameClick = { onIntent(BookInfoIntent.BookNameClick(it)) },
                            onOriginClick = { onIntent(BookInfoIntent.OriginClick) },
                            onNetworkCoverLoadError = {
                                onNetworkCoverLoadError(book.coverPath)
                            },
                            usesDefaultCover = usesDefaultCover,
                            applySeedOverlay = resolvedBackdropStyle.applySeedOverlay,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            // 头部封面不再做共享目标：共享元素统一落到背景，
                            // 避免封面在正文上层飞入、遮住内容。
                            sharedCoverKey = null,
                            coverWidthOverrideDp = if (isLandscape) 200.dp else null,
                            centeredLayoutOverride = if (isLandscape) true else null,
                        )
                    }
                    val actionsContent: @Composable () -> Unit = {
                        // 内容区顶部用「背景图取色 → 页面底色」的渐变铺开，
                        // 否则封面区域一结束就是一块硬边白块。
                        val contentFadePx = with(LocalDensity.current) { 180.dp.toPx() }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to lerp(
                                            fixedPageBackground,
                                            LegadoTheme.colorScheme.secondaryContainer,
                                            0.16f,
                                        ),
                                        0.45f to lerp(
                                            fixedPageBackground,
                                            LegadoTheme.colorScheme.secondaryContainer,
                                            0.07f,
                                        ),
                                        1f to fixedPageBackground,
                                        startY = 0f,
                                        endY = contentFadePx,
                                    )
                                )
                                .padding(bottom = 24.dp)
                        ) {
                            BookInfoActions(
                                inBookshelf = state.inBookshelf,
                                hasShelfDuplicates = state.shelfDuplicates.isNotEmpty(),
                                onShelfClick = { onIntent(BookInfoIntent.ShelfClick) },
                                onGroupClick = { onIntent(BookInfoIntent.GroupClick) },
                                onSourceClick = { onIntent(BookInfoIntent.ChangeSourceClick) },
                                onReadClick = { onIntent(BookInfoIntent.ReadClick) },
                                onSeriesClick = { onIntent(BookInfoIntent.SeriesBooksClick) },
                                showSeriesButton = !state.privateLocked &&
                                    state.seriesMemberUrls.any { it != book.bookUrl },
                                readEnabled = !state.privateLocked,
                                readSharedKey = book.bookUrl
                                    .takeIf { !state.privateLocked }
                                    ?.let(::readerStartButtonSharedElementKey),
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        BookInfoBackdrop(
                            book = book,
                            style = resolvedBackdropStyle,
                            usesDefaultCover = usesDefaultCover,
                            onNetworkCoverLoadError = onNetworkCoverLoadError,
                            // 横屏时背景图只铺左半信息区，并与左栏同为整栏高度；
                            // 否则右侧简介会被封面色带透染，左栏信息也会浮在图片下缘之上。
                            widthFraction = if (isLandscape) 0.5f else 1f,
                            heightFraction = if (isLandscape) 1f else 0.72f,
                            // 封面共享动画直接落到背景图：背景在正文下层，且不画进 overlay，
                            // 进入详情页时不会再先盖住书名/作者再沉底。
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            // 封面共享动画只在简介页保留：切到目录/记录后继续挂 shared key，
                            // 会让背景封面被共享元素层抬到正文之上，整页只剩放大的封面。
                            sharedCoverKey = sharedCoverKey.takeIf {
                                !state.privateLocked && infoContentTab == 0
                            },
                        )
                        // 下拉刷新手势会和越界回弹抢事件，刷新入口只留菜单里的「刷新」。
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (isLandscape) {
                                Column(
                                    modifier = Modifier
                                        .width(landscapePaneWidth)
                                        .fillMaxHeight()
                                        .align(Alignment.CenterStart),
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f, fill = false)
                                            .verticalScroll(rememberScrollState()),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        headerContent()
                                        actionsContent()
                                    }
                                }
                            }
                            Box(
                                modifier = if (isLandscape) {
                                    Modifier
                                        .width(landscapePaneWidth)
                                        .fillMaxHeight()
                                        .align(Alignment.CenterEnd)
                                } else {
                                    Modifier.fillMaxSize()
                                }
                            ) {
                            val pageSurface = fixedPageBackground
                            // 分段选择器在竖屏是 LazyColumn 的 stickyHeader，在横屏目录页则直接作为
                            // 独立栏头。两处必须复用同一份内容，避免吸顶偏移和 tab 点击行为分叉。
                            val infoTabsHeader: @Composable () -> Unit = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(fixedPageBackground)
                                        .padding(top = stickyTabsTopPadding)
                                ) {
                                    CardTabRow(
                                        tabTitles = listOf(
                                            stringResource(R.string.book_info_tab_intro),
                                            stringResource(R.string.book_info_tab_toc),
                                            stringResource(R.string.book_info_tab_stats),
                                            stringResource(R.string.marks),
                                            stringResource(R.string.book_info_tab_knowledge),
                                        ),
                                        selectedTabIndex = infoContentTab,
                                        onTabSelected = { tab ->
                                            if (isLandscape) {
                                                // 横屏右栏用 pager 承载四个页面：点击只驱动翻页，
                                                // infoContentTab 由 pager 的 currentPage 回写，滑动与点击
                                                // 共用同一份选中状态。
                                                scope.launch {
                                                    infoPagerState.animateScrollToPage(tab)
                                                }
                                            } else {
                                                infoContentTab = tab
                                                // 竖屏目录挂在分段选择器下方，切到目录时把外层列表锚回
                                                // 分段选择器；横屏目录是独立栏，不依赖外层列表位置。
                                                if (tab == 1) {
                                                    scope.launch {
                                                        listState.scrollToItem(2)
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.padding(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = 8.dp,
                                        ),
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier
                                            .fillMaxWidth(0.8f)
                                            .align(Alignment.CenterHorizontally)
                                            .padding(vertical = 18.dp),
                                        thickness = 1.dp,
                                        color = LegadoTheme.colorScheme.outlineVariant
                                            .copy(alpha = 0.6f),
                                    )
                                    if (infoContentTab == 2) {
                                        // 总阅读时间和分段选择器一起吸顶，不再随下方时间线滚走。
                                        BookReadRecordSummary(
                                            totalReadTime = state.readRecordTotalTime,
                                            modifier = Modifier.padding(
                                                start = 16.dp,
                                                end = 16.dp,
                                                bottom = 12.dp,
                                            ),
                                        )
                                    }
                                }
                            }
                            val introContent: @Composable () -> Unit = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    BookInfoSummary(
                                        book = book,
                                        tocLoadFailed = state.tocLoadFailed,
                                        onRemarkClick = { onIntent(BookInfoIntent.RemarkClick) },
                                        bookSource = state.bookSource,
                                        onJumpToAnotherApp = jumpToAnotherApp,
                                        onIntroButtonClick = { name, click ->
                                            onIntent(
                                                BookInfoIntent.IntroButtonClick(
                                                    name,
                                                    click
                                                )
                                            )
                                        },
                                        onIntroImageClick = { click ->
                                            onIntent(BookInfoIntent.IntroImageClick(click))
                                        },
                                        onIntroImageLongClick = { source ->
                                            onIntent(BookInfoIntent.IntroImageLongClick(source))
                                        },
                                    )
                                    state.relatedBooks.forEach { module ->
                                        RelatedBooksBanner(
                                            title = module.title,
                                            books = module.books,
                                            showMore = module.resolvedUrl.isNotBlank(),
                                            onBookClick = { book, _ ->
                                                onIntent(BookInfoIntent.RelatedBookClick(book))
                                            },
                                            onMoreClick = {
                                                onIntent(
                                                    BookInfoIntent.RelatedBooksMore(
                                                        module.title,
                                                        module.resolvedUrl
                                                    )
                                                )
                                            },
                                        )
                                    }
                                    Spacer(Modifier.height(24.dp))
                                }
                            }
                            val knowledgeContent: @Composable () -> Unit = {
                                if (
                                    state.characters.isEmpty() &&
                                    state.knowledgeEntries.isEmpty() &&
                                    state.recentEvents.isEmpty()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 28.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        EmptyMessage(
                                            message = stringResource(R.string.book_info_knowledge_empty)
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState()),
                                    ) {
                                        BookInfoCharacters(
                                            characters = state.characters,
                                            relations = state.relations,
                                            knowledgeEntries = state.knowledgeEntries,
                                            events = state.recentEvents,
                                            onCharacterClick = {
                                                onIntent(BookInfoIntent.CharacterClick(it))
                                            },
                                            onNetworkClick = {
                                                onIntent(BookInfoIntent.CharacterNetworkClick)
                                            },
                                            onRelationClick = { relationId ->
                                                onIntent(BookInfoIntent.RelationClick(relationId))
                                            },
                                            onKnowledgeClick = {
                                                onIntent(BookInfoIntent.KnowledgeListClick)
                                            },
                                            onEventsClick = {
                                                onIntent(BookInfoIntent.EventListClick)
                                            },
                                        )
                                        Spacer(Modifier.height(24.dp))
                                    }
                                }
                            }
                            if (isLandscape) {
                                // 横屏右栏整栏重做：固定栏头 + 独立内容区，不再把分段选择器、
                                // 目录和简介混进外层 LazyColumn / stickyHeader。之前切到目录后
                                // 整栏只剩背景，就是两套滚动容器互相测量导致的；这里每种 tab
                                // 都只挂一个根容器，目录用 fillMaxHeight 的独立 LazyColumn。
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        // 不在横屏右栏整列铺 surface：阅读记录等短内容下方会留下
                                        // 一块与页面底色不同的白色实底。让主题页面底色直接透出。
                                        .padding(
                                            top = paddingValues.calculateTopPadding() + 8.dp,
                                            bottom = paddingValues.calculateBottomPadding(),
                                        ),
                                ) {
                                    infoTabsHeader()
                                    HorizontalPager(
                                        state = infoPagerState,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        key = { it },
                                    ) { page ->
                                        when (page) {
                                            1 -> BookInfoTocSection(
                                                chapters = state.tocChapters,
                                                currentIndex = book.durChapterIndex,
                                                isLoading = state.isTocLoading,
                                                cachedIndices = state.cachedChapterIndices,
                                                downloadingIndices = state.downloadingChapterIndices,
                                                failedIndices = state.failedChapterIndices,
                                                wordCounts = state.tocChapterWordCounts,
                                                listState = tocListState,
                                                collapsedVolumes = tocCollapsedVolumes,
                                                onCollapsedVolumesChange = { tocCollapsedVolumes = it },
                                                selectedIndices = tocSelectedIndices,
                                                onSelectedIndicesChange = { tocSelectedIndices = it },
                                                onChapterClick = { index ->
                                                    onIntent(BookInfoIntent.ChapterClick(index))
                                                },
                                                onDownloadChapter = { index ->
                                                    onIntent(BookInfoIntent.DownloadChapter(index))
                                                },
                                                fillAvailableHeight = true,
                                                modifier = Modifier.fillMaxSize(),
                                            )

                                            2 -> BookReadRecordContent(
                                                totalReadTime = state.readRecordTotalTime,
                                                timelineDays = state.readRecordTimelineDays,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 16.dp),
                                                showSummary = false,
                                                fillAvailableHeight = true,
                                            )

                                            3 -> Box(
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                                BookInfoNotesSection(
                                                    bookmarks = state.bookmarks,
                                                    notes = state.notes,
                                                    fillAvailableHeight = true,
                                                    modifier = Modifier.fillMaxSize(),
                                                    onItemClick = { index, position ->
                                                        onIntent(
                                                            BookInfoIntent.OpenChapterAt(index, position)
                                                        )
                                                    },
                                                )
                                            }

                                            4 -> Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 16.dp),
                                            ) {
                                                knowledgeContent()
                                            }

                                            else -> Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 16.dp),
                                            ) {
                                                introContent()
                                            }
                                        }
                                    }
                                }
                            } else LazyColumn(
                                state = listState,
                                overscrollEffect = mochiOverscroll,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (mochiRefreshState != null) {
                                            Modifier.mochiRefreshHold(mochiRefreshState)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .then(
                                        if (isLandscape) Modifier.background(pageSurface) else Modifier
                                    )
                                    // 只在分段选择器下方铺实底：上方封面/头部保持透明，
                                    // 下方简介、目录、阅读记录、知识都不再透出封面背景。
                                    // 偏移取自列表布局信息，吸顶后会自动跟随选择器底边。
                                    .drawBehind {
                                        val tabs = listState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.key == "book_info_tabs" }
                                            ?: return@drawBehind
                                        val top = (tabs.offset + tabs.size).toFloat()
                                        if (top < size.height) {
                                            drawRect(
                                                color = pageSurface,
                                                topLeft = Offset(0f, top),
                                                size = androidx.compose.ui.geometry.Size(
                                                    size.width,
                                                    size.height - top,
                                                ),
                                            )
                                        }
                                    },
                                contentPadding = PaddingValues(
                                    top = paddingValues.calculateTopPadding() + 8.dp,
                                    // 目录页内嵌列表自身有底部内边距；外层再留 88dp 会在列表下
                                    // 形成一条大白块，看起来像把目录截断了。目录只留一点呼吸空间。
                                    bottom = paddingValues.calculateBottomPadding() +
                                        if (infoContentTab == 1) 12.dp else 88.dp,
                                ),
                            ) {
                                if (!isLandscape) {
                                    item {
                                        headerContent()
                                    }
                                    item {
                                        actionsContent()
                                    }
                                }
                                // 目录与阅读记录不再走二级页面/Sheet，改成页内分段切换。
                                // 分段选择器单独做成 stickyHeader：滑到操作按钮下方后固定，
                                // 不再跟着整页内容一起被顶出屏幕。
                                stickyHeader(key = "book_info_tabs") {
                                    infoTabsHeader()
                                }
                                item {
                                    AnimatedContent(
                                        targetState = infoContentTab,
                                        transitionSpec = {
                                            val forward = targetState > initialState
                                            (
                                                slideInHorizontally(
                                                    animationSpec = tween(
                                                        260,
                                                        easing = FastOutSlowInEasing,
                                                    ),
                                                ) { width -> if (forward) width else -width } +
                                                    fadeIn(tween(180))
                                                ) togetherWith (
                                                slideOutHorizontally(
                                                    animationSpec = tween(
                                                        260,
                                                        easing = FastOutSlowInEasing,
                                                    ),
                                                ) { width -> if (forward) -width / 3 else width / 3 } +
                                                    fadeOut(tween(160))
                                                )
                                        },
                                        label = "bookInfoContentTab",
                                    ) { tab ->
                                        when (tab) {
                                            1 -> BookInfoTocSection(
                                                chapters = state.tocChapters,
                                                currentIndex = book.durChapterIndex,
                                                isLoading = state.isTocLoading,
                                                cachedIndices = state.cachedChapterIndices,
                                                downloadingIndices = state.downloadingChapterIndices,
                                                failedIndices = state.failedChapterIndices,
                                                wordCounts = state.tocChapterWordCounts,
                                                listState = tocListState,
                                                collapsedVolumes = tocCollapsedVolumes,
                                                onCollapsedVolumesChange = { tocCollapsedVolumes = it },
                                                selectedIndices = tocSelectedIndices,
                                                onSelectedIndicesChange = { tocSelectedIndices = it },
                                                onChapterClick = { index ->
                                                    onIntent(BookInfoIntent.ChapterClick(index))
                                                },
                                                onDownloadChapter = { index ->
                                                    onIntent(BookInfoIntent.DownloadChapter(index))
                                                },
                                            )

                                            2 -> BookReadRecordContent(
                                                totalReadTime = state.readRecordTotalTime,
                                                timelineDays = state.readRecordTimelineDays,
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                showSummary = false,
                                                embeddedInParentScroll = true,
                                            )

                                            3 -> BookInfoNotesSection(
                                                bookmarks = state.bookmarks,
                                                notes = state.notes,
                                                onItemClick = { index, position ->
                                                    onIntent(
                                                        BookInfoIntent.OpenChapterAt(index, position)
                                                    )
                                                },
                                            )

                                            // 知识（人物 / 词条 / 事件）单独一页，和简介分开。
                                            4 -> if (
                                                state.characters.isEmpty() &&
                                                state.knowledgeEntries.isEmpty() &&
                                                state.recentEvents.isEmpty()
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 28.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    EmptyMessage(
                                                        message = stringResource(R.string.book_info_knowledge_empty)
                                                    )
                                                }
                                            } else {
                                                BookInfoCharacters(
                                                    characters = state.characters,
                                                    relations = state.relations,
                                                    knowledgeEntries = state.knowledgeEntries,
                                                    events = state.recentEvents,
                                                    onCharacterClick = {
                                                        onIntent(BookInfoIntent.CharacterClick(it))
                                                    },
                                                    onNetworkClick = {
                                                        onIntent(BookInfoIntent.CharacterNetworkClick)
                                                    },
                                                    onRelationClick = { relationId ->
                                                        onIntent(BookInfoIntent.RelationClick(relationId))
                                                    },
                                                    onKnowledgeClick = {
                                                        onIntent(BookInfoIntent.KnowledgeListClick)
                                                    },
                                                    onEventsClick = {
                                                        onIntent(BookInfoIntent.EventListClick)
                                                    },
                                                )
                                            }

                                            else -> {
                                                BookInfoSummary(
                                                    book = book,
                                                    tocLoadFailed = state.tocLoadFailed,
                                                    onRemarkClick = { onIntent(BookInfoIntent.RemarkClick) },
                                                    bookSource = state.bookSource,
                                                    onJumpToAnotherApp = jumpToAnotherApp,
                                                    onIntroButtonClick = { name, click ->
                                                        onIntent(
                                                            BookInfoIntent.IntroButtonClick(
                                                                name,
                                                                click
                                                            )
                                                        )
                                                    },
                                                    onIntroImageClick = { click ->
                                                        onIntent(BookInfoIntent.IntroImageClick(click))
                                                    },
                                                    onIntroImageLongClick = { source ->
                                                        onIntent(BookInfoIntent.IntroImageLongClick(source))
                                                    },
                                                )
                                                state.relatedBooks.forEach { module ->
                                                    RelatedBooksBanner(
                                                        title = module.title,
                                                        books = module.books,
                                                        showMore = module.resolvedUrl.isNotBlank(),
                                                        onBookClick = { book, _ ->
                                                            onIntent(BookInfoIntent.RelatedBookClick(book))
                                                        },
                                                        onMoreClick = {
                                                            onIntent(
                                                                BookInfoIntent.RelatedBooksMore(
                                                                    module.title,
                                                                    module.resolvedUrl
                                                                )
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                        }
                                    }
                                }
                            }
                            mochiRefreshState?.let { refresh ->
                                MochiRefreshIndicator(
                                    state = refresh,
                                    modifier = Modifier.align(Alignment.TopCenter),
                                )
                            }
                            if (state.isTocLoading) {
                                // 菜单里的刷新没有下拉手势，给一条顶部进度条作为加载提示。
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .height(3.dp),
                                )
                            }
                            if (infoContentTab == 1) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.BottomEnd,
                                ) {
                                AppFloatingActionButtonMenu(
                                    expanded = tocFabExpanded,
                                    onExpandedChange = { tocFabExpanded = it },
                                    items = if (tocSelectedIndices.isNotEmpty()) {
                                        val allChapterIndices = tocChapters.asSequence()
                                            .filterNot { it.isVolume }
                                            .map { it.index }
                                            .toSet()
                                        listOf(
                                            FabMenuItem(
                                                Icons.Default.SelectAll,
                                                stringResource(R.string.select_all),
                                            ) {
                                                tocSelectedIndices = allChapterIndices
                                            },
                                            FabMenuItem(
                                                Icons.Default.SwapVert,
                                                stringResource(R.string.invert_selection),
                                            ) {
                                                tocSelectedIndices = allChapterIndices - tocSelectedIndices
                                            },
                                            FabMenuItem(
                                                Icons.Default.Delete,
                                                stringResource(R.string.delete_selected_chapter_cache),
                                            ) {
                                                val selected = tocSelectedIndices
                                                tocSelectedIndices = emptySet()
                                                onIntent(BookInfoIntent.DeleteSelectedChapterCache(selected))
                                            },
                                            FabMenuItem(
                                                Icons.Default.Clear,
                                                stringResource(R.string.cancel),
                                            ) {
                                                tocSelectedIndices = emptySet()
                                            },
                                        )
                                    } else listOf(
                                        FabMenuItem(
                                            Icons.Default.MyLocation,
                                            stringResource(R.string.locate_current_reading),
                                        ) {
                                            var lastVolume: Int? = null
                                            var currentVolume: Int? = null
                                            for (chapter in tocChapters) {
                                                if (chapter.isVolume) lastVolume = chapter.index
                                                if (!chapter.isVolume &&
                                                    chapter.index == book.durChapterIndex
                                                ) {
                                                    currentVolume = lastVolume
                                                    break
                                                }
                                            }
                                            val expanded = currentVolume?.let {
                                                tocCollapsedVolumes - it
                                            } ?: tocCollapsedVolumes
                                            tocCollapsedVolumes = expanded
                                            val target = visibleTocRows(tocChapters, expanded)
                                                .indexOfFirst {
                                                    !it.chapter.isVolume &&
                                                        it.chapter.index == book.durChapterIndex
                                                }
                                            if (target >= 0) {
                                                scope.launch {
                                                    tocListState.scrollToItem(target)
                                                }
                                            }
                                        },
                                        FabMenuItem(
                                            Icons.Default.VerticalAlignTop,
                                            stringResource(R.string.to_top),
                                        ) {
                                            scope.launch { tocListState.scrollToItem(0) }
                                        },
                                        FabMenuItem(
                                            Icons.Default.VerticalAlignBottom,
                                            stringResource(R.string.to_bottom),
                                        ) {
                                            scope.launch {
                                                tocListState.scrollToItem(
                                                    tocVisibleItems.lastIndex.coerceAtLeast(0)
                                                )
                                            }
                                        },
                                        FabMenuItem(
                                            Icons.Default.Download,
                                            stringResource(R.string.download_all),
                                        ) {
                                            onIntent(BookInfoIntent.DownloadAllChapters)
                                        },
                                    ),
                                    focusRequester = tocFocusRequester,
                                    modifier = Modifier.padding(end = 14.dp, bottom = 8.dp),
                                )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }

    val currentSheet = state.sheet
    var renderedSheet by remember { mutableStateOf<BookInfoSheet>(BookInfoSheet.None) }

    LaunchedEffect(currentSheet) {
        if (currentSheet == BookInfoSheet.None) {
            delay(300)
            renderedSheet = BookInfoSheet.None
        } else {
            renderedSheet = currentSheet
        }
    }

    when (val sheet = renderedSheet) {
        BookInfoSheet.None -> Unit
        BookInfoSheet.CoverPicker -> ChangeCoverSheet(
            show = currentSheet == BookInfoSheet.CoverPicker,
            name = state.book?.name.orEmpty(),
            author = state.book?.author.orEmpty(),
            onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
            onSelect = { onIntent(BookInfoIntent.SelectCover(it)) },
        )
        BookInfoSheet.GroupPicker -> {
            GroupSelectSheet(
                show = currentSheet == BookInfoSheet.GroupPicker,
                groups = groups,
                currentGroupId = state.book?.group ?: 0L,
                onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
                onConfirm = { onIntent(BookInfoIntent.SelectGroup(it)) },
            )
        }
        BookInfoSheet.ShelfDelete -> ShelfDeleteSheet(
            show = currentSheet == BookInfoSheet.ShelfDelete,
            book = state.book?.toConflictSummary(),
            copies = state.shelfDuplicates,
            isLocal = state.book?.isLocal == true,
            initialDeleteOriginal = state.deleteOriginal,
            onOpenCopy = { onIntent(BookInfoIntent.OpenShelfDuplicate(it)) },
            onDelete = { onIntent(BookInfoIntent.ShelfDeleteConfirm(it)) },
            onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
        )
        is BookInfoSheet.SourcePicker -> {
            ChangeSourceSheet(
                show = currentSheet is BookInfoSheet.SourcePicker,
                oldBook = sheet.oldBook,
                onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
                onReplace = { source, newBook, toc, options ->
                    onIntent(BookInfoIntent.ReplaceWithSource(source, newBook, toc, options))
                },
                onAddAsNew = { newBook, toc ->
                    onIntent(BookInfoIntent.AddSourceAsNewBook(newBook, toc))
                },
                onReplaceConflict = { oldBook, source, newBook, toc, options ->
                    onIntent(
                        BookInfoIntent.ReplaceConflictingBook(
                            oldBook = oldBook,
                            source = source,
                            book = newBook,
                            toc = toc,
                            options = options,
                        )
                    )
                },
            )
        }
        BookInfoSheet.ReadRecord -> BookReadRecordSheet(
            show = currentSheet == BookInfoSheet.ReadRecord,
            totalReadTime = state.readRecordTotalTime,
            timelineDays = state.readRecordTimelineDays,
            onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
        )
        BookInfoSheet.SeriesBooks -> {
            val currentUrl = state.book?.bookUrl
            BookInfoSeriesSheet(
                show = currentSheet == BookInfoSheet.SeriesBooks,
                seriesBooks = state.seriesShelfBooks.filter {
                    it.bookUrl != currentUrl && it.bookUrl in state.seriesMemberUrls
                },
                onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
                onBookClick = { onIntent(BookInfoIntent.SeriesBookClick(it.bookUrl)) },
                onOrganizeClick = {
                    onIntent(BookInfoIntent.MenuAction(BookInfoMenuAction.OrganizeSeries))
                },
            )
        }
        BookInfoSheet.SeriesPicker -> {
            val currentUrl = state.book?.bookUrl
            BookInfoSeriesPickerSheet(
                show = currentSheet == BookInfoSheet.SeriesPicker,
                currentBookUrl = currentUrl,
                candidates = state.seriesShelfBooks.filter { it.bookUrl != currentUrl },
                initialSelected = state.seriesMemberUrls,
                onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
                onConfirm = { onIntent(BookInfoIntent.SaveSeriesMembers(it)) },
            )
        }
        BookInfoSheet.ManualReadRecord -> BookInfoManualReadRecordSheet(
            show = currentSheet == BookInfoSheet.ManualReadRecord,
            book = state.book,
            onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
            onSave = { dates, minutesPerDay, startMinuteOfDay ->
                onIntent(
                    BookInfoIntent.AddManualReadRecords(
                        dates = dates,
                        minutesPerDay = minutesPerDay,
                        startMinuteOfDay = startMinuteOfDay,
                    )
                )
            },
        )
        is BookInfoSheet.WebFiles -> WebFileSheet(
            show = currentSheet is BookInfoSheet.WebFiles,
            files = state.webFiles,
            title = stringResource(R.string.download_and_import_file),
            onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
            onSelect = { onIntent(BookInfoIntent.SelectWebFile(it, sheet.openAfterImport)) },
        )
        is BookInfoSheet.ArchiveEntries -> WebFileSheet(
            show = currentSheet is BookInfoSheet.ArchiveEntries,
            files = sheet.entries.map { BookInfoWebFile(it, it) },
            title = stringResource(R.string.import_select_book),
            onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
            onSelect = {
                onIntent(
                    BookInfoIntent.SelectArchiveEntry(
                        archiveUri = sheet.archiveUri,
                        entryName = it.name,
                        openAfterImport = sheet.openAfterImport,
                    )
                )
            },
        )
        is BookInfoSheet.Variable -> VariableEditorSheet(
            state = sheet.editor.takeIf { currentSheet is BookInfoSheet.Variable },
            onValueChange = { onIntent(BookInfoIntent.UpdateVariable(it)) },
            onSave = { onIntent(BookInfoIntent.SaveVariable) },
            onDismissRequest = { onIntent(BookInfoIntent.DismissSheet) },
        )
    }

    BookshelfConflictSheet(
        conflict = state.shelfConflict,
        isResolving = state.isResolvingShelfConflict,
        onDismissRequest = { onIntent(BookInfoIntent.DismissShelfConflict) },
        onOpenExistingBook = { onIntent(BookInfoIntent.OpenShelfConflictBook(it)) },
        onCoexist = { existingBookUrl, options ->
            onIntent(BookInfoIntent.CoexistWithShelfConflict(existingBookUrl, options))
        },
        onMigrate = { existingBookUrl, options ->
            onIntent(BookInfoIntent.MigrateShelfConflict(existingBookUrl, options))
        },
    )

    BookInfoDialogs(state = state, onIntent = onIntent)
}

@Composable
private fun BookInfoColorTheme(
    theme: ThemeOverrideState?,
    content: @Composable () -> Unit,
) {
    val baseTheme = LocalLegadoThemeColors.current
    val animationSpec = tween<Color>(
        durationMillis = 400,
        easing = FastOutSlowInEasing,
    )
    val targetColorScheme = theme?.colorScheme ?: baseTheme.colorScheme
    val targetSeedColor = theme?.seedColor ?: baseTheme.seedColor
    // 「设备默认取色 → 封面取色」的渐变：整色板 400ms 插值。
    //
    // 代价是明确的：插值期间每帧都会产出新的 ColorScheme/LegadoColorScheme/LocalLegadoThemeColors
    // 并重建 Miuix ThemeController，详情页会在转场期间反复重组 + 强制布局。这里仍然选它，
    // 因为一次性切换会在过渡里闪出一帧平台底色（surface），观感上更差。
    val animatedColorScheme = targetColorScheme.animateColorSchemeAsState(animationSpec)
    val animatedSeedColor by animateColorAsState(
        targetValue = targetSeedColor,
        animationSpec = animationSpec,
        label = "book_info_theme_seed",
    )
    ProvideColorSchemeOverride(
        colorScheme = animatedColorScheme,
        seedColor = animatedSeedColor,
        overrideIsDark = theme?.isDark ?: baseTheme.isDark,
        content = content,
    )
}

/**
 * 未验证时的详情页：**沿用正常详情页的同一套布局**，只是封面模糊、文字全部换成占位条。
 *
 * 复用 `BookInfoHeader`（而不是另写一份骨架）有两个直接好处：
 * 1. 共享元素动画能接上——封面用的还是同一个 sharedCoverKey 与同一个 scope；
 * 2. 脱敏态就是最终形态，不存在"进去时先是一样、再变成另一样"的闪烁。
 */
@Composable
private fun BookInfoLockedContent(
    book: BookInfoBookUi,
    hasLocalPassword: Boolean,
    paddingValues: PaddingValues,
    usesDefaultCover: Boolean,
    applySeedOverlay: Boolean,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    sharedCoverKey: String?,
    onVerify: () -> Unit,
) {
    // 刻意不渲染 BookInfoBackdrop：脱敏态连背景大图都不出现
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = paddingValues.calculateTopPadding() + 8.dp,
            bottom = paddingValues.calculateBottomPadding() + 96.dp,
        ),
    ) {
        item {
            BookInfoHeader(
                book = book,
                highlightedTags = emptyList(),
                kindLabels = emptyList(),
                groupNames = null,
                onKindClick = { _, _ -> },
                onCoverClick = {},
                onCoverLongClick = {},
                onAuthorClick = { _, _ -> },
                onBookNameClick = {},
                onOriginClick = {},
                onNetworkCoverLoadError = {},
                usesDefaultCover = usesDefaultCover,
                applySeedOverlay = applySeedOverlay,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                sharedCoverKey = sharedCoverKey,
                locked = true,
            )
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // 只保留书名/作者/书源的占位（在 header 内），正文区直接给提示，不再铺占位条
                PrivateLockedHint(
                    title = stringResource(R.string.private_locked_book_title),
                    description = stringResource(
                        if (hasLocalPassword) {
                            R.string.private_locked_book_desc
                        } else {
                            R.string.private_content_no_password
                        }
                    ),
                    actionText = stringResource(
                        if (hasLocalPassword) {
                            R.string.private_verify_and_open
                        } else {
                            R.string.set_local_password
                        }
                    ),
                    onAction = onVerify,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BookInfoTransparentTopAppBar(
    state: BookInfoUiState,
    onMenuAction: (BookInfoMenuAction) -> Unit,
    onSaveMoreActionOrder: (List<String>) -> Unit,
    onBackPressed: () -> Unit,
    scrollBehavior: GlassTopAppBarScrollBehavior,
) {
    val hazeState = LocalHazeState.current
    val isMiuix = LegadoTheme.composeEngine == ComposeEngine.Miuix
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    // The M3 host supplies 4dp inside each slot. Complete the engine's outer margin.
    val slotEdgePadding = if (isMochi) MochiButtonDefaults.BarHorizontalPadding - 4.dp else 12.dp
    val collapsedColor = if (isMiuix) {
        GlassTopAppBarDefaults.getMiuixAppBarColor()
    } else {
        GlassTopAppBarDefaults.scrolledContainerColor()
    }
    val isAtTop = scrollBehavior.collapsedFraction <= 0.001f
    val resolvedColor = if (isAtTop) Color.Transparent else collapsedColor
    val topBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = resolvedColor,
        scrolledContainerColor = resolvedColor,
    )

    if (isMiuix) {
        val miuixBehavior = (scrollBehavior as? MiuixGlassScrollBehavior)?.miuixBehavior
        val navigationIcon: @Composable () -> Unit = { TopBarNavigationButton(onClick = onBackPressed) }
        val actions: @Composable RowScope.() -> Unit = {
            BookInfoTopBarActions(
                state = state,
                onMenuAction = onMenuAction,
                onSaveMoreActionOrder = onSaveMoreActionOrder,
            )
        }
        MiuixNativeTopBar(
            title = "",
            scrollBehavior = miuixBehavior,
            defaultWindowInsetsPadding = true,
            navigationIcon = navigationIcon,
            actions = actions,
        ) {
            MiuixBlurredTopBar(scrollBehavior = miuixBehavior, fixedStyle = true) {
                MiuixTopAppBar(
                    title = "",
                    navigationIcon = navigationIcon,
                    actions = actions,
                    color = resolvedColor,
                    scrollBehavior = miuixBehavior,
                )
            }
        }
    } else {
        if (isMochi) ProvideMochiScrollBlurProgress { scrollBehavior.collapsedFraction }
        val topBar: @Composable () -> Unit = {
            MediumFlexibleTopAppBar(
                modifier = hazeState?.let { Modifier.responsiveHazeEffectFixedStyle(it) } ?: Modifier,
                title = { AppText(text = "", maxLines = 1) },
                navigationIcon = {
                    // This M3 slot contributes 4dp itself. Complete Mochi's 16dp edge margin.
                    TopBarNavigationButton(
                        onClick = onBackPressed,
                        modifier = if (isMochi) {
                            Modifier.padding(start = slotEdgePadding)
                        } else Modifier,
                    )
                },
                actions = {
                    Box(modifier = Modifier.padding(end = slotEdgePadding)) {
                        TopBarActionsRow {
                            BookInfoTopBarActions(
                                state = state,
                                onMenuAction = onMenuAction,
                                onSaveMoreActionOrder = onSaveMoreActionOrder,
                            )
                        }
                    }
                },
                scrollBehavior = (scrollBehavior as? M3GlassScrollBehavior)?.m3Behavior,
                colors = topBarColors,
            )
        }
        if (isMochi) {
            // 原生顶栏会把玻璃外阴影绑定到背景渐隐进度；这里绕过原生顶栏、直接用 M3 栏，
            // 默认阴影强度为 1，按钮后方会投出一块深色斑块。本页顶栏直接叠在封面大图上，
            // 没有需要靠阴影分层的内容，按折叠进度给强度也只是把斑块推迟到滚动后出现，
            // 这里直接关掉玻璃外阴影（MochiNoGlassShadow），任何滚动位置都不再出现。
            CompositionLocalProvider(
                LocalMochiGlassShadow provides MochiNoGlassShadow
            ) {
                topBar()
            }
        } else {
            topBar()
        }
    }
}

@Composable
private fun rememberBookInfoColorTheme(
    book: BookInfoBookUi?,
    enabled: Boolean,
    usesDefaultCover: Boolean,
    followCoverColor: Boolean,
    defaultCover: String,
    defaultCoverDark: String,
    loadCoverOnlyOnWifi: Boolean,
): ThemeOverrideState? {
    if (
        book == null ||
        !enabled ||
        !followCoverColor
    ) {
        return null
    }

    val imageLoader = koinInject<ImageLoader>()
    val isNight = LegadoTheme.isDark
    val defaultCoverPaths =
        if (isNight) defaultCoverDark else defaultCover
    val coverPath = remember(
        book.name,
        book.author,
        book.coverPath,
        usesDefaultCover,
        isNight,
        defaultCoverPaths,
    ) {
        if (usesDefaultCover) {
            BookCoverModel.getRandomDefaultPath(
                seed = book.name,
                isNight = isNight,
            )
        } else {
            book.coverPath
        }
    } ?: return null
    val sourceOrigin = if (usesDefaultCover) null else book.origin
    val loadOnlyWifi = !usesDefaultCover && loadCoverOnlyOnWifi
    val requestKey = remember(coverPath, sourceOrigin, loadOnlyWifi) {
        listOf(coverPath, sourceOrigin, loadOnlyWifi)
    }

    val seedColor = rememberImageSeedColor(
        imageLoader = imageLoader,
        data = coverPath,
        requestKey = requestKey,
    ) {
        extras[CoverExtras.SourceOrigin] = sourceOrigin
        extras[CoverExtras.LoadOnlyWifi] = loadOnlyWifi
    }

    return rememberThemeOverride(seedColor)
}

private fun resolveBookInfoBackdropStyle(
    book: BookInfoBookUi,
    usesDefaultCover: Boolean,
    defaultCoverBackground: String,
    networkCoverBackground: String,
    overlayEnabled: Boolean = true,
): BookInfoBackdropStyle {
    val backgroundMode = if (usesDefaultCover) {
        defaultCoverBackground
    } else {
        networkCoverBackground
    }
    return resolveBookInfoBackdropStyle(
        backgroundMode = backgroundMode,
        overlayEnabled = overlayEnabled,
    )
}

/** 详情页更多菜单的稳定 ID 前缀：`book_` + `BookInfoMenuAction.name`。 */
private const val MENU_PREFIX = "book_"

/** 「更多」sheet 内置的排列配置入口，不参与用户排序。 */
private const val BOOK_INFO_CONFIG_ORDER_ID = "book_config_order"

/** 这些动作在「更多」sheet 里执行后保持 sheet 打开。 */
private val BOOK_INFO_SHEET_KEEP_OPEN_ACTIONS = setOf(
    BookInfoMenuAction.ToggleReadRecordDisabled,
    BookInfoMenuAction.ToggleDropped,
    BookInfoMenuAction.ToggleShowGroupTag,
    BookInfoMenuAction.ToggleCanUpdate,
    BookInfoMenuAction.ToggleSplitLongChapter,
    BookInfoMenuAction.TogglePrivate,
    BookInfoMenuAction.ToggleMemoryExclusion,
    BookInfoMenuAction.ToggleToReadList,
    BookInfoMenuAction.ClearCache,
)

@Composable
private fun BookInfoTopBarActions(
    state: BookInfoUiState,
    onMenuAction: (BookInfoMenuAction) -> Unit,
    onSaveMoreActionOrder: (List<String>) -> Unit,
) {
    // 未验证时只留返回：编辑/分享/更多都会导出真实书信息
    if (state.privateLocked) return
    if (state.inBookshelf) {
        TopBarActionButton(
            onClick = { onMenuAction(BookInfoMenuAction.Edit) },
            imageVector = Icons.Default.Edit,
            contentDescription = stringResource(R.string.edit)
        )
    }
    TopBarActionButton(
        onClick = { onMenuAction(BookInfoMenuAction.Share) },
        imageVector = Icons.Default.Share,
        contentDescription = stringResource(R.string.share)
    )
    BookInfoOverflowAction(
        state = state,
        onMenuAction = onMenuAction,
        onSaveMoreActionOrder = onSaveMoreActionOrder,
    )
}

@Composable
private fun BookInfoOverflowAction(
    state: BookInfoUiState,
    onMenuAction: (BookInfoMenuAction) -> Unit,
    onSaveMoreActionOrder: (List<String>) -> Unit,
) {
    val book = state.book
    val source = state.bookSourceUi
    var showSheet by remember { mutableStateOf(false) }
    var showOrderSheet by remember { mutableStateOf(false) }
    var showAiChat by remember { mutableStateOf(false) }
    var toReadListVersion by remember { mutableIntStateOf(0) }
    val inToReadList = remember(book?.bookUrl, toReadListVersion) {
        book != null && ToReadList.contains(book.bookUrl, book.name, book.author)
    }
    // 详情页的更多菜单改成底部 sheet + 三列网格（和阅读界面的「更多」sheet 同一套形态），
    // 不再用会跟随顶栏锚点漂移的下拉菜单。ID = 前缀 + 枚举名，分派时无歧义还原成动作。
    val actions = buildList {
                    if (book != null) {
                        add(
                            AppAction(
                                id = "${MENU_PREFIX}ai_chat",
                                label = stringResource(R.string.ai_chat),
                                icon = Icons.AutoMirrored.Filled.Chat,
                            )
                        )
                    }
                    if (source?.hasCustomButton == true) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.CustomButton.name}",
                                label = stringResource(R.string.custom_button),
                            )
                        )
                    }
                    add(
                        AppAction(
                            id = "$MENU_PREFIX${BookInfoMenuAction.Refresh.name}",
                            label = stringResource(R.string.refresh),
                        )
                    )
                    if (state.inBookshelf && book != null) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.ToggleReadRecordDisabled.name}",
                                label = stringResource(R.string.book_disable_read_record),
                                checked = book.disableReadRecord,
                            )
                        )
                    }
                    add(
                        AppAction(
                            id = "$MENU_PREFIX${BookInfoMenuAction.ManualReadRecord.name}",
                            label = "补录阅读记录",
                        )
                    )
                    // 已开始阅读（进度不在开头）或已读完的书不再提供「加入待读清单」。
                    if (state.inBookshelf && book != null &&
                        book.durChapterIndex == 0 && book.durChapterPos == 0 &&
                        (book.totalChapterNum <= 0 || book.durChapterIndex < book.totalChapterNum - 1)
                    ) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.ToggleToReadList.name}",
                                label = stringResource(
                                    if (inToReadList) {
                                        R.string.remove_from_reading_list
                                    } else {
                                        R.string.add_to_reading_list
                                    }
                                ),
                                checked = inToReadList,
                            )
                        )
                    }
                    if (book?.isLocal == true) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.SyncRemote.name}",
                                label = stringResource(R.string.re_sync_webdav),
                            )
                        )
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.Upload.name}",
                                label = stringResource(R.string.upload_to_remote),
                            )
                        )
                    }
                    if (source?.hasLogin == true) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.Login.name}",
                                label = stringResource(R.string.login),
                            )
                        )
                    }
                    if (source != null) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.SetSourceVariable.name}",
                                label = stringResource(R.string.set_source_variable),
                            )
                        )
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.SetBookVariable.name}",
                                label = stringResource(R.string.set_book_variable),
                            )
                        )
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.CopyBookUrl.name}",
                                label = stringResource(R.string.copy_book_url),
                            )
                        )
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.CopyTocUrl.name}",
                                label = stringResource(R.string.copy_toc_url),
                            )
                        )
                    }
                    add(
                        AppAction(
                            id = "$MENU_PREFIX${BookInfoMenuAction.Top.name}",
                            label = stringResource(R.string.to_top),
                        )
                    )
                    if (state.inBookshelf && book != null) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.ToggleDropped.name}",
                                label = stringResource(
                                    if (book.isDropped) {
                                        R.string.book_unmark_dropped
                                    } else {
                                        R.string.book_mark_dropped
                                    }
                                ),
                                checked = book.isDropped,
                            )
                        )
                    }
                    add(
                        AppAction(
                            id = "$MENU_PREFIX${BookInfoMenuAction.ToggleShowGroupTag.name}",
                            label = stringResource(R.string.book_info_show_group_tag),
                            checked = state.showGroupTag,
                        )
                    )
                    if (book?.isLocal == false) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.ToggleCanUpdate.name}",
                                label = stringResource(R.string.allow_update),
                                checked = book.canUpdate,
                            )
                        )
                    }
                    if (book?.isLocal == true && book.type and BookType.text > 0) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.ToggleSplitLongChapter.name}",
                                label = stringResource(R.string.split_long_chapter),
                                checked = book.splitLongChapter,
                            )
                        )
                    }
                    add(
                        AppAction(
                            id = "$MENU_PREFIX${BookInfoMenuAction.ClearCache.name}",
                            label = stringResource(R.string.clear_cache),
                        )
                    )
                    add(
                        AppAction(
                            id = "$MENU_PREFIX${BookInfoMenuAction.TogglePrivate.name}",
                            label = stringResource(
                                if (state.bookPrivate) {
                                    R.string.private_unmark_book
                                } else {
                                    R.string.private_mark_book
                                }
                            ),
                            checked = state.bookPrivate,
                        )
                    )
                    if (book != null) {
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.ToggleMemoryExclusion.name}",
                                label = "不显示在回忆",
                                checked = MemoryNoteExclusions.isExcluded(book.bookUrl, book.name, book.author),
                            )
                        )
                        add(
                            AppAction(
                                id = "$MENU_PREFIX${BookInfoMenuAction.OrganizeSeries.name}",
                                label = stringResource(R.string.book_info_series_organize),
                            )
                        )
                    }
                    add(
                        AppAction(
                            id = BOOK_INFO_CONFIG_ORDER_ID,
                            label = stringResource(R.string.book_info_adjust_button_order),
                            icon = Icons.Default.Tune,
                        )
                    )
    }.toImmutableList()
    val orderedActions = remember(actions, state.moreActionOrder) {
        orderBookInfoActions(actions, state.moreActionOrder)
    }
    TopBarActionButton(
        onClick = { showSheet = true },
        imageVector = Icons.Default.MoreVert,
        contentDescription = stringResource(R.string.more_menu),
    )
    if (showSheet) {
        BookInfoMoreActionsSheet(
            actions = orderedActions,
            onDismiss = { showSheet = false },
            onAction = { id ->
                when {
                    id == BOOK_INFO_CONFIG_ORDER_ID -> {
                        showSheet = false
                        showOrderSheet = true
                    }

                    id == "${MENU_PREFIX}ai_chat" -> {
                        showSheet = false
                        showAiChat = true
                    }

                    else -> {
                        val action = BookInfoMenuAction.entries
                            .firstOrNull { id == "$MENU_PREFIX${it.name}" }
                        if (action != null) {
                            onMenuAction(action)
                            if (action == BookInfoMenuAction.ToggleToReadList) {
                                toReadListVersion++
                            }
                            // 开关/清缓存类操作在 sheet 内就地生效，不自动收起；
                            // 导航、弹窗和分享类动作仍然点击后关闭。
                            if (action !in BOOK_INFO_SHEET_KEEP_OPEN_ACTIONS) {
                                showSheet = false
                            }
                        }
                    }
                }
            },
        )
    }
    if (showOrderSheet) {
        BookInfoMoreActionOrderSheet(
            actions = orderedActions.filter { it.id != BOOK_INFO_CONFIG_ORDER_ID },
            onDismiss = { showOrderSheet = false },
            onSave = { ids ->
                onSaveMoreActionOrder(ids)
                showOrderSheet = false
            },
        )
    }
    if (showAiChat && book != null) {
        ReaderAiChatSheet(
            request = ReaderAiChatRequest(
                bookUrl = book.bookUrl,
                bookName = book.name,
                bookAuthor = book.author,
                chapterIndex = book.durChapterIndex.takeIf { it > 0 },
                chapterTitle = null,
            ),
            onDismiss = { showAiChat = false },
            onOpenBookInfo = { _, _, _ -> showAiChat = false },
        )
    }
}

/** 按用户保存的顺序排列；没排过的动作保持默认相对顺序，配置入口永远最后。 */
private fun orderBookInfoActions(
    actions: ImmutableList<AppAction>,
    order: List<String>,
): ImmutableList<AppAction> {
    val config = actions.firstOrNull { it.id == BOOK_INFO_CONFIG_ORDER_ID }
    val body = actions.filter { it.id != BOOK_INFO_CONFIG_ORDER_ID }
    val byId = body.associateBy { it.id }
    val ordered = buildList {
        order.forEach { id -> byId[id]?.let { add(it) } }
        body.forEach { action -> if (action.id !in order) add(action) }
        config?.let { add(it) }
    }
    return ordered.toImmutableList()
}

/** 详情页「调整按钮排列」：复用阅读菜单的拖拽配置列表。 */
@Composable
private fun BookInfoMoreActionOrderSheet(
    actions: List<AppAction>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    AppModalBottomSheet(
        show = true,
        onDismissRequest = onDismiss,
        contentPaddingEnabled = false,
        mochiLargeAllowed = false,
    ) {
        AppText(
            text = stringResource(R.string.book_info_adjust_button_order),
            style = LegadoTheme.typography.titleMediumEmphasized,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 12.dp),
        )
        ReorderableConfigList(
            initialEntries = actions.map {
                ConfigListEntry(
                    id = it.id,
                    enabled = true,
                    icon = it.icon ?: AppIcons.Info,
                    label = it.label,
                )
            },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            onDismiss = onDismiss,
            onConfirm = { confirmed -> onSave(confirmed.map { it.id }) },
        )
    }
}

/** 详情页「更多」sheet：三列网格，点击后直接执行并收起。 */
@Composable
private fun BookInfoMoreActionsSheet(
    actions: ImmutableList<AppAction>,
    onDismiss: () -> Unit,
    onAction: (String) -> Unit,
) {
    AppModalBottomSheet(
        show = true,
        onDismissRequest = onDismiss,
        contentPaddingEnabled = false,
        // Mochi 下这个 3 列网格只停在内容高度/半屏，不跟着手势上拉到全屏。
        mochiLargeAllowed = false,
    ) {
        AppText(
            text = stringResource(R.string.more_menu),
            style = LegadoTheme.typography.titleMediumEmphasized,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 20.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 固定两行、每行 3 个；超出的动作翻到下一页，底部给小圆点指示器。
            val pages = remember(actions) { actions.chunked(6) }
            val pagerState = rememberPagerState { pages.size }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height((72 * 2 + 8).dp),
                pageSpacing = 16.dp,
                userScrollEnabled = pages.size > 1,
            ) { pageIndex ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val pageActions = pages[pageIndex]
                    pageActions.chunked(3).forEach { rowActions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowActions.forEach { action ->
                                val checked = action.checked == true
                                val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(72.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (checked) {
                                                LegadoTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            } else {
                                                LegadoTheme.colorScheme.surface
                                            }
                                        )
                                        .clickable { onAction(action.id) }
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    if (isMochi) {
                                        MochiIonicon(
                                            name = bookInfoActionIcon(action.id),
                                            contentDescription = null,
                                            style = MochiIconStyle.Outline,
                                            tint = if (checked) {
                                                LegadoTheme.colorScheme.primary
                                            } else {
                                                LegadoTheme.colorScheme.onSurfaceVariant
                                            },
                                            size = 18.dp,
                                        )
                                    } else {
                                        AppIcon(
                                            imageVector = AppIcons.Info,
                                            contentDescription = null,
                                            tint = if (checked) {
                                                LegadoTheme.colorScheme.primary
                                            } else {
                                                LegadoTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AppText(
                                        text = action.label,
                                        // 比正文小 10%，两行以内不挤压网格。
                                        style = LegadoTheme.typography.bodyMedium.copy(
                                            fontSize = 11.4.sp,
                                            lineHeight = 14.sp,
                                        ),
                                        color = if (checked) {
                                            LegadoTheme.colorScheme.primary
                                        } else {
                                            LegadoTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            repeat(3 - rowActions.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                    // 补满两行，保证翻页时高度不跳。
                    repeat(2 - pageActions.chunked(3).size) {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
            if (pages.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    repeat(pages.size) { index ->
                        val selected = pagerState.currentPage == index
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
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/** 详情页更多菜单的 Ionicon 图标：按动作枚举挑一个语义接近的名字。 */
private fun bookInfoActionIcon(actionId: String): String =
    when (actionId.removePrefix(MENU_PREFIX)) {
        "CustomButton" -> "options-outline"
        "ai_chat" -> "chatbubble-ellipses-outline"
        "Edit" -> "create-outline"
        "Share" -> "share-social-outline"
        "Upload" -> "cloud-upload-outline"
        "SyncRemote" -> "cloud-done-outline"
        "Refresh" -> "refresh-outline"
        "ReadRecord" -> "time-outline"
        "ManualReadRecord" -> "calendar-outline"
        "ToggleReadRecordDisabled" -> "pause-circle-outline"
        "Login" -> "log-in-outline"
        "Top" -> "arrow-up-circle-outline"
        "SetSourceVariable" -> "code-slash-outline"
        "SetBookVariable" -> "pricetag-outline"
        "CopyBookUrl", "CopyTocUrl" -> "copy-outline"
        "ToggleCanUpdate" -> "sync-outline"
        "ToggleSplitLongChapter" -> "cut-outline"
        "ToggleDeleteAlert" -> "trash-outline"
        "ToggleShowGroupTag" -> "albums-outline"
        "ClearCache" -> "file-tray-outline"
        "ShowLog" -> "document-text-outline"
        "TogglePrivate" -> "lock-closed-outline"
        "ToggleDropped" -> "book-outline"
        else -> "ellipsis-horizontal-outline"
    }

@Composable
private fun BookInfoBackdrop(
    book: BookInfoBookUi,
    style: BookInfoBackdropStyle,
    usesDefaultCover: Boolean,
    onNetworkCoverLoadError: (String?) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    sharedCoverKey: String?,
    widthFraction: Float = 1f,
    heightFraction: Float = 0.72f,
) {
    val backdropState = remember(
        book.name,
        book.author,
        book.coverPath,
        book.origin,
        usesDefaultCover,
        style,
    ) {
        BookInfoBackdropState(
            name = book.name,
            author = book.author,
            coverPath = if (usesDefaultCover) null else book.coverPath,
            sourceOrigin = if (usesDefaultCover) null else book.origin,
            style = style,
        )
    }
    val seedOverlay = lerp(
        LegadoTheme.colorScheme.secondaryContainer,
        LegadoTheme.seedColor,
        0.42f
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .fillMaxHeight()
            .clearAndSetSemantics { }
    ) {
        // 背景图只铺页面高度的 [heightFraction]，并在同一高度内渐隐到页面底色：
        // 既能让阅读记录/知识列表顶部仍看到背景，又不会在图片下缘留下一条硬边。
        val backdropHeight = maxHeight * heightFraction
        val density = LocalDensity.current
        Crossfade(
            targetState = backdropState,
            animationSpec = tween(800),
            label = "BackdropCrossfade"
        ) { currentBook ->
            if (currentBook.style.showCover) {
                BookCoverImage(
                    name = currentBook.name,
                    author = currentBook.author,
                    path = currentBook.coverPath,
                    sourceOrigin = currentBook.sourceOrigin,
                    memoryCacheKey = currentBook.coverPath?.let { "$it#book-info-backdrop" },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(backdropHeight)
                        .then(
                            if (currentBook.style.blurCover) {
                                Modifier.blur(24.dp)
                            } else {
                                Modifier
                            }
                        ),
                    contentScale = ContentScale.Crop,
                    showLoadingPlaceholder = false,
                    onError = { onNetworkCoverLoadError(currentBook.coverPath) },
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    sharedCoverKey = sharedCoverKey,
                    renderInOverlayDuringTransition = false,
                    requestBuilder = {
                        // 背景铺满 480dp，按 384px 缩略图放大就会糊；按屏幕常见宽度取原尺寸。
                        size(Size(1080, 1620))
                    }
                )
            }
        }
        if (style.applySeedOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(seedOverlay.copy(alpha = 0.34f))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.24f to if (style.applySeedOverlay) {
                                seedOverlay.copy(alpha = 0.10f)
                            } else {
                                Color.Transparent
                            },
                            0.46f to if (style.applySeedOverlay) {
                                seedOverlay.copy(alpha = 0.18f)
                            } else {
                                LegadoTheme.colorScheme.surface.copy(alpha = 0.20f)
                            },
                            0.66f to LegadoTheme.colorScheme.surface.copy(alpha = 0.58f),
                            0.84f to LegadoTheme.colorScheme.surface.copy(alpha = 0.88f),
                            1f to LegadoTheme.colorScheme.surface,
                        ),
                        startY = 0f,
                        endY = with(density) { backdropHeight.toPx() },
                    )
                )
        )
    }
}

private data class BookInfoBackdropState(
    val name: String,
    val author: String,
    val coverPath: String?,
    val sourceOrigin: String?,
    val style: BookInfoBackdropStyle,
)

/** 书名长按菜单的稳定 ID；声明与分派共用，避免字面量漂移。 */
private const val TITLE_MENU_SEARCH = "title_menu_search"
private const val TITLE_MENU_TOGGLE_EXPAND = "title_menu_toggle_expand"

@Composable
private fun bookInfoTitleMenuGroups(isTitleExpanded: Boolean): ImmutableList<AppActionGroup> =
    persistentListOf(
        AppActionGroup(
            id = "book_info_title_menu",
            actions = persistentListOf(
                AppAction(id = TITLE_MENU_SEARCH, label = stringResource(R.string.search)),
                AppAction(
                    id = TITLE_MENU_TOGGLE_EXPAND,
                    label = stringResource(
                        if (isTitleExpanded) R.string.collapse else R.string.expand
                    ),
                ),
            ),
        ),
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookInfoHeader(
    book: BookInfoBookUi,
    highlightedTags: List<HighlightedTag>,
    kindLabels: List<String>,
    groupNames: String?,
    onKindClick: (String, String) -> Unit,
    onCoverClick: () -> Unit,
    onCoverLongClick: () -> Unit,
    onAuthorClick: (Boolean, String?) -> Unit,
    onBookNameClick: (Boolean) -> Unit,
    onOriginClick: () -> Unit,
    onNetworkCoverLoadError: () -> Unit,
    usesDefaultCover: Boolean,
    applySeedOverlay: Boolean,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    sharedCoverKey: String?,
    // 未验证时就地脱敏：保留同一套布局与共享元素，只把封面模糊、文字换成占位条
    locked: Boolean = false,
    /** 横屏分栏时用更大的封面并强制居中；竖屏传 null 保持外观设置原行为。 */
    coverWidthOverrideDp: Dp? = null,
    centeredLayoutOverride: Boolean? = null,
) {
    val coverDescription = stringResource(R.string.a11y_book_cover_actions, book.name)
    val hiddenDescription = stringResource(R.string.private_hidden_label)
    val coverPath = if (usesDefaultCover) null else book.coverPath
    // “限制封面比例”设置开启（默认）时固定 5:7，与旧版一致；关闭后按原图比例自适应
    val allowCoverRatioAdapt =
        !LocalAppUiConfiguration.current.cover.restrictCoverRatio
    // 初始值优先取该封面已加载过的比例缓存，重进详情页不必先回弹 5:7 再等图重载
    val coverAspectRatioState = remember(allowCoverRatioAdapt, book.bookUrl, coverPath) {
        mutableFloatStateOf(
            if (allowCoverRatioAdapt) {
                cachedCoverAspectRatio(coverPath) ?: BOOK_INFO_COVER_DEFAULT_ASPECT_RATIO
            } else {
                BOOK_INFO_COVER_DEFAULT_ASPECT_RATIO
            }
        )
    }
    val coverHeightDp = bookInfoCoverHeightDp(
        if (allowCoverRatioAdapt) coverAspectRatioState.floatValue
        else BOOK_INFO_COVER_DEFAULT_ASPECT_RATIO
    )
    val headerTheme = LocalAppUiConfiguration.current.theme
    val coverScale = headerTheme.bookInfoCoverScalePercent.coerceIn(100, 150) / 100f
    val coverWidthDp = (coverWidthOverrideDp ?: (BOOK_INFO_COVER_WIDTH_DP * coverScale).dp)
    val coverHeightScaledDp = coverHeightDp * coverScale *
            (coverWidthDp.value / (BOOK_INFO_COVER_WIDTH_DP * coverScale))
    val hideCover = headerTheme.bookInfoHideCover
    // 四角圆角：四个角各自可调，默认沿用原来的小圆角。
    val coverCornerShape = RoundedCornerShape(
        topStart = headerTheme.bookInfoCoverCornerTopStart.dp,
        topEnd = headerTheme.bookInfoCoverCornerTopEnd.dp,
        bottomEnd = headerTheme.bookInfoCoverCornerBottomEnd.dp,
        bottomStart = headerTheme.bookInfoCoverCornerBottomStart.dp,
    )
    // 比例合法性已在 BookCoverImage 上报前校验，这里直接写入
    val onCoverImageAspectRatio: ((Float) -> Unit)? = if (allowCoverRatioAdapt) {
        { aspectRatio -> coverAspectRatioState.floatValue = aspectRatio }
    } else null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        if (applySeedOverlay) {
                            lerp(LegadoTheme.colorScheme.surface, LegadoTheme.seedColor, 0.08f)
                                .copy(alpha = 0.5f)
                        } else {
                            LegadoTheme.colorScheme.surface.copy(alpha = 0.5f)
                        },
                        lerp(
                            LegadoTheme.colorScheme.surface,
                            LegadoTheme.colorScheme.secondaryContainer,
                            0.16f,
                        ),
                    )
                )
            )
            .padding(top = 16.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 两种头部布局共用同一份封面与信息实现：只切换容器排布，
            // 点击、长按菜单和共享元素语义都不分叉
            val headerCover: @Composable () -> Unit = {
                // 隐藏封面时占位尺寸保持不变，书名 / 作者的位置不会上移。
                Box(
                    modifier = Modifier
                        .width(coverWidthDp)
                        .height(coverHeightScaledDp.dp)
                        .clip(coverCornerShape)
                        .then(
                            // 隐藏或脱敏时封面不可点：点开大图等于直接泄漏
                            if (hideCover || locked) {
                                Modifier
                            } else {
                                Modifier.combinedClickable(
                                    onClick = onCoverClick,
                                    onLongClick = onCoverLongClick
                                )
                            }
                        )
                        .semantics {
                            if (!hideCover) {
                                role = Role.Button
                                contentDescription =
                                    if (locked) hiddenDescription else coverDescription
                            }
                        }
                ) {
                    if (hideCover) {
                        Spacer(modifier = Modifier.fillMaxSize())
                    } else if (locked) {
                        PrivateLockedCover(
                            name = null,
                            author = null,
                            path = coverPath,
                            sourceOrigin = if (usesDefaultCover) null else book.origin,
                            bookUrl = book.bookUrl,
                            modifier = Modifier.fillMaxSize(),
                            // 同一个 key + 同一个 scope：共享元素动画在脱敏态下依然连续
                            sharedCoverKey = sharedCoverKey,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            onImageAspectRatio = onCoverImageAspectRatio,
                        )
                    } else {
                        CoilBookCover(
                            name = book.name,
                            author = book.author,
                            path = coverPath,
                            sourceOrigin = if (usesDefaultCover) null else book.origin,
                            // 传 bookUrl 供别名缓存键。详情页故意不设 preferCache：
                            // 在线时仍走完整链路拉新链接并刷新别名，保证封面换图后书架也能更新；
                            // 精确命中时同样不跑脚本。
                            bookUrl = book.bookUrl,
                            onError = onNetworkCoverLoadError,
                            modifier = Modifier.fillMaxSize(),
                            showLoadingPlaceholder = sharedCoverKey == null,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            sharedCoverKey = sharedCoverKey,
                            onImageAspectRatio = onCoverImageAspectRatio,
                        )
                    }
                }
            }
            val headerMeta: @Composable (Boolean, Modifier) -> Unit = { centerText, metaModifier ->
                Column(
                    modifier = metaModifier,
                    horizontalAlignment = if (centerText) {
                        Alignment.CenterHorizontally
                    } else {
                        Alignment.Start
                    },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // 居中布局下书名 / 作者 / 书源整段居中排；左封面布局保持左对齐
                    val metaTextAlign = if (centerText) TextAlign.Center else null
                    if (locked) {
                        // 书名 / 作者 / 来源全部换成占位条：不渲染任何真实字符串，也不响应点击
                        PrivateMaskLine(widthFraction = 0.72f, thickness = 20.dp)
                        PrivateMaskLine(
                            modifier = Modifier.padding(top = 6.dp),
                            widthFraction = 0.42f,
                            thickness = 12.dp
                        )
                        PrivateMaskLine(
                            modifier = Modifier.padding(top = 6.dp),
                            widthFraction = 0.3f,
                            thickness = 9.dp
                        )
                    } else {
                        var showTitleMenu by remember { mutableStateOf(false) }
                        var isTitleExpanded by rememberSaveable { mutableStateOf(false) }
                        Box {
                            AnimatedTextLine(
                                text = book.name,
                                style = LegadoTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = metaTextAlign,
                                maxLines = if (isTitleExpanded) Int.MAX_VALUE else 2,
                                modifier = Modifier.combinedClickable(
                                    onClick = { onBookNameClick(false) },
                                    onLongClick = { showTitleMenu = true }
                                )
                            )
                            // 长按节点在这层 Box 里由书名自己持有；受控弹层模式让入口只画菜单，
                            // 不包可点节点，长按 / 单击语义与锚点矩形都保持原样。
                            AppActionMenu(
                                groups = bookInfoTitleMenuGroups(isTitleExpanded),
                                onAction = { id ->
                                    when (id) {
                                        TITLE_MENU_SEARCH -> onBookNameClick(true)
                                        TITLE_MENU_TOGGLE_EXPAND ->
                                            isTitleExpanded = !isTitleExpanded
                                    }
                                },
                                modifier = Modifier.matchParentSize(),
                                embeddedExpanded = showTitleMenu,
                                onDismissRequest = { showTitleMenu = false },
                                trigger = {},
                            )
                        }
                        val authorLabels = remember(book.realAuthor) {
                            book.realAuthor.split(",", "，")
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                        }
                        val ratingVersion by BookRatings.changes.collectAsState()
                        val bookRating = remember(book.bookUrl, ratingVersion) {
                            BookRatings.get(book.bookUrl)
                        }
                        if (authorLabels.size > 1) {
                            FlowRow(
                                horizontalArrangement = if (centerText) {
                                    Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                                } else {
                                    Arrangement.spacedBy(12.dp)
                                },
                            ) {
                                authorLabels.forEach { author ->
                                    AnimatedTextLine(
                                        text = author,
                                        style = LegadoTheme.typography.bodyLarge,
                                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.combinedClickable(
                                            onClick = { onAuthorClick(false, author) },
                                            onLongClick = { onAuthorClick(true, author) }
                                        )
                                    )
                                }
                            }
                        } else {
                            AnimatedTextLine(
                                text = stringResource(R.string.author_show, book.realAuthor),
                                style = LegadoTheme.typography.bodyLarge,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                textAlign = metaTextAlign,
                                modifier = Modifier.combinedClickable(
                                    onClick = { onAuthorClick(false, null) },
                                    onLongClick = { onAuthorClick(true, null) }
                                )
                            )
                        }
                        if (bookRating > 0f) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (centerText) {
                                    Arrangement.Center
                                } else {
                                    Arrangement.Start
                                },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RatingStars(rating = bookRating, starSize = 15.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                AppText(
                                    text = BookRatings.format(bookRating),
                                    style = LegadoTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        AnimatedTextLine(
                            text = stringResource(R.string.origin_show, book.originName),
                            style = LegadoTheme.typography.labelMedium,
                            color = LegadoTheme.colorScheme.primary,
                            textAlign = metaTextAlign,
                            modifier = Modifier.clickable(onClick = onOriginClick)
                        )
                    }
                }
            }
            // 外观设置「书籍详情页 → 封面居中布局」：默认关闭，保持封面在左、信息在右的旧布局
            val centeredHeader = centeredLayoutOverride
                ?: LocalAppUiConfiguration.current.theme.bookInfoCenteredLayout
            if (centeredHeader) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    headerCover()
                    headerMeta(true, Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    headerCover()
                    headerMeta(
                        false,
                        Modifier
                            .weight(1f)
                            .align(Alignment.CenterVertically)
                            .padding(top = 8.dp, bottom = 8.dp)
                    )
                }
            }
            if (locked) {
                PrivateMaskLine(widthFraction = 0.5f, thickness = 24.dp)
            } else if (highlightedTags.isNotEmpty()) {
                HighlightTagRow(tags = highlightedTags)
            }
            if (locked) {
                PrivateMaskLine(
                    modifier = Modifier.padding(top = 2.dp),
                    widthFraction = 0.34f,
                    thickness = 20.dp
                )
            } else if (kindLabels.isNotEmpty() || !groupNames.isNullOrBlank()) {
                val kindListState = rememberLazyListState()
                LazyRow(
                    state = kindListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fadingEdge(kindListState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    groupNames?.takeIf { it.isNotBlank() }?.let {
                        item(key = "group-$it") {
                            TextCard(
                                text = stringResource(R.string.group_s, it),
                                textStyle = LegadoTheme.typography.labelLargeEmphasized,
                                backgroundColor = LegadoTheme.colorScheme.surfaceContainer,
                                contentColor = LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    itemsIndexed(
                        items = kindLabels,
                        key = { index, label -> "kind-$index-$label" }
                    ) { _, label ->
                        val (labelText, labelUrl) = parseKindTagLabel(label)
                        TextCard(
                            text = labelText,
                            textStyle = LegadoTheme.typography.labelLargeEmphasized,
                            backgroundColor = LegadoTheme.colorScheme.surfaceContainer,
                            contentColor = LegadoTheme.colorScheme.onSurfaceVariant,
                            onClick = labelUrl?.let { url -> { onKindClick(labelText, url) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookInfoActions(
    inBookshelf: Boolean,
    hasShelfDuplicates: Boolean,
    onShelfClick: () -> Unit,
    onGroupClick: () -> Unit,
    onSourceClick: () -> Unit,
    onReadClick: () -> Unit,
    onSeriesClick: () -> Unit,
    showSeriesButton: Boolean,
    readEnabled: Boolean,
    readSharedKey: String?,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    var awaitingShelfAddition by rememberSaveable { mutableStateOf(false) }
    var showShelfRemoveHint by rememberSaveable { mutableStateOf(false) }
    var showLongPressGroupHint by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(inBookshelf) {
        if (awaitingShelfAddition && inBookshelf) {
            awaitingShelfAddition = false
            showShelfRemoveHint = true
            delay(1000)
            showShelfRemoveHint = false
            showLongPressGroupHint = true
            delay(1000)
            showLongPressGroupHint = false
        } else if (!inBookshelf) {
            awaitingShelfAddition = false
            showShelfRemoveHint = false
            showLongPressGroupHint = false
        }
    }

    // 未入架但书架里已有同作品副本时，把书架按钮标成冲突态：点击会弹冲突 Sheet，
    // 提前告诉用户这一步要问「共存还是迁移」。
    // 已入架时按钮不高亮：可做的事情（副本 / 分组 / 删除）改由点击后的删除 Sheet 给出。
    val conflictHighlight = !inBookshelf && hasShelfDuplicates
    val shelfLabel = when {
        showShelfRemoveHint -> stringResource(R.string.click_to_remove)
        showLongPressGroupHint -> stringResource(R.string.long_press_group)
        inBookshelf -> stringResource(R.string.already_in_bookshelf)
        conflictHighlight -> stringResource(R.string.bookshelf_conflict_hint)
        else -> stringResource(R.string.add_to_bookshelf)
    }
    val shelfDescription = when {
        conflictHighlight -> stringResource(R.string.bookshelf_conflict_hint_desc)
        else -> shelfLabel
    }

    val shelfIcon = when {
        conflictHighlight -> Icons.Default.Shuffle
        inBookshelf -> Icons.Outlined.Book
        else -> Icons.Default.BookmarkAdd
    }
    val changeOriginLabel = stringResource(R.string.change_origin)
    val readingLabel = stringResource(R.string.reading)
    val seriesLabel = stringResource(R.string.book_info_series_books)
    val shelfClick = {
        if (!inBookshelf) {
            awaitingShelfAddition = true
        } else {
            awaitingShelfAddition = false
            showShelfRemoveHint = false
            showLongPressGroupHint = false
        }
        onShelfClick()
    }
    // Mochi：左图标（加书架）+ 中主按钮（开始阅读，跟取色）+ 右图标（换源）
    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        // 封面取色可能很深（深青、墨绿），按钮文字/图标必须跟着反色，否则黑字压在深底上看不清。
        val readContainer = LegadoTheme.colorScheme.primary
        val readContent = if (readContainer.luminance() < 0.45f) Color.White else Color.Black
        val readButtonColors = MochiButtonDefaults
            .colors(MochiButtonStyle.ProminentGlass)
            .copy(container = readContainer, content = readContent)
        // 三颗按钮放进 MochiButtonGroup：按下时和邻近按钮用融球颈相连；
        // 玻璃样式交给组统一绘制，Android 13+ 才会出液态玻璃。
        // 这里不能在子按钮上挂 sharedBounds：融球组按三颗按钮的并集绘制外壳，
        // 共享元素转场期间的缩放坐标会让并集被算成整条巨大胶囊（从笔记跳章返回时可见）。
        MochiButtonGroup(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 20.dp, vertical = 4.dp),
            spacing = 10.dp,
        ) {
            MochiIconButton(
                onClick = shelfClick,
                style = MochiButtonStyle.ProminentGlass,
                colors = readButtonColors,
                size = 52.dp,
                modifier = Modifier.semantics { contentDescription = shelfDescription },
            ) {
                AppIcon(shelfIcon, null, Modifier.size(22.dp), tint = readContent)
            }
            MochiButton(
                onClick = onReadClick,
                enabled = readEnabled,
                style = MochiButtonStyle.ProminentGlass,
                colors = readButtonColors,
                minHeight = 52.dp,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = readingLabel },
            ) {
                AppIcon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = readContent,
                )
                AppText(
                    text = stringResource(R.string.reading),
                    style = LegadoTheme.typography.labelLargeEmphasized,
                    color = readContent,
                )
            }
            if (showSeriesButton) {
                MochiIconButton(
                    onClick = onSeriesClick,
                    style = MochiButtonStyle.ProminentGlass,
                    colors = readButtonColors,
                    size = 52.dp,
                    modifier = Modifier.semantics {
                        contentDescription = seriesLabel
                    },
                ) {
                    MochiIonicon(
                        name = "ellipsis-horizontal",
                        contentDescription = null,
                        style = MochiIconStyle.Filled,
                        tint = readContent,
                        size = 22.dp,
                    )
                }
            }
            MochiIconButton(
                onClick = onSourceClick,
                style = MochiButtonStyle.ProminentGlass,
                colors = readButtonColors,
                size = 52.dp,
                modifier = Modifier.semantics {
                    contentDescription = changeOriginLabel
                },
            ) {
                AppIcon(Icons.Default.Code, null, Modifier.size(22.dp), tint = readContent)
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LegadoTheme.colorScheme.surface)
            // 只留加入书架 + 换源两颗按钮，成组居中：左右各留 32dp，按钮本身按权重平分剩余宽度。
            .padding(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BookInfoActionCard(
            modifier = Modifier.weight(1f),
            icon = shelfIcon,
            label = shelfLabel,
            contentDescription = shelfDescription,
            containerColor = if (conflictHighlight) {
                LegadoTheme.colorScheme.secondaryContainer
            } else {
                LegadoTheme.colorScheme.surfaceContainerLow
            },
            contentColor = if (conflictHighlight) {
                LegadoTheme.colorScheme.onSecondaryContainer
            } else {
                LegadoTheme.colorScheme.onSurface
            },
            onLongClick = onGroupClick,
            onClick = shelfClick,
        )
        BookInfoActionCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Code,
            label = stringResource(R.string.change_origin),
            onClick = onSourceClick
        )
    }
}

@Composable
private fun BookInfoActionCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    contentDescription: String = label,
    containerColor: Color = LegadoTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = LegadoTheme.colorScheme.onSurface,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            role = Role.Button
            // 描述与可见文案一致时交给文本节点朗读，避免同一名称念两遍；
            // 仅冲突提示等补充信息才覆盖。
            if (contentDescription != label) this.contentDescription = contentDescription
        },
        onLongClick = onLongClick,
        onClick = onClick,
        containerColor = containerColor,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIcon(icon, null)
            AnimatedTextLine(
                text = label,
                style = LegadoTheme.typography.bodySmall,
                maxLines = 2,
            )
        }
    }
}

private data class TocRow(val chapter: BookChapter, val nested: Boolean)

/** 折叠分卷后的可见行：分卷行始终显示，其下的章节随折叠态过滤；nested 表示该章属于某个分卷。 */
private fun visibleTocRows(
    chapters: List<BookChapter>,
    collapsedVolumes: Set<Int>,
): List<TocRow> {
    val out = ArrayList<TocRow>(chapters.size)
    var currentCollapsed = false
    var inVolume = false
    chapters.forEach { chapter ->
        if (chapter.isVolume) {
            currentCollapsed = chapter.index in collapsedVolumes
            inVolume = true
            out.add(TocRow(chapter, nested = false))
        } else if (!currentCollapsed) {
            out.add(TocRow(chapter, nested = inVolume))
        }
    }
    return out
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookInfoTocSection(
    chapters: List<BookChapter>,
    currentIndex: Int,
    isLoading: Boolean,
    cachedIndices: Set<Int>,
    downloadingIndices: Set<Int>,
    failedIndices: Set<Int>,
    wordCounts: Map<Int, String>,
    listState: LazyListState,
    collapsedVolumes: Set<Int>,
    onCollapsedVolumesChange: (Set<Int>) -> Unit,
    selectedIndices: Set<Int>,
    onSelectedIndicesChange: (Set<Int>) -> Unit,
    onChapterClick: (Int) -> Unit,
    onDownloadChapter: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** 横屏目录作为独立栏时占满剩余高度，不再按窗口估算固定高度。 */
    fillAvailableHeight: Boolean = false,
) {
    if (chapters.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(if (fillAvailableHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            EmptyMessage(
                message = stringResource(
                    if (isLoading) R.string.loading else R.string.chapter_list_empty
                )
            )
        }
        return
    }
    val expandText = stringResource(R.string.expand_volume)
    val collapseText = stringResource(R.string.coll_volume)
    val visibleItems = remember(chapters, collapsedVolumes) {
        visibleTocRows(chapters, collapsedVolumes)
    }
    // 目录不再固定 600dp：按窗口高度减去吸顶选择器/分割线的占用，至少铺满当前可视区，
    // 否则列表在 600dp 处被裁断，下面露出一大块页面底色。
    // 横屏时右栏还要同时容纳顶栏与吸顶 tabs，固定 420dp 会超出可视高度、把目录行全部挤出，
    // 因此按方向分别估算可用高度。
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val tocViewportHeight = with(LocalDensity.current) {
        val chromeHeight = if (landscape) 210.dp else 140.dp
        val minHeight = if (landscape) 150.dp else 420.dp
        (LocalWindowInfo.current.containerSize.height.toDp() - chromeHeight).coerceAtLeast(minHeight)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (fillAvailableHeight) Modifier.fillMaxHeight() else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillAvailableHeight) Modifier.fillMaxHeight() else Modifier)
                .background(LegadoTheme.colorScheme.surface)
                .padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
        ) {
            AppText(
                text = stringResource(R.string.read_chapter_total, chapters.size),
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (fillAvailableHeight) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.height(tocViewportHeight)
                        }
                    ),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(
                    items = visibleItems,
                    key = { _, row -> row.chapter.index },
                    contentType = { _, row -> if (row.chapter.isVolume) "volume" else "chapter" },
                ) { _, row ->
                    val chapter = row.chapter
                    if (chapter.isVolume) {
                        val collapsed = chapter.index in collapsedVolumes
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(LegadoTheme.colorScheme.surfaceContainer)
                                .clickable(role = Role.Button) {
                                    // 点一次切换一次：已展开 -> 收纳（加入集合）；
                                    // 已收纳 -> 展开（移出集合）。此前两个分支写反，点击永远无效。
                                    onCollapsedVolumesChange(
                                        if (collapsed) {
                                            collapsedVolumes - chapter.index
                                        } else {
                                            collapsedVolumes + chapter.index
                                        }
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(
                                imageVector = if (collapsed) {
                                    Icons.Default.ExpandMore
                                } else {
                                    Icons.Default.ExpandLess
                                },
                                contentDescription = null,
                                tint = LegadoTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AppText(
                                text = chapter.title,
                                style = LegadoTheme.typography.labelLargeEmphasized,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics {
                                        contentDescription =
                                            "${if (collapsed) expandText else collapseText}：${chapter.title}"
                                    },
                            )
                        }
                    } else {
                        // 分卷下的章节整体右缩进，靠位置差异区分「卷」与「章」。
                        val isCurrent = chapter.index == currentIndex
                        val isSelected = chapter.index in selectedIndices
                        val selectionMode = selectedIndices.isNotEmpty()
                        val toggleSelection = {
                            onSelectedIndicesChange(
                                if (isSelected) {
                                    selectedIndices - chapter.index
                                } else {
                                    selectedIndices + chapter.index
                                }
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = if (row.nested) 12.dp else 0.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) {
                                        LegadoTheme.colorScheme.primaryContainer
                                    } else {
                                        // 与页面底色拉开一层容器层级，避免目录卡片在深色/浅色下
                                        // 都贴在背景上、看不出分组层次。
                                        LegadoTheme.colorScheme.surfaceContainer
                                    }
                                )
                                .combinedClickable(
                                    role = Role.Button,
                                    onLongClick = toggleSelection,
                                    onClick = {
                                        if (selectionMode) {
                                            toggleSelection()
                                        } else {
                                            onChapterClick(chapter.index)
                                        }
                                    },
                                )
                                .padding(horizontal = 15.435.dp, vertical = 15.435.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selectionMode) {
                                Box(
                                    modifier = Modifier.size(18.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        AppIcon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = LegadoTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            if (chapter.isVip && !chapter.isPay) {
                                AppIcon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = stringResource(R.string.a11y_vip_locked),
                                    tint = LegadoTheme.colorScheme.error,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .padding(end = 4.dp),
                                )
                            }
                            AppText(
                                text = chapter.title,
                                style = if (isCurrent || isSelected) {
                                    LegadoTheme.typography.bodyMediumEmphasized
                                } else {
                                    LegadoTheme.typography.bodyMedium
                                },
                                color = when {
                                    isSelected -> LegadoTheme.colorScheme.onPrimaryContainer
                                    isCurrent -> LegadoTheme.colorScheme.primary
                                    else -> LegadoTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            BookInfoTocChapterStatus(
                                chapter = chapter,
                                cached = chapter.index in cachedIndices,
                                downloading = chapter.index in downloadingIndices,
                                failed = chapter.index in failedIndices,
                                selected = isCurrent,
                                wordCountOverride = wordCounts[chapter.index],
                                onDownloadClick = { onDownloadChapter(chapter.index) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 内嵌目录行右侧的状态：缓存过显示字数标签，未缓存显示下载按钮，
 * 与阅读页目录 sheet（[ReaderSheetChapterStatus]）保持同一套语义。
 */
@Composable
private fun BookInfoTocChapterStatus(
    chapter: BookChapter,
    cached: Boolean,
    downloading: Boolean,
    failed: Boolean,
    selected: Boolean,
    wordCountOverride: String?,
    onDownloadClick: () -> Unit,
) {
    val wordCount = wordCountOverride ?: chapter.wordCount
    when {
        cached && !wordCount.isNullOrBlank() -> NormalCard(
            cornerRadius = 8.dp,
            containerColor = if (selected) {
                LegadoTheme.colorScheme.primaryContainer
            } else {
                LegadoTheme.colorScheme.surfaceContainer
            },
        ) {
            AppText(
                text = wordCount.orEmpty(),
                style = LegadoTheme.typography.labelSmallEmphasized.copy(fontSize = 8.sp),
                color = if (selected) {
                    LegadoTheme.colorScheme.onPrimaryContainer
                } else {
                    LegadoTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        downloading -> AppContainedLoadingIndicator(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(16.dp),
        )

        failed -> BookInfoTocStatusIconButton(
            imageVector = Icons.Default.Refresh,
            contentDescription = stringResource(R.string.a11y_retry_chapter, chapter.title),
            onClick = onDownloadClick,
        )

        !cached -> BookInfoTocStatusIconButton(
            imageVector = Icons.Outlined.DownloadForOffline,
            contentDescription = stringResource(R.string.download_chapter, chapter.title),
            onClick = onDownloadClick,
        )
    }
}

@Composable
private fun BookInfoTocStatusIconButton(
    imageVector: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 32.dp, height = 16.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = LegadoTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun BookInfoSummary(
    book: BookInfoBookUi,
    tocLoadFailed: Boolean,
    onRemarkClick: () -> Unit,
    bookSource: BookSource?,
    onJumpToAnotherApp: (Uri) -> Unit,
    onIntroButtonClick: (name: String, click: String) -> Unit,
    onIntroImageClick: (click: String) -> Unit,
    onIntroImageLongClick: (source: String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LegadoTheme.colorScheme.surface)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 分割线已上移到分段选择器下方，这里直接开始简介内容。
        AnimatedTextLine(
            text = stringResource(R.string.toc_s, book.durChapterTitle ?: stringResource(R.string.loading)),
            style = LegadoTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        AnimatedTextLine(
            text = stringResource(R.string.lasted_show, book.latestChapterTitle ?: ""),
            style = LegadoTheme.typography.bodyMedium,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedTextLine(
                text = stringResource(R.string.read_chapter_total, book.totalChapterNum),
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            AppText(
                text = "|",
                color = LegadoTheme.colorScheme.secondary
            )
            AnimatedTextLine(
                text = when {
                    book.durChapterIndex == 0 && book.durChapterPos == 0 -> stringResource(R.string.is_unread)
                    book.durChapterIndex + 1 == book.totalChapterNum && book.totalChapterNum > 0 -> "已读完"
                    else -> stringResource(R.string.read_chapter_index, book.durChapterIndex + 1)
                },
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.secondary,
            )
            if (tocLoadFailed) {
                AppText(
                    text = " · ",
                    color = LegadoTheme.colorScheme.secondary
                )
                AnimatedTextLine(
                    text = stringResource(R.string.error_load_toc),
                    style = LegadoTheme.typography.labelMedium,
                    color = LegadoTheme.colorScheme.error
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        book.remark?.takeIf { it.isNotBlank() }?.let { remark ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onRemarkClick,
                containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AnimatedTextLine(
                        text = remark,
                        style = LegadoTheme.typography.labelMediumEmphasized
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        BookInfoIntro(
            intro = book.intro,
            baseUrl = book.bookUrl
                .takeIf { it.startsWith("http", true) }
                ?.substringBefore(","),
            bookSource = bookSource,
            onJumpToAnotherApp = onJumpToAnotherApp,
            onButtonClick = onIntroButtonClick,
            onImageClick = onIntroImageClick,
            onImageLongClick = onIntroImageLongClick,
        )
    }
}

/**
 * 上游书籍详情页的简介渲染：
 * - `<useweb>...<` 用 WebView 渲染（注入缓存/书源/Java 桥接 JS，处理 legado/yuedu 等 scheme）
 * - `<usehtml>...<` 用 HTML 渲染（含行内图片/链接/样式）
 * - `<md>...<` 用 Markdown 渲染
 * - 其余纯文本
 */
@Composable
private fun BookInfoIntro(
    intro: String?,
    baseUrl: String?,
    bookSource: BookSource?,
    onJumpToAnotherApp: (Uri) -> Unit,
    onButtonClick: (name: String, click: String) -> Unit,
    onImageClick: (click: String) -> Unit,
    onImageLongClick: (source: String) -> Unit,
) {
    val context = LocalContext.current
    val content = remember(intro) { parseBookInfoIntro(intro) }
    if (content == null) {
        AnimatedTextLine(
            text = stringResource(R.string.intro_show_null),
            style = LegadoTheme.typography.bodyMedium,
        )
        return
    }
    when (val c = content) {
        is BookInfoIntroContent.Web -> BookInfoWebIntro(
            html = c.html,
            baseUrl = baseUrl,
            bookSource = bookSource,
            onJumpToAnotherApp = onJumpToAnotherApp,
        )

        is BookInfoIntroContent.Html -> HtmlContent(
            html = c.html,
            interactive = true,
            onButtonClick = onButtonClick,
            onImageClick = onImageClick,
            onImageLongClick = onImageLongClick,
            imageModel = { imageUrl ->
                buildCoverImageRequest(
                    context = context,
                    data = imageUrl,
                    sourceOrigin = bookSource?.bookSourceUrl,
                    loadOnlyWifi = false,
                )
            },
        )

        is BookInfoIntroContent.Markdown -> MarkdownBlock(
            content = c.markdown,
            imageModel = { imageUrl ->
                buildCoverImageRequest(
                    context = context,
                    data = imageUrl,
                    sourceOrigin = bookSource?.bookSourceUrl,
                    loadOnlyWifi = false,
                )
            },
            onImageClick = onImageClick,
            onImageLongClick = onImageLongClick,
        )

        is BookInfoIntroContent.Plain -> {
            val paragraphs = remember(c.text) {
                c.text.split('\n').filter { it.isNotBlank() }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                paragraphs.forEach { paragraph ->
                    AnimatedTextLine(
                        text = paragraph,
                        style = LegadoTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

private sealed interface BookInfoIntroContent {
    data class Web(val html: String) : BookInfoIntroContent
    data class Html(val html: String) : BookInfoIntroContent
    data class Markdown(val markdown: String) : BookInfoIntroContent
    data class Plain(val text: String) : BookInfoIntroContent
}

/**
 * 解析简介前缀，与上游 showBookIntro 一致：
 * 前缀 `<useweb>`/`<usehtml>`/`<md>`（忽略大小写）后直到最后一个 `<` 之间的内容为待渲染文本；
 * 前缀残缺时按纯文本回退。
 */
private fun parseBookInfoIntro(intro: String?): BookInfoIntroContent? {
    if (intro.isNullOrBlank()) return null
    return when {
        intro.startsWith("<useweb>", ignoreCase = true) -> {
            val lastIndex = intro.lastIndexOf("<")
            if (lastIndex < 8) {
                BookInfoIntroContent.Plain(HtmlFormatter.formatDetailIntroText(intro))
            } else {
                BookInfoIntroContent.Web(intro.substring(8, lastIndex))
            }
        }

        intro.startsWith("<usehtml>", ignoreCase = true) -> {
            val lastIndex = intro.lastIndexOf("<")
            if (lastIndex < 9) {
                BookInfoIntroContent.Plain(HtmlFormatter.formatDetailIntroText(intro))
            } else {
                BookInfoIntroContent.Html(intro.substring(9, lastIndex))
            }
        }

        intro.startsWith("<md>", ignoreCase = true) -> {
            val lastIndex = intro.lastIndexOf("<")
            if (lastIndex < 4) {
                BookInfoIntroContent.Plain(HtmlFormatter.formatDetailIntroText(intro))
            } else {
                BookInfoIntroContent.Markdown(intro.substring(4, lastIndex))
            }
        }

        else -> BookInfoIntroContent.Plain(HtmlFormatter.formatDetailIntroText(intro))
    }
}

/**
 * `<useweb>` 简介：用 WebView 渲染，注入与上游一致的 JS 桥接
 * （WebCacheManager 缓存、书源对象、WebJsExtensions），
 * 并处理 legado/yuedu scheme（导入）与其他 scheme（确认后跳转）。
 *
 * WebView 经 [WebViewContainerCompose] 的 FrameLayout 间接挂载：直接作为
 * AndroidView 子 View 时，加载后改高度会触发 Vulkan functor 重绘路径，
 * 在 Android 16 HWUI Vulkan 后端上引发 drawVk SIGTRAP 原生崩溃（issue #2468）。
 */
@Composable
private fun BookInfoWebIntro(
    html: String,
    baseUrl: String?,
    bookSource: BookSource?,
    onJumpToAnotherApp: (Uri) -> Unit,
) {
    val context = LocalContext.current
    // 初始高度先给一屏，否则 WebView 在 0 高度下不会被布局，也就无法测量内容高度
    // 分屏/折叠屏下物理屏高不等于容器高，初始占位高度按窗口容器算
    val pageHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }.coerceAtLeast(320.dp)
    val textColor = LegadoTheme.colorScheme.onSurface
    val textColorHex = remember(textColor) {
        ColorUtils.intToString(textColor.toArgb())
    }
    val wrappedHtml = remember(html, textColorHex) {
        buildBookInfoWebIntroHtml(html, textColorHex)
    }
    val loadKey = remember(baseUrl, wrappedHtml) { "${baseUrl.orEmpty()}\n$wrappedHtml" }
    val contentHeightState = remember(loadKey) { mutableStateOf<Dp?>(null) }
    val loadedKeyState = remember { mutableStateOf<String?>(null) }
    val isCurrentLoad = { loadedKeyState.value == loadKey }
    val jumpToAnotherApp by rememberUpdatedState(onJumpToAnotherApp)
    // 首次测量立即收起整屏占位；后续内容变化（图片加载等）防抖后一次性提交，
    // 减少加载后的 resize 次数
    val pendingCssHeightState = remember(loadKey) { mutableStateOf<Float?>(null) }
    // evaluateJavascript 返回的是 CSS px，与 Compose dp 等值，不能再乘/除 density
    val onCssHeight: (Float) -> Unit = { cssHeight ->
        if (contentHeightState.value == null) {
            contentHeightState.value = cssHeight.dp
        } else {
            pendingCssHeightState.value = cssHeight
        }
    }
    LaunchedEffect(pendingCssHeightState.value) {
        val cssHeight = pendingCssHeightState.value ?: return@LaunchedEffect
        delay(400)
        val next = cssHeight.dp
        val current = contentHeightState.value
        if (current == null || abs(current.value - next.value) > 8f) {
            contentHeightState.value = next
        }
    }
    // 书源变化（关联书籍换源等）时整体重建：JavascriptInterface 绑定了源对象
    key(bookSource?.bookSourceUrl) {
        WebViewContainerCompose(
            modifier = Modifier
                .fillMaxWidth()
                .height(contentHeightState.value ?: pageHeight),
            createWebView = { context ->
                createBookInfoWebIntroWebView(context, bookSource)
            },
            update = { webView ->
                if (loadedKeyState.value != loadKey) {
                    loadedKeyState.value = loadKey
                    // client 与触摸监听持有本次加载的状态闭包，只在换载时重建，
                    // 不随每次重组重复创建
                    webView.webViewClient = buildBookInfoWebIntroClient(
                        context = context,
                        isCurrentLoad = isCurrentLoad,
                        onCssHeight = onCssHeight,
                        onJumpToAnotherApp = { jumpToAnotherApp(it) },
                    )
                    webView.setOnTouchListener { _, event ->
                        if (
                            event.action == MotionEvent.ACTION_UP ||
                            event.action == MotionEvent.ACTION_CANCEL
                        ) {
                            scheduleBookInfoWebIntroHeightMeasure(
                                webView = webView,
                                isCurrentLoad = isCurrentLoad,
                                onCssHeight = onCssHeight,
                                delays = bookInfoWebIntroTouchMeasureDelays,
                            )
                        }
                        false
                    }
                    webView.stopLoading()
                    webView.loadDataWithBaseURL(baseUrl, wrappedHtml, "text/html", "utf-8", baseUrl)
                }
            },
        )
    }
}

/**
 * 详情页 `<useweb>` 简介的 WebView：实例级配置（settings、JS 桥接、ChromeClient），
 * 随 [WebViewContainerCompose] 的 factory 创建。
 */
@SuppressLint("SetJavaScriptEnabled")
private fun createBookInfoWebIntroWebView(context: Context, bookSource: BookSource?): WebView =
    WebView(context).apply {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            blockNetworkImage = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            mediaPlaybackRequiresUserGesture = false
            builtInZoomControls = false
            displayZoomControls = false
            textZoom = 100
        }
        // useweb 简介可能是整页 HTML：禁用 overscroll 与滚动条，滚动交给外层 LazyColumn
        overScrollMode = View.OVER_SCROLL_NEVER
        isVerticalScrollBarEnabled = false
        webChromeClient = buildBookInfoWebChromeClient()
        addJavascriptInterface(WebCacheManager, WebJsExtensions.nameCache)
        bookSource?.let { source ->
            addJavascriptInterface(source as BaseSource, WebJsExtensions.nameSource)
            addJavascriptInterface(
                WebJsExtensions(source, null, this),
                WebJsExtensions.nameJava
            )
        }
    }

/**
 * `<useweb>` 简介的 HTML 外壳：透明背景 + viewport + 主题文字色。
 * 缺少 viewport 时 WebView 会按 980px 视口布局，简介排版会塌缩。
 */
private fun buildBookInfoWebIntroHtml(html: String, textColorHex: String): String = """
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1">
      <style>
        html, body {
          background: transparent !important;
          color: $textColorHex;
          margin: 0;
          padding: 0;
          font-size: 14px;
          line-height: 1.7;
          word-break: break-word;
          -webkit-user-select: text !important;
          user-select: text !important;
        }
        body * {
          -webkit-user-select: text !important;
          user-select: text !important;
        }
        img, video, iframe {
          max-width: 100%;
          height: auto;
        }
      </style>
    </head>
    <body>$html</body>
    </html>
""".trimIndent()

// MissingOnRenderProcessGone：该规则按 Java PSI 查构造调用，看不到 Kotlin 匿名对象里的 override。
@SuppressLint("MissingOnRenderProcessGone")
private fun buildBookInfoWebIntroClient(
    context: Context,
    isCurrentLoad: () -> Boolean,
    onCssHeight: (Float) -> Unit,
    onJumpToAnotherApp: (Uri) -> Unit,
): WebViewClient = object : WebViewClient() {

    private val injectionString = WebJsExtensions.getInjectionString

    override fun shouldOverrideUrlLoading(
        view: WebView?,
        request: WebResourceRequest?,
    ): Boolean {
        val url = request?.url ?: return super.shouldOverrideUrlLoading(view, request)
        return when (url.scheme) {
            "http", "https" -> false
            "legado", "yuedu" -> {
                context.startActivity(
                    Intent(context, OnLineImportActivity::class.java).apply {
                        data = url
                    }
                )
                true
            }

            else -> {
                onJumpToAnotherApp(url)
                true
            }
        }
    }

    // 渲染进程被系统回收时默认会连带杀掉宿主进程
    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean =
        view.handleRenderProcessGone()

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        view?.let { runCatching { it.evaluateJavascript(injectionString, null) } }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        val webView = view ?: return
        runCatching { webView.evaluateJavascript(injectionString, null) }
        scheduleBookInfoWebIntroHeightMeasure(
            webView = webView,
            isCurrentLoad = isCurrentLoad,
            onCssHeight = onCssHeight,
            delays = bookInfoWebIntroPageLoadMeasureDelays,
        )
    }
}

// MissingOnRenderProcessGone：onCreateWindow 里的弹窗 WebViewClient 已实现该回调，
// 但规则按 Java PSI 查构造调用，看不到 Kotlin 匿名对象里的 override。
@SuppressLint("SetJavaScriptEnabled", "MissingOnRenderProcessGone")
private fun buildBookInfoWebChromeClient(): WebChromeClient = object : WebChromeClient() {

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?,
    ): Boolean {
        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
        val host = view ?: return false
        val popup = WebView(host.context).apply {
            settings.javaScriptEnabled = true
            webViewClient = object : WebViewClient() {
                override fun onRenderProcessGone(
                    view: WebView,
                    detail: RenderProcessGoneDetail,
                ): Boolean = view.handleRenderProcessGone()

                override fun shouldOverrideUrlLoading(
                    popupView: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    request?.url?.let { host.loadUrl(it.toString()) }
                    popupView?.post { popupView.destroy() }
                    return true
                }
            }
        }
        transport.webView = popup
        resultMsg.sendToTarget()
        return true
    }
}

private val bookInfoWebIntroPageLoadMeasureDelays = longArrayOf(0L, 120L, 360L, 720L, 1200L)

private val bookInfoWebIntroTouchMeasureDelays = longArrayOf(120L, 360L, 720L)

/**
 * 读取文档真实高度（CSS px）。只统计可见子元素底部，避免 useweb 页面把 body 撑满视口
 * 导致高度被拉到整屏。
 */
private val bookInfoWebIntroHeightJs = """
    (function() {
      var body = document.body;
      var doc = document.documentElement;
      var bottom = 0;
      if (body) {
        Array.prototype.forEach.call(body.children || [], function(el) {
          var style = window.getComputedStyle ? window.getComputedStyle(el) : null;
          if (style && (style.display === 'none' || style.visibility === 'hidden')) return;
          var rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
          if (!rect) return;
          bottom = Math.max(bottom, rect.bottom + window.pageYOffset);
        });
      }
      var documentHeight = Math.max(
        body ? body.scrollHeight || 0 : 0,
        body ? body.offsetHeight || 0 : 0,
        doc ? doc.scrollHeight || 0 : 0,
        doc ? doc.offsetHeight || 0 : 0
      );
      return bottom > 1 ? bottom : documentHeight;
    })();
""".trimIndent()

private fun scheduleBookInfoWebIntroHeightMeasure(
    webView: WebView,
    isCurrentLoad: () -> Boolean,
    onCssHeight: (Float) -> Unit,
    delays: LongArray,
) {
    if (!isCurrentLoad()) return
    delays.forEach { delayMillis ->
        webView.postDelayed({
            if (!isCurrentLoad() || webView.handler == null || !webView.isAttachedToWindow) {
                return@postDelayed
            }
            runCatching {
                webView.evaluateJavascript(bookInfoWebIntroHeightJs) { result ->
                    if (!isCurrentLoad()) return@evaluateJavascript
                    val cssHeight = result?.trim()?.trim('"')?.toFloatOrNull()
                        ?: return@evaluateJavascript
                    if (cssHeight > 1f) {
                        onCssHeight(cssHeight)
                    }
                }
            }
        }, delayMillis)
    }
}
@Composable
private fun BookInfoDialogs(
    state: BookInfoUiState,
    onIntent: (BookInfoIntent) -> Unit,
) {
    val dialog = state.dialog
    var remarkText by remember(dialog) { mutableStateOf((dialog as? BookInfoDialog.EditRemark)?.remark.orEmpty()) }

    AppAlertDialog(
        data = dialog as? BookInfoDialog.EditRemark,
        onDismissRequest = { onIntent(BookInfoIntent.DismissDialog) },
        title = stringResource(R.string.edit_remark),
        confirmText = stringResource(android.R.string.ok),
        onConfirm = { onIntent(BookInfoIntent.UpdateRemark(remarkText)) },
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = { onIntent(BookInfoIntent.DismissDialog) },
        content = {
            AppTextField(
                value = remarkText,
                onValueChange = { remarkText = it },
                label = stringResource(R.string.book_remark),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    )

    val unsupportedWebFile = dialog as? BookInfoDialog.UnsupportedWebFile
    AppAlertDialog(
        data = unsupportedWebFile,
        onDismissRequest = { onIntent(BookInfoIntent.DismissDialog) },
        title = stringResource(R.string.draw),
        text = unsupportedWebFile?.let {
            stringResource(
                R.string.file_not_supported,
                it.webFile.name
            )
        },
        confirmText = stringResource(R.string.open_fun),
        onConfirm = { onIntent(BookInfoIntent.OpenUnsupportedWebFile(it.webFile)) },
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = { onIntent(BookInfoIntent.DismissDialog) },
    )

    AppAlertDialog(
        data = dialog as? BookInfoDialog.PhotoPreview,
        onDismissRequest = { onIntent(BookInfoIntent.DismissDialog) },
        title = stringResource(R.string.img_cover),
        confirmText = "保存到相册",
        onConfirm = { d ->
            onIntent(BookInfoIntent.SaveCover(d.path))
            onIntent(BookInfoIntent.DismissDialog)
        },
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = { onIntent(BookInfoIntent.DismissDialog) },
        content = { d ->
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CoilBookCover(
                    name = state.book?.name,
                    author = state.book?.author,
                    path = d.path,
                    sourceOrigin = state.book?.origin,
                    ignoreUseDefaultCover = true,
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .fillMaxWidth(0.6f)
                )
            }
        }
    )

    AppAlertDialog(
        show = state.isBusy,
        onDismissRequest = {},
        content = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AppCircularProgressIndicator()
            }
        }
    )

    AppLogSheet(show = state.showAppLogSheet, onDismissRequest = { onIntent(BookInfoIntent.DismissAppLogSheet) })
}

@Composable
private fun RelatedBooksBanner(
    title: String,
    books: ImmutableList<SearchBook>,
    onBookClick: (SearchBook, String?) -> Unit,
    onMoreClick: () -> Unit,
    showMore: Boolean = true,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
    ) {
        if (title.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    text = title,
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (showMore) {
                    SmallTonalButton(
                        onClick = onMoreClick,
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.a11y_related_books_more, title),
                    )
                }
            }
        }
        BannerModule(
            books = books.map { io.legado.app.ui.main.homepage.HomepageBookItemUi(book = it) }
                .toImmutableList(),
            onClick = onBookClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun BookInfoCharacters(
    characters: ImmutableList<BookInfoCharacterUi>,
    relations: ImmutableList<BookInfoRelationUi>,
    knowledgeEntries: ImmutableList<BookInfoKnowledgeUi>,
    events: ImmutableList<BookInfoEventUi>,
    onCharacterClick: (String) -> Unit,
    onNetworkClick: () -> Unit,
    onRelationClick: (String) -> Unit,
    onKnowledgeClick: () -> Unit,
    onEventsClick: () -> Unit,
) {
    // 知识页内再分四段：人物 / 关系网 / 知识列表 / 事件列表。
    // 右侧四个圆按钮已移除，入口全部收进分段选择器。
    var knowledgeTab by rememberSaveable { mutableIntStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LegadoTheme.colorScheme.surface)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CardTabRow(
            tabTitles = listOf(
                stringResource(R.string.book_characters),
                stringResource(R.string.character_network),
                stringResource(R.string.book_knowledge),
                stringResource(R.string.plot_events),
            ),
            selectedTabIndex = knowledgeTab,
            onTabSelected = { knowledgeTab = it },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        AnimatedContent(
            targetState = knowledgeTab,
            transitionSpec = {
                val forward = targetState > initialState
                (
                    slideInHorizontally(
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                    ) { width -> if (forward) width else -width } +
                        fadeIn(tween(180))
                    ) togetherWith (
                    slideOutHorizontally(
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                    ) { width -> if (forward) -width / 3 else width / 3 } +
                        fadeOut(tween(160))
                    )
            },
            label = "bookInfoKnowledgeTab",
            modifier = Modifier.fillMaxWidth(),
        ) { tab ->
            when (tab) {
                0 -> BookInfoCharacterList(
                    characters = characters,
                    onCharacterClick = onCharacterClick,
                )

                1 -> BookInfoRelationList(
                    relations = relations,
                    onRelationClick = onRelationClick,
                )

                2 -> BookInfoKnowledgeList(
                    entries = knowledgeEntries,
                    onKnowledgeClick = { onKnowledgeClick() },
                )

                else -> BookInfoEventList(
                    events = events,
                    onEventsClick = { onEventsClick() },
                )
            }
        }
    }
}

@Composable
private fun KnowledgeSectionEmpty() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        EmptyMessage(message = stringResource(R.string.book_info_knowledge_empty))
    }
}

@Composable
internal fun BookInfoCharacterList(
    characters: ImmutableList<BookInfoCharacterUi>,
    onCharacterClick: (String) -> Unit,
    horizontalPadding: Dp = 16.dp,
) {
    if (characters.isEmpty()) {
        KnowledgeSectionEmpty()
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        characters.forEach { character ->
            CharacterListRow(
                character = character,
                onClick = { onCharacterClick(character.id) },
            )
        }
    }
}

@Composable
private fun CharacterListRow(
    character: BookInfoCharacterUi,
    onClick: () -> Unit,
) {
    val avatarLoadFailed = remember(character.avatarUri) { mutableStateOf(false) }
    val roleDisplayName = characterRoleDisplayName(character.role)
    val tags = remember(character.tags) {
        character.tags.split('|', ',', '，')
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(LegadoTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                if (!character.avatarUri.isNullOrBlank() && !avatarLoadFailed.value) {
                    AsyncImage(
                        model = character.avatarUri,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        onError = { avatarLoadFailed.value = true },
                    )
                } else {
                    AppText(
                        text = character.name.trim().firstOrNull()?.uppercaseChar()?.toString()
                            .orEmpty().ifBlank { "?" },
                        style = LegadoTheme.typography.titleMediumEmphasized,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnimatedTextLine(
                        text = character.name,
                        style = LegadoTheme.typography.titleSmall,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (roleDisplayName.isNotBlank()) {
                        AppText(
                            text = roleDisplayName,
                            style = LegadoTheme.typography.labelSmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(LegadoTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        tags.forEach { tag ->
                            AppText(
                                text = tag,
                                style = LegadoTheme.typography.labelSmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LegadoTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                if (character.summary.isNotBlank()) {
                    AppText(
                        text = character.summary,
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun characterRoleDisplayName(role: String): String = when (role) {
    io.legado.app.data.entities.BookCharacterProfile.ROLE_MALE_LEAD -> stringResource(R.string.role_male_lead)
    io.legado.app.data.entities.BookCharacterProfile.ROLE_FEMALE_LEAD -> stringResource(R.string.role_female_lead)
    io.legado.app.data.entities.BookCharacterProfile.ROLE_MALE_SUPPORTING -> stringResource(R.string.role_male_supporting)
    io.legado.app.data.entities.BookCharacterProfile.ROLE_FEMALE_SUPPORTING -> stringResource(R.string.role_female_supporting)
    else -> ""
}

@Composable
internal fun BookInfoRelationList(
    relations: ImmutableList<BookInfoRelationUi>,
    onRelationClick: (String) -> Unit,
    horizontalPadding: Dp = 16.dp,
) {
    if (relations.isEmpty()) {
        KnowledgeSectionEmpty()
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        relations.forEach { relation ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onRelationClick(relation.id) },
                containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppText(
                                text = relation.fromName,
                                style = LegadoTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            AppIcon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                            AppText(
                                text = relation.toName,
                                style = LegadoTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        if (relation.relationType.isNotBlank()) {
                            AppText(
                                text = relation.relationType,
                                style = LegadoTheme.typography.labelSmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LegadoTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (relation.summary.isNotBlank()) {
                        AppText(
                            text = relation.summary,
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BookInfoKnowledgeList(
    entries: ImmutableList<BookInfoKnowledgeUi>,
    onKnowledgeClick: (String) -> Unit,
    horizontalPadding: Dp = 16.dp,
) {
    if (entries.isEmpty()) {
        KnowledgeSectionEmpty()
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        entries.forEach { entry ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onKnowledgeClick(entry.id) },
                containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppText(
                        text = entry.title,
                        style = LegadoTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AppText(
                        text = entry.summary.ifBlank { stringResource(R.string.knowledge_content) },
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BookInfoEventList(
    events: ImmutableList<BookInfoEventUi>,
    onEventsClick: (String) -> Unit,
    horizontalPadding: Dp = 16.dp,
) {
    if (events.isEmpty()) {
        KnowledgeSectionEmpty()
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        events.forEach { event ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onEventsClick(event.id) },
                containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val meta = listOf(event.chapterTitle, event.eventTimeText, event.characterName)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (meta.isNotBlank()) {
                        AppText(
                            text = meta,
                            style = LegadoTheme.typography.labelSmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AppText(
                        text = event.content,
                        style = LegadoTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterEntryCard(
    character: BookInfoCharacterUi,
    onClick: () -> Unit,
) {
    val avatarLoadFailed = remember(character.avatarUri) { mutableStateOf(false) }
    val roleDisplayName = when (character.role) {
        io.legado.app.data.entities.BookCharacterProfile.ROLE_MALE_LEAD -> stringResource(R.string.role_male_lead)
        io.legado.app.data.entities.BookCharacterProfile.ROLE_FEMALE_LEAD -> stringResource(R.string.role_female_lead)
        io.legado.app.data.entities.BookCharacterProfile.ROLE_MALE_SUPPORTING -> stringResource(R.string.role_male_supporting)
        io.legado.app.data.entities.BookCharacterProfile.ROLE_FEMALE_SUPPORTING -> stringResource(R.string.role_female_supporting)
        else -> ""
    }

    GlassCard(
        modifier = Modifier.width(160.dp),
        onClick = onClick,
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(LegadoTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!character.avatarUri.isNullOrBlank() && !avatarLoadFailed.value) {
                        AsyncImage(
                            model = character.avatarUri,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                            onError = { avatarLoadFailed.value = true },
                        )
                    } else {
                        AppText(
                            text = character.name.trim().firstOrNull()?.uppercaseChar()?.toString()
                                .orEmpty().ifBlank { "?" },
                            style = LegadoTheme.typography.titleSmallEmphasized,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    AnimatedTextLine(
                        text = character.name,
                        style = LegadoTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                    if (roleDisplayName.isNotBlank()) {
                        AnimatedTextLine(
                            text = roleDisplayName,
                            style = LegadoTheme.typography.labelSmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (character.tags.isNotBlank()) {
                AnimatedTextLine(
                    text = character.tags,
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BookInfoKnowledge(
    entries: ImmutableList<BookInfoKnowledgeUi>,
    onViewAllClick: () -> Unit,
) {
    if (entries.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LegadoTheme.colorScheme.surface)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(
                text = stringResource(R.string.book_knowledge),
                style = LegadoTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            SmallTonalButton(
                onClick = onViewAllClick,
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.view_all),
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = entries,
                key = { it.id },
            ) { entry ->
                KnowledgeInfoCard(
                    title = entry.title,
                    summary = entry.summary,
                )
            }
        }
    }
}

@Composable
private fun KnowledgeInfoCard(
    title: String,
    summary: String,
) {
    GlassCard(
        modifier = Modifier.width(140.dp),
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AnimatedTextLine(
                text = title,
                style = LegadoTheme.typography.titleSmall,
                maxLines = 1,
            )
            AnimatedTextLine(
                text = summary.ifBlank { stringResource(R.string.knowledge_content) },
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun BookInfoEvents(
    events: ImmutableList<BookInfoEventUi>,
    onViewAllClick: () -> Unit,
) {
    if (events.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LegadoTheme.colorScheme.surface)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(
                text = stringResource(R.string.plot_events),
                style = LegadoTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            SmallTonalButton(
                onClick = onViewAllClick,
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.view_all),
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = events,
                key = { it.id },
            ) { event ->
                BookEventRecordCard(
                    chapterTitle = event.chapterTitle,
                    characterName = event.characterName,
                    eventTimeText = event.eventTimeText,
                    content = event.content,
                    modifier = Modifier.width(200.dp),
                )
            }
        }
    }
}

/**
 * kind 标签支持「显示名|链接」编码，链接必须是 http(s) 绝对地址或根相对路径；
 * 后半段不像链接时整段按普通文本展示，避免存量 kind 里合法的 `|` 被误拆或误跳转。
 */
internal fun parseKindTagLabel(label: String): Pair<String, String?> {
    val separator = label.indexOf('|')
    if (separator <= 0 || separator == label.lastIndex) return label to null
    val text = label.substring(0, separator)
    val url = label.substring(separator + 1).trim()
    val isLink = url.startsWith("http://", ignoreCase = true) ||
        url.startsWith("https://", ignoreCase = true) ||
        url.startsWith("/")
    return if (isLink) text to url else label to null
}
