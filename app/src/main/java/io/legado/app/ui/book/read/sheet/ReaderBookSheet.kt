package io.legado.app.ui.book.read.sheet

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.Bookmark
import io.legado.app.help.book.isLocal
import io.legado.app.help.book.isLocalTxt
import io.legado.app.ui.book.toc.DownloadState
import io.legado.app.ui.book.toc.TocBookmarkItemUi
import io.legado.app.ui.book.toc.TocEffect
import io.legado.app.ui.book.toc.TocIntent
import io.legado.app.ui.book.toc.TocItemUi
import io.legado.app.ui.book.toc.TocMarkingItemUi
import io.legado.app.ui.book.toc.TocUiState
import io.legado.app.ui.book.toc.TocViewModel
import io.legado.app.ui.theme.AppThemeMode
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.widget.components.AppFloatingActionButtonMenu
import io.legado.app.ui.widget.components.ChapterStatusIcons
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.FabMenuItem
import io.legado.app.ui.widget.components.bookmark.BookmarkEditSheet
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.image.cover.CoilBookCover
import io.legado.app.ui.widget.components.lazylist.FastScrollLazyColumn
import io.legado.app.ui.widget.components.menu.AppAction
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.menu.AppActionMenu
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.progressIndicator.AppContainedLoadingIndicator
import io.legado.app.ui.widget.components.tabRow.CardTabRow
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.HtmlFormatter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import io.legado.app.model.ReadBook
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import io.legado.app.data.repository.ReadRecordRepository
import io.legado.app.utils.formatReadDuration
import io.legado.app.utils.toastOnUi
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timeline
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
enum class ReaderBookSheetTab {
    Information,
    Toc,
    Notes,
    Knowledge,
}

@Composable
fun ReaderBookSheetRoute(
    show: Boolean,
    bookUrl: String,
    initialTab: ReaderBookSheetTab,
    onDismissRequest: () -> Unit,
    onChapterClick: (chapterIndex: Int, chapterPos: Int) -> Unit,
    currentChapterIndex: Int? = null,
    onOpenFullBookInfo: () -> Unit,
    onOpenFullToc: (initialPage: Int) -> Unit,
    /** 书签页跳转：携带完整书签供跳转前校验。 */
    onBookmarkNavigate: (Bookmark) -> Unit = { _ -> },
    /** 笔记页跳转：携带完整展示项供跳转前校验。 */
    onMarkingNavigate: (TocMarkingItemUi) -> Unit = { _ -> },
    /** 笔记页点击进入 MarkingSheet 编辑。 */
    onMarkingEdit: (markingId: String) -> Unit = {},
    bookSource: BookSource? = null,
    onOpenChapterUrl: () -> Unit = {},
    onToggleReadUrlInBrowser: () -> Unit = {},
    sourceActions: ReaderBookSourceActions? = null,
    /** 当前章是否可付费；决定书源菜单里「章节付费」是否出现，与顶栏同一判定。 */
    chapterPayable: Boolean = false,
    /**
     * 「本地目录规则」：只对本地 txt 书出现，由宿主导航到规则预览页；应用结果走书页结果通道
     * 回灌阅读页，规则保存后本面板会随 `bookRepository.flowBook` 自动刷新。
     */
    onEditLocalTocRule: (String?) -> Unit = {},
    /** 宿主内存中的 Book：与顶栏更多菜单同源，不依赖 books 表查询是否命中。 */
    book: Book? = null,
    /** 目录页“全书搜索”：把当前关键词带到全文搜索 sheet。 */
    onSearchFullText: (String) -> Unit = {},
    /** 知识页下钻：人物 / 关系详情 / 世界知识条目 / 剧情事件列表；null 时退回书籍详情页。 */
    onOpenBookCharacter: ((bookUrl: String, characterId: String) -> Unit)? = null,
    onOpenBookRelation: ((bookUrl: String, relationId: String) -> Unit)? = null,
    onOpenBookKnowledge: ((bookUrl: String, entryId: String) -> Unit)? = null,
    onOpenBookEventList: ((bookUrl: String) -> Unit)? = null,
    /** 分段切换回传给宿主，用于从二级页返回后恢复到离开前的分段。 */
    onTabChanged: (ReaderBookSheetTab) -> Unit = {},
    viewModel: TocViewModel = koinViewModel(key = "reader-book-sheet-$bookUrl"),
) {
    val readRecordRepository = org.koin.compose.koinInject<ReadRecordRepository>()
    val readStats by remember(bookUrl, book?.name, book?.author) {
        if (book != null) {
            combine(
                readRecordRepository.getBookCopyReadTime(bookUrl, book.name, book.author),
                readRecordRepository.getBookCopyStartReadingTime(bookUrl, book.name, book.author),
            ) { duration, startTime -> duration to startTime }
        } else {
            flowOf(0L to 0L)
        }
    }.collectAsState(initial = 0L to 0L)
    // 当前活跃会话每 2 分钟才自动落库一次，未落库部分实时补上，避免信息页只在离开阅读页后跳动。
    val readSessionKey = Triple(bookUrl, book?.name, book?.author) to show
    val liveReadDuration by produceState(
        initialValue = 0L,
        readSessionKey,
    ) {
        while (show) {
            value = if (book != null) {
                ReadBook.activeSessionReadDurationMillis(
                    bookUrl = bookUrl,
                    bookName = book.name,
                    bookAuthor = book.author.orEmpty(),
                )
            } else {
                0L
            }
            delay(1_000L)
        }
    }
    // 组合期同步绑定，早于订阅建立：首次打开不再赌 LaunchedEffect
    // 与订阅的先后顺序，也不再赌 flowBook 是否已从 books 表发射。
    viewModel.bindBook(bookUrl, book)
    val currentBook by rememberUpdatedState(book)
    val context = LocalContext.current
    var pendingExportMarkdown by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        uri?.let { viewModel.onIntent(TocIntent.ExportBookmarks(it, pendingExportMarkdown)) }
    }

    LaunchedEffect(bookUrl) {
        viewModel.onIntent(TocIntent.LoadBook(bookUrl, currentBook))
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is TocEffect.ShowMessage ->
                    context.toastOnUi(effect.message)
            }
        }
    }

    // 不传 TocUiState 快照：玻璃 sheet 的 content 会被注册到 root dialog host 的
    // 另一个 composition，Compose 记忆化的 lambda 会把捕获的值固化成首帧。
    // StateFlow 是稳定引用，订阅发生在消费侧时更新才能穿透这条边界。
    ReaderBookSheet(
        show = show,
        screenStateFlow = viewModel.screenState,
        hostBook = book,
        initialTab = initialTab,
        onDismissRequest = {
            viewModel.onIntent(TocIntent.ClearSelection)
            viewModel.onIntent(TocIntent.SetSearchQuery(""))
            onDismissRequest()
        },
        onIntent = viewModel::onIntent,
        onChapterClick = { index -> onChapterClick(index, 0) },
        currentChapterIndex = currentChapterIndex,
        onBookmarkNavigate = onBookmarkNavigate,
        onMarkingNavigate = onMarkingNavigate,
        onMarkingEdit = onMarkingEdit,
        onOpenFullScreen = { tab ->
            when (tab) {
                ReaderBookSheetTab.Information -> onOpenFullBookInfo()
                ReaderBookSheetTab.Toc -> {
                    onOpenFullToc(0)
                }

                // 笔记 / 知识两个分段在阅读抽屉内自成体系，没有对应的全屏页。
                ReaderBookSheetTab.Notes, ReaderBookSheetTab.Knowledge -> Unit
            }
        },
        onEditLocalTocRule = onEditLocalTocRule,
        onExportBookmarks = { isMarkdown, fileName ->
            pendingExportMarkdown = isMarkdown
            exportLauncher.launch(fileName)
        },
        onSearchFullText = onSearchFullText,
        onOpenKnowledgeCharacter = onOpenBookCharacter?.let { callback ->
            { characterId: String -> callback(bookUrl, characterId) }
        },
        onOpenKnowledgeNetwork = onOpenBookRelation?.let { callback ->
            { relationId: String -> callback(bookUrl, relationId) }
        },
        onOpenKnowledgeEntry = onOpenBookKnowledge?.let { callback ->
            { entryId: String -> callback(bookUrl, entryId) }
        },
        onOpenKnowledgeEventList = onOpenBookEventList?.let { callback ->
            { callback(bookUrl) }
        },
        readDurationMillis = readStats.first + liveReadDuration,
        startReadingTimeMillis = readStats.second,
        bookSource = bookSource,
        onOpenFullBookInfo = onOpenFullBookInfo,
        onOpenChapterUrl = onOpenChapterUrl,
        onToggleReadUrlInBrowser = onToggleReadUrlInBrowser,
        sourceActions = sourceActions,
        chapterPayable = chapterPayable,
        onTabChanged = onTabChanged,
    )
}

