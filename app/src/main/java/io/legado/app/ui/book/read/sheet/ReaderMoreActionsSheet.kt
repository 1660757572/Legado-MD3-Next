package io.legado.app.ui.book.read.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Toc
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CleanHands
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.constant.PageAnim
import io.legado.app.data.entities.Book
import io.legado.app.model.ReadBook
import io.legado.app.ui.book.read.MoreActionIds
import io.legado.app.ui.book.read.ReadBookButtonConfigItem
import io.legado.app.ui.book.read.ReadBookIntent
import io.legado.app.ui.book.read.ReadBookMenuRoute
import io.legado.app.ui.book.read.ReadBookSheet
import io.legado.app.ui.book.read.ReadBookUiState
import io.legado.app.ui.book.read.buildAllReadMenuActionDefs
import io.legado.app.ui.book.read.isReadMenuActionApplicable
import io.legado.app.ui.book.read.readMenuActionScopeLabelRes
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.ConfigListEntry
import io.legado.app.ui.widget.components.ReorderableConfigList
import io.legado.app.ui.widget.components.menu.AppAction
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.menu.AppActionMenu
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.reader.ReaderMenuActionSquare
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import io.legado.app.ui.widget.components.icon.AppIcon
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon

private data class MoreActionSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val applicable: Boolean = true,
    val selected: Boolean = false,
    val onClick: () -> Unit,
    /** Mochi 下的专用图标名；为空时继续走 AppIcon 的自动映射。 */
    val mochiIconName: String? = null,
)

