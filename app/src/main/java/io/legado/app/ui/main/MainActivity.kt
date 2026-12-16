package io.legado.app.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.text.format.DateUtils
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import android.os.SystemClock
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.res.stringResource
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import io.legado.app.BuildConfig
import io.legado.app.R
import io.legado.app.base.BaseComposeActivity
import io.legado.app.constant.AppConst.appInfo
import io.legado.app.constant.EventBus
import io.legado.app.core.ui.player.playerUnderlaySemantics
import io.legado.app.data.repository.BookRepository
import io.legado.app.data.repository.ReadAloudSettingsRepository
import io.legado.app.domain.gateway.BackupSettingsGateway
import io.legado.app.domain.gateway.MangaSettingsGateway
import io.legado.app.domain.gateway.OtherSettingsGateway
import io.legado.app.domain.gateway.PlaybackCapsuleGateway
import io.legado.app.domain.model.PlaybackCapsuleSource
import io.legado.app.domain.model.settings.NavigationAnimationStyle
import io.legado.app.domain.model.PlaybackCapsuleState
import io.legado.app.help.LocalNetworkAccess
import io.legado.app.help.book.BookHelp
import io.legado.app.help.config.LocalConfig
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.help.http.LocalNetworkBlockedNotifier
import io.legado.app.help.storage.Backup
import io.legado.app.help.update.AppUpdateGitHub
import io.legado.app.lib.dialogs.alert
import io.legado.app.model.AudioPlay
import io.legado.app.model.VideoPlay
import io.legado.app.service.WebService
import io.legado.app.ui.widget.components.modalBottomSheet.MarkdownSheet
import io.legado.app.ui.about.UpdateDialog
import io.legado.app.ui.book.audio.AudioPlayViewModel
import io.legado.app.ui.book.video.enterVideoPip
import io.legado.app.ui.book.read.ReadAloudControlsRequestBus
import io.legado.app.ui.book.read.ReadBookInputHandler
import io.legado.app.ui.book.read.ReadBookRouteHost
import io.legado.app.ui.book.read.page.entities.PageDirection
import io.legado.app.ui.book.readaloud.ReadAloudPlayerMorphHost
import io.legado.app.ui.book.readaloud.ReadAloudPlayerOverlayBus
import io.legado.app.ui.book.readaloud.ReadAloudShellHost
import io.legado.app.ui.book.readaloud.morph.CapsuleAnchorKind
import io.legado.app.ui.book.readaloud.morph.LocalReadAloudMorph
import io.legado.app.ui.book.readaloud.morph.rememberReadAloudMorphState
import io.legado.app.ui.book.readaloud.player.ReadAloudPlayerViewModel
import io.legado.app.ui.main.bookshelf.BookshelfCoverPreloader
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.MochiToastBridge
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.widget.BookWidgets
import io.legado.app.ui.welcome.WelcomeActivity
import io.legado.app.ui.widget.components.navigation.shouldUseRail
import io.legado.app.ui.widget.components.privacy.PrivateAppStartGate
import io.legado.app.utils.LogUtils
import io.legado.app.utils.eventBus.FlowEventBus
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.startActivity
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.toggleSystemBar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * 主界面
 */
open class MainActivity : BaseComposeActivity(), AudioPlay.CallBack {

    private data class RouteEvent(
        val route: NavKey,
        val resetToHome: Boolean,
    )

    /** 当前激活的有声书播放器 ViewModel（由有声书路由在生命周期内设置/清理） */
    internal var activeAudioPlayViewModel: AudioPlayViewModel? = null

    /** 全局 Compose 文本弹层状态，供遗留命令式路径展示 Markdown/文本内容 */
    private val textSheetFlow = MutableStateFlow<TextSheetData?>(null)

    fun showTextSheet(title: String, content: String, onDismiss: (() -> Unit)? = null) {
        textSheetFlow.value = TextSheetData(title, content, onDismiss)
    }

    companion object {
        private const val KEY_RESTORE_READ_ROUTE = "restoreReadRoute"
        private const val KEY_RESTORE_READ_BOOK_URL = "restoreReadBookUrl"
        private const val KEY_RESTORE_READ_ALOUD = "restoreReadAloud"
        private const val KEY_RESTORE_READ_IN_BOOKSHELF = "restoreReadInBookshelf"
        private const val KEY_RESTORE_READ_CHAPTER_CHANGED = "restoreReadChapterChanged"

        /** 播放页收起后等待的时长：期间若重新展开（听书 ⇄ 朗读切换）就不还原本地系统栏状态。 */
        private const val SYSTEM_BARS_RESTORE_DELAY_MILLIS = 200L

        /**
         * 更新检查弹窗在开屏揭开之后才出现。揭开动画本身约 1.1s，
         * 提前弹出会让动画期间多一次全屏重绘 + 网络回包。
         */
        private const val STARTUP_DIALOG_DELAY_MS = 1_400L

        /**
         * 启动时的“自动更新书籍目录”延后到首屏稳定之后再跑。
         * 每本书都要执行书源规则（Rhino）并抓网络，书多时会在冷启动里打满 CPU、引发连续 GC。
         */
        private const val STARTUP_TOC_REFRESH_DELAY_MS = 12_000L

        private val startupUpdateCheckGate = ProcessStartupUpdateCheckGate()

        @Volatile
        var hasActiveReadBookRoute: Boolean = false

        @Volatile
        var hasActiveAudioPlayRoute: Boolean = false

        @Volatile
        var hasActiveSourceLoginRoute: Boolean = false

        /** 画中画状态；可被 Compose 观测，视频播放页据此只保留画面。 */
        var isInPip by mutableStateOf(false)
            private set

        /** 栈顶是否为视频播放页：onUserLeaveHint 自动进画中画的前置条件。 */
        @Volatile
        var isVideoRouteOnTop: Boolean = false

        fun createLauncherIntent(context: Context): Intent =
            MainIntent.createLauncherIntent(context)

        fun createHomeIntent(context: Context): Intent = MainIntent.createHomeIntent(context)
        fun createSourceLoginIntent(
            context: Context,
            type: io.legado.app.ui.login.SourceLoginType,
            sourceKey: String? = null,
            bookUrl: String? = null,
        ): Intent = MainIntent.createSourceLoginIntent(context, type, sourceKey, bookUrl)

        fun createWebViewIntent(
            context: Context,
            title: String? = null,
            url: String,
            sourceOrigin: String? = null,
            sourceName: String? = null,
            sourceType: Int? = null,
            sourceVerificationEnable: Boolean = false,
            refetchAfterSuccess: Boolean = true,
            html: String? = null,
        ): Intent = MainIntent.createWebViewIntent(
            context, title, url, sourceOrigin, sourceName, sourceType,
            sourceVerificationEnable, refetchAfterSuccess, html,
        )

        fun createBookSourceManageIntent(context: Context, importSource: String? = null) =
            MainIntent.createBookSourceManageIntent(context, importSource)

        fun createBookSourceEditIntent(context: Context, sourceUrl: String? = null) =
            MainIntent.createBookSourceEditIntent(context, sourceUrl)

        fun createRssSourceManageIntent(context: Context) =
            MainIntent.createRssSourceManageIntent(context)

        fun createRssSourceEditIntent(context: Context, sourceUrl: String? = null) =
            MainIntent.createRssSourceEditIntent(context, sourceUrl)

        fun createBubbleManageIntent(context: Context) =
            MainIntent.createBubbleManageIntent(context)

        fun createBookSourceDebugIntent(context: Context, sourceUrl: String?) =
            MainIntent.createBookSourceDebugIntent(context, sourceUrl)

        fun createRssSourceDebugIntent(context: Context, sourceUrl: String?) =
            MainIntent.createRssSourceDebugIntent(context, sourceUrl)
        fun createIntent(context: Context, configTag: String? = null): Intent =
            MainIntent.createIntent(context, configTag)

        fun createRssSortIntent(
            context: Context,
            sourceUrl: String,
            sortUrl: String? = null,
            key: String? = null
        ): Intent = MainIntent.createRssSortIntent(context, sourceUrl, sortUrl, key)

        fun createRssReadIntent(
            context: Context,
            title: String? = null,
            origin: String,
            link: String? = null,
            openUrl: String? = null
        ): Intent = MainIntent.createRssReadIntent(context, title, origin, link, openUrl)

        fun createBookshelfManageScreenIntent(context: Context, groupId: Long = -1L): Intent =
            MainIntent.createBookshelfManageScreenIntent(context, groupId)

        fun createCacheIntent(context: Context, groupId: Long = -1L): Intent =
            MainIntent.createCacheIntent(context, groupId)

        fun createBookCacheManageIntent(context: Context): Intent =
            MainIntent.createBookCacheManageIntent(context)

        fun createReadBookIntent(
            context: Context,
            bookUrl: String? = null,
            readAloud: Boolean = false,
            inBookshelf: Boolean = true,
            chapterChanged: Boolean = false,
        ): Intent = MainIntent.createReadBookIntent(
            context = context,
            bookUrl = bookUrl,
            readAloud = readAloud,
            inBookshelf = inBookshelf,
            chapterChanged = chapterChanged,
        )

        fun createReadBookMediaControlIntent(context: Context): Intent =
            MainIntent.createReadBookMediaControlIntent(context)

        fun createReadMangaIntent(
            context: Context,
            bookUrl: String? = null,
            inBookshelf: Boolean = true,
            chapterChanged: Boolean = false,
        ): Intent = MainIntent.createReadMangaIntent(
            context = context,
            bookUrl = bookUrl,
            inBookshelf = inBookshelf,
            chapterChanged = chapterChanged,
        )

        fun createAudioPlayIntent(
            context: Context,
            bookUrl: String? = null,
            inBookshelf: Boolean = true,
        ): Intent = MainIntent.createAudioPlayIntent(
            context = context,
            bookUrl = bookUrl,
            inBookshelf = inBookshelf,
        )

        fun createVideoPlayIntent(
            context: Context,
            bookUrl: String? = null,
            inBookshelf: Boolean = true,
        ): Intent = MainIntent.createVideoPlayIntent(
            context = context,
            bookUrl = bookUrl,
            inBookshelf = inBookshelf,
        )

        fun createSearchIntent(
            context: Context,
            key: String? = null,
            scopeRaw: String? = null
        ): Intent = MainIntent.createSearchIntent(context, key, scopeRaw)

        fun createBookInfoIntent(
            context: Context,
            name: String? = null,
            author: String? = null,
            bookUrl: String,
            origin: String? = null,
            coverPath: String? = null
        ): Intent =
            MainIntent.createBookInfoIntent(context, name, author, bookUrl, origin, coverPath)

        fun createBookCharacterDetailIntent(
            context: Context,
            bookUrl: String,
            characterId: String? = null,
        ): Intent = MainIntent.createBookCharacterDetailIntent(context, bookUrl, characterId)

        fun createBookCharacterNetworkIntent(
            context: Context,
            bookUrl: String,
        ): Intent = MainIntent.createBookCharacterNetworkIntent(context, bookUrl)

        fun createBookKnowledgeListIntent(
            context: Context,
            bookUrl: String,
        ): Intent = MainIntent.createBookKnowledgeListIntent(context, bookUrl)

        fun createBookCharacterListIntent(
            context: Context,
            bookUrl: String,
        ): Intent = MainIntent.createBookCharacterListIntent(context, bookUrl)

        fun createBookKnowledgeDetailIntent(
            context: Context,
            bookUrl: String,
            entryId: String? = null,
        ): Intent = MainIntent.createBookKnowledgeDetailIntent(context, bookUrl, entryId)

        fun createBookEventListIntent(
            context: Context,
            bookUrl: String,
        ): Intent = MainIntent.createBookEventListIntent(context, bookUrl)

        fun createBookEventDetailIntent(
            context: Context,
            bookUrl: String,
            eventId: String? = null,
        ): Intent = MainIntent.createBookEventDetailIntent(context, bookUrl, eventId)

        fun createExploreShowIntent(
            context: Context,
            exploreName: String? = null,
            sourceUrl: String,
            exploreUrl: String? = null,
        ): Intent = MainIntent.createExploreShowIntent(context, exploreName, sourceUrl, exploreUrl)
    }

