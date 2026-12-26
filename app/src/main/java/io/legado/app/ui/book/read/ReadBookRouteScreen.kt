package io.legado.app.ui.book.read

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.graphics.RenderEffect
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import io.legado.app.help.config.LocalConfig
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.graphicsLayer
import io.legado.app.ui.widget.components.image.cover.BookCoverImage
import androidx.compose.material3.SnackbarDuration
import io.legado.app.ui.widget.components.MochiSnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import io.legado.app.R
import io.legado.app.constant.AppLog
import io.legado.app.constant.BookType
import io.legado.app.constant.ReadMenuBlurMode
import io.legado.app.feature.reader.ReaderBackgroundSurface
import io.legado.app.feature.reader.ReaderCanvasSurface
import io.legado.app.feature.reader.core.gesture.ReaderTapActionGrid
import io.legado.app.feature.reader.core.model.readerBackgroundAlpha
import io.legado.app.feature.reader.core.transition.ReaderPageTurnSpeed
import io.legado.app.feature.reader.core.transition.ReaderTransitionMode
import io.legado.app.feature.reader.platform.ReaderPerfTrace
import io.legado.app.domain.gateway.LabSettingsGateway
import io.legado.app.help.IntentHelp
import io.legado.app.help.ReadingLiveActivity
import io.legado.app.help.coil.CoverFileCache
import io.legado.app.help.glide.ImageLoader
import io.legado.app.model.ReadBook
import io.legado.app.model.SourceCallBack
import io.legado.app.model.translation.TranslationChapterStatus
import io.legado.app.ui.book.read.page.entities.PageDirection
import io.legado.app.ui.book.read.sheet.CastSheetVisuals
import io.legado.app.ui.book.read.sheet.LocalCastSheetVisuals
import io.legado.app.ui.book.read.sheet.ReaderBookSheetRoute
import io.legado.app.ui.book.read.sheet.ReaderBookSourceActions
import io.legado.app.ui.book.read.sheet.ReaderSearchSheetHost
import io.legado.app.ui.book.read.sheet.BookmarkBadgeSheet
import io.legado.app.ui.book.read.sheet.TextSelectMenuConfigSheet
import io.legado.app.ui.book.searchContent.SearchContentResult
import io.legado.app.ui.login.SourceLoginType
import io.legado.app.ui.main.AndroidPlatformCapabilities
import io.legado.app.ui.main.MainActivity
import io.legado.app.ui.main.readerSharedBounds
import io.legado.app.ui.replace.ReplaceEditRoute
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.takePersistablePermissionSafely
import io.legado.app.utils.toastOnUi
import io.legado.app.ui.theme.MochiToastBridge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds


interface ReadBookRouteHost {

    val isInMultiWindowModeCompat: Boolean

    fun closeReadBook()

    fun previewBrightness(value: Int)

    fun upSystemUiVisibility()

    fun upSystemUiVisibility(
        isInMultiWindow: Boolean,
        toolBarHide: Boolean,
    )
}

/**
 * Narrow interface for hardware input delegation from Activity.
 * MainActivity holds this instead of the full bridge/controller.
 */
interface ReadBookInputHandler {
    fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean
    fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean
    fun mouseWheelPage(direction: PageDirection)
    fun handleKeyPage(direction: PageDirection, longPress: Boolean = false)
    fun toggleMenu()
}

