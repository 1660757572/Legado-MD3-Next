package io.legado.app.ui.book.read.sheet

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.data.repository.ReadPreferences
import io.legado.app.ui.book.read.ConfigUpdate
import io.legado.app.ui.book.read.ReadBookButtonConfigItem
import io.legado.app.ui.book.read.ReadBookIntent
import io.legado.app.ui.book.read.ReadBookSheet
import io.legado.app.ui.book.read.ReadBookStyleConfig
import io.legado.app.ui.widget.components.pager.pagerHeight
import io.legado.app.ui.widget.components.pager.rememberPagerAnimatedHeight
import io.legado.app.ui.widget.components.pager.rememberPagerFlingPassThroughConnection
import io.legado.app.ui.widget.components.tabRow.CardTabRow
import kotlinx.coroutines.launch
import ui.feice.mochi.effect.overscroll.MochiOverscrollSpec
import ui.feice.mochi.effect.overscroll.ProvideMochiOverscroll

/** 阅读界面设置卡片的圆角：在紧凑卡片 12dp 基础上增大 10%。 */
val ReadMenuContainerCornerRadius: Dp = 13.2.dp

/** 阅读主菜单容器统一内边距（12dp × 1.2）。 */
val ReadMenuContainerPadding: Dp = 14.4.dp

/** 主菜单容器上下内边距：在统一内边距基础上缩小 20%。 */
val ReadMenuContainerVerticalPadding: Dp = ReadMenuContainerPadding * 0.8f

/** 主菜单单行容器高度：保持内容区高度不变，随上下内边距同步缩短。 */
val ReadMenuContainerHeight: Dp =
    72.dp - (ReadMenuContainerPadding - ReadMenuContainerVerticalPadding) * 2

/**
 * 阅读界面设置页内容。
 *
 * 顶栏（返回按钮 + 标题）由外层 ReadBookMenuRoutePage 提供，内容区与底部分段选择器
 * 自上而下顺序排布（与渐进式模糊改版之前一致）。
 */
@Composable
fun ReadStyleContent(
    onOpenTypographyConfig: () -> Unit,
    onOpenInformationConfig: () -> Unit,
    onOpenPaddingConfig: () -> Unit,
    onOpenTextSelectMenuConfig: () -> Unit,
    onPickBookmarkBadgeImage: () -> Unit,
    onResetBookmarkBadge: () -> Unit,
    onOpenBgTextConfig: (Int) -> Unit,
    onOpenFontSelect: () -> Unit,
    onToggleDayNight: () -> Unit,
    onPageChanged: (Int) -> Unit = {},
    readMenuCustomIcons: Map<String, String> = emptyMap(),
    bottomBarButtons: List<ReadBookButtonConfigItem> = emptyList(),
    bottomBarLeftButton: String = "",
    bottomBarRightButton: String = "",
    preferences: ReadPreferences,
    eyeProtectionEnabled: Boolean,
    modifier: Modifier = Modifier,
    onIntent: (ReadBookIntent) -> Unit,
    styleConfig: ReadBookStyleConfig = ReadBookStyleConfig(),
    initialPage: Int = 0,
) {
    val scope = rememberCoroutineScope()
    val startPage = initialPage.coerceIn(0, 2)
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { 3 })
    var currentPage by remember { mutableIntStateOf(startPage) }
    val childPagerNestedScrollConnection = rememberPagerFlingPassThroughConnection(
        state = pagerState,
        orientation = Orientation.Horizontal,
    )

    val pageHeights = remember { mutableStateMapOf<Int, Int>() }
    val animatedHeight by rememberPagerAnimatedHeight(pagerState, pageHeights)
    // 阅读主菜单越界回弹阻尼在默认基础上增加 40%，同时可拉出的越界距离缩短 40%。
    val menuOverscrollSpec = remember {
        val base = MochiOverscrollSpec()
        MochiOverscrollSpec(
            rubberBand = base.rubberBand * 0.6f,
            stiffness = base.stiffness,
            dampingRatio = base.dampingRatio * 1.4f,
        )
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            currentPage = page
            onPageChanged(page)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth(),
    ) {
        ProvideMochiOverscroll(menuOverscrollSpec) {
            HorizontalPager(
                state = pagerState,
                // 阅读界面设置页只能点击分段选择器切换，禁止左右滑动切页
                userScrollEnabled = false,
                verticalAlignment = Alignment.Top,
                pageNestedScrollConnection = childPagerNestedScrollConnection,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .clipToBounds()
                    .pagerHeight(animatedHeight),
            ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        pageHeights[page] = size.height
                    }
            ) {
                when (page) {
                    0 -> GlobalThemePage(
                        onToggleDayNight = onToggleDayNight,
                        eyeProtectionEnabled = eyeProtectionEnabled,
                        onOpenBgTextConfig = onOpenBgTextConfig,
                        onOpenTypographyConfig = onOpenTypographyConfig,
                        onOpenPaddingConfig = onOpenPaddingConfig,
                        onShareLayoutChange = { shareLayout ->
                            onIntent(ReadBookIntent.UpdateConfig(ConfigUpdate.ShareLayout(shareLayout)))
                        },
                        onStyleSelect = { index ->
                            onIntent(ReadBookIntent.UpdateConfig(ConfigUpdate.StyleSelect(index)))
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onIntent = onIntent,
                        styleConfig = styleConfig,
                        preferences = preferences,
                    )

                    1 -> SystemMenuPage(
                        preferences = preferences,
                        styleConfig = styleConfig,
                        customIcons = readMenuCustomIcons,
                        bottomBarButtons = bottomBarButtons,
                        bottomBarLeftButton = bottomBarLeftButton,
                        bottomBarRightButton = bottomBarRightButton,
                        onIntent = onIntent,
                    )

                    2 -> MoreConfigPage(
                        preferences = preferences,
                        onIntent = onIntent,
                        onOpenClickRegionalConfig = {
                            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.ClickActionConfig))
                        },
                        onOpenPageKeyConfig = {
                            onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.PageKeyConfig))
                        },
                        onOpenTextSelectMenuConfig = onOpenTextSelectMenuConfig,
                        onPickBookmarkBadgeImage = onPickBookmarkBadgeImage,
                        onResetBookmarkBadge = onResetBookmarkBadge,
                    )
                }
            }
        }
        }

        val tabTitles = listOf(
            stringResource(R.string.read_config_global_theme),
            stringResource(R.string.read_config_menu_system),
            stringResource(R.string.information),
            stringResource(R.string.more_setting),
        )
        CardTabRow(
            tabTitles = tabTitles,
            selectedTabIndex = if (currentPage == 2) 3 else currentPage,
            onTabSelected = { index ->
                when (index) {
                    0, 1 -> {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                page = index,
                                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                    2 -> onOpenInformationConfig()
                    3 -> {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                page = 2,
                                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                }
            },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
    }
}