@Composable
fun ReaderMoreActionsSheet(
    show: Boolean,
    state: ReadBookUiState,
    onIntent: (ReadBookIntent) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var editing by remember(show) { mutableStateOf(false) }
    fun dispatch(intent: ReadBookIntent) {
        onDismissRequest()
        onIntent(intent)
    }

    val ownSpecs = moreActionSpecs(state, onIntent, ::dispatch)
    // 与顶栏/底栏/浮动图标共用一个按钮池：池里已有、这里还没自实现的按钮直接补进来，
    // 图标/文案/启用态都跟按钮池保持一致（深浅色、护眼、AI 改写、翻译等）。
    val sharedSpecs = sharedMoreActionSpecs(
        state = state,
        dispatch = ::dispatch,
        ownSpecIds = ownSpecs.mapTo(mutableSetOf()) { it.id },
    )
    val specs = ownSpecs + sharedSpecs
    val knownIds = specs.map { it.id }.toSet()
    val sharedExtraIds = sharedSpecs.map { it.id }
    val defaultIds = MoreActionIds + sharedExtraIds
    val defaultConfig = defaultIds
        .filter { it in knownIds }
        .map { ReadBookButtonConfigItem(it, true) }
    val savedConfig = state.menuConfig.moreActionItems
    val config = if (savedConfig.isEmpty()) {
        defaultConfig
    } else {
        // 旧配置里没有共享池新增的按钮：补到末尾并默认启用，用户不必先去设置里找。
        val savedIds = savedConfig.mapTo(mutableSetOf()) { it.id }
        savedConfig.filter { it.id in knownIds } +
            defaultConfig.filter { it.id !in savedIds }
    }

    val isListLayout = state.menuConfig.moreActionsLayout == MORE_ACTIONS_LAYOUT_LIST
    val density = LocalDensity.current
    val navigationBottom = with(density) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val windowHeight = with(density) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    // 列表版式：在原本半屏高度的基础上再加 60dp，一屏能多显示一行。
    val listBodyHeight = (windowHeight / 2 - navigationBottom + 52.dp).coerceAtLeast(240.dp)
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        animateContentSize = false,
        contentPaddingEnabled = false,
        // 更多菜单固定停在半屏，不允许上拉到全屏；列表版式单独固定高度。
        mochiLargeAllowed = false,
        mochiFixedBodyHeight = listBodyHeight.takeIf { isListLayout },
        // 正文自己管理底边距：补上导航栏安全区，小白条后面不再压住最后一行。
        contentWindowInsets = { WindowInsets.navigationBars },
    ) {
        Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            ReaderBookHeader(book = state.book)
        }
        Spacer(modifier = Modifier.height(16.dp))
        if (editing) {
            MoreActionsConfigContent(
                items = config,
                specs = specs,
                onCancel = { editing = false },
                onSave = {
                    onIntent(ReadBookIntent.SaveMoreActionsConfig(it))
                    editing = false
                },
            )
        } else {
            MoreActionsPager(
                actions = orderedVisibleActions(config, specs) + MoreActionSpec(
                    id = "configure_more_actions",
                    label = stringResource(R.string.more_actions_config),
                    icon = Icons.Default.Settings,
                    onClick = { editing = true },
                ),
                state = state,
                layout = state.menuConfig.moreActionsLayout,
                onIntent = onIntent,
                dispatch = ::dispatch,
                // 列表版式交给外层 Column 约束高度：内容短就贴内容，内容长就占满剩余空间并内部滚动。
                listModifier = if (isListLayout) {
                    Modifier.weight(1f, fill = false)
                } else {
                    Modifier
                },
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * 按钮池里「更多操作」还没有自有实现的那批按钮。
 *
 * 只做形状转换：图标、文案、启用态、点击动作都用按钮池里的定义，
 * 保证同一个按钮在顶栏/底栏/浮动图标/更多菜单里表现一致。
 */
@Composable
private fun sharedMoreActionSpecs(
    state: ReadBookUiState,
    dispatch: (ReadBookIntent) -> Unit,
    ownSpecIds: Set<String>,
): List<MoreActionSpec> {
    val context = LocalContext.current
    val defs = buildAllReadMenuActionDefs(
        context = context,
        state = state,
        eyeProtectionActive = state.eyeProtection.enabled,
        onIntent = dispatch,
    )
    return defs.values
        .filter { it.id !in ownSpecIds && it.id !in MoreSheetPoolDuplicateIds }
        .map { def ->
            MoreActionSpec(
                id = def.id,
                label = def.label,
                icon = def.icon,
                applicable = def.applicable,
                selected = def.isActive,
                onClick = def.onClick,
                mochiIconName = def.mochiIconName,
            )
        }
}

/** 按钮池里与「更多操作」自有条目等价的 id：保留自带实现，避免出现两个同样的格子。 */
private val MoreSheetPoolDuplicateIds = setOf(
    "more_actions",
    "replace",
    "replace_badge",
    "addBookmark",
    // 「设置」与 sheet 自有的「阅读设置」是同一个入口。
    "setting",
)

private fun orderedVisibleActions(
    config: List<ReadBookButtonConfigItem>,
    specs: List<MoreActionSpec>,
): List<MoreActionSpec> {
    val specMap = specs.associateBy { it.id }
    return config.mapNotNull { item ->
        specMap[item.id]?.takeIf { item.enabled && it.applicable }
    }
}

@Composable
private fun MoreActionsPager(
    actions: List<MoreActionSpec>,
    state: ReadBookUiState,
    onIntent: (ReadBookIntent) -> Unit,
    dispatch: (ReadBookIntent) -> Unit,
    layout: String,
    listModifier: Modifier = Modifier,
) {
    if (layout == MORE_ACTIONS_LAYOUT_LIST) {
        MoreActionsList(actions, state, onIntent, dispatch, listModifier)
        return
    }
    val pages = actions.chunked(6).ifEmpty { listOf(emptyList()) }
    val pagerState = rememberPagerState { pages.size }
    val scrollModifier = if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        Modifier.verticalScroll(rememberScrollState())
    } else {
        Modifier
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().then(scrollModifier)) {
        val itemSize = (maxWidth - 48.dp) / 3
        val itemHeight = itemSize / MORE_ACTION_ASPECT
        val rowCount = if (actions.size > 3) 2 else 1
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalPager(
                state = pagerState,
                // 页数很少，手势频繁停在边界；保留平台 stretch 过冲会在松手后反向回弹。
                overscrollEffect = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(
                        itemHeight * rowCount + if (rowCount == 2) 24.dp else 16.dp
                    ),
            ) { page ->
                val pageItems = pages[page]
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pageItems.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { action ->
                                ActionSquareHost(
                                    action = action,
                                    state = state,
                                    onIntent = onIntent,
                                    dispatch = dispatch,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            // 分页指示器：没有它用户不知道这一屏还能左右滑
            if (pages.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    pages.indices.forEach { index ->
                        val isCurrent = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (isCurrent) 16.dp else 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (isCurrent) {
                                        LegadoTheme.colorScheme.primary
                                    } else {
                                        LegadoTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                    }
                                )
                                .semantics {
                                    contentDescription = "${index + 1}/${pages.size}"
                                    selected = isCurrent
                                },
                        )
                    }
                }
            }
        }
    }
}