@Composable
private fun ReaderBookSheet(
    show: Boolean,
    screenStateFlow: StateFlow<TocUiState>,
    hostBook: Book?,
    initialTab: ReaderBookSheetTab,
    onDismissRequest: () -> Unit,
    onIntent: (TocIntent) -> Unit,
    onChapterClick: (Int) -> Unit,
    currentChapterIndex: Int?,
    onBookmarkNavigate: (Bookmark) -> Unit,
    onMarkingNavigate: (TocMarkingItemUi) -> Unit,
    onMarkingEdit: (String) -> Unit,
    onOpenFullScreen: (ReaderBookSheetTab) -> Unit,
    onEditLocalTocRule: (String?) -> Unit,
    onExportBookmarks: (isMarkdown: Boolean, fileName: String) -> Unit,
    onSearchFullText: (String) -> Unit,
    onOpenKnowledgeCharacter: ((String) -> Unit)? = null,
    onOpenKnowledgeNetwork: ((String) -> Unit)? = null,
    onOpenKnowledgeEntry: ((String) -> Unit)? = null,
    onOpenKnowledgeEventList: (() -> Unit)? = null,
    readDurationMillis: Long = 0L,
    startReadingTimeMillis: Long = 0L,
    bookSource: BookSource? = null,
    onOpenFullBookInfo: () -> Unit = {},
    onOpenChapterUrl: () -> Unit = {},
    onToggleReadUrlInBrowser: () -> Unit = {},
    sourceActions: ReaderBookSourceActions? = null,
    chapterPayable: Boolean = false,
    onTabChanged: (ReaderBookSheetTab) -> Unit = {},
) {
    val initialPage = initialTab.ordinal
    val pagerState = rememberPagerState(initialPage = initialPage) { ReaderBookSheetTab.entries.size }
    val currentOnTabChanged by rememberUpdatedState(onTabChanged)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            ReaderBookSheetTab.entries.getOrNull(page)?.let(currentOnTabChanged)
        }
    }
    val scope = rememberCoroutineScope()
    var editingBookmark by remember { mutableStateOf<Bookmark?>(null) }

    val maxHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() * 0.72f
    }
    // 原生 Mochi sheet 的停靠档位（FitContent / Large）已经自己管理面板高度与正文视口，
    // 再叠一层 0.72 屏高的 heightIn 会把正文压短，目录 / 简介展开后被裁切；
    // M3 / Miuix 分支仍保留这个上限约束。
    val sheetModifier = if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        Modifier
    } else {
        Modifier.heightIn(max = maxHeight)
    }

    // 只在本次 sheet 首次显示时定位到入口分段；进入详情页再返回时保留用户停留的分段，
    // 不能被 show=false→true 重置回初始分段。
    var needInitialPageJump by rememberSaveable(initialPage) { mutableStateOf(true) }
    LaunchedEffect(show, initialPage) {
        if (show && needInitialPageJump) {
            pagerState.scrollToPage(initialPage)
            needInitialPageJump = false
        }
    }
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        animateContentSize = false,
        contentPaddingEnabled = false,
        // 目录正文自带 contentPadding，底边距只能由安全区补：否则最后一行会被小白条压住。
        contentWindowInsets = { WindowInsets.navigationBars },
        modifier = sheetModifier,
    ) {
        // 这里的 content 在 Miuix 玻璃 sheet 下由 root dialog host 的另一个 composition
        // 执行。订阅必须发生在消费侧：上游只传稳定的 StateFlow 引用，StateFlow 的值变化
        // 直接 invalidate 本 composition 的作用域，不依赖 content lambda 是否被重建。
        val rawState by screenStateFlow.collectAsState()
        val state = remember(rawState, hostBook) {
            if (hostBook != null && rawState.book == null) {
                rawState.copy(book = hostBook)
            } else rawState
        }
        BackHandler(enabled = show && state.action.selectedIds.isNotEmpty()) {
            onIntent(TocIntent.ClearSelection)
        }
        Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            // 分段选择器没有长按手势后，全屏入口改成长按封面：
            // 信息 / 目录打开对应整页，笔记 / 知识没有整屏形态就落到信息页。
            val fullScreenTab = ReaderBookSheetTab.entries[pagerState.currentPage].let { tab ->
                if (tab == ReaderBookSheetTab.Information || tab == ReaderBookSheetTab.Toc) {
                    tab
                } else {
                    ReaderBookSheetTab.Information
                }
            }
            ReaderBookHeader(
                book = state.book,
                bookSource = bookSource,
                onOpenBookInfo = onOpenFullBookInfo,
                onOpenChapterUrl = onOpenChapterUrl,
                onToggleReadUrlInBrowser = onToggleReadUrlInBrowser,
                onLongPressCover = {
                    onDismissRequest()
                    onOpenFullScreen(fullScreenTab)
                },
                sourceActions = sourceActions,
                chapterPayable = chapterPayable,
            )
        }
        CardTabRow(
            tabTitles = listOf(
                stringResource(R.string.information),
                stringResource(R.string.chapter_list),
                stringResource(R.string.marks),
                stringResource(R.string.knowledge),
            ),
            selectedTabIndex = pagerState.currentPage,
            onTabSelected = {
                onIntent(TocIntent.SetSearchQuery(""))
                onIntent(TocIntent.ClearSelection)
                scope.launch { pagerState.animateScrollToPage(it) }
            },
            modifier = Modifier
                .fillMaxWidth()
                // 分段选择器与下方内容之间要留出间距，否则分段胶囊会和正文贴在一起。
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
        )
        HorizontalPager(
            state = pagerState,
            // Sheet 内到边界时，平台 stretch 过冲会在松手后反向回弹。
            overscrollEffect = null,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            ) {
                when (ReaderBookSheetTab.entries[page]) {
                    ReaderBookSheetTab.Information -> ReaderBookInformation(
                        book = state.book,
                        readDurationMillis = readDurationMillis,
                        startReadingTimeMillis = startReadingTimeMillis,
                    )

                    ReaderBookSheetTab.Toc -> ReaderBookTocPage(
                        state = state,
                        onIntent = onIntent,
                        onChapterClick = onChapterClick,
                        currentChapterIndex = currentChapterIndex,
                        onEditLocalTocRule = onEditLocalTocRule,
                        onSearchFullText = onSearchFullText,
                    )

                    ReaderBookSheetTab.Notes -> ReaderBookNotesPage(
                        state = state,
                        onIntent = onIntent,
                        onBookmarkNavigate = onBookmarkNavigate,
                        onEditBookmark = { editingBookmark = it },
                        onExportBookmarks = onExportBookmarks,
                        onMarkingNavigate = onMarkingNavigate,
                        onMarkingEdit = onMarkingEdit,
                    )

                    ReaderBookSheetTab.Knowledge -> ReaderBookKnowledgePage(
                        bookUrl = state.book?.bookUrl,
                        onOpenBookInfo = onOpenFullBookInfo,
                        onOpenCharacter = onOpenKnowledgeCharacter,
                        onOpenRelation = onOpenKnowledgeNetwork,
                        onOpenKnowledge = onOpenKnowledgeEntry,
                        onOpenEventList = onOpenKnowledgeEventList,
                    )
                }
            }
        }
    }

    val bookmark = editingBookmark
    BookmarkEditSheet(
        show = bookmark != null,
        bookmark = bookmark ?: remember { Bookmark() },
        onDismiss = { editingBookmark = null },
        onSave = {
            onIntent(TocIntent.UpdateBookmark(it))
            editingBookmark = null
        },
        onDelete = {
            onIntent(TocIntent.DeleteBookmark(it))
            editingBookmark = null
        },
    )
}

