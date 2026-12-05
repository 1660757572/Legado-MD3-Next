package io.legado.app.ui.widget.components.tabRow

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalHazeState
import io.legado.app.ui.theme.LocalMiuixBarBackdrop
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.theme.fadingEdge
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.theme.isMiuixHyperOs4Enabled
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import ui.feice.mochi.basic.Text
import ui.feice.mochi.shape.MochiCapsule
import ui.feice.mochi.theme.MochiTheme
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val GlassTabShadowPadding = 8.dp

/** Material tabs use zero insets; COUI uses at least 12dp inside its content; OS4 includes shadow space. */
@Composable
fun AppTabRow(
    tabTitles: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isScrollable: Boolean = true,
    horizontalPadding: Dp = 0.dp,
    trailingAction: (@Composable () -> Unit)? = null,
    /** Mochi 主题下用可选中的 chip 代替文字 tab；书架/发现等分类栏使用。 */
    mochiChipStyle: Boolean = false,
) {
    if (mochiChipStyle && LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        MochiChipTabRow(
            tabTitles = tabTitles,
            selectedTabIndex = selectedTabIndex,
            onTabSelected = onTabSelected,
            modifier = modifier,
            trailingAction = trailingAction,
            // chip 的左右内边距必须和调用页自己的内容内边距一致：
            // 这里再补一份 16dp 的话，第一颗 chip 会比下面的卡片多缩进一段，对不齐。
            horizontalPadding = horizontalPadding,
        )
        return
    }
    // GlassTabRow keys its children by title; duplicate titles keep the compatibility path.
    val useGlassTabs = isMiuixHyperOs4Enabled() && tabTitles.isNotEmpty() &&
        tabTitles.distinct().size == tabTitles.size
    val composeEngine = LegadoTheme.composeEngine
    val useCouiTabs = composeEngine == ComposeEngine.Coui && ThemeResolver.isCouiSupported()
    val contentInset = when {
        composeEngine == ComposeEngine.Material -> 0.dp
        useCouiTabs -> maxOf(horizontalPadding, 12.dp)
        else -> horizontalPadding
    }
    val tabInset = when {
        useGlassTabs -> GlassTabShadowPadding
        useCouiTabs -> contentInset
        else -> 0.dp
    }
    val startPadding = (contentInset - tabInset).coerceAtLeast(0.dp)
    val endPadding = when {
        trailingAction == null -> startPadding
        // Align the action with Material's indicator inset without adding a tab-row inset.
        composeEngine == ComposeEngine.Material -> 16.dp
        else -> contentInset
    }
    val couiContentPadding = PaddingValues(
        start = contentInset,
        end = if (trailingAction == null) contentInset else 8.dp,
        top = 8.dp,
        bottom = 8.dp,
    )
    val rowModifier = modifier.padding(start = startPadding, end = endPadding)
    if (trailingAction == null) {
        AppTabRowContent(tabTitles, selectedTabIndex, onTabSelected, rowModifier, isScrollable, useGlassTabs, couiContentPadding)
    } else {
        Row(
            modifier = rowModifier.fillMaxWidth(),
            // Glass and COUI content already reserves 8dp before the action.
            horizontalArrangement = Arrangement.spacedBy(if (useGlassTabs || useCouiTabs) 0.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTabRowContent(tabTitles, selectedTabIndex, onTabSelected, Modifier.weight(1f), isScrollable, useGlassTabs, couiContentPadding)
            // Keep popup content in the same layout node as the trigger, outside the scroll/fade.
            Box { trailingAction() }
        }
    }
}

@Composable
private fun MochiChipTabRow(
    tabTitles: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    trailingAction: (@Composable () -> Unit)?,
    horizontalPadding: Dp = 0.dp,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val listState = rememberLazyListState()
        val chipSpacing = LocalAppUiConfiguration.current.appShell.categoryChipSpacing.dp
        val chipScale = LocalAppUiConfiguration.current.appShell.categoryChipScale / 100f
        androidx.compose.foundation.lazy.LazyRow(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fadingEdge(listState, gradientWidth = 20.dp),
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(chipSpacing),
            // 分类栏不需要 Mochi 的越界拉伸回弹，滑到头直接停住。
            overscrollEffect = null,
        ) {
            itemsIndexed(tabTitles) { index, title ->
                MochiCategoryChip(
                    label = title,
                    selected = selectedTabIndex == index,
                    scale = chipScale,
                    onClick = { onTabSelected(index) },
                )
            }
        }
        if (trailingAction != null) {
            Box(modifier = Modifier.padding(end = 12.dp)) { trailingAction() }
        }
    }
}

/**
 * 分类栏专用的 Mochi 芯片：外观与 [MochiChip] 一致，但关闭按压缩放/跟手位移。
 * [MochiButton] 会在 Main 阶段消费整段手势，导致芯片上的横向拖动无法交给
 * [LazyRow]；这里改用普通 clickable 只处理点击，把拖动完整留给分类栏滚动。
 */