private const val MORE_ACTIONS_LAYOUT_LIST = "list"

/** 更多菜单网格格子的宽高比：比正方形略扁，压低每个按钮的高度。 */
private const val MORE_ACTION_ASPECT = 1.16f

/** 列表版式：单列可滚动，行尾箭头表示可展开二级菜单。 */
@Composable
private fun MoreActionsList(
    actions: List<MoreActionSpec>,
    state: ReadBookUiState,
    onIntent: (ReadBookIntent) -> Unit,
    dispatch: (ReadBookIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        // Mochi 的列表不是裸行堆叠：整块行容器带一层圆角底色，行本身就是它的子项。
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(LegadoTheme.colorScheme.surfaceContainerLow)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            actions.forEachIndexed { index, action ->
                ActionListRow(
                    action = action,
                    state = state,
                    onIntent = onIntent,
                    dispatch = dispatch,
                )
                if (index != actions.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 2.dp),
                        thickness = 1.dp,
                        color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionListRow(
    action: MoreActionSpec,
    state: ReadBookUiState,
    onIntent: (ReadBookIntent) -> Unit,
    dispatch: (ReadBookIntent) -> Unit,
) {
    var expanded by remember(action.id) { mutableStateOf(false) }
    val opensSubMenu = action.id == "image_style" || action.id == "page_anim" ||
            action.id == "change_source" || action.id == "refresh" ||
            action.id == "source_custom_button"
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button) {
                    if (opensSubMenu) expanded = true else action.onClick()
                }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val iconTint = if (action.selected) {
                LegadoTheme.colorScheme.primary
            } else {
                LegadoTheme.colorScheme.onSurfaceVariant
            }
            if (action.mochiIconName != null && LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                MochiIonicon(
                    name = action.mochiIconName,
                    contentDescription = null,
                    tint = iconTint,
                    size = 24.dp,
                    style = MochiIconStyle.Outline,
                    optical = false,
                )
            } else {
                AppIcon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = iconTint,
                )
            }
            Text(
                text = action.label,
                style = LegadoTheme.typography.bodyMedium,
                color = if (action.selected) {
                    LegadoTheme.colorScheme.primary
                } else {
                    LegadoTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f),
            )
            if (opensSubMenu) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(LegadoTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.expand),
                        modifier = Modifier.size(18.dp),
                        tint = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        MoreActionPopup(
            action = action,
            state = state,
            onIntent = onIntent,
            dispatch = dispatch,
            expanded = expanded,
            onDismiss = { expanded = false },
        )
    }
}