/**
 * Outer wrapper for ReadBookScreen — handles system UI state sync
 * and ActivityResult launcher registration.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ReadBookRouteScreen(
    viewModel: ReadBookViewModel,
    readerSessionViewModel: ReaderSessionViewModel,
    host: ReadBookRouteHost,
    controller: ReadBookController,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
    isTopRoute: Boolean = true,
    onEffectsReady: () -> Unit = {},
    onOpenSearch: (word: String?, bookUrl: String, autoFocus: Boolean) -> Unit = { _, _, _ -> },
    onOpenBookInfo: (name: String, author: String, bookUrl: String) -> Unit,
    /** 阅读菜单「知识」页下钻到人物 / 关系详情 / 世界知识条目 / 剧情事件列表；null 时退回书籍详情页。 */
    onOpenBookCharacter: ((bookUrl: String, characterId: String) -> Unit)? = null,
    onOpenBookRelation: ((bookUrl: String, relationId: String) -> Unit)? = null,
    onOpenBookKnowledge: ((bookUrl: String, entryId: String) -> Unit)? = null,
    onOpenBookEventList: ((bookUrl: String) -> Unit)? = null,
    onOpenToc: (bookUrl: String, initialPage: Int) -> Unit,
    /** 「本地目录规则」：菜单入口打开规则预览页；应用结果由宿主的书页结果通道回灌。 */
    onOpenTocRulePreview: (bookUrl: String, tocRegex: String?) -> Unit = { _, _ -> },
    onOpenReplaceRule: (bookUrl: String?, editor: ReplaceEditRoute?) -> Unit,
    onOpenVoiceCasting: (bookUrl: String) -> Unit = {},
    onOpenAiChat: (
        bookUrl: String?,
        bookName: String?,
        bookAuthor: String?,
        chapterIndex: Int?,
        chapterTitle: String?,
    ) -> Unit = { _, _, _, _, _ -> },
    onOpenReadAloudSubPage: (ReadAloudSubPage) -> Unit = {},
    onOpenTtsEnginesAndVoices: () -> Unit = {},
    onOpenTtsCache: () -> Unit = {},
    onOpenSourceEdit: (sourceUrl: String) -> Unit,
    onNavigateBack: () -> Boolean = { true },
    /** 导航栈里阅读页下面还有别的目的地：只有这时才可能让 NavDisplay 自己演预测性返回。 */
    allowPredictiveExit: Boolean = false,
    /** 打开气泡管理页：由导航宿主 push，返回时回到阅读界面。 */
    onOpenBubbleManage: () -> Unit = {},
) {
    // 归因定界：与末尾 compose.screen.end 成对。若首帧 `Compose:recompose` 里出现
    // begin 之前的空档，说明那部分耗时在本屏之外（导航宿主 / 共享转场层）。
    ReaderPerfTrace.marker("compose.screen.begin")
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val readPreferences by viewModel.readPreferences.collectAsStateWithLifecycle()
    val markingState by viewModel.markingState.collectAsStateWithLifecycle()
    val readerRenderState by readerSessionViewModel.uiState.collectAsStateWithLifecycle()
    val readerPageWindow = readerRenderState.pageWindow
    val readerPaginationError = readerRenderState.paginationError
    val readerBackground = readerRenderState.background
    val localDensity = LocalDensity.current
    val density = localDensity.density
    // 正文避让是配置驱动的（ReaderContentAvoidancePolicy，对照原版 PageView 占位 View）：
    // 菜单开关翻转系统栏可见性时，本 padding 保持恒定，正文不随 overlay 重排。
    val readerSystemBarInsets = rememberReaderSystemBarInsets()
    val readerContentPadding = ReaderContentAvoidancePolicy.padding(
        insets = readerSystemBarInsets,
        hideStatusBar = readPreferences.hideStatusBar,
        hideNavigationBar = readPreferences.hideNavigationBar,
        paddingDisplayCutouts = readPreferences.paddingDisplayCutouts,
        inMultiWindow = controller.isInMultiWindowModeCompat,
    )
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val labSettingsGateway = org.koin.compose.koinInject<LabSettingsGateway>()
    val labSettings by labSettingsGateway.settings.collectAsStateWithLifecycle(
        initialValue = labSettingsGateway.currentSettings
    )
    val appUiConfiguration = LocalAppUiConfiguration.current
    val isDarkTheme = appUiConfiguration.isDarkTheme
    val isEInkMode = appUiConfiguration.theme.appTheme == "4"
    val liveBook = state.book
    var liveActivityCover by remember(liveBook?.bookUrl) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    LaunchedEffect(liveBook?.bookUrl, liveBook?.getDisplayCover()) {
        val path = liveBook?.getDisplayCover()
        liveActivityCover = if (liveBook == null) null else withContext(Dispatchers.IO) {
            runCatching {
                // 与桌面组件一致：先命中按 bookUrl 落盘的封面缓存，避免网络封面缺请求头取不到。
                val cached = CoverFileCache.readByBookUrl(liveBook.bookUrl)?.absolutePath
                val model = cached ?: path
                if (model == null) return@runCatching null
                ImageLoader.loadBitmap(context, model)
                    .centerCrop()
                    .submit(192, 256)
                    .get(5, java.util.concurrent.TimeUnit.SECONDS)
            }.getOrNull()
        }
    }
    LaunchedEffect(
        labSettings.readingLiveActivity,
        labSettings.readingLiveActivityCompactProgress,
        liveBook?.bookUrl,
        liveBook?.durChapterIndex,
        liveBook?.totalChapterNum,
        liveActivityCover,
    ) {
        if (!labSettings.readingLiveActivity) {
            ReadingLiveActivity.cancel(context)
            return@LaunchedEffect
        }
        liveBook?.let {
            ReadingLiveActivity.show(
                context = context,
                book = it,
                cover = liveActivityCover,
                compactProgress = labSettings.readingLiveActivityCompactProgress,
            )
        }
    }
    DisposableEffect(liveBook?.bookUrl) {
        onDispose { ReadingLiveActivity.cancel(context) }
    }
    val eyeProtectionActive = rememberEyeProtectionActive(
        enabled = state.eyeProtection.enabled,
        autoNight = state.eyeProtection.autoNight,
        isDark = isDarkTheme,
        schedule = state.eyeProtection.schedule,
        startTime = state.eyeProtection.startTime,
        endTime = state.eyeProtection.endTime,
    )
    val effectsReady = remember(viewModel) { CompletableDeferred<Unit>() }
    // 阅读页全文搜索改为 sheet 呈现，避免整屏二级页跳转的生硬切换。
    var readerSearchVisible by remember { mutableStateOf(false) }
    var readerSearchWord by remember { mutableStateOf<String?>(null) }
    val menuBackdrop = rememberLayerBackdrop()
    val selectionBackdrop = if (LegadoTheme.composeEngine == ComposeEngine.Miuix &&
        appUiConfiguration.theme.useHyperOs4Components &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
        val layer = rememberGraphicsLayer()
        remember(layer) { ReaderSelectionBackdrop(layer) }
    } else null
    val selectionMenuState = controller.textMenuState.collectAsStateWithLifecycle()
    val menuHazeState = remember { HazeState() }
    val useMenuHazeSource = state.menuConfig.readMenuTopBarBlurMode == ReadMenuBlurMode.Haze ||
            state.menuConfig.readMenuBottomBarBlurMode == ReadMenuBlurMode.Haze ||
            (
                    !state.menuConfig.readMenuFloatingBottomBar ||
                    !state.menuConfig.readMenuFloatingMenu
                    ) && state.menuConfig.readMenuBottomBarBlurMode == ReadMenuBlurMode.LiquidGlass
    val canHandleBack = isTopRoute

    // 「返回」在这里有两种归属：
    // 1. 需要先关一层（弹窗 / sheet / 搜索结果 / 自动翻页 / 菜单内层）、朗读中、或这本书还没进书架
    //    —— 自己吃掉，行为与以前完全一致；
    // 2. 纯粹的「退出阅读页」—— 不吃，交给 NavDisplay 的 NavigationBackHandler，
    //    它会用可寻址转场逐帧 seek，整页 ↔ 书架封面那块共享元素就跟着手指进度缩回去，
    //    而不是等手指松开才开始播。栈里只剩阅读页时没有可返回的场景，仍然自己处理。
    val canPredictiveExit = canHandleBack &&
            allowPredictiveExit &&
            state.inBookshelf &&
            !ReaderJumpOriginStore.hasPending(state.book?.bookUrl) &&
            state.activeDialog == null &&
            state.activeSheet == null &&
            !state.isShowingSearchResult &&
            !state.isAutoPage &&
            !state.menuState.canNavigateBack &&
            !state.menuVisible &&
            !state.isReadAloudRunning

    var isDismissed by remember { mutableStateOf(false) }

    val performExit: () -> Boolean = {
        if (isDismissed) {
            true
        } else {
            onNavigateBack().also { popped ->
                if (popped) isDismissed = true
            }
        }
    }

    val requestClose: () -> Unit = {
        if (!isDismissed) {
            viewModel.onIntent(ReadBookIntent.CloseReadBook())
        }
    }

    BackHandler(enabled = canHandleBack && !canPredictiveExit) {
        when {
            state.activeDialog != null -> viewModel.onIntent(ReadBookIntent.DismissDialog)
            state.activeSheet != null -> viewModel.onIntent(ReadBookIntent.DismissSheet)
            state.isShowingSearchResult -> viewModel.onIntent(ReadBookIntent.ExitSearch)
            state.isAutoPage -> viewModel.onIntent(ReadBookIntent.StopAutoPage)
            state.menuState.canNavigateBack -> viewModel.onIntent(ReadBookIntent.ReadMenuBack)
            else -> requestClose()
        }
    }

    DisposableEffect(controller) {
        controller.onComposeRendererAttached()
        ReadSessionPresence.enter()
        onDispose {
            ReadSessionPresence.exit()
            controller.onComposeRendererDetached()
            controller.clearAppThemeOverride()
        }
    }

    LaunchedEffect(viewModel, controller, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.readAloudProgress.collect { position ->
                position?.let(controller::updateReadAloudProgress)
            }
        }
    }

    // ── ActivityResult Launchers ──────────────────────────────────────

    val fontFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let {
            it.takePersistablePermissionSafely(context)
            viewModel.onIntent(ReadBookIntent.FontFolderSelected(it))
        }
    }

    val booksDirPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let {
            it.takePersistablePermissionSafely(context)
            viewModel.onIntent(ReadBookIntent.BooksDirSelected(it))
        }
    }

    val readStyleImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.onIntent(ReadBookIntent.ReadStyleImageSelected(it)) }
    }

    var pendingReadStyleImageIsNight by remember { mutableStateOf(false) }
    val readStyleImagePickerForMode = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            viewModel.onIntent(ReadBookIntent.ReadStyleImageSelectedForMode(it, pendingReadStyleImageIsNight))
        }
    }

    // AI 对话改为阅读页底部 sheet：打开后不离开正文，划词「问 AI」可预填选中文本。
    var readerAiChatRequest by remember { mutableStateOf<ReaderAiChatRequest?>(null) }
    val launchReadStyleFilePicker = rememberReadStyleFilePickers(viewModel::onIntent)

    var pendingMenuCustomIconId by remember { mutableStateOf<String?>(null) }
    val menuCustomIconPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val id = pendingMenuCustomIconId
        pendingMenuCustomIconId = null
        if (id != null && uri != null) {
            viewModel.onIntent(ReadBookIntent.SaveMenuCustomIcon(id, uri))
        }
    }

    var pendingTitleBarCustomIconId by remember { mutableStateOf<String?>(null) }
    val titleBarCustomIconPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val id = pendingTitleBarCustomIconId
        pendingTitleBarCustomIconId = null
        if (id != null && uri != null) {
            viewModel.onIntent(ReadBookIntent.SaveTitleBarCustomIcon(id, uri))
        }
    }

    val bookmarkBadgeImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.onIntent(ReadBookIntent.BookmarkBadgeImageSelected(it)) }
    }
    var bookmarkBadgeSheetVisible by remember { mutableStateOf(false) }

    val importHighlightRulePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.onIntent(ReadBookIntent.HighlightRuleImportFileSelected(it)) }
    }

    val exportHighlightRulePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.onIntent(ReadBookIntent.ExportHighlightRulesToFile(it)) }
    }

    val currentOpenBookInfo by rememberUpdatedState(onOpenBookInfo)
    val currentOpenSourceEdit by rememberUpdatedState(onOpenSourceEdit)

    AutoSuggestDayNightObserver(
        viewModel = viewModel,
        autoSuggestDayNight = readPreferences.autoSuggestDayNight,
        lifecycleOwner = lifecycleOwner,
    )

    // ── Effect collection: route handles launcher effects, rest goes to bridge ──

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects
                .onSubscription {
                    if (effectsReady.complete(Unit)) {
                        onEffectsReady()
                    }
                }
                .collect { effect ->
                    try {
                        when (effect) {
                            // Launcher-dependent effects — handled directly by route
                            is ReadBookEffect.OpenSourceEdit -> {
                                currentOpenSourceEdit(effect.sourceUrl)
                            }
                            is ReadBookEffect.OpenChapterList -> {
                                onOpenToc(effect.bookUrl, 0)
                            }
                            is ReadBookEffect.OpenBookInfo -> {
                                currentOpenBookInfo(effect.name, effect.author, effect.bookUrl)
                            }
                            is ReadBookEffect.ShowLogin -> {
                                context.startActivity(
                                    MainActivity.createSourceLoginIntent(
                                        context,
                                        SourceLoginType.ReadingBook
                                    )
                                )
                            }
                            is ReadBookEffect.OpenWebView -> {
                                context.startActivity(
                                    MainActivity.createWebViewIntent(
                                        context, effect.title, effect.url, effect.sourceOrigin,
                                        effect.sourceName, effect.sourceType, html = effect.html,
                                    )
                                )
                            }
                            is ReadBookEffect.RunSourceCustomButton -> {
                                (context as? AppCompatActivity)?.let { activity ->
                                    SourceCallBack.callBackBtn(
                                        activity,
                                        effect.event,
                                        effect.source,
                                        effect.book,
                                        effect.chapter,
                                        BookType.text,
                                    )
                                }
                            }
                            is ReadBookEffect.OpenSearch -> {
                                readerSearchWord = effect.word
                                readerSearchVisible = true
                            }
                            is ReadBookEffect.OpenBookVoiceCasting -> {
                                onOpenVoiceCasting(effect.bookUrl)
                            }
                            is ReadBookEffect.OpenAiChat -> {
                                readerAiChatRequest = ReaderAiChatRequest(
                                    bookUrl = effect.bookUrl,
                                    bookName = effect.bookName,
                                    bookAuthor = effect.bookAuthor,
                                    chapterIndex = effect.chapterIndex,
                                    chapterTitle = effect.chapterTitle,
                                    initialDraft = effect.initialInput,
                                )
                            }
                            is ReadBookEffect.OpenReadAloudSubPage -> {
                                onOpenReadAloudSubPage(effect.page)
                            }
                            ReadBookEffect.OpenTtsEnginesAndVoices -> onOpenTtsEnginesAndVoices()
                            ReadBookEffect.OpenTtsCache -> onOpenTtsCache()
                            is ReadBookEffect.MenuSettingReplace -> {
                                onOpenReplaceRule(ReadBook.book?.bookUrl, null)
                            }
                            is ReadBookEffect.TextActionReplace -> {
                                val scopes = arrayListOf<String>()
                                effect.bookName?.let { scopes.add(it) }
                                effect.bookSourceUrl?.let { scopes.add(it) }
                                val text = effect.text.lineSequence().map { it.trim() }.joinToString("\n")
                                val editRoute = ReplaceEditRoute(
                                    id = -1, pattern = text,
                                    scope = scopes.joinToString(";"),
                                    isScopeTitle = false, isScopeContent = true,
                                )
                                onOpenReplaceRule(ReadBook.book?.bookUrl, editRoute)
                            }
                            is ReadBookEffect.OpenReplaceEditor -> {
                                val editRoute = ReplaceEditRoute(id = effect.id, pattern = effect.pattern)
                                onOpenReplaceRule(ReadBook.book?.bookUrl, editRoute)
                            }
                            is ReadBookEffect.MenuTocRegex -> {
                                onOpenTocRulePreview(effect.bookUrl, effect.tocRegex)
                            }
                            is ReadBookEffect.OpenFontFolderPicker -> {
                                fontFolderPicker.launch(null)
                            }
                            is ReadBookEffect.OpenBooksDirPicker -> {
                                booksDirPicker.launch(null)
                            }
                            is ReadBookEffect.OpenReadStyleImagePicker -> {
                                readStyleImagePicker.launch("image/*")
                            }
                            is ReadBookEffect.OpenReadStyleImagePickerForMode -> {
                                pendingReadStyleImageIsNight = effect.isNight
                                readStyleImagePickerForMode.launch("image/*")
                            }
                            is ReadBookEffect.OpenReadStyleImport,
                            is ReadBookEffect.OpenReadStyleImportAsNew,
                            is ReadBookEffect.OpenReadStyleExport,
                            is ReadBookEffect.OpenReadStyleConfigsExport ->
                                launchReadStyleFilePicker(effect)
                            is ReadBookEffect.OpenMenuCustomIconPicker -> {
                                pendingMenuCustomIconId = effect.id
                                menuCustomIconPicker.launch("image/*")
                            }
                            is ReadBookEffect.OpenTitleBarCustomIconPicker -> {
                                pendingTitleBarCustomIconId = effect.id
                                titleBarCustomIconPicker.launch("image/*")
                            }
                            is ReadBookEffect.OpenSystemTtsSettings -> {
                                IntentHelp.openTTSSetting()
                            }
                            is ReadBookEffect.TtsCacheCleared -> {
                                context.toastOnUi(effect.message)
                            }
                            is ReadBookEffect.ShowMochiToast -> {
                                val shown = MochiToastBridge.showAchievement(
                                    title = effect.title,
                                    subtitle = null,
                                    iconName = effect.iconName,
                                    durationMillis = 1_800L,
                                )
                                if (!shown) context.toastOnUi(effect.title)
                            }
                            is ReadBookEffect.OpenHighlightRuleImportPicker -> {
                                importHighlightRulePicker.launch(
                                    arrayOf(
                                        "application/json",
                                        "text/plain"
                                    )
                                )
                            }

                            is ReadBookEffect.OpenHighlightRuleExportPicker -> {
                                exportHighlightRulePicker.launch("highlightRule.json")
                            }

                            is ReadBookEffect.Finish -> {
                                if (!isDismissed) performExit()
                            }

                            // All other effects — delegate to bridge (View/Window/Activity operations)
                            else -> controller.handleEffect(effect)
                        }
                    } catch (e: Exception) {
                        AppLog.put("ReadBook effect处理异常: ${effect::class.simpleName}", e)
                    }
                }
        }
    }

    // ── System UI sync ────────────────────────────────────────────────

    LaunchedEffect(state.menuVisible) {
        host.upSystemUiVisibility(host.isInMultiWindowModeCompat, !state.menuVisible)
    }

    // ── Search result collection (from Navigation3 search route) ──────

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            SearchContentResult.results.collect { result ->
                effectsReady.await()
                if (result.bookUrl != ReadBook.book?.bookUrl) {
                    SearchContentResult.resetReplayCache()
                    return@collect
                }
                when (result) {
                    is SearchContentResult.Clear -> {
                        viewModel.onIntent(ReadBookIntent.SetSearchResults(emptyList(), 0, ""))
                        viewModel.onIntent(ReadBookIntent.ExitSearch)
                    }

                    is SearchContentResult.Result -> {
                        viewModel.onIntent(
                            ReadBookIntent.SetSearchResults(
                                result.searchResults,
                                result.index,
                                result.query
                            )
                        )
                        result.searchResults.getOrNull(result.index)?.let { searchResult ->
                            viewModel.onIntent(
                                ReadBookIntent.NavigateToSearchResult(searchResult, result.index)
                            )
                        }
                    }
                }
                SearchContentResult.resetReplayCache()
            }
        }
    }

    // ── View layer + Compose UI ───────────────────────────────────────

    var featureOverlaysInitialized by remember { mutableStateOf(false) }
    val featureOverlayRequested = state.activeSheet != null ||
        state.activeDialog != null ||
        state.pendingBookmarkTarget != null
    LaunchedEffect(featureOverlayRequested) {
        if (featureOverlayRequested) featureOverlaysInitialized = true
    }

    val firstFrameStartedAtNanos = remember(controller) {
        val requestedStart = controller.activity.intent.getLongExtra(
            EXTRA_FIRST_FRAME_STARTED_AT_NANOS,
            0L,
        )
        requestedStart.takeIf { it > 0L } ?: SystemClock.elapsedRealtimeNanos()
    }
    val loadingFrameTracker = remember(controller) {
        ReaderFirstFrameTracker(firstFrameStartedAtNanos)
    }
    val contentFrameTracker = remember(controller) {
        ReaderFirstFrameTracker(firstFrameStartedAtNanos)
    }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        loadingFrameTracker.report(ReaderStartupFramePhase.LOADING)
    }
    LaunchedEffect(isDarkTheme) {
        controller.onAppThemeChanged(isDarkTheme)
    }
    // 消息进出时重发窗口：消息页由画布按普通页渲染，画布要在 msg 变化当帧拿到它。
    LaunchedEffect(state.msg) {
        controller.onReaderMessageChanged()
    }
    val readerSnackbarHostState = remember { SnackbarHostState() }
    val useMochiToast = LegadoTheme.composeEngine == ComposeEngine.Mochi
    LaunchedEffect(controller, useMochiToast) {
        controller.composeBoundaryMessages.collect { message ->
            if (useMochiToast) {
                context.toastOnUi(message)
            } else {
                readerSnackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
            }
        }
    }
    LaunchedEffect(readerPageWindow.current?.id, readerPageWindow.current?.layoutRevision) {
        if (readerPageWindow.current != null) {
            withFrameNanos { }
            contentFrameTracker.report(ReaderStartupFramePhase.CONTENT)
        }
    }

    val backgroundType = when {
        isEInkMode -> state.styleConfig.bgTypeEInk
        isDarkTheme -> state.styleConfig.bgTypeNight
        else -> state.styleConfig.bgType
    }
    val backgroundValue = when {
        isEInkMode -> state.styleConfig.bgStrEInk
        isDarkTheme -> state.styleConfig.bgStrNight
        else -> state.styleConfig.bgStr
    }
    val usesImageBackground = backgroundType != 0
    // Only image backgrounds need a neutral placeholder independent of asynchronous color extraction.
    val readerPlaceholderColor = if (usesImageBackground) {
        LegadoTheme.colorScheme.surface
    } else {
        runCatching { Color(android.graphics.Color.parseColor(backgroundValue)) }
            .getOrDefault(if (isDarkTheme && !isEInkMode) Color.Black else Color.White)
    }
    val readerSurfaceColor = if (usesImageBackground) {
        readerBackground.meanColorArgb.takeIf { it != 0 }?.let(::Color) ?: readerPlaceholderColor
    } else readerPlaceholderColor
    val readerEntranceSettled = animatedVisibilityScope?.transition?.let { transition ->
        !transition.isRunning &&
            transition.currentState == EnterExitState.Visible &&
            transition.targetState == EnterExitState.Visible
    } ?: true
    // 从 Mochi 导航附件条进入时不把整页正文当成共享块；改为让封面直接铺满全屏，
    // 正文再从封面下面淡入，和参考视频「迷你条 → 全屏封面 → 内容」一致。
    val isAccessoryEntry = sharedCoverKey?.contains(":mochi-nav-accessory") == true
    // 退出共享元素转场时只保留一块纯色底面：整页正文、菜单和模糊层每帧都要被重新裁进
    // sharedBounds overlay，返回书架时会明显掉帧。转场开始后立刻卸掉这些重内容，
    // 让缩小中的只剩阅读页底色，封面收回仍然连续。
    val readerTransitioningOut = animatedVisibilityScope?.transition?.let { transition ->
        transition.targetState != EnterExitState.Visible
    } == true
    ReadRestReminderEffect(
        enabled = labSettings.enabled && labSettings.readRestReminder,
        intervalMinutes = labSettings.readRestReminderMinutes,
        nightEnabled = labSettings.enabled && labSettings.nightRestReminder,
        nightTime = labSettings.nightRestReminderTime,
        active = !readerTransitioningOut,
    )
    LaunchedEffect(readerEntranceSettled) {
        controller.onReaderEntranceStateChanged(readerEntranceSettled)
        if (readerEntranceSettled) viewModel.onReaderEntranceSettled()
    }
    // A chapter boundary can publish an empty window for one composition while the controller
    // swaps a simulated-page turn to its cached/placeholder successor. Keeping the last complete
    // window for that gap prevents the root reader background from becoming a visible fallback.
    var lastReadablePageWindow by remember {
        mutableStateOf(readerPageWindow.takeIf { it.current != null })
    }
    if (readerPageWindow.current != null && lastReadablePageWindow !== readerPageWindow) {
        lastReadablePageWindow = readerPageWindow
    }
    val displayedReaderPageWindow =
        readerPageWindow.takeIf { it.current != null } ?: lastReadablePageWindow
    // 消息（`state.msg`）由画布按普通页绘制：旧 View 的取页器在 `msg != null` 时整窗返回
    // 消息页（chrome 保留），所以画布不再因为 msg 隐藏。保留的上一窗只用于跨章瞬间；
    // 真正的排版失败仍要让位给可重试的错误态，不能留着过期正文。
    val hasReadablePage = displayedReaderPageWindow?.current != null &&
            readerPaginationError == null
    var firstReadablePageTraced by remember { mutableStateOf(false) }
    LaunchedEffect(hasReadablePage) {
        if (hasReadablePage && !firstReadablePageTraced) {
            firstReadablePageTraced = true
            ReaderPerfTrace.marker("surface.page-ready")
        }
    }
    val platformCapabilities =
        remember(controller) { AndroidPlatformCapabilities(controller.activity) }
    val displayConfiguration = LocalConfiguration.current
    val displayCornerRadiusPx =
        remember(displayConfiguration) { platformCapabilities.displayCornerRadiusPx }
    // 控制器自己发起的关闭（菜单里的「退出阅读」等）复用同一条退栈路径。
    SideEffect { controller.onClose = requestClose }
    // 阅读页是普通 nav3 目的地：转场是 `readerEntryMetadata` 的 600ms 交叉淡入淡出，
    // 封面飞行交给共享元素 —— 正文被当成「只裁剪、不缩放」的一块面，从封面那一格长到满屏。
    Box(
        Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
            .readerSharedBounds(
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                sharedCoverKey = sharedCoverKey.takeIf { !isAccessoryEntry },
                displayCornerRadiusPx = displayCornerRadiusPx,
                density = density,
            )
            .background(readerPlaceholderColor)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    controller.onComposeReaderViewportChanged(
                        widthPx = size.width,
                        heightPx = size.height,
                        density = density,
                        contentPadding = readerContentPadding,
                    )
                }
        ) {
            // 背景由画布自己负责：滚动模式是画布内的固定层，分页模式是每页自绘的不透明底色
            // 与背景图（`readerSurfaceColor` 不透明，根层这一遍会被整屏遮住）。画布可见时
            // 一律让出根层，否则每个翻页帧都要重画一次未压缩的全屏背景位图；画布不可见
            // （首个可读页之前、退出之后）仍由根层兜底。
            val readerCanvasVisible = hasReadablePage && !readerTransitioningOut
            val readerTransitionMode = ReaderTransitionMode.fromPageAnim(controller.pageAnim)
            // 订阅 viewport StateFlow：首次进入时 viewport 尚未就绪，旧写法 remember(...) 缓存了 false，
            // 导致双页仿真退化成单页，直到重设翻页动画触发 styleConfig 变化才恢复。
            val readerViewport by controller.layoutController.viewport.collectAsStateWithLifecycle()
            val readerDoubleColumnActive =
                remember(readerViewport, displayConfiguration, state.styleConfig) {
                    controller.composeDoubleColumnActive
                }
            if (!readerCanvasVisible && !readerTransitioningOut) {
                // 归因用：成对 marker 夹住子树，其间隔即该子树的组合耗时（都在
                // `Compose:recompose` 之内）。子系统不用 tracing 时 marker 是空操作。
                ReaderPerfTrace.marker("compose.background.begin")
                ReaderBackgroundSurface(
                    backgroundImage = readerBackground.drawable,
                    backgroundImageAlpha = readerBackgroundAlpha(state.styleConfig.bgAlpha),
                    modifier = Modifier.fillMaxSize(),
                    animateAppearance = true,
                )
                ReaderPerfTrace.marker("compose.background.end")
            }
            if (!readerTransitioningOut) {
                AnimatedVisibility(
                    visible = readerCanvasVisible,
                    enter = fadeIn(animationSpec = tween(400)),
                    exit = fadeOut(animationSpec = tween(450)),
                ) {
                ReaderPerfTrace.marker("compose.canvas.begin")
                ReaderCanvasSurface(
                    hostPages = displayedReaderPageWindow ?: readerPageWindow,
                    redrawRevision = readerRenderState.redrawRevision,
                    transitionMode = readerTransitionMode,
                    doubleColumnActive = readerDoubleColumnActive,
                    showBookGutter = readPreferences.showBookGutter,
                    pageTurnSpeed = ReaderPageTurnSpeed.fromValue(state.styleConfig.pageAnimSpeed),
                backgroundColor = readerSurfaceColor,
                backgroundImage = readerBackground.drawable,
                backgroundRevision = readerBackground.revision,
                backgroundImageAlpha = readerBackgroundAlpha(state.styleConfig.bgAlpha),
                pageTransparency = if (state.eyeProtection.transparencyEnabled) {
                    state.eyeProtection.transparency.coerceIn(0, 100) / 100f * 0.38f
                } else 0f,
                selectionColor = LegadoTheme.colorScheme.primary.copy(alpha = 0.28f),
                    selectionPreviewStyle = markingState.previewStyle,
                textAccentColor = Color(state.sheetConfig.textAccentColor),
                autoPageIndicatorColor = LegadoTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (displayedReaderPageWindow?.current?.isPlaceholder == false) {
                            Modifier.testTag("reader_content")
                        } else Modifier
                    )
                    .then(
                        if (useMenuHazeSource) {
                            Modifier.hazeSource(menuHazeState)
                        } else {
                            Modifier
                        }
                    )
                    .layerBackdrop(menuBackdrop)
                    .then(
                        if (selectionBackdrop != null) {
                            with(selectionBackdrop) { Modifier.recordReaderWhileSelecting(selectionMenuState) }
                        } else Modifier,
                    ),
                onPreviousPage = { controller.completeComposePageTurn(PageDirection.PREV) },
                onNextPage = { controller.completeComposePageTurn(PageDirection.NEXT) },
                    onPageBoundaryReached = controller::showComposePageBoundary,
                    // 翻页音效跟着翻页动作起帧就响，不等动画播完（慢半拍听着像卡了）。
                    onPageTurnStarted = controller::notifyPageTurnStarted,
                    // 放行条件读取"书中是否还有邻章"（旧 View hasNextChapter/hasPrevChapter），
                    // 而不是邻章当前是否已排版完成：两章交接期间排版批次可能还没落地。
                    hasNextChapter = controller::hasNextComposeChapter,
                    hasPreviousChapter = controller::hasPreviousComposeChapter,
                onToggleMenu = controller::showComposeActionMenu,
                onToggleBookmark = { viewModel.onIntent(ReadBookIntent.ToggleBookmark) },
                onBookmarkBadgeClick = { bookmarkBadgeSheetVisible = true },
                swipeToBookmarkEnabled = readPreferences.swipeToAddBookmark,
                hasBookmarkOnCurrentPage = controller::hasBookmarkOnComposePage,
                cachedImage = controller::cachedReaderImage,
                loadImage = controller::loadReaderImage,
                autoPageActive = state.isAutoPage,
                autoPagePaused = state.menuVisible,
                autoReadSpeedSeconds = readPreferences.autoReadSpeed,
                isEInkMode = isEInkMode,
                onAutoPageStop = controller::stopAutoPage,
                onShowSelectionMenu = controller::showComposeTextActionMenu,
                onDismissSelectionMenu = controller::dismissTextActionMenu,
                onTurnToSelectionPage = { controller.completeComposePageTurn(PageDirection.NEXT, it) },
                onElementClick = controller::onComposeReaderElementClick,
                onElementLongPress = controller::onComposeReaderElementLongPress,
                selectionEnabled = readPreferences.selectText,
                selectionHapticsEnabled = readPreferences.selectVibrator,
                tapActionGrid = ReaderTapActionGrid.fromLegacyValues(
                    readPreferences.clickActionTL,
                    readPreferences.clickActionTC,
                    readPreferences.clickActionTR,
                    readPreferences.clickActionML,
                    readPreferences.clickActionMC,
                    readPreferences.clickActionMR,
                    readPreferences.clickActionBL,
                    readPreferences.clickActionBC,
                    readPreferences.clickActionBR,
                ),
                onTapAction = controller::onComposeTapAction,
                onReaderInteraction = controller::screenOffTimerStart,
                configuredTouchSlopPx = readPreferences.pageTouchSlop,
                noAnimationScrollPage = readPreferences.noAnimScrollPage,
                externalPageTurns = controller.composePageTurns,
                externalSelectionCancels = controller.composeSelectionCancels,
                externalSelectionExtensions = controller.composeSelectionExtensions,
                    externalSelections = controller.composeSelections,
                    onVisibleBodyTextPositionProvider = controller::setComposeVisibleBodyTextPositionProvider,
                )
                ReaderPerfTrace.marker("compose.canvas.end")
                }
            }
            AnimatedVisibility(
                // 旧 View 把消息画成页（chrome 保留）；只有画布无从成页（还没有窗口/视口）
                // 或排版失败需要重试入口时，才退回外层浮层。
                visible = !readerTransitioningOut && readerEntranceSettled && (
                        readerPaginationError != null || (state.msg != null && !hasReadablePage)
                        ),
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300)),
            ) {
                val message = state.msg ?: stringResource(R.string.load_error_retry)
                val retryable = state.msg == null && readerPaginationError != null
                val retryLabel = stringResource(R.string.dynamic_click_retry)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (retryable) {
                                Modifier.clickable(
                                    role = Role.Button,
                                    onClickLabel = retryLabel,
                                    onClick = controller::retryComposeReaderPagination,
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = if (retryable) "$message\n$retryLabel" else message,
                        color = LegadoTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            // 触边界提示：Mochi 主题走根部的 MochiToastHost；其他主题保留 Snackbar。
            // 重复由控制器侧 1.5s 抑制窗口挡掉。
            if (!useMochiToast) {
                MochiSnackbarHost(
                    hostState = readerSnackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
        ReaderPerfTrace.marker("compose.chrome.begin")
        if (!readerTransitioningOut) ReadBookColorTheme(
            styleConfig = state.styleConfig,
            preferences = readPreferences,
            isDarkTheme = isDarkTheme,
            showSliderTicks = state.menuConfig.readMenuSliderShowTicks,
        ) {
            ReadBookMenuBar(
                state = state,
                preferences = readPreferences,
                eyeProtectionActive = eyeProtectionActive,
                onIntent = { intent ->
                    if (intent !is ReadBookIntent.SkipToPage ||
                        !controller.seekComposeChapterPage(intent.pageIndex)
                    ) {
                        viewModel.onIntent(intent)
                    }
                },
                onBrightnessPreview = host::previewBrightness,
                backdrop = menuBackdrop,
                hazeState = if (useMenuHazeSource) menuHazeState else null,
                seekState = viewModel.seekState,
                onOpenTextSelectMenuConfig = {
                    viewModel.onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.TextSelectMenuConfig))
                },
                onPickBookmarkBadgeImage = { bookmarkBadgeImagePicker.launch("image/*") },
                onResetBookmarkBadge = {
                    viewModel.onIntent(ReadBookIntent.ClearBookmarkBadgeImage)
                },
            )
            ReadBookSearchBar(state = state, onIntent = viewModel::onIntent)
            ReadBookFloatingActionBar(
                state = state,
                onIntent = viewModel::onIntent,
                seekState = viewModel.seekState,
            )
            AnimatedVisibility(
                visible = state.translationStatus == TranslationChapterStatus.Thinking,
                enter = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.88f),
                exit = fadeOut(tween(140)) + scaleOut(tween(180), targetScale = 0.88f),
            ) {
                TranslationThinkingCapsule()
            }
            if (featureOverlaysInitialized) {
                // 正文内新做的悬浮窗（分配角色 / 分配表 / AI 分配 / 背景音乐 / 听书下载）用底栏
                // 同一份模糊与玻璃数据源；消费方是 CastSheetCard 里的 LocalCastSheetVisuals。
                CompositionLocalProvider(
                    LocalCastSheetVisuals provides CastSheetVisuals(
                        backdrop = menuBackdrop,
                        hazeState = menuHazeState.takeIf { useMenuHazeSource },
                    ),
                ) {
                    ReadBookOverlayRoute(
                        viewModel = viewModel,
                        state = state,
                        preferences = readPreferences,
                        sheetsVisible = isTopRoute,
                        onOpenBubbleManage = onOpenBubbleManage,
                        additionalSheetContent = { sheet, visible, dismissSheet ->
                            when (sheet) {
                                is ReadBookSheet.BookNavigation -> {
                                    // book 尚未投影时不组合目录面板：否则会用空 bookUrl 创建
                                    // TocViewModel 并发 LoadBook("")，book 到达后 key 变化再
                                    // 重建 VM。宿主内存 Book 同时直接下传，目录不再只靠
                                    // books 表查询拿书籍信息（与顶栏更多菜单同源）。
                                    val bookUrl = state.book?.bookUrl.orEmpty()
                                    if (bookUrl.isNotEmpty()) ReaderBookSheetRoute(
                                        show = visible,
                                        bookUrl = bookUrl,
                                        book = state.book,
                                        initialTab = sheet.initialTab,
                                        onEditLocalTocRule = { regex ->
                                            state.book?.bookUrl?.let {
                                                onOpenTocRulePreview(
                                                    it,
                                                    regex
                                                )
                                            }
                                        },
                                        onDismissRequest = dismissSheet,
                                        onSearchFullText = { word ->
                                            dismissSheet()
                                            readerSearchWord = word
                                            readerSearchVisible = true
                                        },
                                        onChapterClick = { index, chapterPos ->
                                            dismissSheet()
                                            viewModel.onIntent(
                                                ReadBookIntent.OpenChapterResult(
                                                    index,
                                                    chapterPos
                                                )
                                            )
                                        },
                                        onBookmarkNavigate = { bookmark ->
                                            viewModel.onIntent(
                                                ReadBookIntent.NavigateToBookmark(
                                                    bookmark
                                                )
                                            )
                                        },
                                        onMarkingNavigate = { item ->
                                            viewModel.onIntent(
                                                ReadBookIntent.NavigateToMarking(
                                                    marking = item.raw,
                                                )
                                            )
                                        },
                                        onMarkingEdit = { markingId ->
                                            viewModel.onIntent(ReadBookIntent.EditMarking(markingId))
                                        },
                                        onOpenFullBookInfo = {
                                            state.book?.let { book ->
                                                dismissSheet()
                                                onOpenBookInfo(book.name, book.author, book.bookUrl)
                                            }
                                        },
                                        onOpenFullToc = { page ->
                                            dismissSheet()
                                            state.book?.bookUrl?.let { onOpenToc(it, page) }
                                        },
                                        onOpenBookCharacter = { bookUrl, characterId ->
                                            // 保持信息 sheet 的打开状态，从详情页返回阅读时直接恢复原 sheet。
                                            onOpenBookCharacter?.invoke(bookUrl, characterId)
                                        },
                                        onOpenBookRelation = { bookUrl, relationId ->
                                            onOpenBookRelation?.invoke(bookUrl, relationId)
                                        },
                                        onOpenBookKnowledge = { bookUrl, entryId ->
                                            onOpenBookKnowledge?.invoke(bookUrl, entryId)
                                        },
                                        onOpenBookEventList = { bookUrl ->
                                            onOpenBookEventList?.invoke(bookUrl)
                                        },
                                        onTabChanged = { tab ->
                                            viewModel.onIntent(
                                                ReadBookIntent.UpdateBookNavigationTab(tab)
                                            )
                                        },
                                        bookSource = state.bookSource,
                                        onOpenChapterUrl = { viewModel.onIntent(ReadBookIntent.OpenChapterUrl) },
                                        onToggleReadUrlInBrowser = {
                                            viewModel.onIntent(ReadBookIntent.ToggleReadUrlInBrowser)
                                        },
                                        sourceActions = ReaderBookSourceActions(
                                            onLogin = { viewModel.onIntent(ReadBookIntent.ShowLogin) },
                                            onPay = { viewModel.onIntent(ReadBookIntent.PayAction) },
                                            onEdit = { viewModel.onIntent(ReadBookIntent.OpenSourceEdit) },
                                            onDisable = { viewModel.onIntent(ReadBookIntent.DisableSource) },
                                        ),
                                        chapterPayable = state.chapterPayable,
                                    )
                                }

                                ReadBookSheet.TextSelectMenuConfig -> {
                                    var configItems by remember {
                                        mutableStateOf<List<ActionMenuItem>>(
                                            emptyList()
                                        )
                                    }
                                    LaunchedEffect(visible) {
                                        if (visible) {
                                            configItems = controller.getActionMenuItems()
                                        } else {
                                            configItems = emptyList()
                                        }
                                    }
                                    TextSelectMenuConfigSheet(
                                        show = visible,
                                        items = configItems,
                                        expandTextMenu = readPreferences.expandTextMenu,
                                        showSelectMenuIcon = readPreferences.showSelectMenuIcon,
                                        onExpandTextMenuChange = {
                                            viewModel.onIntent(
                                                ReadBookIntent.UpdateConfig(
                                                    ConfigUpdate.ExpandTextMenu(it)
                                                )
                                            )
                                        },
                                        onShowSelectMenuIconChange = {
                                            viewModel.onIntent(
                                                ReadBookIntent.UpdateConfig(
                                                    ConfigUpdate.ShowSelectMenuIcon(it)
                                                )
                                            )
                                            controller.refreshActionMenuItems()
                                        },
                                        onDismissRequest = dismissSheet,
                                        onSaved = { items -> controller.saveMenuConfig(items) }
                                    )
                                }

                                else -> Unit
                            }
                        },
                        onOpenTextSelectMenuConfig = {
                            viewModel.onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.TextSelectMenuConfig))
                        },
                        onPickBookmarkBadgeImage = { bookmarkBadgeImagePicker.launch("image/*") },
                        onResetBookmarkBadge = {
                            viewModel.onIntent(ReadBookIntent.ClearBookmarkBadgeImage)
                        },
                    )
                }
            }
            ReaderPerfTrace.marker("compose.selection.begin")
            CompositionLocalProvider(
                LocalReaderSelectionBackdrop provides selectionBackdrop.takeIf { hasReadablePage },
            ) {
                ReaderTextSelectionOverlay(
                    controller = controller,
                    viewModel = viewModel,
                    textMenuState = selectionMenuState,
                    expandTextMenu = readPreferences.expandTextMenu,
                    showSelectMenuIcon = readPreferences.showSelectMenuIcon,
                    lastMarkingStyle = readPreferences.lastMarkingStyle,
                    onOpenManage = {
                        viewModel.onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.TextSelectMenuConfig))
                    },
                )
            }
            ReaderPerfTrace.marker("compose.selection.end")
        }
        ReaderPerfTrace.marker("compose.chrome.end")
        if (readerSearchVisible) {
            state.book?.bookUrl?.let { bookUrl ->
                ReaderSearchSheetHost(
                    bookUrl = bookUrl,
                    searchWord = readerSearchWord,
                    autoFocus = false,
                    onDismiss = { readerSearchVisible = false },
                )
            }
        }

        if (bookmarkBadgeSheetVisible) {
            val badgeImages = buildList {
                readPreferences.bookmarkBadgeImages.lineSequence()
                    .map(String::trim)
                    .filter(String::isNotBlank)
                    .forEach(::add)
                readPreferences.bookmarkBadgeImage.takeIf(String::isNotBlank)?.let { image ->
                    if (image !in this) add(image)
                }
            }
            BookmarkBadgeSheet(
                show = true,
                images = badgeImages,
                onDismissRequest = { bookmarkBadgeSheetVisible = false },
                onAddImage = { bookmarkBadgeImagePicker.launch("image/*") },
                onRemoveImage = { viewModel.onIntent(ReadBookIntent.RemoveBookmarkBadgeImage(it)) },
            )
        }

        // 附件条进入的封面层：共享元素从 36×48 的那一格长到满屏（Crop），
        // 展开完成后封面再淡出，露出已经在下面铺好的正文。
        if (
            isAccessoryEntry &&
            sharedTransitionScope != null &&
            animatedVisibilityScope != null
        ) {
            // 初始帧必须是封面；等处内转场结束后再淡出，避免首帧就露出正文。
            // 退出时反向淡入同一层共享封面，让封面从满屏收回附件条。
            var accessoryCoverRevealed by remember { mutableStateOf(false) }
            val exiting = animatedVisibilityScope.transition.targetState != EnterExitState.Visible
            LaunchedEffect(readerEntranceSettled) {
                if (readerEntranceSettled && !accessoryCoverRevealed) {
                    delay(120)
                    accessoryCoverRevealed = true
                }
            }
            val coverAlpha by animateFloatAsState(
                targetValue = if (exiting || !accessoryCoverRevealed) 1f else 0f,
                animationSpec = tween(durationMillis = if (exiting) 120 else 260),
                label = "AccessoryEntryCover",
            )
            val book = state.book
            if (book != null) {
                BookCoverImage(
                    name = book.name,
                    author = book.author,
                    path = book.getDisplayCover(),
                    sourceOrigin = book.origin,
                    bookUrl = book.bookUrl,
                    preferCache = true,
                    showLoadingPlaceholder = false,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    sharedCoverKey = sharedCoverKey,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = coverAlpha },
                )
            }
        }

        readerAiChatRequest?.let { request ->
            ReaderAiChatSheet(
                request = request,
                onDismiss = { readerAiChatRequest = null },
                onOpenBookInfo = { name, author, bookUrl ->
                    readerAiChatRequest = null
                    onOpenBookInfo(name, author, bookUrl)
                },
            )
        }
    }
    ReaderPerfTrace.marker("compose.screen.end")
}

