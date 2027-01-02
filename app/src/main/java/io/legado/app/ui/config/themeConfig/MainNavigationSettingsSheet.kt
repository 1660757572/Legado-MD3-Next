package io.legado.app.ui.config.themeConfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.domain.model.settings.AppShellSettings
import io.legado.app.feature.settings.search.SearchableSettingsList
import io.legado.app.ui.main.MainDestination
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.card.ReorderableSelectionItem
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout
import io.legado.app.ui.widget.components.menu.AppChoiceOption
import io.legado.app.ui.widget.components.menu.MochiListChoiceRow
import io.legado.app.ui.widget.components.settingItem.CompactClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactDropdownSettingItem
import io.legado.app.ui.widget.components.settingItem.SliderSettingItem
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.move
import io.legado.app.utils.toastOnUi
import kotlinx.collections.immutable.persistentListOf
import sh.calvin.reorderable.rememberReorderableLazyListState
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.MochiListSliderRow
import kotlin.math.roundToInt

private const val MAX_PHONE_NAV_ITEMS = 5
private const val MAX_MOCHI_ICON_ONLY_NAV_ITEMS = 6

/**
 * 「首页与导航」二级页：默认首页、标签样式、标签栏高度等；
 * 导航栏按钮的顺序、启用和图标收纳到「导航栏按钮」sheet 中。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigationSettingsPage(
    settings: AppShellSettings,
    onBackClick: () -> Unit,
    onSetVisible: (String, Boolean) -> Unit,
    onSetOrder: (String) -> Unit,
    onSetDefault: (String) -> Unit,
    onRequestNavigationIcon: (String) -> Unit,
    onClearNavigationIcon: (String) -> Unit,
    onSetLabelVisibilityMode: (String) -> Unit,
    onSetMochiSelectedLabelLayout: (String) -> Unit,
    onSetMochiNavBarHeight: (Int) -> Unit,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    var showNavButtons by remember { mutableStateOf(false) }

    fun isRouteVisible(route: String): Boolean = when (route) {
        MainDestination.Home.route -> settings.showHome
        MainDestination.Explore.route -> settings.showDiscovery
        MainDestination.Rss.route -> settings.showRss
        MainDestination.Notes.route -> settings.showNotes
        MainDestination.Statistics.route -> settings.showStatistics
        MainDestination.Achievement.route -> settings.showAchievement
        MainDestination.Authors.route -> settings.showAuthors
        else -> true
    }
    val ordered = MainDestination.ordered(settings.mainNavigationOrder)
    val visibleItems = ordered.filter { isRouteVisible(it.route) }
    val hiddenItems = ordered.filterNot { isRouteVisible(it.route) }
    val selectedDefault = settings.defaultHomePage.takeIf { route ->
        visibleItems.any { it.route == route }
    } ?: MainDestination.Bookshelf.route

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.main_navigation_settings),
                scrollBehavior = scrollBehavior,
                navigationIcon = { TopBarNavigationButton(onClick = onBackClick) },
            )
        },
    ) { padding ->
        // 与其他外观设置二级页一致：用可滚动列表承载分组卡片，内容从顶栏后方经过，
        // Mochi 顶栏的渐进式模糊与分组容器背景才会生效。
        SearchableSettingsList(
            modifier = Modifier.fillMaxSize(),
            contentPadding = adaptiveContentPadding(
                top = padding.calculateTopPadding(),
                bottom = 120.dp,
            ),
        ) {
            item {
                val isMochiEngine = settings.composeEngine.equals("mochi", ignoreCase = true)
                if (isMochiEngine) {
                    val visibleLabels = visibleItems.map { stringResource(it.labelId) }
                    val defaultHomeOptions = remember(visibleItems, visibleLabels) {
                        persistentListOf(
                            *visibleItems.mapIndexed { index, destination ->
                                AppChoiceOption(destination.route, visibleLabels[index])
                            }.toTypedArray()
                        )
                    }
                    val labelModeEntries = stringArrayResource(R.array.label_vis_mode).toList()
                    val labelModeValues = stringArrayResource(R.array.label_vis_mode_value).toList()
                    val labelModeOptions = remember(labelModeEntries, labelModeValues) {
                        persistentListOf(
                            *labelModeValues.mapIndexed { index, value ->
                                AppChoiceOption(value, labelModeEntries.getOrElse(index) { value })
                            }.toTypedArray()
                        )
                    }
                    val selectedLabelEntries = stringArrayResource(R.array.mochi_selected_label_layout_entries).toList()
                    val selectedLabelValues = stringArrayResource(R.array.mochi_selected_label_layout_values).toList()
                    val selectedLabelOptions = remember(selectedLabelEntries, selectedLabelValues) {
                        persistentListOf(
                            *selectedLabelValues.mapIndexed { index, value ->
                                AppChoiceOption(value, selectedLabelEntries.getOrElse(index) { value })
                            }.toTypedArray()
                        )
                    }
                    MochiListSection(
                        modifier = Modifier.fillMaxWidth(),
                        animateHeight = false,
                    ) {
                        MochiListChoiceRow(
                            title = stringResource(R.string.default_home_page),
                            options = defaultHomeOptions,
                            selectedId = selectedDefault,
                            onSelect = onSetDefault,
                        )
                        MochiListChoiceRow(
                            title = stringResource(R.string.nav_label_mode),
                            options = labelModeOptions,
                            selectedId = settings.labelVisibilityMode,
                            onSelect = onSetLabelVisibilityMode,
                        )
                        if (settings.labelVisibilityMode == "selected") {
                            MochiListChoiceRow(
                                title = stringResource(R.string.mochi_selected_label_layout),
                                options = selectedLabelOptions,
                                selectedId = settings.mochiSelectedLabelLayout,
                                onSelect = onSetMochiSelectedLabelLayout,
                            )
                        }
                        var navBarHeight by remember(settings.mochiNavBarHeight) {
                            mutableFloatStateOf(settings.mochiNavBarHeight.toFloat())
                        }
                        MochiListSliderRow(
                            title = stringResource(R.string.mochi_nav_bar_height),
                            value = navBarHeight,
                            onValueChange = { navBarHeight = it },
                            onValueChangeFinished = {
                                onSetMochiNavBarHeight(navBarHeight.roundToInt())
                            },
                            valueRange = 52f..72f,
                            steps = 19,
                            valueText = "${navBarHeight.roundToInt()} dp",
                            supportingText = stringResource(R.string.mochi_nav_bar_height_summary),
                        )
                        MochiListRow(
                            title = stringResource(R.string.nav_buttons_settings),
                            subtitle = stringResource(
                                R.string.nav_buttons_settings_summary,
                                visibleItems.size,
                                hiddenItems.size,
                            ),
                            chevron = true,
                            onClick = { showNavButtons = true },
                        )
                    }
                } else {
                    SplicedColumnGroup {
                        CompactDropdownSettingItem(
                            title = stringResource(R.string.default_home_page),
                            selectedValue = selectedDefault,
                            displayEntries = visibleItems.map { stringResource(it.labelId) }.toTypedArray(),
                            entryValues = visibleItems.map { it.route }.toTypedArray(),
                            onValueChange = onSetDefault,
                        )
                        CompactDropdownSettingItem(
                            title = stringResource(R.string.nav_label_mode),
                            selectedValue = settings.labelVisibilityMode,
                            displayEntries = stringArrayResource(R.array.label_vis_mode),
                            entryValues = stringArrayResource(R.array.label_vis_mode_value),
                            onValueChange = onSetLabelVisibilityMode,
                        )
                        if (isMochiEngine) {
                            if (settings.labelVisibilityMode == "selected") {
                                CompactDropdownSettingItem(
                                    title = stringResource(R.string.mochi_selected_label_layout),
                                    selectedValue = settings.mochiSelectedLabelLayout,
                                    displayEntries = stringArrayResource(R.array.mochi_selected_label_layout_entries),
                                    entryValues = stringArrayResource(R.array.mochi_selected_label_layout_values),
                                    onValueChange = onSetMochiSelectedLabelLayout,
                                )
                            }
                            SliderSettingItem(
                                title = stringResource(R.string.mochi_nav_bar_height),
                                description = stringResource(R.string.mochi_nav_bar_height_summary),
                                value = settings.mochiNavBarHeight.toFloat(),
                                defaultValue = 64f,
                                valueRange = 52f..72f,
                                steps = 19,
                                valueLabel = { "${it.toInt()} dp" },
                                onValueChange = { onSetMochiNavBarHeight(it.toInt()) },
                            )
                        }
                        CompactClickableSettingItem(
                            title = stringResource(R.string.nav_buttons_settings),
                            description = stringResource(
                                R.string.nav_buttons_settings_summary,
                                visibleItems.size,
                                hiddenItems.size,
                            ),
                            onClick = { showNavButtons = true },
                        )
                    }
                }
            }
        }
    }

    MainNavigationSettingsSheet(
        show = showNavButtons,
        settings = settings,
        onDismissRequest = { showNavButtons = false },
        onSetVisible = onSetVisible,
        onSetOrder = onSetOrder,
        onRequestNavigationIcon = onRequestNavigationIcon,
        onClearNavigationIcon = onClearNavigationIcon,
    )
}

/**
 * 「导航栏按钮」sheet：调整导航栏按钮顺序、启用/隐藏以及自定义图标。
 */
