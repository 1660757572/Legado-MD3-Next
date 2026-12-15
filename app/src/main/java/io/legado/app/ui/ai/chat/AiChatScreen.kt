package io.legado.app.ui.ai.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import io.legado.app.ui.widget.components.MochiSnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.domain.model.AiMessageRole
import io.legado.app.domain.model.AiReasoningLevel
import io.legado.app.ui.ai.AiReasoningModeButton
import io.legado.app.domain.model.AiMessagePart
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.AppThemeMode
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.ProvideAppContentColor
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.button.series.SmallPlainButton
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.card.resolveBaseCardShape
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import io.legado.app.ui.theme.hazeStyle.HazeLegado
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.MochiTextFieldDefaults
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.navigation.MochiSidebarHeader
import ui.feice.mochi.navigation.MochiSidebarHeaderButton
import ui.feice.mochi.navigation.MochiSidebarItem
import ui.feice.mochi.navigation.MochiSidebarLayout
import ui.feice.mochi.navigation.MochiSidebarSectionHeader
import ui.feice.mochi.navigation.MochiSidebarStyle
import ui.feice.mochi.navigation.rememberMochiSidebarState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun AiChatRouteScreen(
    readingContext: AiReadingContext? = null,
    initialDraft: String? = null,
    onBackClick: () -> Unit,
    onOpenBookInfo: (AiChatBookResultUi) -> Unit,
    /** 阅读页 sheet 打开时若不是空白新对话，默认开一段新对话，避免接上一本书的上下文。 */
    startNewConversationOnOpen: Boolean = false,
    viewModel: AiChatViewModel = koinViewModel()
) {
    LaunchedEffect(readingContext) {
        viewModel.onIntent(AiChatIntent.SetReadingContext(readingContext))
    }
    LaunchedEffect(startNewConversationOnOpen) {
        if (startNewConversationOnOpen && viewModel.uiState.value.messages.isNotEmpty()) {
            viewModel.onIntent(AiChatIntent.NewConversation)
        }
    }
    AiChatScreen(
        state = viewModel.uiState.collectAsStateWithLifecycle().value,
        effects = viewModel.effects,
        onIntent = viewModel::onIntent,
        onBackClick = onBackClick,
        onOpenBookInfo = onOpenBookInfo,
        initialDraft = initialDraft,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    state: AiChatUiState,
    effects: Flow<AiChatEffect>,
    onIntent: (AiChatIntent) -> Unit,
    onBackClick: () -> Unit,
    onOpenBookInfo: (AiChatBookResultUi) -> Unit,
    initialDraft: String? = null,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val mochiSidebarState = rememberMochiSidebarState()
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    var draft by rememberSaveable { mutableStateOf(initialDraft.orEmpty()) }
    val listState = rememberLazyListState()
    // 阅读页 AI 对话固定用中性底色：浅色 #EEEEEE、深色 #121212，
    // 避免跟着主题的彩色 surface 走，和对话正文的白/黑卡片形成稳定的层次。
    val aiChatBackground = if (LegadoTheme.isDark) Color(0xFF121212) else Color(0xFFEEEEEE)
    // 顶栏渐进模糊：正文作为 haze source，顶部遮罩按竖向渐变逐渐透明。
    val chatHazeState = remember { HazeState() }
    val topHazeStyle = HazeLegado.ultraThinPlus(
        containerColor = aiChatBackground,
    )
    val density = LocalDensity.current
    var topOverlayHeightPx by remember { mutableIntStateOf(0) }
    var bottomOverlayHeightPx by remember { mutableIntStateOf(0) }
    var initiallyPositionedConversationId by remember { mutableStateOf<String?>(null) }
    var errorDialogMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarActionLabel = stringResource(R.string.details)
    val errorDialogTitle = stringResource(R.string.error_details)
    val currentConversation = state.conversations.firstOrNull {
        it.id == state.currentConversationId
    } ?: state.conversations.firstOrNull { it.isSelected }
    val conversationTitle = currentConversation?.title?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.ai_chat)
    val modelName = currentConversation?.modelName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.ai_select_model)
    val assistantLabel = when {
        currentConversation == null -> ""
        currentConversation.providerName.isNotBlank() &&
            currentConversation.modelName.isNotBlank() -> {
            "${currentConversation.providerName} ${currentConversation.modelName}"
        }

        currentConversation.modelName.isNotBlank() -> currentConversation.modelName
        else -> ""
    }
    // 底部渐进色必须就是页面自己的背景色。之前这里在生成中用 lerp 混向 secondaryContainer，
    // 那是跟着种子色走的粉/橙，底部那条模糊带一下就和正文背景不是一个颜色，看着像没沉浸。
    val bottomGradientColor = aiChatBackground

    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is AiChatEffect.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = snackbarActionLabel
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        errorDialogMessage = effect.message
                    }
                }
            }
        }
    }

    val openChatList: () -> Unit = {
        if (isMochi) {
            mochiSidebarState.open()
        } else {
            scope.launch { drawerState.open() }
        }
    }
    val chatPane: @Composable () -> Unit = {
        AppScaffold(
            snackbarHost = { MochiSnackbarHost(snackbarHostState) },
            alwaysDrawBehindBars = true,
            contentWindowInsets = WindowInsets(0),
            backgroundColorOverride = aiChatBackground,
        ) {
            // Track whether user is near the bottom
            val isNearBottom by remember {
                derivedStateOf {
                    val info = listState.layoutInfo
                    val lastVisible = info.visibleItemsInfo.lastOrNull()
                    lastVisible == null || lastVisible.index >= info.totalItemsCount - 3
                }
            }
            val isAtBottom by remember {
                derivedStateOf {
                    val info = listState.layoutInfo
                    val lastVisible = info.visibleItemsInfo.lastOrNull()
                    lastVisible == null || lastVisible.index >= info.totalItemsCount - 1
                }
            }

            // Stick-to-bottom: tracks whether user has scrolled away
            var shouldStickToBottom by remember { mutableStateOf(true) }

            // Position immediately at the bottom once this conversation is laid out.
            LaunchedEffect(
                state.currentConversationId,
                state.messages.size,
                state.streamingMessage?.id
            ) {
                val conversationId = state.currentConversationId ?: currentConversation?.id
                if (conversationId == null ||
                    initiallyPositionedConversationId == conversationId ||
                    (state.messages.isEmpty() && state.streamingMessage == null)
                ) {
                    return@LaunchedEffect
                }
                val bottomAnchorIndex = state.messages.size +
                    if (state.streamingMessage != null) 1 else 0
                snapshotFlow { listState.layoutInfo.totalItemsCount }
                    .first { it > bottomAnchorIndex }
                listState.scrollToItem(bottomAnchorIndex)
                initiallyPositionedConversationId = conversationId
                shouldStickToBottom = true
            }

            // Update stick-to-bottom when user scrolls
            LaunchedEffect(listState) {
                snapshotFlow { listState.isScrollInProgress to isNearBottom }
                    .collectLatest { (isScrolling, nearBottom) ->
                        if (isScrolling) {
                            shouldStickToBottom = nearBottom
                        }
                    }
            }

            // When streaming message changes, re-evaluate stick
            LaunchedEffect(state.streamingMessage?.id) {
                if (shouldStickToBottom || isNearBottom) {
                    shouldStickToBottom = true
                }
            }

            // Auto-scroll: when messages or streaming content changes, scroll to bottom if sticking
            LaunchedEffect(
                shouldStickToBottom,
                state.messages.size,
                state.streamingMessage?.content?.length,
                state.streamingMessage?.reasoning?.length,
                state.streamingMessage?.toolTrace?.length
            ) {
                if (shouldStickToBottom && !listState.isScrollInProgress) {
                    val lastIndex = listState.layoutInfo.totalItemsCount - 1
                    if (lastIndex >= 0) {
                        listState.animateScrollToItem(lastIndex)
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                val systemBottomPadding = maxOf(
                    WindowInsets.ime.asPaddingValues().calculateBottomPadding(),
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                )
                val topContentPadding = with(density) {
                    topOverlayHeightPx.toDp()
                }
                val bottomContentPadding = with(density) {
                    bottomOverlayHeightPx.toDp()
                } + systemBottomPadding

                // 相关书籍列表已改为「每次回答内容后面的打开入口」，会话末尾不再聚合卡片。

                // Message list
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(chatHazeState),
                    contentPadding = PaddingValues(
                        start = 8.dp,
                        top = topContentPadding + 8.dp,
                        end = 8.dp,
                        bottom = bottomContentPadding + 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.messages.isEmpty() && state.streamingMessage == null) {
                        item {
                            if (isMochi) MochiEmptyChatHint() else EmptyChatHint()
                        }
                    }
                    items(state.messages, key = { it.id }) { message ->
                        ChatMessageItem(
                            message = message,
                            isStreaming = false,
                            assistantLabel = assistantLabel,
                            onOpenBookInfo = onOpenBookInfo,
                            onCopy = {
                                scope.launch {
                                    clipboard.setClipEntry(
                                        ClipEntry(ClipData.newPlainText("content", message.content))
                                    )
                                }
                            },
                            onRegenerate = if (message.role == AiMessageRole.ASSISTANT && message.parentMessageId != null) {
                                { onIntent(AiChatIntent.RegenerateMessage(message.id)) }
                            } else null,
                            onSwitchBranch = if (message.totalBranches > 1) { direction ->
                                val siblings = state.messages.filter {
                                    it.parentMessageId == message.parentMessageId && it.role == message.role
                                }
                                val currentIdx = siblings.indexOfFirst { it.id == message.id }
                                if (currentIdx >= 0) {
                                    val targetIdx = when (direction) {
                                        -1 -> (currentIdx - 1).coerceAtLeast(0)
                                        1 -> (currentIdx + 1).coerceAtMost(siblings.size - 1)
                                        else -> currentIdx
                                    }
                                    siblings.getOrNull(targetIdx)?.let {
                                        onIntent(AiChatIntent.SwitchBranch(it.id))
                                    }
                                }
                            } else null
                        )
                    }
                    // Streaming message
                    val streaming = state.streamingMessage
                    if (streaming != null) {
                        item(key = "streaming") {
                            ChatMessageItem(
                                message = streaming,
                                isStreaming = true,
                                assistantLabel = assistantLabel,
                                onOpenBookInfo = onOpenBookInfo,
                                onCopy = {}
                            )
                        }
                    }
                    // Bottom anchor for scroll target
                    item(key = "bottom_anchor") {
                        Spacer(modifier = Modifier.height(1.dp))
                    }
                }

                // Draw behind both the floating input and the system navigation/IME area.
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(bottomContentPadding - systemBottomPadding)
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to bottomGradientColor.copy(alpha = 0f),
                                        0.58f to bottomGradientColor.copy(alpha = 0f),
                                        0.82f to bottomGradientColor.copy(alpha = 0.64f),
                                        1f to bottomGradientColor
                                    )
                                )
                            )
                    )
                    // 手势条那一条直接铺页面背景色：不铺的话底部渐变会断在手势条上沿，
                    // 手势条背后露出的是系统壁纸感的透明区，看着像「没沉浸」。
                    if (systemBottomPadding > 0.dp) {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(systemBottomPadding)
                                .background(bottomGradientColor)
                        )
                    }
                }

                // Bottom controls consume IME/navigation insets exactly once.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .imePadding()
                        .then(
                            if (isMochi) {
                                Modifier.windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                            } else {
                                Modifier.navigationBarsPadding()
                            }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { bottomOverlayHeightPx = it.height }
                    ) {
                        Spacer(
                            modifier = Modifier
                                .matchParentSize()
                                .hazeBlur(
                                    input = HazeInput.Sources(chatHazeState),
                                    style = topHazeStyle.then {
                                        progressive(
                                            HazeProgressive.verticalGradient(
                                                startIntensity = 0f,
                                                endIntensity = 1f,
                                            )
                                        )
                                    },
                                )
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0f to aiChatBackground.copy(alpha = 0f),
                                            0.28f to aiChatBackground.copy(alpha = 0.42f),
                                            0.72f to aiChatBackground.copy(alpha = 0.78f),
                                            1f to aiChatBackground.copy(alpha = 0.94f),
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 32.dp)
                        ) {
                            if (!isAtBottom &&
                                (state.messages.isNotEmpty() || state.streamingMessage != null)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SmallPlainButton(
                                        onClick = {
                                            scope.launch {
                                                val lastIndex =
                                                    listState.layoutInfo.totalItemsCount - 1
                                                if (lastIndex >= 0) {
                                                    listState.animateScrollToItem(lastIndex)
                                                }
                                                shouldStickToBottom = true
                                            }
                                        },
                                        icon = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(
                                            R.string.ai_scroll_to_bottom
                                        ),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(LegadoTheme.colorScheme.surfaceVariant)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            state.pendingToolConfirmation?.let { confirmation ->
                                PendingToolConfirmationCard(
                                    confirmation = confirmation,
                                    onConfirm = {
                                        onIntent(AiChatIntent.ConfirmPendingTool)
                                    },
                                    onReject = {
                                        onIntent(AiChatIntent.RejectPendingTool)
                                    }
                                )
                            }
                            state.readingContext?.let { ctx ->
                                ReadingContextBar(
                                    context = ctx,
                                    onClear = { onIntent(AiChatIntent.SetReadingContext(null)) }
                                )
                            }
                            ChatInputBar(
                                value = draft,
                                isSending = state.isSending,
                                reasoningLevel = state.reasoningLevel,
                                models = state.availableModels,
                                onValueChange = { draft = it },
                                onSend = {
                                    val text = draft
                                    draft = ""
                                    onIntent(AiChatIntent.SendMessage(text))
                                },
                                onStop = { onIntent(AiChatIntent.StopGenerating) },
                                onUpdateReasoningLevel = {
                                    onIntent(AiChatIntent.UpdateReasoningLevel(it))
                                },
                                onSelectModel = {
                                    onIntent(AiChatIntent.SelectModel(it))
                                }
                            )
                        }
                    }
                }

                // Top controls draw above the list while keeping actions below the status bar.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { topOverlayHeightPx = it.height }
                ) {
                    Spacer(
                        modifier = Modifier
                            .matchParentSize()
                            .hazeBlur(
                                input = HazeInput.Sources(chatHazeState),
                                style = topHazeStyle.then {
                                    progressive(
                                        HazeProgressive.verticalGradient(
                                            startIntensity = 1f,
                                            endIntensity = 0f,
                                        )
                                    )
                                },
                            )
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0f to aiChatBackground.copy(alpha = 0.88f),
                                        0.38f to aiChatBackground.copy(alpha = 0.72f),
                                        0.72f to aiChatBackground.copy(alpha = 0.40f),
                                        1f to aiChatBackground.copy(alpha = 0f)
                                    )
                                )
                            )
                    )
                    if (isMochi) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .height(56.dp)
                                .padding(horizontal = 16.dp),
                        ) {
                            MochiIconButton(
                                onClick = openChatList,
                                modifier = Modifier.align(Alignment.CenterStart),
                                style = MochiButtonStyle.Glass,
                                size = 44.dp,
                            ) {
                                AppIcon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = stringResource(R.string.ai_recent_chats),
                                    tint = LegadoTheme.colorScheme.onSurface,
                                )
                            }
                            AppText(
                                text = conversationTitle,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 64.dp),
                                style = LegadoTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = LegadoTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            MochiIconButton(
                                onClick = { onIntent(AiChatIntent.NewConversation) },
                                modifier = Modifier.align(Alignment.CenterEnd),
                                style = MochiButtonStyle.Glass,
                                size = 44.dp,
                            ) {
                                AppIcon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.ai_new_chat),
                                    tint = LegadoTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediumTonalButton(
                            onClick = onBackClick,
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.back),
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Surface(
                                modifier = Modifier.height(40.dp),
                                shape = RoundedCornerShape(50),
                                color = LegadoTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    modifier = Modifier
                                        .height(40.dp)
                                        .padding(horizontal = 12.dp),
                                    horizontalAlignment = Alignment.Start,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    AppText(
                                        text = conversationTitle,
                                        style = LegadoTheme.typography.labelMediumEmphasized,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    AppText(
                                        text = modelName,
                                        style = LegadoTheme.typography.labelSmall,
                                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MediumTonalButton(
                                onClick = openChatList,
                                icon = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.ai_recent_chats)
                            )
                            MediumTonalButton(
                                onClick = { onIntent(AiChatIntent.NewConversation) },
                                icon = Icons.Default.Add,
                                contentDescription = stringResource(R.string.ai_new_chat)
                            )
                        }
                    }
                    }
                }

                // （已移除思考/生成期间的屏幕边缘流光：阅读页里它盖在正文上方太抢眼。）
            }
        }
    }

    if (isMochi) {
        MochiSidebarLayout(
            state = mochiSidebarState,
            style = MochiSidebarStyle.Floating,
            swipeToOpen = true,
            sidebar = {
                MochiRecentChatsSidebar(
                    conversations = state.conversations,
                    onNewChat = {
                        onIntent(AiChatIntent.NewConversation)
                        mochiSidebarState.close()
                    },
                    onSelectConversation = {
                        onIntent(AiChatIntent.SelectConversation(it))
                        mochiSidebarState.close()
                    },
                    onDeleteConversation = {
                        onIntent(AiChatIntent.DeleteConversation(it))
                    },
                )
            },
        ) {
            chatPane()
        }
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                RecentChatsDrawer(
                    conversations = state.conversations,
                    onNewChat = {
                        onIntent(AiChatIntent.NewConversation)
                        scope.launch { drawerState.close() }
                    },
                    onSelectConversation = {
                        onIntent(AiChatIntent.SelectConversation(it))
                        scope.launch { drawerState.close() }
                    },
                    onDeleteConversation = {
                        onIntent(AiChatIntent.DeleteConversation(it))
                    }
                )
            }
        ) {
            chatPane()
        }
    }

    AppAlertDialog(
        show = errorDialogMessage != null,
        onDismissRequest = { errorDialogMessage = null },
        title = errorDialogTitle,
        text = errorDialogMessage,
        confirmText = stringResource(R.string.ok),
        onConfirm = { errorDialogMessage = null }
    )
}

