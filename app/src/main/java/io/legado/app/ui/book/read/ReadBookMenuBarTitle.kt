package io.legado.app.ui.book.read

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kyant.backdrop.Backdrop
import dev.chrisbanes.haze.HazeState
import io.legado.app.R
import io.legado.app.constant.ReadMenuBlurMode
import io.legado.app.data.entities.BookSource
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.menu.AppAction
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.menu.AppActionMenu
import io.legado.app.ui.widget.components.reader.ReaderMenuEffect
import io.legado.app.ui.widget.components.reader.ReaderMenuPlacement
import io.legado.app.ui.widget.components.reader.ReaderMenuTintStyle
import io.legado.app.ui.widget.components.reader.ReaderMenuVisualState
import io.legado.app.ui.widget.components.reader.readerMenuHazeEffect
import io.legado.app.ui.widget.components.reader.readerMenuLiquidGlassAvailable
import io.legado.app.ui.widget.components.reader.readerMenuSurfaceBrush
import io.legado.app.ui.animation.mochiFollowPress
import io.legado.app.ui.widget.components.settingItem.LocalSliderDragState
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.theme.LocalMochiSymbolWeight

@Composable
internal fun MenuTitleBar(
    state: ReadBookUiState,
    colors: ReadMenuColors,
    onIntent: (ReadBookIntent) -> Unit,
    backdrop: Backdrop?,
    hazeState: HazeState?,
    titleBarMode: String,
    eyeProtectionActive: Boolean,
) {

    val topBarBorderWidth = state.menuConfig.readMenuBorderWidth
    val topBarBorderColor = readMenuBorderColor(state.menuConfig)
    val isSliderDragging = LocalSliderDragState.current?.isDragging == true
    val topBarSurfaceAlpha = state.menuConfig.readMenuBlurAlpha.coerceIn(0, 100)
    val dragTopBarAlpha = topBarSurfaceAlpha.coerceAtMost(30)
    val animatedTopBarAlpha by animateFloatAsState(
        targetValue = if (isSliderDragging) dragTopBarAlpha.toFloat() else topBarSurfaceAlpha.toFloat(),
        animationSpec = tween(durationMillis = 200),
        label = "ReadMenuTopBarAlpha",
    )
    val topBarAlpha = animatedTopBarAlpha / 100f
    val useTopBarBlur = readMenuTopBarHazeEnabled(hazeState, state.menuConfig)
    val topBarVisualState = ReaderMenuVisualState(
        effect = if (useTopBarBlur) ReaderMenuEffect.Haze else ReaderMenuEffect.None,
        tintStyle = state.menuConfig.readMenuTopBarBlurStyle.toReaderMenuTintStyle(),
        styleEnabled = true,
        tintAllowed = true,
        tintFill = true,
    )
    val topBarTintColor = readMenuTintColor(state.menuConfig)
        .takeIf { topBarVisualState.useTint }
        ?: colors.background
    val titleTextColor = readMenuTextColor(state.menuConfig)
    val labelStyle = LegadoTheme.typography.labelSmallEmphasized.copy(
        shadow = menuTextShadow
    )
    val useTitleCapsule = state.menuConfig.readMenuTopBarTitleCapsule
    // 顶栏尺寸率：和底栏同一套百分比设置，胶囊高度、标题内边距、右侧按钮一起缩放。
    val topBarScale = state.menuConfig.readMenuTopBarButtonScale / 100f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (useTopBarBlur && hazeState != null) {
                    Modifier.readerMenuHazeEffect(
                        state = hazeState,
                        visualState = topBarVisualState,
                        placement = ReaderMenuPlacement.Top,
                        baseColor = colors.background,
                        tintColor = readMenuTintColor(state.menuConfig),
                        blurRadius = state.menuConfig.readMenuBlurRadius,
                        surfaceAlpha = animatedTopBarAlpha.roundToInt(),
                    )
                } else {
                    Modifier.background(
                        if (topBarVisualState.isGradient) {
                            readerMenuSurfaceBrush(
                                style = ReaderMenuTintStyle.Gradient,
                                placement = ReaderMenuPlacement.Top,
                                color = topBarTintColor,
                                alpha = topBarAlpha,
                            )
                        } else {
                            readerMenuSurfaceBrush(
                                style = ReaderMenuTintStyle.Fill,
                                placement = ReaderMenuPlacement.Top,
                                color = topBarTintColor,
                                alpha = topBarAlpha,
                            )
                        }
                    )
                }
            )
            .then(
                if (topBarBorderWidth > 0 && !useTitleCapsule) {
                    Modifier.drawBehind {
                        val strokeWidth = topBarBorderWidth.dp.toPx()
                        drawLine(
                            color = Color(topBarBorderColor),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = strokeWidth,
                        )
                    }
                } else Modifier
            )
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                )
            )
    ) {
        // Title row: left group (back + capsule/title) + right group (actions)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Left group: back + capsule/title — fills remaining space
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MenuTitleGlassButton(
                    onClick = { onIntent(ReadBookIntent.CloseReadBook()) },
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    state = state,
                    colors = colors,
                    backdrop = backdrop,
                )

                if (useTitleCapsule) {
                    // 胶囊自己就装了书名 + 章名，不再受「标题栏模式」的换行控制；
                    // 只有 mode "3"（不显示）才整体隐藏，否则默认 mode "1" 会让标题整个消失。
                    if (titleBarMode != "3") {
                        TitleCapsuleGlassLayout(
                            state = state,
                            colors = colors,
                            onIntent = onIntent,
                            backdrop = backdrop,
                            titleTextColor = titleTextColor,
                        )
                    }
                } else if (titleBarMode != "1" && titleBarMode != "3") {
                    AppText(
                        text = state.bookName,
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                onClick = { onIntent(ReadBookIntent.OpenBookInfo) },
                                onLongClick = { onIntent(ReadBookIntent.OpenBookInfoDirect) },
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        style = LegadoTheme.typography.titleMedium.copy(
                            shadow = menuTextShadow
                        ),
                        color = titleTextColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Right group: actions — 按钮由配置决定，见 ReadBookSheet.TitleBarActionConfig
            TitleBarActionButtons(
                state = state,
                colors = colors,
                onIntent = onIntent,
                backdrop = backdrop,
                eyeProtectionActive = eyeProtectionActive,
                merged = state.menuConfig.readMenuTopBarMergeButtons,
            )
        }

        // Book name on its own line (mode "1") — hidden when capsule is active
        if (titleBarMode == "1" && !useTitleCapsule) {
            AppText(
                text = state.bookName,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { onIntent(ReadBookIntent.OpenBookInfo) },
                        onLongClick = { onIntent(ReadBookIntent.OpenBookInfoDirect) },
                    )
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                style = LegadoTheme.typography.titleMedium.copy(
                    shadow = menuTextShadow
                ),
                color = titleTextColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Chapter name + source action (modes "0" and "1") — hidden when capsule is active
        if ((titleBarMode == "0" || titleBarMode == "1") && !useTitleCapsule) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    text = state.chapterName,
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (!state.isLocalBook) {
                                Modifier.combinedClickable(
                                    onClick = { onIntent(ReadBookIntent.OpenChapterUrl) },
                                    onLongClick = {
                                        onIntent(ReadBookIntent.ToggleReadUrlInBrowser)
                                    },
                                )
                            } else {
                                Modifier
                            }
                        ),
                    style = labelStyle,
                    color = titleTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (!state.isLocalBook && state.bookSource != null) {
                    var sourceMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        AppText(
                            text = state.bookSource.bookSourceName,
                            modifier = Modifier
                                .clickable { sourceMenuExpanded = true }
                                .padding(start = 8.dp),
                            style = labelStyle,
                            color = titleTextColor,
                            maxLines = 1,
                        )
                        ReadMenuSourceDropdown(
                            expanded = sourceMenuExpanded,
                            modifier = Modifier.matchParentSize(),
                            onDismissRequest = { sourceMenuExpanded = false },
                            bookSource = state.bookSource,
                            payVisible = state.chapterPayable,
                            onLogin = { onIntent(ReadBookIntent.ShowLogin) },
                            onPay = { onIntent(ReadBookIntent.PayAction) },
                            onEdit = { onIntent(ReadBookIntent.OpenSourceEdit) },
                            onDisable = { onIntent(ReadBookIntent.DisableSource) },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MenuTitleGlassButton(
    onClick: () -> Unit,
    icon: ImageVector,
    state: ReadBookUiState,
    colors: ReadMenuColors,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    contentDescription: String? = null,
    customIconPath: String? = null,
    selected: Boolean = false,
) {
    val topButtonScale = state.menuConfig.readMenuTopBarButtonScale / 100f
    ReadMenuGlassButtonSurface(
        onClick = onClick,
        colors = colors,
        backdrop = backdrop,
        menuConfig = state.menuConfig,
        glassEnabled = readMenuTopBarButtonLiquidGlassEnabled(backdrop, state.menuConfig),
        iconStyle = state.menuConfig.titleBarIconStyle,
        modifier = modifier,
        onLongClick = onLongClick,
        selected = selected,
        menuBorderEnabled = state.menuConfig.readMenuBorderWidth > 0 &&
                state.menuConfig.readMenuTopBarTitleCapsule,
        contentDescription = contentDescription,
        // 顶栏自己的一套尺寸率：和底栏的「按钮尺寸」互不影响。
        sizeScale = topButtonScale,
    ) { tint ->
        if (customIconPath.isNullOrBlank()) {
            AppIcon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp * topButtonScale),
            )
        } else {
            AsyncImage(
                model = customIconPath,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp * topButtonScale)
                    .clip(CircleShape),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ReadMenuGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    colors: ReadMenuColors,
    backdrop: Backdrop?,
    menuConfig: ReadMenuConfig,
    glassEnabled: Boolean,
    iconStyle: Int = menuConfig.readMenuIconStyle,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    menuBorderEnabled: Boolean = false,
    contentDescription: String? = null,
    mochiIconName: String? = null,
    /** 仅影响这一个 Mochi 图标的描边字重；返回键沿用默认字重。 */
    mochiWeight: androidx.compose.ui.text.font.FontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
) {
    ReadMenuGlassButtonSurface(
        onClick = onClick,
        colors = colors,
        backdrop = backdrop,
        menuConfig = menuConfig,
        glassEnabled = glassEnabled,
        iconStyle = iconStyle,
        modifier = modifier,
        onLongClick = onLongClick,
        selected = selected,
        menuBorderEnabled = menuBorderEnabled,
        contentDescription = contentDescription,
    ) { tint ->
        if (mochiIconName != null && LegadoTheme.composeEngine == ComposeEngine.Mochi) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalMochiSymbolWeight provides mochiWeight,
            ) {
                MochiIonicon(
                    name = mochiIconName,
                    tint = tint,
                    size = 22.dp,
                    style = MochiIconStyle.Filled,
                    optical = false,
                )
            }
        } else {
            AppIcon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ReadMenuGlassButtonSurface(
    onClick: () -> Unit,
    colors: ReadMenuColors,
    backdrop: Backdrop?,
    menuConfig: ReadMenuConfig,
    glassEnabled: Boolean,
    iconStyle: Int = menuConfig.readMenuIconStyle,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    menuBorderEnabled: Boolean = false,
    contentDescription: String? = null,
    containerVisible: Boolean = true,
    /** 合并进底栏胶囊时整体缩小 25%，避免胶囊比图标大一圈。 */
    compact: Boolean = false,
    /** 保留 40dp 外径但玻璃圆仍按 40dp 画：胶囊两侧的独立圆钮用这个。 */
    compactShell: Boolean = false,
    /** 按钮尺寸倍率，1.0 为标准尺寸。 */
    sizeScale: Float = 1f,
    /** 外部共享的按下信号：合并胶囊要求「按任意一颗，整条胶囊一起形变」时传同一份 source。 */
    sharedPressSource: MutableInteractionSource? = null,
    content: @Composable (Color) -> Unit,
) {
    val shape = CircleShape
    val tint = when {
        // 选中态的底是 secondaryContainer，图标必须用它的反色前景：
        // 黑白主题里 primary 和 secondaryContainer 都是纯黑/纯白，用 primary 会糊成一片。
        selected -> LegadoTheme.colorScheme.onSecondaryContainer
        // 阅读页顶栏/底栏的未选中图标要纯黑（浅色）/ 纯白（深色）：
        // 之前用 onSurface，跟主题色系跑出来是深灰偏蓝，和书页底色放一起显得发灰。
        else -> readMenuIconColor()
    }
    val containerColor = readMenuIconButtonContainerColor(
        selected = selected,
        iconStyle = iconStyle,
    )
    val border = when {
        selected -> BorderStroke(1.5.dp, LegadoTheme.colorScheme.secondary)
        menuBorderEnabled -> BorderStroke(
            menuConfig.readMenuBorderWidth.dp,
            Color(readMenuBorderColor(menuConfig)),
        )
        !glassEnabled && iconStyle == 2 -> BorderStroke(1.dp, tint.copy(alpha = 0.45f))
        else -> null
    }
    val outerSize = when {
        compact -> 40.dp
        compactShell -> 40.dp
        glassEnabled -> 48.dp
        else -> 40.dp
    } * sizeScale
    val innerSize = (if (compact) 33.dp else 40.dp) * sizeScale
    val interactionSource = sharedPressSource ?: remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    val sharedCapsulePress = compact && isMochi
    // Mochi 用统一的按压形变：缩小 + 跟手位移，且只作用在被按下的这颗按钮上
    // （顶栏图标、浮动图标、底栏独立圆钮都走这里）。合并进胶囊的 compact 按钮由整条胶囊
    // 统一形变，自己不单独缩，避免出现「按一颗、两个东西都在动」。
    val pressDeform = if (isMochi && !sharedCapsulePress) {
        Modifier.mochiFollowPress(
            scale = 0.94f,
            follow = 4.dp,
            interactionSource = interactionSource,
        )
    } else {
        Modifier
    }
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "read-menu-button-press",
    )
    val pressScale = if (!containerVisible && !sharedCapsulePress && !isMochi) {
        1f - pressProgress * 0.06f
    } else {
        1f
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(outerSize)
            .then(pressDeform),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(innerSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .then(
                    when {
                        !containerVisible -> Modifier
                        glassEnabled -> Modifier.readMenuLiquidGlass(
                            backdrop = backdrop,
                            colors = colors,
                            shape = shape,
                            useTopBarStyle = true,
                            useLens = true,
                            blurRadius = 32.dp,
                            interactive = true,
                            menuConfig = menuConfig,
                        )
                        else -> Modifier
                            .clip(shape)
                            .background(containerColor, shape)
                    }
                )
                .then(if (containerVisible && border != null) Modifier.border(border, shape) else Modifier)
                .combinedClickable(
                    indication = if (glassEnabled || !containerVisible) null else LocalIndication.current,
                    interactionSource = interactionSource,
                    role = Role.Button,
                    onLongClick = onLongClick,
                    onClick = onClick,
                )
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics { this.contentDescription = contentDescription }
                    } else {
                        Modifier
                    }
                ),
        ) {
            if (!containerVisible && !sharedCapsulePress) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = pressProgress }
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    LegadoTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    Color.Transparent,
                                )
                            ),
                            CircleShape,
                        )
                )
            }
            content(tint)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.TitleCapsuleGlassLayout(
    state: ReadBookUiState,
    colors: ReadMenuColors,
    onIntent: (ReadBookIntent) -> Unit,
    backdrop: Backdrop?,
    titleTextColor: Color,
) {
    val pillShape = RoundedCornerShape(50)
    val glassEnabled = readerMenuLiquidGlassAvailable(backdrop)
            && state.menuConfig.readMenuTopBarLiquidGlassButtons
    val capsuleScale = state.menuConfig.readMenuTopBarButtonScale / 100f
    val iconStyle = state.menuConfig.titleBarIconStyle
    val border = when {
        state.menuConfig.readMenuBorderWidth > 0 -> BorderStroke(
            state.menuConfig.readMenuBorderWidth.dp,
            Color(readMenuBorderColor(state.menuConfig)),
        )

        iconStyle == 2 -> BorderStroke(
            1.dp,
            LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        )

        else -> null
    }

    Row(
        modifier = Modifier
            .weight(1f)
            .padding(start = 12.dp)
            .height(40.dp * capsuleScale)
            // 标题胶囊整体形变（缩小 + 跟手）。挂在玻璃/底色之外，
            // 之前只有无玻璃分支才有形变，开液态玻璃后整条胶囊完全不动。
            .then(
                if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                    Modifier.mochiFollowPress(scale = 0.96f, follow = 4.dp)
                } else {
                    Modifier
                }
            )
            .then(
                if (glassEnabled) {
                    Modifier.readMenuLiquidGlass(
                        backdrop = backdrop,
                        colors = colors,
                        shape = pillShape,
                        useTopBarStyle = true,
                        useLens = false,
                        blurRadius = 32.dp,
                        interactive = true,
                        menuConfig = state.menuConfig,
                    )
                } else {
                    val containerColor = when (iconStyle) {
                        1 -> LegadoTheme.colorScheme.surfaceContainerLow
                        else -> Color.Transparent
                    }
                    Modifier
                        .clip(pillShape)
                        .background(containerColor, pillShape)
                }
            )
            .then(if (border != null) Modifier.border(border, pillShape) else Modifier)
            .then(
                Modifier.combinedClickable(
                    indication = if (glassEnabled) null else LocalIndication.current,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = { onIntent(ReadBookIntent.OpenBookInfo) },
                    onLongClick = { onIntent(ReadBookIntent.OpenBookInfoDirect) },
                )
            )
            // 文字在胶囊内居中，左右内边距必须对称，否则会整体偏右。
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            // 行内居中：两行文字在胶囊里左右对称，不再贴左。
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppText(
                text = state.bookName,
                style = LegadoTheme.typography.labelMediumEmphasized,
                color = titleTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            if (state.chapterName.isNotBlank()) {
                AppText(
                    text = state.chapterName,
                    // 章名不再单独吃点击：之前「点标题」只在左右两侧留白处生效，点两行文字
                    // 会被章名的 OpenChapterUrl 抢走（书源章节还可能直接跳出阅读页）。
                    // 现在整个胶囊（书名单行 + 章名行）统一由外层打开信息 sheet。
                    modifier = Modifier.fillMaxWidth(),
                    style = LegadoTheme.typography.labelSmall,
                    color = titleTextColor.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private const val ReadMenuSourceActionGroup = "read_menu_source_actions"
private const val ReadMenuSourceLoginAction = "read_menu_source_login"
private const val ReadMenuSourcePayAction = "read_menu_source_pay"
private const val ReadMenuSourceEditAction = "read_menu_source_edit"
private const val ReadMenuSourceDisableAction = "read_menu_source_disable"

/**
 * 书源操作菜单：登录 / 章节付费 / 编辑书源 / 禁用书源。
 *
 * 顶栏胶囊尾部、顶栏「章名 + 书源」行、书籍抽屉三处共用这一份，
 * 保证条目与显隐判定不会各写一遍后分叉。
 *
 * 受控弹层：三处调用点各自用 `Modifier.matchParentSize()` 把所在 `Box` 交给它做锚点；
 * 登录 / 付费这两个条件项在构造 actions 时就过滤掉，不在菜单里留空位。
 */
@Composable
internal fun ReadMenuSourceDropdown(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
    bookSource: BookSource?,
    payVisible: Boolean,
    onLogin: () -> Unit,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDisable: () -> Unit,
) {
    val loginLabel = stringResource(R.string.login)
    val payLabel = stringResource(R.string.chapter_pay)
    val editLabel = stringResource(R.string.edit_source)
    val disableLabel = stringResource(R.string.disable_source)
    val actions = buildList {
        if (!bookSource?.loginUrl.isNullOrBlank()) {
            add(
                AppAction(
                    id = ReadMenuSourceLoginAction,
                    label = loginLabel,
                    icon = Icons.AutoMirrored.Filled.Login,
                )
            )
        }
        if (payVisible) {
            add(
                AppAction(
                    id = ReadMenuSourcePayAction,
                    label = payLabel,
                    icon = Icons.Default.Payment,
                )
            )
        }
        add(
            AppAction(
                id = ReadMenuSourceEditAction,
                label = editLabel,
                icon = Icons.Default.Edit,
            )
        )
        add(
            AppAction(
                id = ReadMenuSourceDisableAction,
                label = disableLabel,
                icon = Icons.Default.Block,
            )
        )
    }
    AppActionMenu(
        groups = persistentListOf(
            AppActionGroup(
                id = ReadMenuSourceActionGroup,
                actions = actions.toImmutableList(),
            ),
        ),
        onAction = { id ->
            when (id) {
                ReadMenuSourceLoginAction -> onLogin()
                ReadMenuSourcePayAction -> onPay()
                ReadMenuSourceEditAction -> onEdit()
                ReadMenuSourceDisableAction -> onDisable()
            }
        },
        modifier = modifier,
        embeddedExpanded = expanded,
        onDismissRequest = onDismissRequest,
        trigger = {},
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MergedGlassIconButton(
    icon: ImageVector,
    tint: Color,
    contentDescription: String?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    customIconPath: String? = null,
    sizeScale: Float = 1f,
) {
    val iconTint = if (selected) LegadoTheme.colorScheme.primary else tint
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp * sizeScale)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                } else {
                    Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        role = Role.Button,
                        onClick = onClick,
                    )
                }
            )
            .semantics { contentDescription?.let { this.contentDescription = it } },
    ) {
        if (customIconPath.isNullOrBlank()) {
            AppIcon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp * sizeScale),
            )
        } else {
            AsyncImage(
                model = customIconPath,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp * sizeScale)
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun MergedGlassDivider(tint: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(20.dp)
            .background(tint.copy(alpha = 0.15f))
            .clearAndSetSemantics { }
    )
}

private const val ReadMenuLongPressGroup = "read_menu_long_press"
private const val ReadMenuLongPressChangeBook = "read_menu_long_press_change_book"
private const val ReadMenuLongPressChangeChapter = "read_menu_long_press_change_chapter"
private const val ReadMenuLongPressRefreshDur = "read_menu_long_press_refresh_dur"
private const val ReadMenuLongPressRefreshAfter = "read_menu_long_press_refresh_after"

/**
 * 「刷新章节」「换源」这类按钮的长按二级菜单。
 * 顶栏、底栏、浮动图标三处共用，保证同一个按钮在哪个位置长按行为都一致。
 *
 * 受控弹层：三处调用点各自传 `Modifier.matchParentSize()` 把按钮所在 `Box` 当锚点；
 * `menu == null` 时连弹层都不组合（旧实现在这种情况下会开出一个空菜单）。
 */
@Composable
internal fun ReadMenuLongPressDropdown(
    menu: ReadMenuLongPressMenu?,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
    onIntent: (ReadBookIntent) -> Unit,
) {
    if (menu == null) return
    val changeBookLabel = stringResource(R.string.change_origin)
    val changeChapterLabel = stringResource(R.string.chapter_change_source)
    val refreshDurLabel = stringResource(R.string.menu_refresh_dur)
    val refreshAfterLabel = stringResource(R.string.menu_refresh_after)
    val actions = when (menu) {
        ReadMenuLongPressMenu.ChangeSource -> persistentListOf(
            AppAction(id = ReadMenuLongPressChangeBook, label = changeBookLabel),
            AppAction(id = ReadMenuLongPressChangeChapter, label = changeChapterLabel),
        )

        ReadMenuLongPressMenu.Refresh -> persistentListOf(
            AppAction(id = ReadMenuLongPressRefreshDur, label = refreshDurLabel),
            AppAction(id = ReadMenuLongPressRefreshAfter, label = refreshAfterLabel),
        )
    }
    AppActionMenu(
        groups = persistentListOf(
            AppActionGroup(id = ReadMenuLongPressGroup, actions = actions),
        ),
        onAction = { id ->
            when (id) {
                ReadMenuLongPressChangeBook -> onIntent(ReadBookIntent.MenuBookChangeSource)
                ReadMenuLongPressChangeChapter -> onIntent(ReadBookIntent.MenuChapterChangeSource)
                ReadMenuLongPressRefreshDur -> onIntent(ReadBookIntent.MenuRefreshDur)
                ReadMenuLongPressRefreshAfter -> onIntent(ReadBookIntent.MenuRefreshAfter)
            }
        },
        modifier = modifier,
        embeddedExpanded = expanded,
        onDismissRequest = onDismissRequest,
        trigger = {},
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MenuTitleBarMergedGlassButton(
    state: ReadBookUiState,
    colors: ReadMenuColors,
    backdrop: Backdrop?,
    glassEnabled: Boolean,
    actions: List<ReadMenuActionDef>,
    itemContent: @Composable (ReadMenuActionDef) -> Unit,
) {
    val pillShape = RoundedCornerShape(50)
    val tint = readMenuIconColor()
    val iconStyle = state.menuConfig.titleBarIconStyle

    Box {
        Row(
            modifier = Modifier
                .height(40.dp * (state.menuConfig.readMenuTopBarButtonScale / 100f))
                // 更多菜单胶囊同样整体形变，挂在外层保证玻璃也一起缩放。
                .then(
                    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                        Modifier.mochiFollowPress(scale = 0.96f, follow = 4.dp)
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (glassEnabled) {
                        Modifier.readMenuLiquidGlass(
                            backdrop = backdrop,
                            colors = colors,
                            shape = pillShape,
                            useTopBarStyle = true,
                            useLens = true,
                            blurRadius = 32.dp,
                            interactive = true,
                            menuConfig = state.menuConfig,
                        )
                    } else {
                        val containerColor = when (iconStyle) {
                            1 -> LegadoTheme.colorScheme.surfaceContainerLow
                            else -> Color.Transparent
                        }
                        Modifier.background(containerColor, pillShape)
                    }
                )
                .then(
                    when {
                        state.menuConfig.readMenuBorderWidth > 0 &&
                                state.menuConfig.readMenuTopBarTitleCapsule ->
                            Modifier.border(
                                BorderStroke(
                                    state.menuConfig.readMenuBorderWidth.dp,
                                    Color(readMenuBorderColor(state.menuConfig)),
                                ),
                                pillShape,
                            )

                        !glassEnabled && iconStyle == 2 ->
                            Modifier.border(
                                BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
                                pillShape,
                            )

                        else -> Modifier
                    }
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions.forEachIndexed { index, def ->
                if (index > 0) {
                    MergedGlassDivider(tint)
                }
                itemContent(def)
            }
        }
    }
}

/**
 * 顶栏右侧动作区。按钮来自 [loadTitleBarActions]：顶栏专属按钮 + 浮动图标/底栏的共享图标池，
 * 顺序与开关由「顶栏按钮」配置页决定，最多 [MAX_TITLE_BAR_ACTIONS] 个。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.TitleBarActionButtons(
    state: ReadBookUiState,
    colors: ReadMenuColors,
    onIntent: (ReadBookIntent) -> Unit,
    backdrop: Backdrop?,
    eyeProtectionActive: Boolean,
    merged: Boolean,
) {
    val context = LocalContext.current
    val customIcons = state.menuConfig.titleBarCustomIcons
    val actions = remember(
        context,
        state.menuConfig.titleBarActions,
        state.menuConfig.titleBarCompact,
        state.isLocalBook,
        state.isLocalTxt,
        state.bookSource,
        state.isReadAloudRunning,
        state.isAutoPage,
        state.translationMode,
        state.useMultiSpeaker,
        state.multiRoleCast,
        eyeProtectionActive,
    ) {
        loadTitleBarActions(
            context = context,
            state = state,
            eyeProtectionActive = eyeProtectionActive,
            onIntent = onIntent,
        )
    }
    var expandedMenuId by remember { mutableStateOf<String?>(null) }

    val itemContent: @Composable (ReadMenuActionDef) -> Unit = { def ->
        val longPressMenu = def.longPressMenu
        val onLongClick = when {
            longPressMenu != null -> ({ expandedMenuId = def.id })
            def.onLongClick != null -> def.onLongClick
            else -> null
        }
        Box {
            if (merged) {
                MergedGlassIconButton(
                    icon = def.icon,
                    tint = readMenuIconColor(),
                    contentDescription = def.label,
                    onClick = def.onClick,
                    onLongClick = onLongClick,
                    selected = def.isActive,
                    customIconPath = customIcons[def.id],
                    sizeScale = state.menuConfig.readMenuTopBarButtonScale / 100f,
                )
            } else {
                MenuTitleGlassButton(
                    onClick = def.onClick,
                    icon = def.icon,
                    state = state,
                    colors = colors,
                    backdrop = backdrop,
                    onLongClick = onLongClick,
                    contentDescription = def.label,
                    customIconPath = customIcons[def.id],
                    selected = def.isActive,
                )
            }
            ReadMenuLongPressDropdown(
                menu = longPressMenu,
                expanded = expandedMenuId == def.id,
                modifier = Modifier.matchParentSize(),
                onDismissRequest = { expandedMenuId = null },
                onIntent = onIntent,
            )
        }
    }

    if (merged) {
        MenuTitleBarMergedGlassButton(
            state = state,
            colors = colors,
            backdrop = backdrop,
            glassEnabled = readMenuTopBarButtonLiquidGlassEnabled(backdrop, state.menuConfig),
            actions = actions,
            itemContent = itemContent,
        )
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions.forEach { def -> itemContent(def) }
        }
    }
}

private fun readMenuTopBarButtonLiquidGlassEnabled(
    backdrop: Backdrop?,
    menuConfig: ReadMenuConfig,
): Boolean {
    return menuConfig.readMenuTopBarLiquidGlassButtons &&
            readerMenuLiquidGlassAvailable(backdrop)
}

private fun readMenuTopBarHazeEnabled(
    hazeState: HazeState?,
    menuConfig: ReadMenuConfig,
): Boolean {
    return hazeState != null && menuConfig.readMenuTopBarBlurMode == ReadMenuBlurMode.Haze
}

@Composable
private fun readMenuIconButtonContainerColor(selected: Boolean, iconStyle: Int): Color {
    return when {
        selected -> LegadoTheme.colorScheme.secondaryContainer
        iconStyle == 1 -> LegadoTheme.colorScheme.surfaceContainerLow
        else -> Color.Transparent
    }
}