@Composable
fun MainNavigationSettingsSheet(
    show: Boolean,
    settings: AppShellSettings,
    onDismissRequest: () -> Unit,
    onSetVisible: (String, Boolean) -> Unit,
    onSetOrder: (String) -> Unit,
    onRequestNavigationIcon: (String) -> Unit,
    onClearNavigationIcon: (String) -> Unit,
) {
    var showNavigationIcons by remember(show) { mutableStateOf(false) }
    var navigationItems by remember(show) {
        mutableStateOf(MainDestination.ordered(settings.mainNavigationOrder))
    }
    val navigationListState = rememberLazyListState()
    val reorderableState =
        rememberReorderableLazyListState(navigationListState) { from, to ->
            navigationItems = navigationItems.toMutableList().apply {
                move(from.index, to.index)
            }
        }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            onSetOrder(navigationItems.joinToString(",") { it.route })
        }
    }

    fun isRouteVisible(route: String): Boolean = when (route) {
        MainDestination.Home.route -> settings.showHome
        MainDestination.Explore.route -> settings.showDiscovery
        MainDestination.Rss.route -> settings.showRss
        MainDestination.Notes.route -> settings.showNotes
        MainDestination.Statistics.route -> settings.showStatistics
        MainDestination.Achievement.route -> settings.showAchievement
        MainDestination.Authors.route -> settings.showAuthors
        else -> true
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLargeScreen = configuration.screenWidthDp >= 600 ||
        configuration.smallestScreenWidthDp >= 600
    val visibleItems = navigationItems.filter { isRouteVisible(it.route) }
    val mochiIconOnly = settings.composeEngine.equals("mochi", ignoreCase = true) &&
        settings.labelVisibilityMode == "unlabeled"
    val maxVisibleItems = when {
        mochiIconOnly -> MAX_MOCHI_ICON_ONLY_NAV_ITEMS
        isLargeScreen -> Int.MAX_VALUE
        else -> MAX_PHONE_NAV_ITEMS
    }
    val atVisibleLimit = visibleItems.size >= maxVisibleItems

    fun setVisibilityForRoute(route: String, visible: Boolean) {
        if (visible && atVisibleLimit) {
            context.toastOnUi("导航栏最多只能设置 $maxVisibleItems 个页面")
            return
        }
        onSetVisible(route, visible)
        if (!visible) {
            val item = navigationItems.find { it.route == route } ?: return
            navigationItems = navigationItems.filter { it.route != route } + item
            onSetOrder(navigationItems.joinToString(",") { it.route })
        }
    }

    val hiddenItems = navigationItems.filter { !isRouteVisible(it.route) }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.nav_buttons_settings),
        animateContentSize = false,
        mochiLayout = MochiSheetLayout.FitContent,
        mochiLargeAllowed = false,
        mochiHalfScreenOnly = true,
        mochiFixedBodyHeight = 420.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val customIconCount = listOf(
                settings.navIconHome,
                settings.navIconBookshelf,
                settings.navIconExplore,
                settings.navIconRss,
                settings.navIconMy,
                settings.navIconHomeSelected,
                settings.navIconBookshelfSelected,
                settings.navIconExploreSelected,
                settings.navIconRssSelected,
                settings.navIconMySelected,
            ).count { it.isNotEmpty() }
            CompactClickableSettingItem(
                title = stringResource(R.string.theme_config_nav_icons),
                description = if (customIconCount > 0) {
                    stringResource(R.string.theme_config_nav_icons_custom_count, customIconCount)
                } else {
                    stringResource(R.string.theme_config_nav_icons_default)
                },
                onClick = { showNavigationIcons = true },
            )
            // Mochi FitContent 会把内容放进 verticalScroll，Column 的 weight 在无界高度里
            // 会塌成 0；给列表明确高度后页面排序/启用列表才能在固定高度的 sheet 里显示并滚动。
            LazyColumn(
                state = navigationListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(
                    items = visibleItems,
                    key = { it.route },
                ) { destination ->
                    ReorderableSelectionItem(
                        state = reorderableState,
                        key = destination.route,
                        reorderIndex = visibleItems.indexOf(destination),
                        reorderItemCount = visibleItems.size,
                        onMoveItem = { from, to ->
                            val fromItem = visibleItems[from]
                            val toItem = visibleItems[to]
                            navigationItems = navigationItems.toMutableList().apply {
                                move(indexOf(fromItem), indexOf(toItem))
                            }
                            onSetOrder(navigationItems.joinToString(",") { it.route })
                        },
                        title = stringResource(destination.labelId),
                        isEnabled = true,
                        containerColor = LegadoTheme.colorScheme.onSheetContent,
                        onEnabledChange = if (destination == MainDestination.My) null else {
                            { setVisibilityForRoute(destination.route, false) }
                        },
                        switchEnabled = destination != MainDestination.My,
                    )
                }
                if (hiddenItems.isNotEmpty()) {
                    items(
                        items = hiddenItems,
                        key = { it.route },
                    ) { destination ->
                        ReorderableSelectionItem(
                            state = reorderableState,
                            key = destination.route,
                            title = stringResource(destination.labelId),
                            isEnabled = false,
                            canReorder = false,
                            containerColor = LegadoTheme.colorScheme.onSheetContent,
                            switchEnabled = true,
                            onEnabledChange = {
                                setVisibilityForRoute(destination.route, true)
                            },
                        )
                    }
                }
            }
        }
    }

    NavIconManageSheet(
        show = showNavigationIcons,
        settings = settings,
        onDismissRequest = { showNavigationIcons = false },
        onSelectIcon = onRequestNavigationIcon,
        onClearIcon = onClearNavigationIcon,
    )
}