@Composable
private fun MochiCategoryChip(
    label: String,
    selected: Boolean,
    scale: Float,
    onClick: () -> Unit,
) {
    val cs = MochiTheme.colorScheme
    val container by animateColorAsState(
        // 未选中时用实色容器：放在封面背景上也足够清楚，不再依赖一层低透明度颜色。
        if (selected) {
            cs.primary
        } else {
            // 浅色用 High 才是可见的浅灰；Low 接近白色，放在封面上仍然发虚。
            // 不透明度压到 0.45：底层再叠一层更强的高斯模糊，透出来的封面被彻底虚化，
            // 既保留磨砂感（跟 COUI 的 chip tab 一个路子），文字对比度也够。
            cs.surfaceContainerHigh.copy(alpha = 0.45f)
        },
        label = "categoryChipContainer",
    )
    val content by animateColorAsState(
        if (selected) cs.onPrimary else cs.onSurface,
        label = "categoryChipContent",
    )
    // 未选中芯片在封面/列表上做一层轻高斯模糊；关闭全局模糊或没有采样源时退回纯色。
    val hazeState = LocalHazeState.current
    val blurEnabled = LocalAppUiConfiguration.current.theme.enableBlur
    val chipBlur = if (!selected && blurEnabled && hazeState != null) {
        Modifier.hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = HazeBlurStyle {
                // 半径加大到 50dp：之前 14dp 只够把封面糊成灰块，边缘还看得见书脊。
                blurRadius(50.dp)
                backgroundColor(Color.Transparent)
            },
        )
    } else {
        Modifier
    }
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .height(34.dp * scale)
            .clip(MochiCapsule)
            .then(chipBlur)
            .background(container)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp * scale),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            maxLines = 1,
            style = MochiTheme.textStyles.subhead.copy(
                fontWeight = FontWeight.Medium,
                fontSize = MochiTheme.textStyles.subhead.fontSize * scale,
            ),
            color = content,
        )
    }
}