/**
 * 采样系统栏与刘海的原始尺寸（px），供 [ReaderContentAvoidancePolicy] 做配置驱动避让。
 * 状态栏/导航栏走 getInsetsIgnoringVisibility——系统栏隐藏或显隐动画期间同样返回真实
 * 高度（对照 shutiao 的事件化采样），菜单开关不改变采样值；刘海取当前 dispatch 值。
 * GlobalLayout 采样 + data class 去重：稳态零重组，仅屏幕形状/配置变化写回。
 */
@Composable
private fun rememberReaderSystemBarInsets(): ReaderContentAvoidancePolicy.SystemBarInsets {
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    var barInsets by remember(configuration) {
        mutableStateOf(sampleReaderSystemBarInsets(view))
    }
    DisposableEffect(view, configuration) {
        val observer = ViewTreeObserver.OnGlobalLayoutListener {
            barInsets = sampleReaderSystemBarInsets(view)
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(observer)
        onDispose { view.viewTreeObserver.removeOnGlobalLayoutListener(observer) }
    }
    return barInsets
}

private fun sampleReaderSystemBarInsets(
    view: View,
): ReaderContentAvoidancePolicy.SystemBarInsets {
    val rootInsets = ViewCompat.getRootWindowInsets(view)
    val cutout = rootInsets?.getInsets(WindowInsetsCompat.Type.displayCutout())
    val navigationBar = rootInsets?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
    return ReaderContentAvoidancePolicy.SystemBarInsets(
        statusBarTopPx = rootInsets
            ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars())?.top ?: 0,
        navigationBarBottomPx = navigationBar?.bottom ?: 0,
        cutoutLeftPx = cutout?.left ?: 0,
        cutoutTopPx = cutout?.top ?: 0,
        cutoutRightPx = cutout?.right ?: 0,
        cutoutBottomPx = cutout?.bottom ?: 0,
        navigationBarLeftPx = navigationBar?.left ?: 0,
        navigationBarRightPx = navigationBar?.right ?: 0,
    )
}