/**
 * 阅读菜单「笔记」分段：上面再分「笔记 / 书签」，与书籍详情页笔记页的分段结构一致。
 * 两个子页都是原先独立的顶层分段内容，这里只换承载容器。
 */
@Composable
private fun ReaderBookNotesPage(
    state: TocUiState,
    onIntent: (TocIntent) -> Unit,
    onBookmarkNavigate: (Bookmark) -> Unit,
    onEditBookmark: (Bookmark) -> Unit,
    onExportBookmarks: (Boolean, String) -> Unit,
    onMarkingNavigate: (TocMarkingItemUi) -> Unit,
    onMarkingEdit: (String) -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(NOTE_PAGE_MARKS) }
    Column(modifier = Modifier.fillMaxSize()) {
        CardTabRow(
            tabTitles = listOf(
                "${stringResource(R.string.marks)} ${state.markings.size}",
                "${stringResource(R.string.bookmark)} ${state.bookmarks.size}",
            ),
            selectedTabIndex = page,
            onTabSelected = { page = it },
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (page == NOTE_PAGE_MARKS) {
                ReaderBookMarkingsPage(
                    markings = state.markings,
                    currentChapterIndex = state.book?.durChapterIndex,
                    currentBookUrl = state.book?.bookUrl,
                    onMarkingNavigate = onMarkingNavigate,
                    onMarkingEdit = onMarkingEdit,
                )
            } else {
                ReaderBookBookmarksPage(
                    state = state,
                    onIntent = onIntent,
                    onBookmarkNavigate = onBookmarkNavigate,
                    onEditBookmark = onEditBookmark,
                    onExportBookmarks = onExportBookmarks,
                )
            }
        }
    }
}

private const val NOTE_PAGE_MARKS = 0