@Composable
private fun PendingToolConfirmationCard(
    confirmation: AiToolConfirmationUi,
    onConfirm: () -> Unit,
    onReject: () -> Unit
) {
    GlassCard(
        containerColor = LegadoTheme.colorScheme.tertiaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            AppText(
                text = stringResource(R.string.ai_tool_confirmation),
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.onTertiaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            AppText(
                text = confirmation.title,
                style = LegadoTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = LegadoTheme.colorScheme.onTertiaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            AppText(
                text = confirmation.description,
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onTertiaryContainer,
                maxLines = 6
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                SmallPlainButton(
                    onClick = onReject,
                    text = stringResource(R.string.cancel)
                )
                SmallPlainButton(
                    onClick = onConfirm,
                    text = stringResource(R.string.confirm)
                )
            }
        }
    }
}

@Composable
private fun RecentChatsDrawer(
    conversations: List<AiChatConversationUi>,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var conversationToDelete by remember { mutableStateOf<AiChatConversationUi?>(null) }
    val searchFocusRequester = remember { FocusRequester() }
    val filteredConversations = remember(conversations, searchQuery) {
        if (searchQuery.isBlank()) {
            conversations
        } else {
            conversations.filter {
                it.title.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    LaunchedEffect(showSearch) {
        if (showSearch) {
            searchFocusRequester.requestFocus()
        }
    }

    ModalDrawerSheet(
        modifier = Modifier.width(280.dp),
        drawerContainerColor = LegadoTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = stringResource(R.string.ai_recent_chats),
                style = LegadoTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MediumTonalButton(
                onClick = {
                    showSearch = !showSearch
                    if (!showSearch) {
                        searchQuery = ""
                    }
                },
                icon = Icons.Default.Search,
                selected = showSearch,
                contentDescription = stringResource(R.string.search)
            )
            Spacer(modifier = Modifier.width(8.dp))
            MediumTonalButton(
                onClick = onNewChat,
                icon = Icons.Default.Add,
                contentDescription = stringResource(R.string.ai_new_chat)
            )
        }
        AnimatedVisibility(visible = showSearch) {
            AppTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .focusRequester(searchFocusRequester),
                backgroundColor = LegadoTheme.colorScheme.surface,
                label = stringResource(R.string.search),
                singleLine = true
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(filteredConversations, key = { it.id }) { conversation ->
                val isSelected = conversation.isSelected
                NormalCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelectConversation(conversation.id) },
                    onLongClick = { conversationToDelete = conversation },
                    containerColor = if (isSelected) {
                        LegadoTheme.colorScheme.primaryContainer
                    } else {
                        LegadoTheme.colorScheme.surface
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        AppText(
                            text = conversation.title,
                            style = LegadoTheme.typography.bodyMedium,
                            maxLines = 2,
                            color = if (isSelected) {
                                LegadoTheme.colorScheme.onPrimaryContainer
                            } else {
                                LegadoTheme.colorScheme.onSurface
                            }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        AppText(
                            text = formatRelativeTime(conversation.updatedAt),
                            style = LegadoTheme.typography.labelSmall,
                            color = LegadoTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }

    AppAlertDialog(
        show = conversationToDelete != null,
        onDismissRequest = { conversationToDelete = null },
        title = stringResource(R.string.delete),
        text = stringResource(R.string.sure_del),
        confirmText = stringResource(R.string.delete),
        onConfirm = {
            conversationToDelete?.let { onDeleteConversation(it.id) }
            conversationToDelete = null
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { conversationToDelete = null }
    )
}

private fun formatRelativeTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        minutes < 1 -> "刚刚"
        minutes < 60 -> "${minutes}分钟前"
        hours < 24 -> "${hours}小时前"
        days < 7 -> "${days}天前"
        days < 30 -> "${days / 7}周前"
        else -> {
            val sdf = SimpleDateFormat("MM/dd", Locale.getDefault())
            sdf.format(Date(timestamp))
        }
    }
}

@Composable
private fun ChatMessageItem(
    message: AiChatMessageUi,
    isStreaming: Boolean,
    assistantLabel: String = "",
    onOpenBookInfo: (AiChatBookResultUi) -> Unit,
    onCopy: () -> Unit,
    onRegenerate: (() -> Unit)? = null,
    onSwitchBranch: ((direction: Int) -> Unit)? = null
) {
    val isUser = message.role == AiMessageRole.USER
    val isAssistant = message.role == AiMessageRole.ASSISTANT
    // 用户气泡配色：
    // - 其他主题：强调色底 + onPrimary 前景；
    // - 现代黑白：浅色页面用深气泡白字、深色页面用白气泡黑字。
    // 这里不再走 GlassCard：卡片的容器透明度、Mochi 浅色默认白底、item 背景图层
    // 都可能把气泡底色吃掉，剩下白色前景就成了白底白字。改成直接画底色 + 显式
    // 提供内容色，配色与卡片设置完全解耦。
    // 用背景亮度而不是 isDark 判断，避免局部反色作用域里 isDark 与真实底色不一致。
    val monochrome = ThemeResolver.resolveThemeMode(
        LocalAppUiConfiguration.current.theme.appTheme
    ) == AppThemeMode.Monochrome
    val lightBackground = LegadoTheme.colorScheme.background.luminance() > 0.5f
    val bubbleContainer = when {
        !monochrome -> LegadoTheme.colorScheme.primary
        lightBackground -> Color(0xFF141414)
        else -> Color.White
    }
    val bubbleContent = when {
        !monochrome -> LegadoTheme.colorScheme.onPrimary
        lightBackground -> Color.White
        else -> Color.Black
    }
    val bubbleShape = resolveBaseCardShape()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .clip(bubbleShape)
                    .background(bubbleContainer)
            ) {
                ProvideAppContentColor(bubbleContent) {
                    AiGeneratedMessageContent(
                        isUser = true,
                        isAssistant = false,
                        isStreaming = isStreaming,
                        message = message,
                        userContentColor = bubbleContent,
                        onOpenBookInfo = onOpenBookInfo,
                        onCopy = onCopy,
                        onRegenerate = onRegenerate,
                        onSwitchBranch = onSwitchBranch,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        } else {
            AiGeneratedMessageContent(
                isUser = false,
                isAssistant = isAssistant,
                isStreaming = isStreaming,
                message = message,
                assistantLabel = assistantLabel,
                onOpenBookInfo = onOpenBookInfo,
                onCopy = onCopy,
                onRegenerate = onRegenerate,
                onSwitchBranch = onSwitchBranch,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ReadingContextBar(
    context: AiReadingContext,
    onClear: () -> Unit
) {
    val isKeyboardVisible =
        WindowInsets.ime.asPaddingValues().calculateBottomPadding() > 0.dp
    val horizontalPadding by animateDpAsState(
        targetValue = if (isKeyboardVisible) 16.dp else 46.dp,
        animationSpec = tween(durationMillis = 250),
        label = "AiChatContextHorizontalPadding"
    )
    val label = remember(context) {
        buildString {
            append(context.bookName)
            if (context.chapterTitle.isNotBlank()) {
                append(" · ")
                append(context.chapterTitle)
            }
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                bottom = 6.dp
            ),
        shape = RoundedCornerShape(16.dp),
        color = LegadoTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppIcon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = LegadoTheme.colorScheme.onSecondaryContainer
            )
            AppText(
                text = label,
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(24.dp)
            ) {
                AppIcon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cancel),
                    modifier = Modifier.size(14.dp),
                    tint = LegadoTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun ChatInputBar(
    value: String,
    isSending: Boolean,
    reasoningLevel: AiReasoningLevel,
    models: List<AiChatModelUi>,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onUpdateReasoningLevel: (AiReasoningLevel) -> Unit,
    onSelectModel: (String) -> Unit
) {
    // 键盘收起时不再做横向/纵向补间，避免输入栏先下沉再回弹。
    val horizontalPadding = 16.dp
    val bottomPadding = 10.dp

    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        MochiChatInputBar(
            value = value,
            isSending = isSending,
            reasoningLevel = reasoningLevel,
            models = models,
            onValueChange = onValueChange,
            onSend = onSend,
            onStop = onStop,
            onUpdateReasoningLevel = onUpdateReasoningLevel,
            onSelectModel = onSelectModel,
            horizontalPadding = horizontalPadding,
            bottomPadding = bottomPadding,
        )
        return
    }

    // Floating capsule input bar
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                bottom = bottomPadding
            ),
        shape = RoundedCornerShape(32.dp),
        color = LegadoTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Thinking mode button
            AiReasoningModeButton(
                level = reasoningLevel,
                enabled = !isSending,
                models = models,
                onLevelChange = onUpdateReasoningLevel,
                onSelectModel = onSelectModel,
            )

            // Text field
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = !isSending,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp, max = 160.dp),
                textStyle = LegadoTheme.typography.bodyMedium.copy(
                    color = LegadoTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(LegadoTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            AppText(
                                text = stringResource(R.string.ai_chat_input_hint),
                                style = LegadoTheme.typography.bodyMedium,
                                color = LegadoTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                }
            )

            // Send/Stop button
            if (isSending) {
                MediumTonalButton(
                    onClick = onStop,
                    icon = Icons.Default.Stop,
                    contentDescription = stringResource(R.string.stop)
                )
            } else {
                MediumTonalButton(
                    onClick = onSend,
                    icon = Icons.AutoMirrored.Filled.Send,
                    enabled = value.isNotBlank(),
                    contentDescription = stringResource(R.string.ai_send)
                )
            }
        }
    }
}

@Composable
private fun MochiChatInputBar(
    value: String,
    isSending: Boolean,
    reasoningLevel: AiReasoningLevel,
    models: List<AiChatModelUi>,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onUpdateReasoningLevel: (AiReasoningLevel) -> Unit,
    onSelectModel: (String) -> Unit,
    horizontalPadding: Dp,
    bottomPadding: Dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        AiReasoningModeButton(
            level = reasoningLevel,
            enabled = !isSending,
            models = models,
            onLevelChange = onUpdateReasoningLevel,
            onSelectModel = onSelectModel,
        )
        MochiTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = stringResource(R.string.ai_chat_input_hint),
            enabled = !isSending,
            singleLine = false,
            maxLines = 6,
            clearButton = false,
            trailing = {
                if (isSending) {
                    MochiIconButton(
                        onClick = onStop,
                        size = MochiTextFieldDefaults.TrailingButtonSize,
                    ) {
                        AppIcon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = stringResource(R.string.stop),
                        )
                    }
                } else {
                    MochiIconButton(
                        onClick = onSend,
                        enabled = value.isNotBlank(),
                        style = MochiButtonStyle.Filled,
                        size = MochiTextFieldDefaults.TrailingButtonSize,
                    ) {
                        MochiIonicon(
                            name = "arrow-up",
                            style = MochiIconStyle.Filled,
                            contentDescription = stringResource(R.string.ai_send),
                            tint = LegadoTheme.colorScheme.onPrimary,
                            size = 22.dp,
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun MochiEmptyChatHint() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 96.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(44.dp),
            tint = LegadoTheme.colorScheme.primary,
        )
        AppText(
            text = stringResource(R.string.ai_chat_empty_title),
            modifier = Modifier.padding(top = 16.dp),
            style = LegadoTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = LegadoTheme.colorScheme.onSurface,
        )
    }
}

/** Mochi 浮动侧边栏里的对话列表：保留搜索、切换、按选中项删除。 */
@Composable
private fun MochiRecentChatsSidebar(
    conversations: List<AiChatConversationUi>,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var conversationToDelete by remember { mutableStateOf<AiChatConversationUi?>(null) }
    val filteredConversations = remember(conversations, searchQuery) {
        if (searchQuery.isBlank()) {
            conversations
        } else {
            conversations.filter { it.title.contains(searchQuery, ignoreCase = true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        MochiSidebarHeader(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = stringResource(R.string.search),
            action = {
                MochiSidebarHeaderButton(onClick = onNewChat) {
                    AppIcon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.ai_new_chat),
                        tint = LegadoTheme.colorScheme.onSurface,
                    )
                }
            },
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            item(key = "sidebar-section") {
                MochiSidebarSectionHeader(stringResource(R.string.ai_recent_chats))
            }
            items(filteredConversations, key = { it.id }) { conversation ->
                MochiSidebarItem(
                    title = conversation.title,
                    onClick = { onSelectConversation(conversation.id) },
                    selected = conversation.isSelected,
                    trailing = {
                        if (conversation.isSelected) {
                            MochiIconButton(
                                onClick = { conversationToDelete = conversation },
                                style = MochiButtonStyle.Text,
                                size = 32.dp,
                            ) {
                                AppIcon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.delete),
                                    tint = LegadoTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                )
            }
        }
    }

    AppAlertDialog(
        show = conversationToDelete != null,
        onDismissRequest = { conversationToDelete = null },
        title = stringResource(R.string.delete),
        text = stringResource(R.string.sure_del),
        confirmText = stringResource(R.string.delete),
        onConfirm = {
            conversationToDelete?.let { onDeleteConversation(it.id) }
            conversationToDelete = null
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { conversationToDelete = null },
    )
}

@Composable
private fun EmptyChatHint() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        contentAlignment = Alignment.Center
    ) {
        AppText(
            text = stringResource(R.string.ai_chat_empty),
            color = LegadoTheme.colorScheme.outline,
            style = LegadoTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun AiChatEffectHandler(
    effects: Flow<AiChatEffect>,
    snackbarHostState: SnackbarHostState
) {
    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is AiChatEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }
}