@Composable
private fun ReaderTextSelectionOverlay(
    controller: ReadBookController,
    viewModel: ReadBookViewModel,
    textMenuState: State<TextMenuState?>,
    expandTextMenu: Boolean,
    showSelectMenuIcon: Boolean,
    lastMarkingStyle: String,
    onOpenManage: () -> Unit,
) {
    val markingState by viewModel.markingState.collectAsStateWithLifecycle()
    val currentMenuState = textMenuState.value
    if (markingState.inlineMode && currentMenuState != null) {
        MarkingSelectionMenu(
            menuState = currentMenuState,
            state = markingState,
            lastMarkingStyle = lastMarkingStyle,
            onDismiss = controller::onMenuActionFinally,
            onApply = { style, note ->
                viewModel.onIntent(ReadBookIntent.ApplyQuickMarking(style, note))
            },
            onDelete = {
                viewModel.onIntent(ReadBookIntent.DeleteMarking)
                controller.onMenuActionFinally()
            },
        )
    } else {
        TextActionSelectionMenu(
            menuState = currentMenuState,
            expandTextMenu = expandTextMenu,
            showSelectMenuIcon = showSelectMenuIcon,
            onDismiss = controller::dismissTextActionMenu,
            onItemClick = controller::onTextMenuItemClick,
            onOpenQuickMarking = controller::openQuickMarking,
            onOpenManage = {
                controller.dismissTextActionMenu()
                onOpenManage()
            },
        )
    }
}