    private val viewModel by viewModel<MainViewModel>()
    private val bookshelfCoverPreloader by inject<BookshelfCoverPreloader>()
    private val homeCoverPreloader by inject<io.legado.app.ui.main.home.HomeCoverPreloader>()
    private val otherSettingsGateway by inject<OtherSettingsGateway>()
    private val mangaSettingsGateway by inject<MangaSettingsGateway>()
    private val backupSettingsGateway by inject<BackupSettingsGateway>()
    private val readAloudSettingsRepository by inject<ReadAloudSettingsRepository>()
    internal val navRouteTracker by inject<MainNavRouteTracker>()
    internal val bookRepository by inject<BookRepository>()
    private val routeEvents = MutableSharedFlow<RouteEvent>(extraBufferCapacity = 1)
    /**
     * Web 服务与「局域网请求」各自持有独立的 launcher：授权结果互不影响，也不需要用一个可变字段
     * 记录「本次申请的目的」——那种写法在配置变更/进程重建后会丢失，导致结果被误判为 Web 服务申请。
     */
    private val webServiceLocalNetworkPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            WebService.startForeground(this)
        } else {
            toastOnUi(R.string.web_service_local_network_permission_denied)
        }
    }

    private val localNetworkRequestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        // 授权后由用户重试原操作；未授权时提示授予方式。
        if (!granted) {
            toastOnUi(R.string.local_network_permission_required)
        }
    }
    private var shouldApplyDefaultToRead = true
    private var restoredReadBookRoute: MainRouteReadBook? = null
    internal var activeReadBookInputHandler: ReadBookInputHandler? = null
    internal var activeReadBookRoute: MainRouteReadBook? = null
    internal var activeMangaKeyHandler: ((Int) -> Boolean)? = null

    /** 听书/朗读浮层及其退场动画期间，由浮层接管窗口交互。 */
    private var isPlaybackOverlayVisible = false

    private val foregroundReadBookInputHandler: ReadBookInputHandler?
        get() = activeReadBookInputHandler?.takeIf {
            !isPlaybackOverlayVisible && activeReadBookRoute == navRouteTracker.currentRoute
        }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
    }

    /**
     * 播放中离开应用时自动进画中画（Android 12+ 也可用 setAutoEnterEnabled，
     * 这里统一走手动入口，行为在各版本一致）。
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isVideoRouteOnTop) return
        if (!VideoPlay.state.value.isPlaying) return
        enterVideoPip()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        shouldApplyDefaultToRead = savedInstanceState == null
        restoredReadBookRoute = savedInstanceState?.restoreReadBookRoute()
            ?: navRouteTracker.lastReadBookRoute()
        super.onCreate(savedInstanceState)

        if (checkStartupRoute()) return
        val shouldAutoCheckUpdate = startupUpdateCheckGate.consume(
            otherSettingsGateway.currentSettings.autoCheckUpdateOnStart
        )

        // 智能自启：如果上次是手动开启状态（web_service_auto 为 true），则自启；
        // 本地网络权限缺失时先申请，磁贴等入口也通过该 extra 转发到这里。
        val requestWebService = otherSettingsGateway.currentSettings.webServiceAutoStart ||
                intent?.getBooleanExtra(MainIntent.EXTRA_WEB_SERVICE_LOCAL_NETWORK, false) == true
        if (requestWebService) {
            startWebServiceWithLocalNetworkPermission()
        }

        // 局域网请求（书源 / 图源 / WebDAV）被系统拦下时，前台立即补一次本地网络权限申请。
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                FlowEventBus.with<Unit>(EventBus.LOCAL_NETWORK_PERMISSION_REQUIRED).collect {
                    requestLocalNetworkPermissionIfBlocked()
                }
            }
        }

        // 开屏遮罩揭开动画要跑满 60fps，启动后的头一两秒不能再往里塞网络和弹窗：
        // 实测真实数据（50 本书 + 上千条书源）冷启动时，更新检查、备份同步和 50 本书的
        // 目录刷新一起抢主线程/CPU，Choreographer 连续跳过 30~90 帧，揭开动画直接掉成 PPT。
        lifecycleScope.launch {
            // 备份同步只读偏好 + 一次网络请求，先做，别被更新弹窗卡住
            backupSync()
            // 有新版本先提示更新，用户关闭后再走版本更新日志，避免两个弹窗叠在一起
            delay(STARTUP_DIALOG_DELAY_MS)
            if (shouldAutoCheckUpdate) {
                checkUpdateOnStart()
            }
            //版本更新
            upVersion()
        }
        // 自动更新书籍目录：每本书都要跑书源规则（Rhino）+ 抓网络，50 本就是 50 个任务，
        // 冷启动期间会把 CPU 打满并引发连续 GC（实测 JIT 里能看到 Rhino interpretLoop）。
        // 挪到首屏稳定之后再做，用户此时才开始浏览书架，网络刷新对体验没有损失。
        val isAutoRefreshedBook = savedInstanceState?.getBoolean("isAutoRefreshedBook") ?: false
        if (otherSettingsGateway.currentSettings.autoRefresh && !isAutoRefreshedBook) {
            lifecycleScope.launch {
                delay(STARTUP_TOC_REFRESH_DELAY_MS)
                viewModel.upAllBookToc()
            }
        }

        // 书架封面预热：必须早于书架首帧发起。卡片请求带了 placeholderMemoryCacheKey，
        // 内存缓存里已有同一键时 Coil 会在真实加载之前就把缓存图交给 target，于是进入书架
        // 的第一帧就是封面，而不是"灰底 → 稍后出现"。独立协程，不阻塞上面的启动关键路径；
        // 预热失败对 UI 无影响（卡片自己的请求会照常决定成功/错误态）。
        lifecycleScope.launch {
            runCatching { bookshelfCoverPreloader.preloadCurrentGroupFirstScreen() }
        }
        // 首页首屏封面预热：按上次会话落盘的清单提前解码，开屏揭开时首页第一帧就有封面。
        lifecycleScope.launch {
            runCatching { homeCoverPreloader.preloadFromManifest() }
        }
    }

    /**
     * Android 17 (API 37) 起 Web 服务需要本地网络权限才能接受局域网入站连接。
     * 已授予直接启动；未授予先申请，授予后由 launcher 回调补启。
     */
    private fun startWebServiceWithLocalNetworkPermission() {
        if (LocalNetworkAccess.isGranted(this)) {
            WebService.startForeground(this)
        } else {
            webServiceLocalNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }

    override fun onResume() {
        super.onResume()
        requestLocalNetworkPermissionIfBlocked()
        if (isPlaybackOverlayVisible) {
            // 阅读器在 ON_RESUME 里会按自己的菜单状态重设系统栏（可能重新隐藏），
            // 播放浮层盖在它上面，晚一帧再把系统栏抢回来。
            window.decorView.post {
                if (isPlaybackOverlayVisible) toggleSystemBar(true)
            }
        }
        BookWidgets.refreshAllOffMain(this, lifecycleScope)
    }

    /**
     * 书源 / 图源 / WebDAV 等局域网请求被系统拦掉后，网络层会留下标记（见
     * [LocalNetworkBlockedNotifier]）；回到前台时补一次权限申请，用户重试原操作即可。
     */
    private fun requestLocalNetworkPermissionIfBlocked() {
        if (!LocalNetworkBlockedNotifier.consumePermissionRequest()) return
        if (LocalNetworkAccess.isGranted(this)) return
        localNetworkRequestPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(MainIntent.EXTRA_OPEN_READ_ALOUD_PLAYER, false)) {
            ReadAloudPlayerOverlayBus.request()
            return
        }
        if (intent.getBooleanExtra(MainIntent.EXTRA_WEB_SERVICE_LOCAL_NETWORK, false)) {
            startWebServiceWithLocalNetworkPermission()
            return
        }
        if (!intent.hasExplicitStartRoute()) return
        routeEvents.tryEmit(
            RouteEvent(
                route = MainNavigator.resolveStartRoute(intent),
                resetToHome = MainIntent.shouldOpenRouteWithHomeParent(intent),
            )
        )
    }

    override val ownsToastSuppression: Boolean = true

    /** 备份同步提示：待恢复的 WebDav 备份文件名（Compose 弹窗，跟随 Mochi/液态玻璃）。 */
    private val backupRestorePrompt = mutableStateOf<String?>(null)

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Composable
    override fun Content() {
        val configuration = LocalAppUiConfiguration.current
        val navigationAnimationStyle = configuration.appShell.navigationAnimationStyle
        // 转场速率档位只改时长；下方 transitionSpec / popTransitionSpec / 兜底 tween 共用这一个倍率。
        val navigationDurationScale = configuration.appShell.navigationAnimationSpeed.durationScale
        val navSlideMillis = (NAV_SLIDE_DURATION_MILLIS * navigationDurationScale).toInt()
        val navFadeMillis = (NAV_FADE_DURATION_MILLIS * navigationDurationScale).toInt()
        // 位移曲线档位：只影响 tween 类转场的缓动形状
        val navigationEasing = configuration.appShell.navigationAnimationCurve.toEasing()
        val navigationLayoutDirection = LocalLayoutDirection.current
        val navigationDisplayLeft = remember { mutableFloatStateOf(0f) }
        val navigationSceneDecorators = remember { listOf(NavigationPageSceneDecorator(navigationDisplayLeft)) }
        val predictiveBackEnabled by rememberUpdatedState(configuration.appShell.predictiveBackEnabled)
        val tabletInterface = configuration.appShell.tabletInterface
        val defaultToReadFlow = remember(otherSettingsGateway) {
            otherSettingsGateway.settings
                .map { it.defaultToRead }
                .distinctUntilChanged()
        }
        val defaultToRead by defaultToReadFlow.collectAsStateWithLifecycle(
            otherSettingsGateway.currentSettings.defaultToRead,
        )
        val mangaSettings by mangaSettingsGateway.settings.collectAsStateWithLifecycle(
            mangaSettingsGateway.currentSettings,
        )

        // 判据来自当前窗口，旋转 / 折叠展开 / 自由窗口改尺寸都会重组，见 AppAdaptiveNavigation。
        val baseAdaptiveEnvironment = currentMainAdaptiveLayoutEnvironment(
            configuration.appShell.multiPaneMode, 0.dp,
        )
        val navigationRegion = baseAdaptiveEnvironment.singlePaneBounds()
        val requestedUseRail = shouldUseRail(
            tabletInterface,
            WindowSizeClass(navigationRegion.width, navigationRegion.height),
            IntSize(
                baseAdaptiveEnvironment.windowSize.width.value.toInt(),
                baseAdaptiveEnvironment.windowSize.height.value.toInt()
            ),
        )
        var navigationRailWidth by remember(
            requestedUseRail,
            configuration.appShell.composeEngine,
            configuration.appShell.navExtended,
        ) {
            mutableStateOf(if (!requestedUseRail) 0.dp else if (configuration.appShell.navExtended) 220.dp else 96.dp)
        }
        val useRail =
            requestedUseRail && navigationRegion.width >= MainPaneMinWidth + navigationRailWidth.value
        val adaptiveEnvironment =
            baseAdaptiveEnvironment.copy(navigationRailWidth = if (useRail) navigationRailWidth else 0.dp)
        val currentAdaptiveEnvironment by rememberUpdatedState(adaptiveEnvironment)

        val startRoutes = remember(defaultToRead) {
            val resolved = MainNavigator.resolveStartRoute(intent)
            val hasExplicitStartRoute = intent?.hasExplicitStartRoute() == true
            when {
                resolved is MainRouteAudioPlay -> arrayOf(MainRouteHome)
                MainIntent.shouldOpenRouteWithHomeParent(intent) -> {
                    if (resolved == MainRouteHome) {
                        arrayOf(MainRouteHome)
                    } else {
                        arrayOf(MainRouteHome, resolved)
                    }
                }
                // 播放页必须压在主页之上。通知栏 / 悬浮小窗 / 桌面快捷方式冷启动时 intent
                // 只带 ROUTE_VIDEO_PLAY，栈里仅有播放页，返回会落到 MainNavigator.navigateBack
                // 的 size == 1 分支直接 finish 宿主（表现为「按返回退到桌面」）。
                resolved is MainRouteVideoPlay -> arrayOf(MainRouteHome, resolved)
                !hasExplicitStartRoute && restoredReadBookRoute != null -> {
                    arrayOf(MainRouteHome, restoredReadBookRoute!!)
                }
                shouldApplyDefaultToRead &&
                        defaultToRead &&
                        resolved == MainRouteHome -> {
                    arrayOf(MainRouteHome, MainRouteReadBook())
                }
                resolved is MainRouteSourceLogin -> {
                    arrayOf(MainRouteHome, resolved)
                }
                else -> {
                    arrayOf(resolved)
                }
            }
        }
        val backStack = rememberNavBackStack(*startRoutes)
        val paneStack = backStack.dropLastWhile {
            it is MainRouteSourceLogin || it is MainRouteSearchContent ||
                    it is MainRouteAudioPlay || it == MainRouteReadAloudPlayer
        }
        val paneParentIsHome = paneStack.getOrNull(paneStack.lastIndex - 1) == MainRouteHome ||
                paneStack.size == 1 && paneStack.firstOrNull() == MainRouteHome
        val listDetailEnabled = adaptiveEnvironment.paneLayout(paneParentIsHome) != null
        val hasAdaptivePair = listDetailEnabled && paneStack.size >= 2 &&
                paneStack.takeLast(2).all { supportsMainPanes(it::class) }
        val currentHasAdaptivePair by rememberUpdatedState(hasAdaptivePair)
        val activeRoute = backStack.lastOrNull()
        val fullScreenContent =
            activeRoute is MainRouteReadBook || activeRoute is MainRouteReadManga ||
                    activeRoute is MainRouteWebView || activeRoute is io.legado.app.ui.rss.read.MainRouteRssRead ||
                    activeRoute is MainRouteAudioPlay || activeRoute is MainRouteVideoPlay ||
                    activeRoute == MainRouteReadAloudPlayer
        val singleRegion = if (!hasAdaptivePair && !fullScreenContent &&
            adaptiveEnvironment.safeRegions().size > 1
        ) adaptiveEnvironment.singlePaneBounds() else null
        val adaptiveDisplayModifier = singleRegion?.let { bounds ->
            Modifier
                .absoluteOffset(bounds.left.dp, bounds.top.dp)
                .requiredSize(bounds.width.dp, bounds.height.dp)
                .clipToBounds()
                .consumeWindowInsets(mainAdaptiveInsets)
        } ?: Modifier.fillMaxSize()
        SideEffect { navRouteTracker.onBackStackChanged(backStack) }
        // 书源相关页面（书源/RSS 源管理、编辑、调试等）继续使用系统 Toast：
        // 书源调试输出和书源 JS 的提示都依赖旧样式，不能被 Mochi Toast 接管。
        SideEffect {
            MochiToastBridge.suppress = activeRoute != null &&
                activeRoute.javaClass.simpleName?.contains("Source", ignoreCase = true) == true
        }
        // Nav3 的默认 contentKey 还带路由类型，所以按同一规则重建一个 NavEntry 来比对栈顶。
        // 覆盖层场景用它决定「是不是最上面那层」，双栏场景用它决定左栏是展开还是收拢。
        val isTopEntry: (Any) -> Boolean = { contentKey ->
            backStack.lastOrNull()?.let { top -> NavEntry(top) {}.contentKey == contentKey } == true
        }

        // 悬浮胶囊是全局叠层：数据来自全局朗读会话与设置，不依赖阅读器是否在栈上。
        val pageShellPlayerViewModel: ReadAloudPlayerViewModel =
            org.koin.compose.koinInject()
        val pageShellPlayerState by pageShellPlayerViewModel.uiState.collectAsStateWithLifecycle()
        val pageShellAloudSettings by pageShellPlayerViewModel.readAloudSettings
            .collectAsStateWithLifecycle()
        val pageShellShowCapsule = pageShellAloudSettings.showReadAloudCapsule
        val pageShellCapsuleScope = rememberCoroutineScope()

        // 两种播放页共享同窗口形变容器，导航栈保留原页面作为动画背景。
        val initialAudioRoute =
            remember { MainNavigator.resolveStartRoute(intent) as? MainRouteAudioPlay }
        var initialAudioHandled by rememberSaveable { mutableStateOf(false) }
        var readAloudPlayerVisible by rememberSaveable {
            mutableStateOf(
                initialAudioRoute == null &&
                        intent.getBooleanExtra(MainIntent.EXTRA_OPEN_READ_ALOUD_PLAYER, false)
            )
        }
        var audioPlayerVisible by rememberSaveable { mutableStateOf(initialAudioRoute != null) }
        var audioPlayerBookUrl by rememberSaveable { mutableStateOf(initialAudioRoute?.bookUrl.orEmpty()) }
        var audioPlayerInBookshelf by rememberSaveable {
            mutableStateOf(
                initialAudioRoute?.inBookshelf ?: true
            )
        }
        var playerSource by rememberSaveable {
            mutableStateOf(if (initialAudioRoute != null) PlaybackCapsuleSource.AudioBook else PlaybackCapsuleSource.ReadAloud)
        }
        val readAloudMorph = rememberReadAloudMorphState()
        // 胶囊 ⇄ 播放页的形变弹簧跟「动画速率」同源，否则收起时封面早已落位、面板还在动。
        readAloudMorph.durationScale = navigationDurationScale
        val playbackGateway: PlaybackCapsuleGateway = org.koin.compose.koinInject()
        val playbackCapsuleState by playbackGateway.state.collectAsStateWithLifecycle()
        val playerOpenMutex = remember { Mutex() }
        val morphPresent by remember { derivedStateOf { readAloudMorph.progress.value > 0f } }

        suspend fun openPlayer(request: PlaybackCapsuleState) = playerOpenMutex.withLock {
            val source = request.source ?: PlaybackCapsuleSource.ReadAloud
            val switchingPlayer = playerSource != source ||
                    (source == PlaybackCapsuleSource.AudioBook && audioPlayerBookUrl != request.bookUrl)
            if (switchingPlayer && readAloudMorph.progress.value > 0f) {
                // 先交回起点，防止两个宿主同时驱动同一进度，或飞行中途换封面。
                readAloudPlayerVisible = false
                audioPlayerVisible = false
                // 当前宿主响应 visible=false 完成收起，避免两个协程争用 Animatable。
                snapshotFlow { readAloudMorph.progress.value }.first { it <= 0f }
            }
            playerSource = source
            if (source == PlaybackCapsuleSource.AudioBook) {
                audioPlayerBookUrl = request.bookUrl
                audioPlayerInBookshelf = request.inBookshelf
                audioPlayerVisible = true
                readAloudPlayerVisible = false
            } else {
                readAloudPlayerVisible = true
                audioPlayerVisible = false
            }
        }
        LaunchedEffect(Unit) {
            if (!initialAudioHandled) {
                initialAudioHandled = true
                initialAudioRoute?.let { route ->
                    openPlayer(
                        PlaybackCapsuleState(
                            source = PlaybackCapsuleSource.AudioBook,
                            bookUrl = route.bookUrl.orEmpty(),
                            inBookshelf = route.inBookshelf,
                        )
                    )
                }
            }
            ReadAloudPlayerOverlayBus.events.collect { openPlayer(it) }
        }
        val playerVisible = readAloudPlayerVisible || audioPlayerVisible

        /**
         * 听书/朗读播放页是全屏浮层而不是导航栈上的页面：从阅读器进来时系统栏可能已被
         * 阅读器按设置收起（见 ReadBookController.upSystemUiVisibility），浮层不会触发
         * Activity 重建或阅读器重新布局，必须自己把系统栏叫回来；收起时再还原进入前的
         * 可见性，否则阅读器不会因为浮层消失重新执行自己的系统栏逻辑。
         */
        var systemBarsBeforePlayer by remember { mutableStateOf<Boolean?>(null) }
        LaunchedEffect(playerVisible, morphPresent) {
            if (playerVisible) {
                if (systemBarsBeforePlayer == null) {
                    systemBarsBeforePlayer = ViewCompat.getRootWindowInsets(window.decorView)
                        ?.isVisible(WindowInsetsCompat.Type.systemBars()) ?: true
                }
                toggleSystemBar(true)
                return@LaunchedEffect
            }
            if (morphPresent) return@LaunchedEffect
            val restoreVisible = systemBarsBeforePlayer ?: return@LaunchedEffect
            // 收起动画也可能是「听书 ⇄ 朗读」切换的中转（先收起再展开），
            // 短暂不可见时先缓一缓，交由随后的展开取消这次还原。
            delay(SYSTEM_BARS_RESTORE_DELAY_MILLIS)
            systemBarsBeforePlayer = null
            if (playerVisible) return@LaunchedEffect
            // 阅读页能按当前菜单状态算出权威结果，交给它；其他页面按进入前的可见性还原。
            val readBookHost = activeReadBookInputHandler as? ReadBookRouteHost
            if (readBookHost != null) {
                readBookHost.upSystemUiVisibility()
            } else {
                toggleSystemBar(restoreVisible)
            }
        }
        val matchingCapsule = !playerVisible || capsuleMatchesPlayer(
            playbackCapsuleState, playerSource, audioPlayerBookUrl,
        )
        SideEffect {
            readAloudMorph.reportCapsuleCoverLinked(
                playbackCapsuleState.source == null || matchingCapsule,
            )
            if (!pageShellShowCapsule) readAloudMorph.clearStartAnchors()
            isPlaybackOverlayVisible = playerVisible || morphPresent
        }
        // 只用于首帧锚点布局，不把尚未启动的朗读伪装成正在播放。
        val capsuleAnchorPreview = if (playerVisible && pageShellShowCapsule) {
            PlaybackCapsuleState(source = playerSource)
        } else null
        // 两种胶囊互斥：主页悬浮底栏用圆形胶囊，其余页面用全局可拖拽胶囊。
        val currentRoute = backStack.lastOrNull()
        val onMainRoute = currentRoute is MainRouteHome
        val useFloatingBottomBar = ThemeResolver.useFloatingBottomBar(
            LegadoTheme.composeEngine, configuration.appShell.useFloatingBottomBar,
        )
        val useHomeCapsule = shouldUseHomePlaybackCapsule(
            onMainRoute, configuration.appShell.showBottomView, useFloatingBottomBar, useRail,
        )
        SideEffect {
            readAloudMorph.expectCapsuleAnchors(
                if (!pageShellShowCapsule) null
                else if (useHomeCapsule) CapsuleAnchorKind.HomeBar else CapsuleAnchorKind.Global,
            )
        }

        SideEffect {
            shouldApplyDefaultToRead = false
            isVideoRouteOnTop = activeRoute is MainRouteVideoPlay
        }

        LaunchedEffect(activeRoute) {
            // 播放页是唯一会请求 SENSOR_LANDSCAPE 的页面。它被移出栈后窗口可能还挂着这个
            // 方向（页面 onDispose 晚于上一页首帧，或退出全屏的旋转尚未落地），上一页就会
            // 按横屏布局渲染。阅读页的固定方向是 PORTRAIT / LANDSCAPE / SENSOR，不命中此值。
            if (activeRoute !is MainRouteVideoPlay &&
                this@MainActivity.requestedOrientation ==
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            ) {
                this@MainActivity.requestedOrientation =
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }

        LaunchedEffect(backStack) {
            routeEvents.collect { event ->
                val audioRoute = event.route as? MainRouteAudioPlay
                if (audioRoute != null) {
                    openPlayer(
                        PlaybackCapsuleState(
                            source = PlaybackCapsuleSource.AudioBook,
                            bookUrl = audioRoute.bookUrl.orEmpty(),
                            inBookshelf = audioRoute.inBookshelf,
                        )
                    )
                } else {
                    MainNavigator.navigateToRoute(
                        backStack = backStack,
                        route = event.route,
                        tracker = navRouteTracker,
                        resetToHome = event.resetToHome,
                    )
                }
            }
        }

        LaunchedEffect(backStack) {
            snapshotFlow { backStack.toList() }
                .collect {
                    // 兜底同步：预测性返回、系统返回手势等不经过 navigateToRoute/navigateBack 的路径
                    navRouteTracker.onBackStackChanged(it)
                    MainNavigator.onBackStackChanged()
                }
        }
        // 打断判定：上一次转场还没跑完就反向时，AnimatedContent 的位移会从 0 重新起算，
        // 页面先跳回起点再反向飞。窗口内再起一次转场会接管位移，按返回方向继续滑完。
        val navInterruptGuard = remember { NavigationInterruptGuard() }
        // 最近一段普通转场的类型与起点：打断时按它估算页面当时已经跑到哪里。
        val navTransitionClock = remember { NavigationTransitionClock() }
        // 打断接管的逐帧驱动作用域。
        val navMotionScope = rememberCoroutineScope()
        // NavDisplay 实际宽度（px）：位移接管按真实容器宽度换算。
        val navigationDisplayWidth = remember { floatArrayOf(0f) }
        SharedTransitionLayout {
            // 启动验证做成单独的 screen：门槛未过时完全不组合应用界面，
            // 因此验证页背后看不到书架/阅读界面，也没有可交互的入口
            PrivateAppStartGate {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .playerUnderlaySemantics(playerVisible || morphPresent)
                    ) {
                        val mainProvider = mainEntryProvider(
                            backStack = backStack,
                            configuration = configuration,
                            showMangaUi = mangaSettings.showMangaUi,
                            useRail = useRail,
                            sharedTransitionScope = this@SharedTransitionLayout,
                            panesEnabled = listDetailEnabled,
                            onNavigationRailWidthChanged = { navigationRailWidth = it },
                            navigateToRoute = { route ->
                                if (route is MainRouteAudioPlay) {
                                    pageShellCapsuleScope.launch {
                                        openPlayer(
                                            PlaybackCapsuleState(
                                                source = PlaybackCapsuleSource.AudioBook,
                                                bookUrl = route.bookUrl.orEmpty(),
                                                inBookshelf = route.inBookshelf,
                                            )
                                        )
                                    }
                                } else {
                                    MainNavigator.navigateToRoute(
                                        backStack,
                                        route,
                                        navRouteTracker
                                    )
                                }
                            },
                            onNavigateBack = {
                                MainNavigator.navigateBack(
                                    this@MainActivity,
                                    backStack,
                                    navRouteTracker
                                )
                            },
                            readAloudMorph = readAloudMorph.takeIf { useHomeCapsule },
                            homePlaybackCapsuleEnabled = useHomeCapsule,
                            capsuleAnchorPreview = capsuleAnchorPreview,
                        )
                    NavDisplay(
                        modifier = adaptiveDisplayModifier.onGloballyPositioned {
                            navigationDisplayLeft.floatValue = it.positionInRoot().x
                            navigationDisplayWidth[0] = it.size.width.toFloat()
                        },
                        backStack = backStack,
                        // 交给 nav3 装上 SharedEntryInSceneNavEntryDecorator：这是跨 scene 保持
                        // 共享元素登记的官方机制。少了它，书架 scene 一被销毁封面的登记就没了——
                        // 打开书后「马上返回」还有封面转场、'待一会儿再返回'会退化成
                        // 普通淡入淡出。
                        sharedTransitionScope = this@SharedTransitionLayout,
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                        ),
                        sceneStrategies = listOf(
                            remember {
                                ModalOverlaySceneStrategy(
                                    isTopEntry = isTopEntry,
                                    predictiveBackEnabled = { predictiveBackEnabled },
                                )
                            },
                            // 必须在 SinglePane 之前：宽窗口下把「列表/首页 → 详情」
                            // 合成一个双栏场景，窄窗口自己 return null 退回单栏。
                            remember(listDetailEnabled) {
                                ListDetailSceneStrategy(
                                    isEnabled = { listDetailEnabled },
                                    isEntryRetained = { contentKey ->
                                        backStack.any { NavEntry(it) {}.contentKey == contentKey }
                                    },
                                    stackSize = { backStack.size },
                                    environment = { currentAdaptiveEnvironment },
                                    canCollapse = { !currentHasAdaptivePair },
                                )
                            },
                            SinglePaneSceneStrategy(),
                        ),
                        sceneDecoratorStrategies = navigationSceneDecorators,
                        // 用目标/来源在返回栈里的真实深度决定方向：快速切换、连续 pop 时
                        // nav3 可能把新场景按相反角色交给 transitionSpec，导致整段动画左右翻转。
                        // 深度更高 = 前进，深度更低 = 返回，与用哪个 spec 无关。
                        transitionSpec = {
                            // backStack 此时已经应用了本次变更：离场场景查不到（depth 0）
                            // 就说明这是 pop，不能按「目标更深 = 前进」算，否则返回会播前进动画。
                            val keys = backStack.toList()
                            val initialDepth = sceneDepth(initialState, keys)
                            val targetDepth = sceneDepth(targetState, keys)
                            val forward = resolveForward(
                                initialDepth,
                                targetDepth,
                                defaultForward = true,
                            )
                            val now = SystemClock.uptimeMillis()
                            val interrupted = navInterruptGuard.begin(
                                interruptWindowMillis(navigationDurationScale),
                                forward,
                                targetState.landingKey(),
                            )
                            val widthPx = navigationDisplayWidth[0].takeIf { it > 0f }
                                ?: resources.displayMetrics.widthPixels.toFloat()
                            if (interrupted) {
                                interruptTransformOrFallback(
                                    forward = forward,
                                    durationScale = navigationDurationScale,
                                    easing = navigationEasing,
                                    widthPx = widthPx,
                                    progress = navTransitionClock.progress(now),
                                    scope = navMotionScope,
                                    initialKey = initialState.landingKey(),
                                    targetKey = targetState.landingKey(),
                                    forwardPreset = {
                                        navigationPreset(
                                            navigationAnimationStyle, true, navigationLayoutDirection,
                                            durationScale = navigationDurationScale,
                                            easing = navigationEasing,
                                        ) ?: systemStyleTransform(
                                            forward = true,
                                            swipeEdge = null,
                                            durationScale = navigationDurationScale,
                                            curveEasing = navigationEasing,
                                        )
                                    },
                                    recordClock = { navTransitionClock.recordInterrupt(it, now) },
                                )
                            } else {
                            NavigationGlassFreeze.hold(navMotionScope, navigationDurationScale)
                            NavigationInterruptSlide.clear()
                            navTransitionClock.record(
                                forward = forward,
                                style = navigationAnimationStyle,
                                durationScale = navigationDurationScale,
                                curveEasing = navigationEasing,
                                now = now,
                            )
                            val preset = navigationPreset(
                                navigationAnimationStyle, forward, navigationLayoutDirection,
                                durationScale = navigationDurationScale,
                                easing = navigationEasing,
                            )
                            if (navigationAnimationStyle == NavigationAnimationStyle.System) {
                                systemStyleTransform(
                                    forward = forward,
                                    swipeEdge = null,
                                    durationScale = navigationDurationScale,
                                    curveEasing = navigationEasing,
                                )
                            } else if (preset != null) {
                                preset
                            } else if (targetState is ListDetailScene) {
                                // 双栏自己演形变：左栏从占满窗口收到窗格宽度、右栏从右侧滑进来。
                                // 场景级再滑一次会让左栏里的首页跟着从头滑入，看起来像换了页面。
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(
                                        durationMillis = navSlideMillis,
                                        easing = navigationEasing
                                    ),
                                    initialOffset = { fullWidth -> fullWidth }
                                ) + fadeIn(
                                    animationSpec = tween(
                                        durationMillis = navFadeMillis,
                                        easing = LinearOutSlowInEasing
                                    )
                                )) togetherWith (slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(
                                        durationMillis = navSlideMillis,
                                        easing = navigationEasing
                                    ),
                                    targetOffset = { fullWidth -> fullWidth / 4 }
                                ) + fadeOut(
                                    animationSpec = tween(
                                        durationMillis = navFadeMillis,
                                        easing = LinearOutSlowInEasing
                                    )
                                ))
                            }
                            }
                        },
                        popTransitionSpec = {
                            // 打断时 nav3 交给哪个 spec 并不总是可靠：进入动画没跑完就返回，
                            // 或返回动画没跑完又前进，都可能让「前进」落到 pop spec 上。
                            // 原来这里硬编码 false，于是页面朝反方向飞——这就是「方向错位」。
                            // 现在和 transitionSpec 用同一套返回栈深度判定，谁更深谁就是前进。
                            val keys = backStack.toList()
                            val initialDepth = sceneDepth(initialState, keys)
                            val targetDepth = sceneDepth(targetState, keys)
                            // 两个深度都查不到时按 pop spec 的身份兜底成「返回」，
                            // 否则 0 >= 0 会把返回播成推入（页面向左飞、下层页从右侧盖上来）。
                            val forward = resolveForward(
                                initialDepth,
                                targetDepth,
                                defaultForward = false,
                            )
                            val now = SystemClock.uptimeMillis()
                            val interrupted = navInterruptGuard.begin(
                                interruptWindowMillis(navigationDurationScale),
                                forward,
                                targetState.landingKey(),
                            )
                            val widthPx = navigationDisplayWidth[0].takeIf { it > 0f }
                                ?: resources.displayMetrics.widthPixels.toFloat()
                            if (interrupted) {
                                interruptTransformOrFallback(
                                    forward = forward,
                                    durationScale = navigationDurationScale,
                                    easing = navigationEasing,
                                    widthPx = widthPx,
                                    progress = navTransitionClock.progress(now),
                                    scope = navMotionScope,
                                    initialKey = initialState.landingKey(),
                                    targetKey = targetState.landingKey(),
                                    forwardPreset = {
                                        navigationPreset(
                                            navigationAnimationStyle, true, navigationLayoutDirection,
                                            durationScale = navigationDurationScale,
                                            easing = navigationEasing,
                                        ) ?: systemStyleTransform(
                                            forward = true,
                                            swipeEdge = null,
                                            durationScale = navigationDurationScale,
                                            curveEasing = navigationEasing,
                                        )
                                    },
                                    recordClock = { navTransitionClock.recordInterrupt(it, now) },
                                )
                            } else {
                            NavigationGlassFreeze.hold(navMotionScope, navigationDurationScale)
                            NavigationInterruptSlide.clear()
                            navTransitionClock.record(
                                forward = forward,
                                style = navigationAnimationStyle,
                                durationScale = navigationDurationScale,
                                curveEasing = navigationEasing,
                                now = now,
                            )
                            val preset = navigationPreset(
                                navigationAnimationStyle, forward, navigationLayoutDirection,
                                durationScale = navigationDurationScale,
                                easing = navigationEasing,
                            )
                            if (navigationAnimationStyle == NavigationAnimationStyle.System) {
                                systemStyleTransform(
                                    forward = forward,
                                    swipeEdge = null,
                                    durationScale = navigationDurationScale,
                                    curveEasing = navigationEasing,
                                )
                            } else if (preset != null) {
                                preset
                            } else if (initialState is ListDetailScene) {
                                // 返回时双栏要做「右栏滑出、左栏回满」的收拢动画，所以离场场景
                                // 必须活到动画结束；淡出叠加在收拢之上，下方已经恢复成单栏的同一页面。
                                EnterTransition.None togetherWith
                                        fadeOut(
                                            animationSpec = tween(
                                                durationMillis = navSlideMillis,
                                                easing = LinearOutSlowInEasing
                                            )
                                        )
                            } else {
                                (slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(
                                        durationMillis = navSlideMillis,
                                        easing = navigationEasing
                                    ),
                                    initialOffset = { fullWidth -> -fullWidth / 4 }
                                ) + fadeIn(
                                    animationSpec = tween(
                                        durationMillis = navFadeMillis,
                                        easing = LinearOutSlowInEasing
                                    )
                                )) togetherWith (scaleOut(
                                    targetScale = 0.8f,
                                    animationSpec = tween(
                                        durationMillis = navSlideMillis,
                                        easing = navigationEasing
                                    )
                                ) + fadeOut(animationSpec = tween(durationMillis = navFadeMillis)))
                            }
                            }
                        },
                        predictivePopTransitionSpec = { swipeEdge ->
                            // 跟手阶段必须保留位移（否则手指拖动时页面不跟手）；只有真的被打断
                            // （上一次转场没跑完又反向）才接管位移继续向右滑完。
                            val now = SystemClock.uptimeMillis()
                            val interrupted = navInterruptGuard.begin(
                                interruptWindowMillis(navigationDurationScale),
                                false,
                                targetState.landingKey(),
                            )
                            NavigationGlassFreeze.hold(navMotionScope, navigationDurationScale)
                            if (swipeEdge != null) {
                                // 跟手阶段统一走原生式的纯位移（线性、不缩放、不淡出）：
                                // 页面严格跟着手指进度走，方向由进度决定，不会被样式里的缩放/淡出带偏。
                                systemStyleTransform(
                                    forward = false,
                                    swipeEdge = swipeEdge,
                                    durationScale = navigationDurationScale,
                                    curveEasing = navigationEasing,
                                )
                            } else if (interrupted) {
                                val widthPx = navigationDisplayWidth[0].takeIf { it > 0f }
                                    ?: resources.displayMetrics.widthPixels.toFloat()
                                interruptTransformOrFallback(
                                    forward = false,
                                    durationScale = navigationDurationScale,
                                    easing = navigationEasing,
                                    widthPx = widthPx,
                                    progress = navTransitionClock.progress(now),
                                    scope = navMotionScope,
                                    initialKey = initialState.landingKey(),
                                    targetKey = targetState.landingKey(),
                                    forwardPreset = {
                                        navigationPreset(
                                            navigationAnimationStyle, true, navigationLayoutDirection,
                                            durationScale = navigationDurationScale,
                                            easing = navigationEasing,
                                        ) ?: systemStyleTransform(
                                            forward = true,
                                            swipeEdge = null,
                                            durationScale = navigationDurationScale,
                                            curveEasing = navigationEasing,
                                        )
                                    },
                                    recordClock = { navTransitionClock.recordInterrupt(it, now) },
                                )
                            } else if (navigationAnimationStyle == NavigationAnimationStyle.System) {
                                systemStyleTransform(
                                    forward = false,
                                    swipeEdge = null,
                                    durationScale = navigationDurationScale,
                                    curveEasing = navigationEasing,
                                )
                            } else {
                                navigationPreset(
                                    navigationAnimationStyle, false, navigationLayoutDirection, swipeEdge,
                                    durationScale = navigationDurationScale,
                                ) ?: ((slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(easing = navigationEasing),
                                    initialOffset = { fullWidth -> -fullWidth / 4 }
                                ) + fadeIn(animationSpec = tween(easing = LinearOutSlowInEasing))) togetherWith (scaleOut(
                                    targetScale = 0.8f,
                                    animationSpec = tween(easing = navigationEasing)
                                ) + fadeOut(animationSpec = tween())))
                            }
                        },
                        onBack = {
                            // 不再等转场落定：转场没跑完就返回时，由 interruptTransformOrFallback
                            // 接管两个页面的当前位置继续向右滑完，返回键可以立即响应。
                            MainNavigator.navigateBack(this@MainActivity, backStack)
                        },
                        entryProvider = mainProvider,
                    )
                    }
                    // 全局胶囊与导航容器并列，始终画在阅读等 Nav3 叠层之上。
                    // 主页开启悬浮底栏时仍使用主页自己的圆形胶囊。
                    CompositionLocalProvider(
                        // 收起完成后不再用残留进度给可点击胶囊加透明层。
                        LocalReadAloudMorph provides readAloudMorph.takeIf {
                            !useHomeCapsule && (playerVisible || readAloudMorph.progress.isRunning)
                        }
                    ) {
                        ReadAloudShellHost(
                            showCapsule = pageShellShowCapsule,
                            hidden = useHomeCapsule,
                            anchorPreview = capsuleAnchorPreview,
                            onCapsulePositionChanged = { x, y ->
                                pageShellCapsuleScope.launch {
                                    readAloudSettingsRepository.putCapsulePosition(x, y)
                                }
                            },
                            onOpenPlayer = { ReadAloudPlayerOverlayBus.request(it) },
                        )
                    }
                    // 听书播放页：同窗口 morph 面板，从胶囊位置长出来。
                    if (playerSource == PlaybackCapsuleSource.ReadAloud) ReadAloudPlayerMorphHost(
                        playerViewModel = pageShellPlayerViewModel,
                        playerState = pageShellPlayerState,
                        morph = readAloudMorph,
                        visible = readAloudPlayerVisible,
                        awaitCapsuleAnchor = pageShellShowCapsule,
                        predictiveBackEnabled = configuration.appShell.predictiveBackEnabled,
                        onDismiss = { readAloudPlayerVisible = false },
                        onRestore = { readAloudPlayerVisible = true },
                        onSwitchToClassic = { bookUrl ->
                            // 栈顶是阅读界面：让它直接落在经典朗读控制页；
                            // 否则没有可用的阅读界面，打开一个新的。
                            if (isReaderOnTop(backStack) &&
                                io.legado.app.model.ReadBook.book?.bookUrl == bookUrl
                            ) {
                                ReadAloudControlsRequestBus.request()
                            } else {
                                MainNavigator.navigateToRoute(
                                    backStack,
                                    MainRouteReadBook(bookUrl = bookUrl.ifBlank { null }),
                                    navRouteTracker,
                                )
                            }
                        },
                        onOpenTtsEnginesAndVoices = { bookUrl ->
                            MainNavigator.navigateToRoute(
                                backStack,
                                MainRouteCloudTtsEngines(bookUrl.takeIf(String::isNotBlank)),
                                navRouteTracker,
                            )
                        },
                        onOpenTtsCache = {
                            MainNavigator.navigateToRoute(
                                backStack,
                                MainRouteTtsCache,
                                navRouteTracker,
                            )
                        },
                        onOpenBookVoiceCasting = { bookUrl ->
                            if (bookUrl.isNotBlank()) {
                                MainNavigator.navigateToRoute(
                                    backStack,
                                    MainRouteBookVoiceCasting(bookUrl),
                                    navRouteTracker,
                                )
                            }
                        },
                        onOpenReadAloudSubPage = { page ->
                            MainNavigator.navigateToRoute(
                                backStack,
                                page.toMainRoute(),
                                navRouteTracker,
                            )
                        },
                    )
                    if (playerSource == PlaybackCapsuleSource.AudioBook &&
                        (audioPlayerVisible || morphPresent)
                    ) {
                        key(audioPlayerBookUrl, audioPlayerInBookshelf) {
                            AudioPlayerMorphOverlay(
                                bookUrl = audioPlayerBookUrl,
                                inBookshelf = audioPlayerInBookshelf,
                                morph = readAloudMorph,
                                visible = audioPlayerVisible,
                                awaitCapsuleAnchor = pageShellShowCapsule,
                                predictiveBackEnabled = configuration.appShell.predictiveBackEnabled,
                                onDismiss = { audioPlayerVisible = false },
                            )
                        }
                    }
                }
                // 关闭预见性返回时由宿主在导航层之前接管返回：手势不跟手预览，
                // 松手后走普通出栈，popTransitionSpec 的返回动画照常播放。
                BackHandler(
                    enabled = shouldHandleActivityBack(
                        predictiveBackEnabled = configuration.appShell.predictiveBackEnabled,
                        playerPresent = playerVisible || morphPresent,
                    )
                ) {
                    MainNavigator.navigateBack(this@MainActivity, backStack)
                }
            }
        }
        backupRestorePrompt.value?.let { backupName ->
            AppAlertDialog(
                show = true,
                title = stringResource(R.string.restore),
                text = stringResource(R.string.webdav_after_local_restore_confirm),
                onDismissRequest = { backupRestorePrompt.value = null },
                onDismiss = { backupRestorePrompt.value = null },
                onConfirm = {
                    backupRestorePrompt.value = null
                    viewModel.restoreWebDav(backupName)
                },
            )
        }
        TextSheetHost()
        // 与系统 splash 交接：停一小会儿让首页首帧站稳，再用圆形展开把界面揭开。
        SplashRevealOverlay(background = LegadoTheme.colorScheme.surface)
    }

    @Composable
    private fun TextSheetHost() {
        val sheet by textSheetFlow.collectAsStateWithLifecycle()
        sheet?.let { data ->
            MarkdownSheet(
                show = true,
                title = data.title,
                content = data.content,
                onDismissRequest = {
                    textSheetFlow.value = null
                    data.onDismiss?.invoke()
                },
            )
        }
    }

    private fun checkStartupRoute(): Boolean {
        return when {
            LocalConfig.isFirstOpenApp -> {
                startActivity<WelcomeActivity>()
                finish()
                true
            }
            else -> false
        }
    }

    /**
     * 启动时的版本检查：检查失败（离线、镜像不可用、已是最新）静默跳过，
     * 有新版本才弹窗，并等到弹窗关闭再继续启动流程。
     */
    private suspend fun checkUpdateOnStart() {
        val updateInfo = try {
            AppUpdateGitHub.checkNow()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            return
        }
        suspendCancellableCoroutine { continuation ->
            val dialog = UpdateDialog(updateInfo)
            dialog.setOnDismissListener {
                if (continuation.isActive) continuation.resume(Unit)
            }
            continuation.invokeOnCancellation { dialog.dismissAllowingStateLoss() }
            runCatching { showDialogFragment(dialog) }
                .onFailure { if (continuation.isActive) continuation.resume(Unit) }
        }
    }

    /**
     * 版本更新日志
     */
    private suspend fun upVersion() = suspendCoroutine<Unit?> { block ->
        if (LocalConfig.versionCode == appInfo.versionCode) {
            block.resume(null)
            return@suspendCoroutine
        }
        LocalConfig.versionCode = appInfo.versionCode
        if (!BuildConfig.DEBUG) {
            lifecycleScope.launch {
                try {
                    val info = AppUpdateGitHub.getReleaseByTag(BuildConfig.VERSION_NAME)
                    if (info != null) {
                        val dialog = UpdateDialog(info, UpdateDialog.Mode.VIEW_LOG)
                        dialog.setOnDismissListener { block.resume(null) }
                        showDialogFragment(dialog)
                    } else {
                        block.resume(null)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    block.resume(null)
                }
            }
        } else {
            block.resume(null)
        }
    }

    /**
     * 备份同步
     */
    private fun backupSync() {
        if (!backupSettingsGateway.currentSettings.autoCheckNewBackup) {
            return
        }
        lifecycleScope.launch {
            val lastBackupFile = try {
                withContext(IO) { viewModel.getLatestWebDavBackup() }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                return@launch
            } ?: return@launch
            if (lastBackupFile.lastModify - LocalConfig.lastBackup > DateUtils.MINUTE_IN_MILLIS) {
                LocalConfig.lastBackup = lastBackupFile.lastModify
                // 走 Compose 的 AppAlertDialog：Mochi 下是圆角卡片 + 液态玻璃，
                // 旧 alert() 是 View 版 Material 对话框，会和主题割裂。
                backupRestorePrompt.value = lastBackupFile.name
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (otherSettingsGateway.currentSettings.autoRefresh) {
            outState.putBoolean("isAutoRefreshedBook", true)
        }
        val readRoute = navRouteTracker.backStack.value.lastOrNull() as? MainRouteReadBook
            ?: activeReadBookRoute
        if (readRoute != null) {
            outState.putBoolean(KEY_RESTORE_READ_ROUTE, true)
            outState.putString(KEY_RESTORE_READ_BOOK_URL, readRoute.bookUrl)
            outState.putBoolean(KEY_RESTORE_READ_ALOUD, readRoute.readAloud)
            outState.putBoolean(KEY_RESTORE_READ_IN_BOOKSHELF, readRoute.inBookshelf)
            outState.putBoolean(KEY_RESTORE_READ_CHAPTER_CHANGED, readRoute.chapterChanged)
        }
    }

    private fun Bundle.restoreReadBookRoute(): MainRouteReadBook? {
        if (!getBoolean(KEY_RESTORE_READ_ROUTE, false)) return null
        return MainRouteReadBook(
            bookUrl = getString(KEY_RESTORE_READ_BOOK_URL),
            readAloud = getBoolean(KEY_RESTORE_READ_ALOUD, false),
            inBookshelf = getBoolean(KEY_RESTORE_READ_IN_BOOKSHELF, true),
            chapterChanged = getBoolean(KEY_RESTORE_READ_CHAPTER_CHANGED, false),
        )
    }

    private fun Intent.hasExplicitStartRoute(): Boolean {
        return hasExtra(MainIntent.EXTRA_START_ROUTE)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        val isDown = event.action == KeyEvent.ACTION_DOWN
        if (keyCode == KeyEvent.KEYCODE_MENU && isDown) {
            foregroundReadBookInputHandler?.let { controller ->
                controller.toggleMenu()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val controller = foregroundReadBookInputHandler ?: return super.onGenericMotionEvent(event)
        if (0 != (event.source and InputDevice.SOURCE_CLASS_POINTER) &&
            event.action == MotionEvent.ACTION_SCROLL
        ) {
            val axisValue = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            LogUtils.d("onGenericMotionEvent", "axisValue = $axisValue")
            controller.mouseWheelPage(
                if (axisValue < 0.0f) PageDirection.NEXT else PageDirection.PREV
            )
            return true
        }
        if (0 != (event.source and InputDevice.SOURCE_CLASS_JOYSTICK) &&
            event.action == MotionEvent.ACTION_MOVE
        ) {
            val yAxis = event.getAxisValue(MotionEvent.AXIS_Y)
            if (kotlin.math.abs(yAxis) > 0.5f) {
                controller.handleKeyPage(
                    if (yAxis > 0) PageDirection.NEXT else PageDirection.PREV
                )
                return true
            }
        }
        return super.onGenericMotionEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val mangaHandler = activeMangaKeyHandler
        if (!isPlaybackOverlayVisible && mangaHandler != null &&
            navRouteTracker.currentRoute is MainRouteReadManga && mangaHandler(keyCode)
        ) return true
        if (foregroundReadBookInputHandler?.onKeyDown(keyCode, event) == true) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (foregroundReadBookInputHandler?.onKeyUp(keyCode, event) == true) return true
        return super.onKeyUp(keyCode, event)
    }

    override fun setupSystemBar() {
        if (isPlaybackOverlayVisible) {
            // 配置变化重建窗口后阅读器会重新按自己的策略藏栏，播放浮层要保持在最上面。
            super.setupSystemBar()
            toggleSystemBar(true)
            return
        }
        val host = activeReadBookInputHandler as? ReadBookRouteHost
        if (host != null) {
            host.upSystemUiVisibility()
        } else {
            super.setupSystemBar()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Coroutine.async {
            BookHelp.clearInvalidCache()
        }
        if (!BuildConfig.DEBUG) {
            Backup.autoBack(this)
        }
    }

    // ===== AudioPlay.CallBack（有声书播放器路由注册，转发加载状态给当前播放器）=====

    override fun upLoading(loading: Boolean) {
        activeAudioPlayViewModel?.onLoadingChanged(loading)
    }

    override fun upLyric(lyric: String?) {
        activeAudioPlayViewModel?.onLyricChanged()
    }

    override fun upLyricP(position: Int) {
        // 歌词暂不在界面展示
    }

}

data class TextSheetData(
    val title: String,
    val content: String,
    val onDismiss: (() -> Unit)? = null,
)

class LauncherW : MainActivity()
class Launcher1 : MainActivity()
class Launcher2 : MainActivity()
class Launcher3 : MainActivity()
class Launcher4 : MainActivity()
class Launcher5 : MainActivity()
class Launcher6 : MainActivity()
class Launcher0 : MainActivity()
