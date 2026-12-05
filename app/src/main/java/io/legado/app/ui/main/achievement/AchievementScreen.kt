package io.legado.app.ui.main.achievement

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.tabRow.AppTabRow
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import org.koin.compose.viewmodel.koinViewModel
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon

@Composable
fun AchievementRouteScreen(
    onBackClick: () -> Unit,
    showBackButton: Boolean = true,
    viewModel: AchievementViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AchievementScreen(state = state, onBackClick = onBackClick, showBackButton = showBackButton)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AchievementScreen(
    state: AchievementUiState,
    onBackClick: () -> Unit,
    showBackButton: Boolean = true,
) {
    var selectedBadge by remember { mutableStateOf<AchievementBadgeUi?>(null) }
    // 网格状态与分类筛选都提到 AnimatedContent 外层：进徽章详情再返回时不会回到顶部，筛选也不会丢。
    val gridState = rememberLazyGridState()
    var badgeCategory by rememberSaveable { mutableStateOf("all") }
    BackHandler(enabled = selectedBadge != null) { selectedBadge = null }
    SharedTransitionLayout {
        AnimatedContent(
            targetState = selectedBadge,
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(160))
            },
            label = "achievement-badge-detail",
        ) { badge ->
            val animatedScope = this
            if (badge == null) {
                AchievementList(
                    state = state,
                    onBackClick = onBackClick,
                    showBackButton = showBackButton,
                    onBadgeClick = { selectedBadge = it },
                    sharedScope = this@SharedTransitionLayout,
                    animatedScope = animatedScope,
                    gridState = gridState,
                    badgeCategory = badgeCategory,
                    onBadgeCategoryChange = { badgeCategory = it },
                )
            } else {
                AchievementBadgeDetail(
                    badge = badge,
                    onBackClick = { selectedBadge = null },
                    sharedScope = this@SharedTransitionLayout,
                    animatedScope = animatedScope,
                )
            }
        }
    }
}