@Composable
private fun AutoSuggestDayNightObserver(
    viewModel: ReadBookViewModel,
    autoSuggestDayNight: Boolean,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
) {
    val context = LocalContext.current
    LaunchedEffect(autoSuggestDayNight) {
        if (!autoSuggestDayNight) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
            if (sensorManager != null && lightSensor != null) {
                while (isActive) {
                    if (!viewModel.isDayNightSwitchCoolingDown()) {
                        val finalLux = AtomicReference<Float?>(null)
                        val listener = object : SensorEventListener {
                            override fun onSensorChanged(event: SensorEvent?) {
                                event?.values?.firstOrNull()?.let { lux ->
                                    finalLux.set(lux)
                                }
                            }

                            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                        }
                        try {
                            sensorManager.registerListener(
                                listener,
                                lightSensor,
                                SensorManager.SENSOR_DELAY_NORMAL
                            )
                            delay(1.seconds)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            AppLog.put("lightSensor收集异常", e)
                        } finally {
                            sensorManager.unregisterListener(listener)
                        }

                        finalLux.get()?.let { lux ->
                            viewModel.onIntent(ReadBookIntent.CheckSwitchDayNight(lux))
                        }

                    }

                    delay(15.minutes)
                }
            }
        }
    }
}

/** 文件操作分别注册结果通道，避免取消或重建后把新增当成替换。 */
@Composable
internal fun rememberReadStyleFilePickers(
    onIntent: (ReadBookIntent) -> Unit,
): (ReadBookEffect) -> Unit {
    val importCurrent = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onIntent(ReadBookIntent.ReadStyleConfigImportSelected(it)) }
    }
    val importAsNew = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onIntent(ReadBookIntent.ReadStyleConfigImportAsNewSelected(it)) }
    }
    val exportCurrent = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let { onIntent(ReadBookIntent.ReadStyleConfigExportSelected(it)) }
    }
    var pendingExportIndices by rememberSaveable { mutableStateOf<IntArray?>(null) }
    val exportSelected = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val indices = pendingExportIndices
        pendingExportIndices = null
        if (uri != null && indices != null) {
            onIntent(ReadBookIntent.ReadStyleConfigsExportSelected(uri, indices.toList()))
        }
    }
    return { effect ->
        when (effect) {
            ReadBookEffect.OpenReadStyleImport ->
                importCurrent.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            ReadBookEffect.OpenReadStyleImportAsNew ->
                importAsNew.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            is ReadBookEffect.OpenReadStyleExport -> exportCurrent.launch(effect.fileName)
            is ReadBookEffect.OpenReadStyleConfigsExport -> {
                pendingExportIndices = effect.indices.toIntArray()
                exportSelected.launch(effect.fileName)
            }
            else -> error("Unsupported read style file picker: $effect")
        }
    }
}
