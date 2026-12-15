package io.legado.app.ui.config.themeConfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.domain.model.settings.AppShellSettings
import io.legado.app.ui.main.MainDestination
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.ReorderableSelectionItem
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.CompactClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactDropdownSettingItem
import io.legado.app.ui.widget.components.settingItem.SliderSettingItem
import io.legado.app.utils.move
import io.legado.app.utils.toastOnUi
import sh.calvin.reorderable.rememberReorderableLazyListState

private const val MAX_PHONE_NAV_ITEMS = 5
private const val MAX_MOCHI_ICON_ONLY_NAV_ITEMS = 6

@Composable
fun MainNavigationSettingsSheet(
    show: Boolean,
    settings: AppShellSettings,
    onDismissRequest: () -> Unit,
    onSetVisible: (String, Boolean) -> Unit,
    onSetOrder: (String) -> Unit,
    onSetDefault: (String) -> Unit,
    onRequestNavigationIcon: (String) -> Unit,
    onClearNavigationIcon: (String) -> Unit,
    onSetLabelVisibilityMode: (String) -> Unit,
    onSetMochiSelectedLabelLayout: (String) -> Unit,
    onSetMochiNavBarHeight: (Int) -> Unit,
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
        else -> true
    }

    fun getVisibilityForRoute(route: String): Boolean = isRouteVisible(route)

    val context = androidx.compose.ui.platform.LocalContext.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLargeScreen = configuration.screenWidthDp >= 600 ||
        configuration.smallestScreenWidthDp >= 600
    val visibleItems = navigationItems.filter { isRouteVisible(it.route) }
    // Mochi 栏在「仅图标」模式下每项更窄，允许放 6 个；带文字时仍按手机的 5 个上限。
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
    val selectedDefault = settings.defaultHomePage.takeIf { route ->
        visibleItems.any { it.route == route }
    } ?: MainDestination.Bookshelf.route

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.main_navigation_settings),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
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
            if (settings.composeEngine.equals("mochi", ignoreCase = true)) {
                if (settings.labelVisibilityMode == "selected") {
                    CompactDropdownSettingItem(
                        title = stringResource(R.string.mochi_selected_label_layout),
                        selectedValue = settings.mochiSelectedLabelLayout,
                        displayEntries = stringArrayResource(R.array.mochi_selected_label_layout_entries),
                        entryValues = stringArrayResource(R.array.mochi_selected_label_layout_values),
                        onValueChange = onSetMochiSelectedLabelLayout,
                    )
                }
                // 标签栏高度：附件条内容也按同一比例缩放，见 MainScreen 的 mochiNavScale。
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
            LazyColumn(
                state = navigationListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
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
                        // 「我的」固定启用，只允许排序；其余项达到上限（默认 5，
                        // Mochi 仅图标模式下 6）后禁用关闭开关。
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