@Composable
private fun ActionSquareHost(
    action: MoreActionSpec,
    state: ReadBookUiState,
    onIntent: (ReadBookIntent) -> Unit,
    dispatch: (ReadBookIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(action.id) { mutableStateOf(false) }
    val hasMore = action.id == "change_source" || action.id == "refresh" ||
            action.id == "source_custom_button"
    Box(modifier = modifier) {
        ReaderMenuActionSquare(
            icon = action.icon,
            text = action.label,
            mochiIconName = action.mochiIconName,
            selected = action.selected,
            hasMore = hasMore,
            cellAspectRatio = MORE_ACTION_ASPECT,
            onClick = if (action.id == "image_style" || action.id == "page_anim") {
                { expanded = true }
            } else {
                action.onClick
            },
            onMoreClick = { expanded = true },
        )
        MoreActionPopup(
            action = action,
            state = state,
            onIntent = onIntent,
            dispatch = dispatch,
            expanded = expanded,
            onDismiss = { expanded = false },
        )
    }
}

/** 网格格子和列表行共用的二级菜单锚点。 */
@Composable
private fun BoxScope.MoreActionPopup(
    action: MoreActionSpec,
    state: ReadBookUiState,
    onIntent: (ReadBookIntent) -> Unit,
    dispatch: (ReadBookIntent) -> Unit,
    expanded: Boolean,
    onDismiss: () -> Unit,
) {
    when (action.id) {
        "source_custom_button" -> AppActionMenu(
            groups = persistentListOf(
                AppActionGroup(
                    id = ReaderMoreSourceCustomGroup,
                    actions = persistentListOf(
                        AppAction(
                            id = ReaderMoreSourceCustomLong,
                            label = stringResource(R.string.source_custom_button_long_action),
                        ),
                    ),
                ),
            ),
            onAction = { dispatch(ReadBookIntent.SourceCustomButton(true)) },
            modifier = Modifier.matchParentSize(),
            embeddedExpanded = expanded,
            onDismissRequest = onDismiss,
            trigger = {},
        )

        "change_source" -> AppActionMenu(
            groups = persistentListOf(
                AppActionGroup(
                    id = ReaderMoreChangeSourceGroup,
                    actions = persistentListOf(
                        AppAction(
                            id = ReaderMoreChangeBookSource,
                            label = stringResource(R.string.change_origin),
                        ),
                        AppAction(
                            id = ReaderMoreChangeChapterSource,
                            label = stringResource(R.string.chapter_change_source),
                        ),
                    ),
                ),
            ),
            onAction = { id ->
                when (id) {
                    ReaderMoreChangeBookSource -> dispatch(ReadBookIntent.MenuBookChangeSource)
                    ReaderMoreChangeChapterSource ->
                        dispatch(ReadBookIntent.MenuChapterChangeSource)
                }
            },
            modifier = Modifier.matchParentSize(),
            embeddedExpanded = expanded,
            onDismissRequest = onDismiss,
            trigger = {},
        )

        "refresh" -> AppActionMenu(
            groups = persistentListOf(
                AppActionGroup(
                    id = ReaderMoreRefreshGroup,
                    actions = persistentListOf(
                        AppAction(
                            id = ReaderMoreRefreshDur,
                            label = stringResource(R.string.menu_refresh_dur),
                        ),
                        AppAction(
                            id = ReaderMoreRefreshAfter,
                            label = stringResource(R.string.menu_refresh_after),
                        ),
                        AppAction(
                            id = ReaderMoreRefreshAll,
                            label = stringResource(R.string.menu_refresh_all),
                        ),
                    ),
                ),
            ),
            onAction = { id ->
                when (id) {
                    ReaderMoreRefreshDur -> dispatch(ReadBookIntent.MenuRefreshDur)
                    ReaderMoreRefreshAfter -> dispatch(ReadBookIntent.MenuRefreshAfter)
                    ReaderMoreRefreshAll -> dispatch(ReadBookIntent.MenuRefreshAll)
                }
            },
            modifier = Modifier.matchParentSize(),
            embeddedExpanded = expanded,
            onDismissRequest = onDismiss,
            trigger = {},
        )

        "image_style" -> ImageStyleDropdown(
            expanded = expanded,
            currentStyle = state.book?.getImageStyle() ?: Book.imgStyleDefault,
            modifier = Modifier.matchParentSize(),
            onDismissRequest = onDismiss,
            onIntent = onIntent,
        )

        "page_anim" -> PageAnimDropdown(
            expanded = expanded,
            currentPageAnim = state.book?.getPageAnim() ?: -1,
            modifier = Modifier.matchParentSize(),
            onDismissRequest = onDismiss,
            onIntent = onIntent,
        )
    }
}

@Composable
private fun MoreActionsConfigContent(
    items: List<ReadBookButtonConfigItem>,
    specs: List<MoreActionSpec>,
    onCancel: () -> Unit,
    onSave: (List<ReadBookButtonConfigItem>) -> Unit,
) {
    val context = LocalContext.current
    val meta = specs.associateBy { it.id }
    val entries = items.mapNotNull { item ->
        meta[item.id]?.let { spec ->
            ConfigListEntry(
                id = item.id,
                enabled = item.enabled,
                icon = spec.icon,
                label = spec.label,
                subtitle = readMenuActionScopeLabelRes(item.id)?.let(context::getString),
            )
        }
    }

    ReorderableConfigList(
        initialEntries = entries,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        onDismiss = onCancel,
        onConfirm = { confirmed ->
            onSave(confirmed.map { ReadBookButtonConfigItem(it.id, it.enabled) })
        },
    )
}

@Composable
private fun moreActionSpecs(
    state: ReadBookUiState,
    onIntent: (ReadBookIntent) -> Unit,
    dispatch: (ReadBookIntent) -> Unit,
): List<MoreActionSpec> = listOf(
    // 换源/刷新/下载/目录规则/编码这类的适用条件统一走按钮注册表，
    // 免得同一本书在这里能看见、在底栏却被过滤掉（反之亦然）。
    MoreActionSpec(
        "source_custom_button", stringResource(R.string.custom_button), Icons.Default.Extension,
        applicable = isReadMenuActionApplicable("source_custom_button", state),
        onClick = { dispatch(ReadBookIntent.SourceCustomButton(false)) },
    ),
    // 书源四项：顶栏那行在开胶囊或「精简顶部按钮」时不可达，这里作为兜底入口
    MoreActionSpec(
        "source_login", stringResource(R.string.login), Icons.AutoMirrored.Filled.Login,
        applicable = isReadMenuActionApplicable("source_login", state),
        onClick = { dispatch(ReadBookIntent.ShowLogin) },
    ),
    MoreActionSpec(
        "source_pay", stringResource(R.string.chapter_pay), Icons.Default.Payment,
        applicable = isReadMenuActionApplicable("source_pay", state),
        onClick = { dispatch(ReadBookIntent.PayAction) },
    ),
    MoreActionSpec(
        "edit_source", stringResource(R.string.edit_source), Icons.Default.Edit,
        applicable = isReadMenuActionApplicable("edit_source", state),
        onClick = { dispatch(ReadBookIntent.OpenSourceEdit) },
    ),
    MoreActionSpec(
        "disable_source", stringResource(R.string.disable_source), Icons.Default.Block,
        applicable = isReadMenuActionApplicable("disable_source", state),
        onClick = { dispatch(ReadBookIntent.DisableSource) },
    ),
    MoreActionSpec(
        "change_source", stringResource(R.string.change_origin), Icons.Default.SwapHoriz,
        applicable = isReadMenuActionApplicable("change_source", state),
        onClick = { dispatch(ReadBookIntent.MenuChangeSource) }),
    MoreActionSpec(
        "refresh", stringResource(R.string.menu_refresh), Icons.Default.Refresh,
        applicable = isReadMenuActionApplicable("refresh", state),
        onClick = { dispatch(ReadBookIntent.MenuRefreshDur) }),
    MoreActionSpec(
        "download", stringResource(R.string.offline_cache), Icons.Default.CloudDownload,
        applicable = isReadMenuActionApplicable("download", state),
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.Download)) }),
    MoreActionSpec(
        "audio_download",
        stringResource(R.string.read_aloud_audio_download_entry), Icons.Default.Download,
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.AudioDownload)) }),
    MoreActionSpec(
        "toc_rule", stringResource(R.string.txt_toc_rule), Icons.AutoMirrored.Filled.Toc,
        applicable = isReadMenuActionApplicable("toc_rule", state),
        onClick = { dispatch(ReadBookIntent.MenuTocRegex) }),
    MoreActionSpec(
        "charset", stringResource(R.string.set_charset), Icons.Default.Translate,
        applicable = isReadMenuActionApplicable("charset", state),
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.Charset)) }),
    MoreActionSpec(
        "ai_chat", stringResource(R.string.ai_chat), Icons.AutoMirrored.Filled.Chat,
        onClick = { dispatch(ReadBookIntent.OpenAiChat) }),
    // 朗读入口：与底栏按钮同一套语义——朗读中点击回到听书页，未朗读则直接开始。
    // 两种分支都要收起本 sheet：这里用 dispatch（先 dismiss 再发 intent），
    // 直接 onIntent 只会关掉底部菜单栏，更多菜单面板会留在屏幕上。
    MoreActionSpec(
        "read_aloud", stringResource(R.string.read_aloud), Icons.Default.RecordVoiceOver,
        selected = state.isReadAloudRunning,
        onClick = {
            if (state.isReadAloudRunning) {
                dispatch(ReadBookIntent.ReadAloudAction)
            } else {
                onIntent(ReadBookIntent.HideMenu)
                dispatch(ReadBookIntent.ToggleReadAloud)
            }
        },
        mochiIconName = "headset"),
    MoreActionSpec(
        "edit_content", stringResource(R.string.edit_content), Icons.Default.Edit,
        onClick = { dispatch(ReadBookIntent.OpenContentEdit) }),
    MoreActionSpec(
        "add_bookmark", stringResource(R.string.bookmark_add), Icons.Default.Bookmark,
        onClick = { dispatch(ReadBookIntent.AddBookmark) }),
    MoreActionSpec(
        "text_processing", stringResource(R.string.text_processing), Icons.Default.FindReplace,
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.TextProcessing)) }),
    MoreActionSpec(
        "highlight_rule", stringResource(R.string.highlight_rule_config), Icons.Default.Tune,
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.HighlightRuleConfig)) }),
    MoreActionSpec(
        "read_style", stringResource(R.string.read_config), Icons.Default.DisplaySettings,
        onClick = { dispatch(ReadBookIntent.OpenReadMenuRoute(ReadBookMenuRoute.ReadStyle)) }),
    MoreActionSpec(
        "reverse_content", stringResource(R.string.reverse_content), Icons.Default.SwapVert,
        onClick = { dispatch(ReadBookIntent.MenuReverseContent) }),
    MoreActionSpec(
        "re_segment", stringResource(R.string.re_segment), Icons.AutoMirrored.Filled.Toc,
        selected = state.reSegment, onClick = { onIntent(ReadBookIntent.MenuReSegment) }),
    MoreActionSpec(
        "del_ruby", stringResource(R.string.del_ruby_tag), Icons.Default.CleanHands,
        applicable = state.isEpub, selected = state.delRubyTag,
        onClick = { onIntent(ReadBookIntent.MenuDelRubyTag) }),
    MoreActionSpec(
        "del_h", stringResource(R.string.del_h_tag), Icons.Default.CleanHands,
        applicable = state.isEpub, selected = state.delHTag,
        onClick = { onIntent(ReadBookIntent.MenuDelHTag) }),
    MoreActionSpec(
        "image_style", stringResource(R.string.image_style), Icons.Default.Image,
        onClick = {}),
    MoreActionSpec(
        "page_anim", stringResource(R.string.book_page_anim), Icons.Default.Animation,
        onClick = {}, mochiIconName = "copy"),
    MoreActionSpec(
        "simulated_reading", stringResource(R.string.simulated_reading), Icons.Default.AutoStories,
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.SimulatedReading)) }),
    MoreActionSpec(
        "ambience", stringResource(R.string.ambience), Icons.Default.GraphicEq,
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.Ambience)) }),
    MoreActionSpec(
        "get_progress", stringResource(R.string.get_book_progress), Icons.Default.Sync,
        applicable = state.inBookshelf && state.isReadingProgressSyncConfigured,
        onClick = { dispatch(ReadBookIntent.MenuGetProgress) }),
    MoreActionSpec(
        "cover_progress", stringResource(R.string.cover_book_progress), Icons.Default.Sync,
        applicable = state.inBookshelf && state.isReadingProgressSyncConfigured,
        onClick = { dispatch(ReadBookIntent.MenuCoverProgress) }),
    MoreActionSpec(
        "bubble_style", stringResource(R.string.bubble_config), Icons.Default.Comment,
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.BubbleStyle)) }),
    MoreActionSpec(
        "bottom_button_config", stringResource(R.string.config_btn), Icons.Default.Settings,
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.ToolButtonConfig)) }),
    MoreActionSpec(
        "log", stringResource(R.string.log), Icons.Default.BugReport,
        onClick = { onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.AppLog)) }),
)