@Composable
private fun AppTabRowContent(
    tabTitles: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    isScrollable: Boolean,
    useGlassTabs: Boolean,
    couiContentPadding: PaddingValues,
) {
    if (tabTitles.isEmpty()) return
    val composeEngine = LegadoTheme.composeEngine
    if (composeEngine == ComposeEngine.Coui && ThemeResolver.isCouiSupported()) {
        AppCouiTabRow(tabTitles, selectedTabIndex, onTabSelected, modifier, isScrollable, couiContentPadding)
        return
    }

    when (composeEngine) {
        ComposeEngine.Miuix -> {
            val selectedIndex = selectedTabIndex.coerceIn(tabTitles.indices)
            if (useGlassTabs) {
                AppGlassTabRow(tabTitles, selectedIndex, onTabSelected, modifier, isScrollable)
            } else {
                TabRowWithContour(
                    tabs = tabTitles,
                    selectedTabIndex = selectedIndex,
                    onTabSelected = onTabSelected,
                    modifier = modifier.padding(vertical = 4.dp),
                    colors = TabRowDefaults.tabRowColors(
                        backgroundColor = Color.Transparent
                    )
                )
            }
        }
        ComposeEngine.Material, ComposeEngine.Mochi, ComposeEngine.Coui -> {
            if (isScrollable) {
                val scrollState = rememberScrollState()
                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    scrollState = scrollState,
                    edgePadding = 0.dp,
                    divider = { },
                    containerColor = Color.Transparent,
                    minTabWidth = 0.dp,
                    modifier = modifier.fadingEdge(scrollState, gradientWidth = 16.dp)
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        AppTab(
                            selected = selectedTabIndex == index,
                            onClick = { onTabSelected(index) },
                            title = title
                        )
                    }
                }
            } else {
                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    divider = { },
                    containerColor = Color.Transparent,
                    modifier = modifier
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        AppTab(
                            selected = selectedTabIndex == index,
                            onClick = { onTabSelected(index) },
                            title = title
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tabs that need a live backdrop sample. Only the visible slice (plus one tab of prefetch on each
 * side) pays for an offscreen glass layer; the rest keep their resting fills, shadow and stroke.
 * `hasOverflow == false` and RTL keep every tab sampled — `horizontalScroll` flips its origin in
 * RTL, so deriving a range from [scrollValue] there would switch the glass on the wrong pill.
 */
internal fun computeGlassTabSamplingRange(
    tabCount: Int,
    hasOverflow: Boolean,
    isRtl: Boolean,
    scrollValue: Float,
    viewportSize: Int,
    shadowPaddingPx: Int,
    tabWidthPx: Float,
    gapPx: Int,
): IntRange {
    if (tabCount <= 0) return IntRange.EMPTY
    val full = 0 until tabCount
    if (!hasOverflow || isRtl) return full
    val step = tabWidthPx + gapPx
    if (step <= 0f) return full
    val first = floor((scrollValue - shadowPaddingPx) / step).toInt() - 1
    val visible = ceil(viewportSize / step).toInt() + 2
    val start = first.coerceAtLeast(0)
    val end = (start + visible + 1).coerceAtMost(tabCount)
    return start until end.coerceAtLeast(start)
}

@Composable
private fun AppGlassTabRow(
    titles: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    scrollable: Boolean,
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val textMeasurer = rememberTextMeasurer()
    val selectedStyle = MiuixTheme.textStyles.subtitle
    val unselectedStyle = MiuixTheme.textStyles.body2
    val labelWidth = remember(titles, textMeasurer, selectedStyle, unselectedStyle, density, layoutDirection) {
        val pixels = titles.maxOf { title ->
            maxOf(
                textMeasurer.measure(title, selectedStyle, maxLines = 1, softWrap = false).size.width,
                textMeasurer.measure(title, unselectedStyle, maxLines = 1, softWrap = false).size.width,
            )
        }
        with(density) { pixels.toDp() }
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Reserve the floating shadow's 8dp reach inside every viewport edge.
        val shadowPadding = GlassTabShadowPadding
        val availableWidth = (maxWidth - shadowPadding * 2).coerceAtLeast(0.dp)
        // Give the library's weighted tabs a finite content width, even inside horizontalScroll.
        val minTabWidth = maxOf(
            TabRowDefaults.TabRowWithContourMinWidth,
            labelWidth + GlassTabRowDefaults.TabPaddingHorizontal * 2,
        ).coerceAtMost(availableWidth)
        val gap = GlassTabRowDefaults.TabGap
        val contentWidth = if (scrollable) {
            maxOf(availableWidth, minTabWidth * titles.size + gap * (titles.size - 1))
        } else {
            availableWidth
        }
        val hasOverflow = scrollable && contentWidth > availableWidth
        val shadowPaddingPx = with(density) { shadowPadding.roundToPx() }
        val gapPx = with(density) { gap.roundToPx() }
        val tabWidthPx = with(density) { contentWidth.roundToPx() - gapPx * (titles.size - 1) } / titles.size.toFloat()
        var lastSelectedIndex by remember(scrollState) { mutableIntStateOf(-1) }
        LaunchedEffect(selectedIndex, tabWidthPx, gapPx, scrollState.maxValue, scrollState.viewportSize, layoutDirection, hasOverflow) {
            if (!hasOverflow) {
                scrollState.scrollTo(0)
                lastSelectedIndex = selectedIndex
                return@LaunchedEffect
            }
            if (scrollState.viewportSize == 0) return@LaunchedEffect
            val target = (shadowPaddingPx + selectedIndex * (tabWidthPx + gapPx) - (scrollState.viewportSize - tabWidthPx) / 2)
                .roundToInt().coerceIn(0, scrollState.maxValue)
            if (lastSelectedIndex < 0 || lastSelectedIndex == selectedIndex) {
                scrollState.scrollTo(target)
            } else {
                scrollState.animateScrollTo(target)
            }
            lastSelectedIndex = selectedIndex
        }
        // Only visible tabs (plus one on each side) pay for an offscreen glass layer; the rest
        // keep their resting fills. The scroll container and equal-width layout stay untouched.
        val samplingRange = remember(
            hasOverflow, tabWidthPx, gapPx, shadowPaddingPx, titles.size, scrollState, layoutDirection
        ) {
            derivedStateOf {
                computeGlassTabSamplingRange(
                    tabCount = titles.size,
                    hasOverflow = hasOverflow,
                    isRtl = layoutDirection == LayoutDirection.Rtl,
                    scrollValue = scrollState.value.toFloat(),
                    viewportSize = scrollState.viewportSize,
                    shadowPaddingPx = shadowPaddingPx,
                    tabWidthPx = tabWidthPx,
                    gapPx = gapPx,
                )
            }
        }
        val samplingEnabled = remember(samplingRange) {
            { position: Int -> position in samplingRange.value }
        }
        Box(
            Modifier
                .then(
                    if (hasOverflow) Modifier
                        .fadingEdge(scrollState, gradientWidth = 16.dp)
                        .horizontalScroll(scrollState)
                    else Modifier
                )
                // The 24px floating shadow at the library's 3x source density reaches 8dp.
                // Keep this space inside both the scroll viewport and the offscreen fade layer.
                .padding(shadowPadding),
        ) {
            GlassTabRow(
                tabs = titles,
                selectedIndex = selectedIndex,
                onSelect = onTabSelected,
                backdrop = LocalMiuixBarBackdrop.current,
                modifier = Modifier.width(contentWidth),
                height = GlassTabRowDefaults.NeutralHeight,
                colors = GlassTabRowDefaults.neutralColors(),
                samplingEnabled = samplingEnabled,
            )
        }
    }
}

@Composable
private fun AppTab(
    selected: Boolean,
    onClick: () -> Unit,
    title: String
) {
    Tab(
        selected = selected,
        onClick = onClick,
        text = {
            AppText(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = LegadoTheme.typography.labelLargeEmphasized,
                modifier = Modifier.padding(horizontal = 8.dp),
                color = if (selected) LegadoTheme.colorScheme.primary else LegadoTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}