@Composable
private fun AchievementList(
    state: AchievementUiState,
    onBackClick: () -> Unit,
    showBackButton: Boolean,
    onBadgeClick: (AchievementBadgeUi) -> Unit,
    sharedScope: SharedTransitionScope,
    animatedScope: androidx.compose.animation.AnimatedVisibilityScope,
    gridState: LazyGridState,
    badgeCategory: String,
    onBadgeCategoryChange: (String) -> Unit,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.achievement),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    if (showBackButton) TopBarNavigationButton(onClick = onBackClick)
                },
            )
        }
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            val badgeFilters = remember {
                listOf(
                    "all" to "全部",
                    "unlocked" to "已完成",
                    "time" to "阅读时长",
                    "books" to "阅读量",
                    "streak" to "连续达标",
                    "session" to "专注",
                    "night" to "夜读",
                    "morning" to "晨读",
                    "weekend" to "周末",
                    "note" to "笔记",
                    "bookmark" to "书签",
                )
            }
            val selectedFilterIndex =
                badgeFilters.indexOfFirst { it.first == badgeCategory }.coerceAtLeast(0)
            val visibleBadges = remember(state.badges, badgeCategory) {
                when (badgeCategory) {
                    "all" -> state.badges.sortedBy { if (it.unlocked) 1 else 0 }
                    "unlocked" -> state.badges.filter { it.unlocked }
                    else -> state.badges.filter { it.category == badgeCategory }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isWide) 2 else 1),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    // 底部悬浮导航会盖住内容，只靠 Scaffold 的 bottom inset 不够；
                    // 取两者较大值，再留 24dp，最后一行徽章不会被挡住。
                    bottom = maxOf(
                        padding.calculateBottomPadding() + 24.dp,
                        LocalBottomOverlayPadding.current + 24.dp,
                    ),
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LevelCard(state)
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniStat("读过", "${state.totalBooks} 本", Modifier.weight(1f))
                        MiniStat("阅读天数", "${state.activeDays} 天", Modifier.weight(1f))
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(
                            text = "成就徽章",
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        AppText(
                            text = "${visibleBadges.count { it.unlocked }}/${visibleBadges.size}",
                            style = LegadoTheme.typography.labelMedium,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    // 和书架分类 chip 同一套组件与 Mochi 样式，横滑选择徽章分类。
                    AppTabRow(
                        tabTitles = badgeFilters.map { it.second },
                        selectedTabIndex = selectedFilterIndex,
                        onTabSelected = { index ->
                            badgeFilters.getOrNull(index)?.let { onBadgeCategoryChange(it.first) }
                        },
                        mochiChipStyle = true,
                        horizontalPadding = 0.dp,
                    )
                }
                items(visibleBadges, key = { it.id }) { badge ->
                    BadgeCard(
                        badge = badge,
                        onClick = { onBadgeClick(badge) },
                        sharedScope = sharedScope,
                        animatedScope = animatedScope,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AchievementBadgeDetail(
    badge: AchievementBadgeUi,
    onBackClick: () -> Unit,
    sharedScope: SharedTransitionScope,
    animatedScope: androidx.compose.animation.AnimatedVisibilityScope,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = badge.title,
                scrollBehavior = scrollBehavior,
                navigationIcon = { TopBarNavigationButton(onClick = onBackClick) },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(36.dp))
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .then(
                        with(sharedScope) {
                            Modifier.sharedBounds(
                                rememberSharedContentState("achievement-badge-${badge.id}"),
                                animatedVisibilityScope = animatedScope,
                            )
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                BadgeIcon(name = badge.iconName, unlocked = badge.unlocked, size = 96.dp)
            }
            Spacer(Modifier.height(24.dp))
            AppText(
                text = badge.title,
                style = LegadoTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            AppText(
                text = badge.description,
                style = LegadoTheme.typography.bodyMedium,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    AppText(
                        text = if (badge.unlocked) "已解锁" else badge.progressText,
                        style = LegadoTheme.typography.titleMedium,
                        color = if (badge.unlocked) LegadoTheme.colorScheme.primary
                        else LegadoTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { badge.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = if (badge.unlocked) LegadoTheme.colorScheme.primary
                        else LegadoTheme.colorScheme.onSurfaceVariant,
                        trackColor = LegadoTheme.colorScheme.surfaceContainerHigh,
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun LevelCard(state: AchievementUiState) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = "Lv.${state.level} ${state.levelName}",
                        style = LegadoTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    AppText(
                        text = "已解锁 ${state.unlockedCount} 枚徽章",
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AppText(
                    text = formatHours(state.totalReadMillis),
                    style = LegadoTheme.typography.titleMedium,
                    color = LegadoTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { state.levelProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = LegadoTheme.colorScheme.primary,
                trackColor = LegadoTheme.colorScheme.surfaceContainerHigh,
            )
            Spacer(Modifier.height(6.dp))
            AppText(
                text = if (state.level >= 20) "已达最高等级"
                else "下一级目标：累计 ${state.nextLevelHours} 小时",
                style = LegadoTheme.typography.labelSmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MiniStat(title: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            AppText(
                text = title,
                style = LegadoTheme.typography.labelSmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            AppText(
                text = value,
                style = LegadoTheme.typography.titleSmall,
                color = LegadoTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun BadgeCard(
    badge: AchievementBadgeUi,
    onClick: () -> Unit,
    sharedScope: SharedTransitionScope,
    animatedScope: androidx.compose.animation.AnimatedVisibilityScope,
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Box {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .alpha(if (badge.unlocked) 1f else 0.55f),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = with(sharedScope) {
                            Modifier.sharedBounds(
                                rememberSharedContentState("achievement-badge-${badge.id}"),
                                animatedVisibilityScope = animatedScope,
                            )
                        },
                    ) {
                        BadgeIcon(name = badge.iconName, unlocked = badge.unlocked)
                    }
                    Spacer(Modifier.size(10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            // 已完成态右上角有勾（20dp + 14dp 留白），标题列让出这块位置。
                            .padding(end = if (badge.unlocked) 34.dp else 0.dp),
                    ) {
                        AppText(
                            text = badge.title,
                            style = LegadoTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        AppText(
                            text = badge.description,
                            style = LegadoTheme.typography.labelSmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!badge.unlocked) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { badge.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        trackColor = LegadoTheme.colorScheme.surfaceContainerHigh,
                    )
                    Spacer(Modifier.height(4.dp))
                    AppText(
                        text = badge.progressText,
                        style = LegadoTheme.typography.labelSmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (badge.unlocked) {
                // 已完成不再显示进度条，改为右上角勾选；上下右留白与卡片内边距一致（14dp）。
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 14.dp, end = 14.dp),
                ) {
                    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                        MochiIonicon(
                            name = "checkmark-circle",
                            contentDescription = null,
                            tint = LegadoTheme.colorScheme.primary,
                            size = 20.dp,
                            style = MochiIconStyle.Filled,
                            optical = false,
                        )
                    } else {
                        AppIcon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = LegadoTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeIcon(name: String, unlocked: Boolean, size: androidx.compose.ui.unit.Dp = 26.dp) {
    val tint = if (unlocked) LegadoTheme.colorScheme.primary
    else LegadoTheme.colorScheme.onSurfaceVariant
    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        MochiIonicon(
            name = name,
            contentDescription = null,
            tint = tint,
            size = size,
            style = MochiIconStyle.Filled,
            optical = false,
        )
    } else {
        AppIcon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

private fun formatHours(millis: Long): String {
    val hours = millis / 3_600_000L
    return if (hours >= 1) "${hours} 小时" else "${millis / 60_000L} 分钟"
}