// 动作格菜单的稳定 ID：文案与顺序可变，ID 只由语义决定。
private const val ReaderMoreSourceCustomGroup = "reader_more_source_custom"
private const val ReaderMoreSourceCustomLong = "reader_more_source_custom_long"
private const val ReaderMoreChangeSourceGroup = "reader_more_change_source"
private const val ReaderMoreChangeBookSource = "reader_more_change_book_source"
private const val ReaderMoreChangeChapterSource = "reader_more_change_chapter_source"
private const val ReaderMoreRefreshGroup = "reader_more_refresh"
private const val ReaderMoreRefreshDur = "reader_more_refresh_dur"
private const val ReaderMoreRefreshAfter = "reader_more_refresh_after"
private const val ReaderMoreRefreshAll = "reader_more_refresh_all"
private const val ReaderMoreImageStyleGroup = "reader_more_image_style"
private const val ReaderMoreImageStyleIdPrefix = "reader_more_image_style:"
private const val ReaderMorePageAnimGroup = "reader_more_page_anim"
private const val ReaderMorePageAnimIdPrefix = "reader_more_page_anim:"

@Composable
private fun ImageStyleDropdown(
    expanded: Boolean,
    currentStyle: String,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
    onIntent: (ReadBookIntent) -> Unit,
) {
    val options = listOf(
        R.string.btn_default_s to Book.imgStyleDefault,
        R.string.image_style_full to Book.imgStyleFull,
        R.string.image_style_text to Book.imgStyleText,
        R.string.image_style_single to Book.imgStyleSingle,
    )
    AppActionMenu(
        groups = persistentListOf(
            AppActionGroup(
                id = ReaderMoreImageStyleGroup,
                actions = options.map { (label, style) ->
                    AppAction(
                        id = "$ReaderMoreImageStyleIdPrefix$style",
                        label = stringResource(label),
                        selected = currentStyle == style,
                    )
                }.toImmutableList(),
            ),
        ),
        onAction = { id ->
            options.firstOrNull { (_, style) -> style == id.removePrefix(ReaderMoreImageStyleIdPrefix) }
                ?.let { (_, style) -> onIntent(ReadBookIntent.MenuImageStyle(style)) }
        },
        modifier = modifier,
        embeddedExpanded = expanded,
        onDismissRequest = onDismissRequest,
        trigger = {},
    )
}