data class ReaderBookSourceActions(
    val onLogin: () -> Unit = {},
    val onPay: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onDisable: () -> Unit = {},
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ReaderBookHeader(
    book: Book?,
    bookSource: BookSource? = null,
    onOpenBookInfo: (() -> Unit)? = null,
    onOpenChapterUrl: (() -> Unit)? = null,
    onToggleReadUrlInBrowser: (() -> Unit)? = null,
    onLongPressCover: (() -> Unit)? = null,
    sourceActions: ReaderBookSourceActions? = null,
    chapterPayable: Boolean = false,
) {
    val isLocal = book?.isLocal == true
    val themeSettings = LocalAppUiConfiguration.current.theme
    val coverShape = remember(
        themeSettings.bookInfoCoverCornerTopStart,
        themeSettings.bookInfoCoverCornerTopEnd,
        themeSettings.bookInfoCoverCornerBottomEnd,
        themeSettings.bookInfoCoverCornerBottomStart,
    ) {
        RoundedCornerShape(
            topStart = themeSettings.bookInfoCoverCornerTopStart.dp,
            topEnd = themeSettings.bookInfoCoverCornerTopEnd.dp,
            bottomEnd = themeSettings.bookInfoCoverCornerBottomEnd.dp,
            bottomStart = themeSettings.bookInfoCoverCornerBottomStart.dp,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoilBookCover(
            name = book?.name,
            author = book?.author,
            path = book?.getDisplayCover(),
            sourceOrigin = book?.origin,
            // 阅读抽屉也是书维度场景，本地优先不跑书源脚本
            bookUrl = book?.bookUrl,
            preferCache = true,
            customShape = coverShape,
            // 信息 / 更多菜单抽屉共用的书籍头部：封面按用户要求放大 25%（50 → 62.5）。
            modifier = Modifier
                .width(62.5.dp)
                .then(
                    if (onLongPressCover != null) {
                        Modifier.combinedClickable(
                            onLongClickLabel = stringResource(R.string.full_screen),
                            onLongClick = onLongPressCover,
                            onClick = {},
                        )
                    } else {
                        Modifier
                    }
                ),
        )
        Column(
            modifier = Modifier.weight(1f),
        ) {
            AppText(
                text = book?.name.orEmpty(),
                modifier = if (onOpenBookInfo != null) {
                    Modifier.clickable { onOpenBookInfo() }
                } else {
                    Modifier
                },
                style = LegadoTheme.typography.labelLargeEmphasized,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            AppText(
                text = book?.author.orEmpty(),
                modifier = Modifier.padding(top = 2.dp),
                style = LegadoTheme.typography.labelSmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .basicMarquee()
                        .weight(1f)
                        .then(
                            if (!isLocal && onOpenChapterUrl != null) {
                                Modifier.combinedClickable(
                                    onClick = { onOpenChapterUrl() },
                                    onLongClick = onToggleReadUrlInBrowser,
                                )
                            } else {
                                Modifier
                            }
                        ),
                    text = book?.durChapterTitle.orEmpty(),
                    style = LegadoTheme.typography.labelSmallEmphasized,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextCard(
                    backgroundColor = progressBadgeBackground(),
                    contentColor = progressBadgeContent(),
                    text = fullBookProgressLabel(book),
                )
            }
        }
    }
}

/**
 * 头部进度标签的底色。
 *
 * 现代黑白主题下强调容器与页面底色同为纯黑/纯白，原来的 onSheetContent 在浅色页面
 * 会糊成一片；这里按「深底白字 / 白底深字」反色：浅色页面纯黑底、深色页面纯白底。
 * 其他主题继续用弹层内容色，保持原有层次。
 */
@Composable
private fun progressBadgeBackground(): Color {
    val monochrome = ThemeResolver.resolveThemeMode(
        LocalAppUiConfiguration.current.theme.appTheme
    ) == AppThemeMode.Monochrome
    if (!monochrome) return LegadoTheme.colorScheme.onSheetContent
    val lightBackground = LegadoTheme.colorScheme.background.luminance() > 0.5f
    return if (lightBackground) Color.Black else Color.White
}

@Composable
private fun progressBadgeContent(): Color {
    val monochrome = ThemeResolver.resolveThemeMode(
        LocalAppUiConfiguration.current.theme.appTheme
    ) == AppThemeMode.Monochrome
    if (!monochrome) return LegadoTheme.colorScheme.onSurface
    val lightBackground = LegadoTheme.colorScheme.background.luminance() > 0.5f
    return if (lightBackground) Color.White else Color.Black
}

/**
 * 信息 sheet / 更多菜单 sheet 头部的进度标签：原来显示「当前章 / 总章数」，现在改成全文进度百分比。
 * 章内位置优先取阅读会话的排版快照（`contentEnd`），拿不到时退化成按章粒度计；最多一位小数，
 * 没真正读到最后一页时不允许提前显示 100%。
 */
private fun fullBookProgressLabel(book: Book?): String {
    if (book == null) return "--"
    val live = ReadBook.book?.takeIf { it.bookUrl == book.bookUrl }
    val total = (if (live != null) ReadBook.chapterSize else 0).takeIf { it > 0 }
        ?: book.totalChapterNum
    if (total <= 0) return "--"
    val index = (if (live != null) ReadBook.durChapterIndex else book.durChapterIndex)
        .coerceIn(0, total - 1)
    val pos = if (live != null) ReadBook.durChapterPos else 0
    val chapterEnd = ReadBook.readerPagination(index)?.contentEnd ?: 0
    val intra = if (chapterEnd > 0) (pos.toDouble() / chapterEnd).coerceIn(0.0, 1.0) else 0.0
    var percent = (index + intra) * 100.0 / total
    val finished = index >= total - 1 && (chapterEnd <= 0 || pos >= chapterEnd - 1)
    if (percent > 99.95 && !finished) percent = 99.9
    val formatter = DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT))
    return "${formatter.format(percent.coerceIn(0.0, 100.0))}%"
}

@Stable
data class ReaderBookHeaderState(
    val bookUrl: String,
    val sourceUrl: String,
    val sourceName: String,
    val title: String,
    val author: String,
    val coverUrl: String? = null,
    val customCoverUrl: String? = null,
    val chapterTitle: String,
    val chapterIndex: Int,
    val chapterCount: Int,
)

@Composable
internal fun ReaderBookHeader(state: ReaderBookHeaderState) {
    ReaderBookHeader(
        book = Book(
            bookUrl = state.bookUrl,
            origin = state.sourceUrl,
            originName = state.sourceName,
            name = state.title,
            author = state.author,
            coverUrl = state.coverUrl,
            customCoverUrl = state.customCoverUrl,
            durChapterTitle = state.chapterTitle,
            durChapterIndex = state.chapterIndex,
            totalChapterNum = state.chapterCount,
        ),
    )
}

@Composable
private fun ReaderBookInformation(
    book: Book?,
    readDurationMillis: Long = 0L,
    startReadingTimeMillis: Long = 0L,
) {
    // 简介直接以 book.intro 原样塑进 Text 会有问题：部分书源的简介带
    // <usehtml>/<useweb>/<md> 前缀、<button>@onclick:JS</button> 与 HTML 标签，
    // 展示出来就是一堆调用源码；formatDisplayText 还会给每行补段首缩进
    // （两个全角空格），与详情页观感不一致。
    // 这里改用与详情页同一套解析规则的 formatReadableText 清洗——去前缀、
    // 丢弃 @onclick:JS 片段（只保留按钮文字，如“💬 本书讨论”）、不补缩进。
    // 注意：LazyColumn 的 content lambda 不是 composable 作用域，remember 必须
    // 提在本函数体开头调用。
    val rawIntro = book?.getDisplayIntro()?.takeIf { it.isNotBlank() }
    // 与书籍详情页同一套解析（formatDetailIntroText）与段落规则：
    // 详情页按行拆段、段间 10dp，这里照搬，避免信息 sheet 里挤成一坨。
    val formattedIntro = remember(rawIntro) {
        rawIntro?.let { HtmlFormatter.formatDetailIntroText(it) }
    }
    val startReadingTimeText = remember(startReadingTimeMillis) {
        if (startReadingTimeMillis > 0L) {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                .format(Date(startReadingTimeMillis))
        } else {
            "--"
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            InformationRow(
                label = stringResource(R.string.home_total_reading_time),
                value = formatReadDuration(readDurationMillis),
                icon = Icons.Default.Timeline,
            )
        }
        item {
            InformationRow(
                label = stringResource(R.string.start_reading_time),
                value = startReadingTimeText,
                icon = Icons.Default.PlayArrow,
            )
        }
        item {
            InformationRow(
                label = stringResource(R.string.author),
                value = book?.author.orEmpty(),
                icon = Icons.Default.Person,
            )
        }
        item {
            InformationRow(
                label = stringResource(R.string.book_source),
                value = book?.originName?.ifBlank { book.origin }.orEmpty(),
                icon = Icons.Default.Public,
            )
        }
        book?.remark?.takeIf { it.isNotBlank() }?.let { remark ->
            item { InformationRow(stringResource(R.string.book_remark), remark) }
        }
        if (!formattedIntro.isNullOrBlank()) {
            item {
                InformationIntroCard(
                    label = stringResource(R.string.book_info_tab_intro),
                    value = formattedIntro,
                )
            }
        }
    }
}

/** 简介卡：与详情页简介一致，按行拆段、段间 10dp。 */
@Composable
private fun InformationIntroCard(
    label: String,
    value: String,
) {
    val paragraphs = remember(value) {
        value.split('\n').filter { it.isNotBlank() }
    }
    NormalCard(
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppIcon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                AppText(
                    text = label,
                    style = LegadoTheme.typography.labelMediumEmphasized,
                    color = LegadoTheme.colorScheme.primary,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                paragraphs.forEach { paragraph ->
                    AppText(
                        text = paragraph,
                        style = LegadoTheme.typography.bodyMedium,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun InformationRow(
    label: String,
    value: String,
    icon: ImageVector? = null,
    ) {
    NormalCard(
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (icon != null) {
                    AppIcon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = LegadoTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                AppText(
                    text = label,
                    style = LegadoTheme.typography.labelMediumEmphasized,
                    color = LegadoTheme.colorScheme.primary,
                )
            }
            AppText(
                text = value.ifBlank { "--" },
                style = LegadoTheme.typography.bodyMedium,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CompactSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(LegadoTheme.colorScheme.surfaceContainerLow),
        singleLine = true,
        textStyle = LegadoTheme.typography.bodySmall.copy(
            color = LegadoTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(LegadoTheme.colorScheme.primary),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppIcon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        AppText(
                            text = placeholder,
                            style = LegadoTheme.typography.labelSmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            }
        },
    )
}

@Composable
private fun CompactToolIconBox(
    selected: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) {
        LegadoTheme.colorScheme.secondaryContainer
    } else {
        LegadoTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        LegadoTheme.colorScheme.onSecondaryContainer
    } else {
        LegadoTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun ReaderBookTocPage(
    state: TocUiState,
    onIntent: (TocIntent) -> Unit,
    onChapterClick: (Int) -> Unit,
    currentChapterIndex: Int?,
    onEditLocalTocRule: (String?) -> Unit,
    onSearchFullText: (String) -> Unit,
) {
    val action = state.action
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var fabExpanded by rememberSaveable { mutableStateOf(false) }
    val selected = action.selectedIds.isNotEmpty()
    val selectAllText = stringResource(R.string.select_all)
    val loadingText = stringResource(R.string.loading)
    // 加载态只是一次反馈，不能成为内容显示不出来的闸门：章节到达后立即渲染列表。
    val showLoading = state.isLoading && state.action.items.isEmpty()
    val invertText = stringResource(R.string.invert_selection)
    val bookmarkText = stringResource(R.string.bookmark_add)
    val downloadSelectedText = stringResource(
        R.string.download_selected_count,
        action.selectedIds.size,
    )
    val cancelText = stringResource(R.string.cancel)
    val deleteAssignmentText = stringResource(R.string.cast_assignment_delete)
    val deleteAudioText = stringResource(R.string.read_aloud_audio_download_delete)
    val deleteCacheText = stringResource(R.string.delete_selected_chapter_cache)
    val fabItems = remember(
        selected,
        action.selectedIds,
        selectAllText,
        invertText,
        bookmarkText,
        downloadSelectedText,
        deleteAssignmentText,
        deleteAudioText,
        deleteCacheText,
        cancelText,
    ) {
        listOf(
            FabMenuItem(Icons.Default.SelectAll, selectAllText) {
                onIntent(TocIntent.SelectAll)
            },
            FabMenuItem(Icons.Default.SwapVert, invertText) {
                onIntent(TocIntent.InvertSelection)
            },
            FabMenuItem(Icons.Default.BookmarkAdd, bookmarkText) {
                onIntent(TocIntent.AddBookmarksForSelected)
            },
            FabMenuItem(Icons.Default.Download, downloadSelectedText) {
                onIntent(TocIntent.DownloadSelected)
            },
            FabMenuItem(Icons.Default.Groups, deleteAssignmentText) {
                onIntent(TocIntent.DeleteAssignmentsForSelected)
            },
            FabMenuItem(Icons.Default.DownloadForOffline, deleteAudioText) {
                onIntent(TocIntent.DeleteAudioDownloadsForSelected)
            },
            FabMenuItem(Icons.Default.Delete, deleteCacheText) {
                onIntent(TocIntent.DeleteCacheForSelected)
            },
            FabMenuItem(Icons.Default.Clear, cancelText) {
                onIntent(TocIntent.ClearSelection)
            },
        )
    }
    LaunchedEffect(selected) {
        fabExpanded = false
    }
    LaunchedEffect(
        state.book?.totalChapterNum,
        state.isReverse,
        action.items.isNotEmpty(),
        currentChapterIndex,
    ) {
        val currentIndex = action.items.indexOfFirst {
            it.id == (currentChapterIndex ?: state.book?.durChapterIndex)
        }
        if (currentIndex >= 0) listState.scrollToItem(currentIndex)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompactSearchField(
                query = action.searchKey,
                onQueryChange = { onIntent(TocIntent.SetSearchQuery(it)) },
                placeholder = stringResource(R.string.search_chapters),
                modifier = Modifier.weight(1f),
            )
            CompactToolIconBox(
                selected = false,
                icon = Icons.Default.Search,
                contentDescription = "全书搜索",
                onClick = { onSearchFullText(action.searchKey) },
            )
            CompactToolIconBox(
                selected = action.useReplace,
                icon = Icons.Default.FindReplace,
                contentDescription = stringResource(R.string.use_replace_rule),
                onClick = { onIntent(TocIntent.ToggleUseReplace) },
            )
            CompactToolIconBox(
                selected = action.showWordCount,
                icon = Icons.Default.Numbers,
                contentDescription = stringResource(R.string.show_word_count),
                onClick = { onIntent(TocIntent.ToggleShowWordCount) },
            )
            CompactToolIconBox(
                selected = state.isReverse,
                icon = Icons.Default.SwapVert,
                contentDescription = stringResource(R.string.reverse_toc),
                onClick = { onIntent(TocIntent.ReverseToc) },
            )
            Box {
                CompactToolIconBox(
                    selected = menuExpanded,
                    icon = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.more_menu),
                    onClick = { menuExpanded = !menuExpanded },
                )
                // 展开态还要给工具按钮做高亮，开合留给页面；入口只渲染弹层。
                AppActionMenu(
                    groups = readerBookTocMenuGroups(state),
                    onAction = { id ->
                        readerBookTocActionFor(id, state, onIntent, onEditLocalTocRule)
                    },
                    modifier = Modifier.matchParentSize(),
                    embeddedExpanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    trigger = {},
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            if (showLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = loadingText },
                    contentAlignment = Alignment.Center,
                ) {
                    AppContainedLoadingIndicator()
                }
            } else {
                ReaderSheetChapterList(
                    state = state,
                    listState = listState,
                    onIntent = onIntent,
                    onChapterClick = onChapterClick,
                    currentChapterIndex = currentChapterIndex,
                )
            }
            AppFloatingActionButtonMenu(
                expanded = fabExpanded,
                onExpandedChange = { fabExpanded = it },
                items = fabItems,
                visible = selected,
                focusRequester = focusRequester,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 8.dp, y = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReaderSheetChapterList(
    state: TocUiState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onIntent: (TocIntent) -> Unit,
    onChapterClick: (Int) -> Unit,
    currentChapterIndex: Int?,
) {
    FastScrollLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(
            items = state.action.items,
            key = { item -> if (item.isVolume) "sheet-volume-${item.id}" else "sheet-chapter-${item.id}" },
            contentType = { item -> if (item.isVolume) "volume" else "chapter" },
        ) { item ->
            if (item.isVolume) {
                ReaderSheetVolumeItem(
                    item = item,
                    collapsed = item.id in state.collapsedVolumes,
                    onClick = { onIntent(TocIntent.ToggleVolume(item.id)) },
                    modifier = Modifier.animateItem(),
                )
            } else {
                ReaderSheetChapterItem(
                    item = item.copy(
                        isDur = item.id == (currentChapterIndex ?: state.book?.durChapterIndex),
                    ),
                    showWordCount = state.action.showWordCount,
                    selectionMode = state.action.selectedIds.isNotEmpty(),
                    onClick = {
                        if (state.action.selectedIds.isNotEmpty()) {
                            onIntent(TocIntent.ToggleSelection(item.id))
                        } else {
                            onChapterClick(item.id)
                        }
                    },
                    onLongClick = { onIntent(TocIntent.ToggleSelection(item.id)) },
                    onDownloadClick = { onIntent(TocIntent.DownloadChapter(item.id)) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun ReaderSheetVolumeItem(
    item: TocItemUi,
    collapsed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NormalCard(
        onClick = onClick,
        cornerRadius = 16.dp,
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = (item.tocLevel.coerceIn(0, 6) * 10).dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.8.dp, vertical = 9.2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(if (collapsed) -90f else 0f),
                tint = LegadoTheme.colorScheme.primary,
            )
            AppText(
                text = item.title,
                style = LegadoTheme.typography.labelLargeEmphasized,
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ReaderSheetChapterItem(
    item: TocItemUi,
    showWordCount: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = when {
        item.isSelected -> LegadoTheme.colorScheme.primaryContainer
        item.isDur -> LegadoTheme.colorScheme.secondaryContainer
        else -> LegadoTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = when {
        item.isSelected -> LegadoTheme.colorScheme.onPrimaryContainer
        item.isDur -> LegadoTheme.colorScheme.onSecondaryContainer
        else -> LegadoTheme.colorScheme.onSurface
    }
    NormalCard(
        onClick = onClick,
        onLongClick = onLongClick,
        cornerRadius = 16.dp,
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = (item.tocLevel.coerceIn(0, 6) * 10).dp),
    ) {
        Column(
            modifier = Modifier.padding(start = 15.21.dp, end = 5.07.dp, top = 15.21.dp, bottom = 15.21.dp),
        ) {
            // 尾部状态图标跟随标题行居中，而不是跟随「标题 + 附加信息」整列居中，
            // 否则有 tag 时图标会落在两行之间，且没有 tag 时还会被标题行的底部留白顶偏。
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.isVip && !item.isPay) {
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
                    text = item.title,
                    modifier = Modifier.weight(1f),
                    style = LegadoTheme.typography.labelMediumEmphasized,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                ChapterStatusIcons(
                    item = item,
                    iconSize = 14.dp,
                    spacing = 3.dp,
                    modifier = Modifier.padding(start = 4.dp),
                )
                ReaderSheetChapterStatus(
                    item = item,
                    showWordCount = showWordCount,
                    enabled = !selectionMode,
                    onDownloadClick = onDownloadClick,
                )
            }
            if (!item.tag.isNullOrBlank()) {
                AppText(
                    text = item.tag,
                    modifier = Modifier.padding(top = 2.dp),
                    style = LegadoTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ReaderSheetChapterStatus(
    item: TocItemUi,
    showWordCount: Boolean,
    enabled: Boolean,
    onDownloadClick: () -> Unit,
) {
    val showCount = showWordCount &&
        !item.wordCount.isNullOrBlank() &&
        (item.downloadState == DownloadState.LOCAL || item.downloadState == DownloadState.SUCCESS)
    when {
        showCount -> NormalCard(
            cornerRadius = 8.dp,
            containerColor = if (item.isDur) {
                LegadoTheme.colorScheme.primaryContainer
            } else {
                LegadoTheme.colorScheme.surfaceContainer
            },
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            AppText(
                text = item.wordCount,
                style = LegadoTheme.typography.labelSmallEmphasized.copy(fontSize = 8.sp),
                color = if (item.isDur) {
                    LegadoTheme.colorScheme.onPrimaryContainer
                } else {
                    LegadoTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        item.isDur -> ReaderSheetStatusIcon(Icons.Default.LocationOn)
        item.downloadState == DownloadState.DOWNLOADING -> AppContainedLoadingIndicator(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(16.dp),
        )
        item.downloadState == DownloadState.SUCCESS -> ReaderSheetStatusIcon(
            imageVector = Icons.Default.CheckCircle,
        )
        item.downloadState == DownloadState.ERROR -> ReaderSheetStatusIconButton(
            imageVector = Icons.Default.Refresh,
            enabled = enabled,
            contentDescription = stringResource(R.string.a11y_retry_chapter, item.title),
            onClick = onDownloadClick,
        )

        item.downloadState == DownloadState.NONE -> ReaderSheetStatusIconButton(
            imageVector = Icons.Outlined.DownloadForOffline,
            enabled = enabled,
            contentDescription = stringResource(R.string.download_chapter, item.title),
            onClick = onDownloadClick,
        )
    }
}

/**
 * 可点击的状态图标：与 [ReaderSheetStatusIcon] 占同一槽位（32dp 宽 × 16dp 高），
 * 不再用 32dp 见方的按钮，避免下载/重试态把整行撑高、让上下留白看起来比别的大。
 */
@Composable
private fun ReaderSheetStatusIconButton(
    imageVector: ImageVector,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 32.dp, height = 16.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = LegadoTheme.colorScheme.onSurfaceVariant
                .copy(alpha = if (enabled) 1f else 0.38f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun ReaderSheetStatusIcon(
    imageVector: ImageVector,
) {
    AppIcon(
        imageVector = imageVector,
        contentDescription = null,
        tint = LegadoTheme.colorScheme.secondary,
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .size(16.dp),
    )
}

/** 目录页顶栏菜单的稳定 ID：声明与分派共用，避免字面量漂移。 */
private enum class ReaderBookTocMenuAction(val id: String, @StringRes val labelRes: Int) {
    DownloadAll("download_all", R.string.download_all),
    ExpandAllVolumes("expand_all_volumes", R.string.expand_volume),
    CollapseAllVolumes("collapse_all_volumes", R.string.coll_volume),
    UpdateToc("update_toc", R.string.update_toc),
    TxtTocRule("txt_toc_rule", R.string.txt_toc_rule),
    ToggleSplitLongChapter("toggle_split_long_chapter", R.string.split_long_chapters),
}

@Composable
private fun readerBookTocMenuGroups(state: TocUiState): ImmutableList<AppActionGroup> {
    val book = state.book
    val hasVolume = state.action.items.any { it.isVolume }
    val actions = ReaderBookTocMenuAction.entries.mapNotNull { action ->
        when (action) {
            ReaderBookTocMenuAction.ExpandAllVolumes,
            ReaderBookTocMenuAction.CollapseAllVolumes,
            -> if (!hasVolume) return@mapNotNull null
            ReaderBookTocMenuAction.TxtTocRule ->
                if (book?.isLocal != true || !book.isLocalTxt) return@mapNotNull null
            ReaderBookTocMenuAction.ToggleSplitLongChapter ->
                if (book?.isLocal != true) return@mapNotNull null
            else -> Unit
        }
        AppAction(
            id = action.id,
            label = stringResource(action.labelRes),
            // 独立开关，不是互斥模式：用 checked 而不是 selected。
            checked = if (action == ReaderBookTocMenuAction.ToggleSplitLongChapter) {
                state.isSplitLongChapter
            } else {
                null
            },
        )
    }
    return persistentListOf(
        AppActionGroup(id = "reader_book_toc", actions = actions.toImmutableList()),
    )
}

private fun readerBookTocActionFor(
    id: String,
    state: TocUiState,
    onIntent: (TocIntent) -> Unit,
    onEditLocalTocRule: (String?) -> Unit,
) {
    when (id) {
        ReaderBookTocMenuAction.DownloadAll.id -> onIntent(TocIntent.DownloadAll)
        ReaderBookTocMenuAction.ExpandAllVolumes.id -> onIntent(TocIntent.ExpandAllVolumes)
        ReaderBookTocMenuAction.CollapseAllVolumes.id -> onIntent(TocIntent.CollapseAllVolumes)
        ReaderBookTocMenuAction.UpdateToc.id -> onIntent(TocIntent.UpdateToc)
        ReaderBookTocMenuAction.TxtTocRule.id -> onEditLocalTocRule(state.book?.tocUrl)
        ReaderBookTocMenuAction.ToggleSplitLongChapter.id ->
            onIntent(TocIntent.ToggleSplitLongChapter)
    }
}

/** 书签页顶栏菜单的稳定 ID：声明与分派共用，避免字面量漂移。 */
private enum class ReaderBookBookmarkMenuAction(val id: String, @StringRes val labelRes: Int) {
    ExportJson("export_bookmarks_json", R.string.export_bookmarks_json),
    ExportMarkdown("export_bookmarks_markdown", R.string.export_bookmarks_markdown),
}

@Composable
private fun readerBookBookmarkMenuGroups(): ImmutableList<AppActionGroup> {
    val actions = ReaderBookBookmarkMenuAction.entries.map { action ->
        AppAction(id = action.id, label = stringResource(action.labelRes))
    }
    return persistentListOf(
        AppActionGroup(id = "reader_book_bookmarks", actions = actions.toImmutableList()),
    )
}

private fun readerBookBookmarkActionFor(
    id: String,
    fileNameBase: String,
    onExportBookmarks: (Boolean, String) -> Unit,
) {
    val markdown = when (id) {
        ReaderBookBookmarkMenuAction.ExportJson.id -> false
        ReaderBookBookmarkMenuAction.ExportMarkdown.id -> true
        else -> return
    }
    onExportBookmarks(markdown, "$fileNameBase.${if (markdown) "md" else "json"}")
}

@Composable
private fun ReaderBookBookmarksPage(
    state: TocUiState,
    onIntent: (TocIntent) -> Unit,
    onBookmarkNavigate: (Bookmark) -> Unit,
    onEditBookmark: (Bookmark) -> Unit,
    onExportBookmarks: (Boolean, String) -> Unit,
) {
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    val date = remember { SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date()) }
    val fileNameBase = "${state.book?.name ?: "bookmark"}_$date"
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompactSearchField(
                query = state.action.searchKey,
                onQueryChange = { onIntent(TocIntent.SetSearchQuery(it)) },
                placeholder = stringResource(R.string.search),
                modifier = Modifier.weight(1f),
            )
            Box {
                CompactToolIconBox(
                    selected = menuExpanded,
                    icon = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.more_menu),
                    onClick = { menuExpanded = !menuExpanded },
                )
                // 展开态还要给工具按钮做高亮，开合留给页面；入口只渲染弹层。
                AppActionMenu(
                    groups = readerBookBookmarkMenuGroups(),
                    onAction = { id ->
                        readerBookBookmarkActionFor(id, fileNameBase, onExportBookmarks)
                    },
                    modifier = Modifier.matchParentSize(),
                    embeddedExpanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    trigger = {},
                )
            }
        }
        ReaderSheetBookmarkList(
            bookmarks = state.bookmarks,
            currentChapterIndex = state.book?.durChapterIndex,
            onBookmarkNavigate = onBookmarkNavigate,
            onEditBookmark = onEditBookmark,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReaderSheetBookmarkList(
    bookmarks: List<TocBookmarkItemUi>,
    currentChapterIndex: Int?,
    onBookmarkNavigate: (Bookmark) -> Unit,
    onEditBookmark: (Bookmark) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(bookmarks, currentChapterIndex) {
        if (bookmarks.isNotEmpty() && currentChapterIndex != null) {
            val currentPosition = bookmarks
                .indexOfLast { it.chapterIndex <= currentChapterIndex }
                .coerceAtLeast(0)
            listState.scrollToItem(currentPosition)
        }
    }

    if (bookmarks.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            EmptyMessage(message = stringResource(R.string.no_bookmark))
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(
            items = bookmarks,
            key = { it.id },
            contentType = { "bookmark" },
        ) { bookmark ->
            ReaderSheetBookmarkItem(
                item = bookmark,
                onClick = { onEditBookmark(bookmark.raw) },
                onLongClick = {
                    onBookmarkNavigate(bookmark.raw)
                },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

/**
 * 笔记 / 书签卡片统一的中性容器色：浅色白底黑字，深色深灰白字。
 *
 * 阅读抽屉的 colorScheme 会被阅读菜单自定义底色覆盖（surfaceContainerLow = 菜单容器色），
 * 用户把容器设成纯黑时整条笔记就变成黑底黑字。这里不跟随强调色 / 自定义表格色，
 * 固定取 Mochi 的中性容器层次，保证任何配色下都读得清。
 */
@Composable
private fun mochiNoteCardColors(): Pair<Color, Color> {
    return if (LegadoTheme.isDark) {
        Color(0xFF1A1A1A) to Color(0xFFF2F2F2)
    } else {
        Color.White to Color(0xFF111111)
    }
}

@Composable
private fun ReaderSheetBookmarkItem(
    item: TocBookmarkItemUi,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (containerColor, contentColor) = mochiNoteCardColors()

    NormalCard(
        onClick = onClick,
        onLongClick = onLongClick,
        cornerRadius = 12.dp,
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(
                    text = item.chapterName,
                    style = LegadoTheme.typography.labelMediumEmphasized,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (item.isDur) {
                    AppIcon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            if (item.raw.bookText.isNotBlank()) {
                AppText(
                    text = item.raw.bookText,
                    style = LegadoTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.content.isNotBlank()) {
                AppText(
                    text = item.content,
                    style = LegadoTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 划线/高亮笔记页：与书签一致，点按进入编辑（MarkingSheet），长按跳转到标记位置。
 */
@Composable
private fun ReaderBookMarkingsPage(
    markings: List<TocMarkingItemUi>,
    currentChapterIndex: Int?,
    currentBookUrl: String?,
    onMarkingNavigate: (TocMarkingItemUi) -> Unit,
    onMarkingEdit: (String) -> Unit,
) {
    if (markings.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            EmptyMessage(message = stringResource(R.string.marks_empty))
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(
            items = markings,
            key = { it.id },
            contentType = { "marking" },
        ) { marking ->
            ReaderSheetMarkingItem(
                item = marking,
                isOtherSource = currentBookUrl != null &&
                        marking.bookUrl.isNotBlank() &&
                        marking.bookUrl != currentBookUrl,
                onClick = { onMarkingEdit(marking.id) },
                onLongClick = { onMarkingNavigate(marking) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun ReaderSheetMarkingItem(
    item: TocMarkingItemUi,
    isOtherSource: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 和书签同一条中性容器规则：不跟随强调色，浅色白底黑字 / 深色深灰白字。
    val (containerColor, contentColor) = mochiNoteCardColors()
    val createdTime = remember(item.raw.createdAt) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            .format(Date(item.raw.createdAt))
    }

    NormalCard(
        onClick = onClick,
        onLongClick = onLongClick,
        cornerRadius = 12.dp,
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppText(
                    text = createdTime,
                    style = LegadoTheme.typography.labelSmallEmphasized,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                AppText(
                    text = item.chapterName.ifBlank {
                        stringResource(R.string.chapter_index_format, item.chapterIndex + 1)
                    },
                    style = LegadoTheme.typography.labelSmallEmphasized,
                    color = contentColor.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 4.dp),
                )
                if (isOtherSource) {
                    AppText(
                        text = stringResource(R.string.marks_other_source),
                        style = LegadoTheme.typography.labelSmall,
                        color = LegadoTheme.colorScheme.error,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
                if (item.isDur) {
                    AppIcon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            if (item.text.isNotBlank()) {
                AppText(
                    text = item.text,
                    style = LegadoTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.note.isNotBlank()) {
                AppText(
                    text = item.note,
                    style = LegadoTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