@Composable
private fun PageAnimDropdown(
    expanded: Boolean,
    currentPageAnim: Int,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
    onIntent: (ReadBookIntent) -> Unit,
) {
    val pageAnimOptions = listOf(
        R.string.btn_default_s to -1,
        R.string.page_anim_cover to PageAnim.coverPageAnim,
        R.string.page_anim_slide to PageAnim.slidePageAnim,
        R.string.page_anim_simulation to PageAnim.simulationPageAnim,
        R.string.page_anim_ios_curl to PageAnim.iosCurlPageAnim,
        R.string.page_anim_google_curl to PageAnim.googleCurlPageAnim,
        R.string.page_anim_parallax to PageAnim.parallaxPageAnim,
        R.string.page_anim_scroll to PageAnim.scrollPageAnim,
        R.string.page_anim_fade to PageAnim.fadePageAnim,
        R.string.page_anim_water_ripple to PageAnim.waterRipplePageAnim,
        R.string.page_anim_none to PageAnim.noAnim,
    )
    AppActionMenu(
        groups = persistentListOf(
            AppActionGroup(
                id = ReaderMorePageAnimGroup,
                actions = pageAnimOptions.map { (label, value) ->
                    AppAction(
                        id = "$ReaderMorePageAnimIdPrefix$value",
                        label = stringResource(label),
                        selected = currentPageAnim == value,
                    )
                }.toImmutableList(),
            ),
        ),
        onAction = { id ->
            id.removePrefix(ReaderMorePageAnimIdPrefix).toIntOrNull()
                ?.takeIf { value -> pageAnimOptions.any { (_, option) -> option == value } }
                ?.let { value ->
                    // 先写回书籍再通知页面：顺序与旧菜单一致，页面据此重建渲染器。
                    ReadBook.book?.setPageAnim(value)
                    onIntent(ReadBookIntent.PageAnimChanged)
                }
        },
        modifier = modifier,
        embeddedExpanded = expanded,
        onDismissRequest = onDismissRequest,
        trigger = {},
    )
}
