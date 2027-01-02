package io.legado.app.ui.config.themeConfig

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.domain.model.settings.AppShellSettings
import io.legado.app.domain.model.settings.ThemeSettings
import io.legado.app.feature.settings.search.SearchableSetting
import io.legado.app.feature.settings.search.SearchableSettingsList
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.coui.appVerticalScroll
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.CompactDropdownSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactSwitchSettingItem
import io.legado.app.ui.widget.components.settingItem.SliderSettingItem
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.MochiListSliderRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBottomBarSettingsPage(
    appShell: AppShellSettings,
    theme: ThemeSettings,
    isMiuixEngine: Boolean,
    onBackClick: () -> Unit,
    onIntent: (ThemeConfigIntent) -> Unit,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.top_bottom_bar_settings),
                scrollBehavior = scrollBehavior,
                navigationIcon = { TopBarNavigationButton(onClick = onBackClick) },
            )
        },
    ) { padding ->
        // 与其它外观设置二级页一致：用可滚动列表承载分组卡片，内容从顶栏后方经过，
        // Mochi 顶栏的渐进式模糊与分组容器背景才会生效。
        SearchableSettingsList(
            modifier = Modifier.fillMaxSize(),
            contentPadding = adaptiveContentPadding(
                top = padding.calculateTopPadding(),
                bottom = 120.dp,
            ),
        ) {
            item {
                if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                    MochiTopBottomBarSettingsContent(
                        appShell = appShell,
                        theme = theme,
                        isMiuixEngine = isMiuixEngine,
                        onIntent = onIntent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    TopBottomBarSettingsContent(
                        appShell = appShell,
                        theme = theme,
                        isMiuixEngine = isMiuixEngine,
                        onIntent = onIntent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun TopBottomBarSettingsSheet(
    show: Boolean,
    appShell: AppShellSettings,
    theme: ThemeSettings,
    isMiuixEngine: Boolean,
    onDismissRequest: () -> Unit,
    onIntent: (ThemeConfigIntent) -> Unit,
) {
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.top_bottom_bar_settings),
    ) {
        if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
            MochiTopBottomBarSettingsContent(
                appShell = appShell,
                theme = theme,
                isMiuixEngine = isMiuixEngine,
                onIntent = onIntent,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            TopBottomBarSettingsContent(
                appShell = appShell,
                theme = theme,
                isMiuixEngine = isMiuixEngine,
                onIntent = onIntent,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .appVerticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
            )
        }
    }
}

@Composable
private fun MochiTopBottomBarSettingsContent(
    appShell: AppShellSettings,
    theme: ThemeSettings,
    isMiuixEngine: Boolean,
    onIntent: (ThemeConfigIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun updateTheme(transform: (ThemeSettings) -> ThemeSettings) =
        onIntent(ThemeConfigIntent.UpdateTheme(transform))

    val engine = LegadoTheme.composeEngine
    val useFloatingBottomBar = ThemeResolver.useFloatingBottomBar(engine, appShell.useFloatingBottomBar)
    val nativeEffectsSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val blurSupported = engine == ComposeEngine.Material || nativeEffectsSupported
    val blurEnabled = theme.mochiScrollEdgeBlurEnabled

    MochiListSection(modifier = modifier, animateHeight = false) {
        if (!isMiuixEngine) {
            MochiSwitchRow(
                title = stringResource(R.string.use_flexible_top_bar),
                checked = theme.useFlexibleTopAppBar,
                onCheckedChange = { checked ->
                    updateTheme { current -> current.copy(useFlexibleTopAppBar = checked) }
                },
            )
        }
        MochiSwitchRow(
            title = stringResource(R.string.top_bar_button_liquid_glass),
            subtitle = stringResource(R.string.top_bar_button_liquid_glass_summary),
            checked = theme.mochiTopBarLiquidGlass,
            enabled = nativeEffectsSupported,
            onCheckedChange = { checked ->
                updateTheme { it.copy(mochiTopBarLiquidGlass = checked) }
            },
        )
        // 「启用控件模糊」收纳在顶栏与底栏页中，Mochi 走滚动边缘模糊开关。
        MochiSwitchRow(
            title = stringResource(R.string.is_blur_enable),
            checked = blurSupported && blurEnabled,
            enabled = blurSupported,
            onCheckedChange = { enabled ->
                updateTheme { it.copy(mochiScrollEdgeBlurEnabled = enabled) }
            },
        )
        MochiSwitchRow(
            title = stringResource(R.string.show_bottom_nav),
            subtitle = stringResource(R.string.be_swiped),
            checked = appShell.showBottomView,
            onCheckedChange = { onIntent(ThemeConfigIntent.SetShowBottomView(it)) },
        )
        MochiSwitchRow(
            title = stringResource(R.string.mochi_nav_accessory),
            subtitle = stringResource(R.string.mochi_nav_accessory_summary),
            checked = appShell.mochiNavAccessory,
            onCheckedChange = { onIntent(ThemeConfigIntent.SetMochiNavAccessory(it)) },
        )
        MochiSwitchRow(
            title = stringResource(R.string.pager_swipe_enabled),
            subtitle = stringResource(R.string.pager_swipe_enabled_summary),
            checked = appShell.pagerSwipeEnabled,
            onCheckedChange = { onIntent(ThemeConfigIntent.SetPagerSwipeEnabled(it)) },
        )
        MochiSwitchRow(
            title = stringResource(R.string.floating_bottom_bar),
            subtitle = stringResource(R.string.floating_bottom_bar_summary),
            checked = useFloatingBottomBar,
            onCheckedChange = { onIntent(ThemeConfigIntent.SetUseFloatingBottomBar(it)) },
        )
        if (useFloatingBottomBar) {
            MochiSwitchRow(
                title = stringResource(R.string.floating_bottom_bar_liquid_glass),
                subtitle = stringResource(R.string.floating_bottom_bar_liquid_glass_summary),
                checked = appShell.useFloatingBottomBarLiquidGlass,
                onCheckedChange = { onIntent(ThemeConfigIntent.SetUseFloatingBottomBarLiquidGlass(it)) },
            )
            MochiSwitchRow(
                title = stringResource(R.string.mochi_nav_collapse_on_scroll),
                subtitle = stringResource(R.string.mochi_nav_collapse_on_scroll_summary),
                checked = appShell.mochiNavCollapseOnScroll,
                onCheckedChange = { onIntent(ThemeConfigIntent.SetMochiNavCollapseOnScroll(it)) },
            )
        }
        if (!blurEnabled || !blurSupported) {
            var topOpacity by remember(theme.topBarOpacity) {
                mutableFloatStateOf(theme.topBarOpacity.toFloat())
            }
            MochiListSliderRow(
                title = stringResource(R.string.top_bar_opacity),
                value = topOpacity,
                onValueChange = { topOpacity = it },
                onValueChangeFinished = {
                    updateTheme { it.copy(topBarOpacity = topOpacity.toInt()) }
                },
                valueRange = 0f..100f,
                valueText = "${topOpacity.toInt()}%",
                supportingText = stringResource(R.string.top_bar_opacity_summary, topOpacity.toInt()),
            )
            var bottomOpacity by remember(theme.bottomBarOpacity) {
                mutableFloatStateOf(theme.bottomBarOpacity.toFloat())
            }
            MochiListSliderRow(
                title = stringResource(R.string.bottom_bar_opacity),
                value = bottomOpacity,
                onValueChange = { bottomOpacity = it },
                onValueChangeFinished = {
                    updateTheme { it.copy(bottomBarOpacity = bottomOpacity.toInt()) }
                },
                valueRange = 0f..100f,
                valueText = "${bottomOpacity.toInt()}%",
                supportingText = stringResource(R.string.bottom_bar_opacity_summary, bottomOpacity.toInt()),
            )
        }
    }
}

@Composable
private fun MochiSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    MochiListRow(
        title = title,
        subtitle = subtitle,
        enabled = enabled,
        trailing = {
            MochiSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

@Composable
private fun TopBottomBarSettingsContent(
    appShell: AppShellSettings,
    theme: ThemeSettings,
    isMiuixEngine: Boolean,
    onIntent: (ThemeConfigIntent) -> Unit,
    modifier: Modifier,
) {
    fun updateTheme(transform: (ThemeSettings) -> ThemeSettings) =
        onIntent(ThemeConfigIntent.UpdateTheme(transform))

    SplicedColumnGroup(modifier = modifier) {
        if (!isMiuixEngine) {
            CompactSwitchSettingItem(
                title = stringResource(R.string.use_flexible_top_bar),
                checked = theme.useFlexibleTopAppBar,
                onCheckedChange = { checked ->
                    updateTheme { current -> current.copy(useFlexibleTopAppBar = checked) }
                },
            )
        }
        val engine = LegadoTheme.composeEngine
        val isCoui = engine == ComposeEngine.Coui
        val useFloatingBottomBar = ThemeResolver.useFloatingBottomBar(engine, appShell.useFloatingBottomBar)
        val nativeEffectsSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val miuixGlassStyle = engine == ComposeEngine.Miuix &&
            nativeEffectsSupported && theme.useHyperOs4Components
        if (engine == ComposeEngine.Material) {
            CompactDropdownSettingItem(
                title = stringResource(R.string.top_bar_button_style),
                selectedValue = theme.topBarButtonStyle,
                displayEntries = stringArrayResource(R.array.top_bar_button_style),
                entryValues = stringArrayResource(R.array.top_bar_button_style_value),
                onValueChange = { value -> updateTheme { it.copy(topBarButtonStyle = value) } },
            )
            AnimatedVisibility(visible = theme.topBarButtonStyle != "plain") {
                CompactSwitchSettingItem(
                    title = stringResource(R.string.merge_top_bar_actions),
                    checked = theme.mergeTopBarActions,
                    onCheckedChange = { checked ->
                        updateTheme { current -> current.copy(mergeTopBarActions = checked) }
                    },
                )
            }
        } else if (engine == ComposeEngine.Mochi) {
            CompactSwitchSettingItem(
                title = stringResource(R.string.top_bar_button_liquid_glass),
                description = stringResource(R.string.top_bar_button_liquid_glass_summary),
                checked = theme.mochiTopBarLiquidGlass,
                enabled = nativeEffectsSupported,
                onCheckedChange = { checked ->
                    updateTheme { it.copy(mochiTopBarLiquidGlass = checked) }
                },
            )
        }
        val blurSupported = engine == ComposeEngine.Material || nativeEffectsSupported
        val blurEnabled = when (engine) {
            ComposeEngine.Mochi -> theme.mochiScrollEdgeBlurEnabled
            ComposeEngine.Miuix -> true
            else -> theme.enableBlur
        }
        // 「启用控件模糊」收纳在顶栏与底栏页中，不再在主外观页单独成组。
        if (engine == ComposeEngine.Material || engine == ComposeEngine.Mochi) {
            val isMochi = engine == ComposeEngine.Mochi
            SearchableSetting("theme.is_blur_enable") {
                CompactSwitchSettingItem(
                    title = stringResource(R.string.is_blur_enable),
                    checked = blurSupported && blurEnabled,
                    enabled = blurSupported,
                    onCheckedChange = { enabled ->
                        if (isMochi) updateTheme { it.copy(mochiScrollEdgeBlurEnabled = enabled) }
                        else onIntent(ThemeConfigIntent.SetBlurEnabled(enabled))
                    },
                )
            }
            AnimatedVisibility(visible = !isMochi && blurSupported && theme.enableBlur) {
                SearchableSetting("theme.is_blur_progressive_enable") {
                    CompactSwitchSettingItem(
                        title = stringResource(R.string.is_blur_progressive_enable),
                        checked = theme.enableProgressiveBlur,
                        onCheckedChange = { value ->
                            updateTheme { it.copy(enableProgressiveBlur = value) }
                        },
                    )
                }
            }
        }
        CompactSwitchSettingItem(
            title = stringResource(R.string.show_bottom_nav),
            description = stringResource(R.string.be_swiped),
            checked = appShell.showBottomView,
            onCheckedChange = { onIntent(ThemeConfigIntent.SetShowBottomView(it)) },
        )
        if (engine == ComposeEngine.Mochi) {
            CompactSwitchSettingItem(
                title = stringResource(R.string.mochi_nav_accessory),
                description = stringResource(R.string.mochi_nav_accessory_summary),
                checked = appShell.mochiNavAccessory,
                onCheckedChange = { onIntent(ThemeConfigIntent.SetMochiNavAccessory(it)) },
            )
        }
        SearchableSetting("theme.pager_swipe_enabled") {
            CompactSwitchSettingItem(
                title = stringResource(R.string.pager_swipe_enabled),
                description = stringResource(R.string.pager_swipe_enabled_summary),
                checked = appShell.pagerSwipeEnabled,
                onCheckedChange = { onIntent(ThemeConfigIntent.SetPagerSwipeEnabled(it)) },
            )
        }
        CompactSwitchSettingItem(
            title = stringResource(R.string.floating_bottom_bar),
            description = stringResource(
                if (isCoui) R.string.coui_floating_bottom_bar_summary else R.string.floating_bottom_bar_summary,
            ),
            checked = useFloatingBottomBar,
            enabled = !isCoui,
            onCheckedChange = { onIntent(ThemeConfigIntent.SetUseFloatingBottomBar(it)) },
        )
        AnimatedVisibility(visible = useFloatingBottomBar) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompactSwitchSettingItem(
                    title = stringResource(R.string.floating_bottom_bar_liquid_glass),
                    description = stringResource(R.string.floating_bottom_bar_liquid_glass_summary),
                    checked = appShell.useFloatingBottomBarLiquidGlass,
                    onCheckedChange = {
                        onIntent(ThemeConfigIntent.SetUseFloatingBottomBarLiquidGlass(it))
                    },
                )
                if (engine == ComposeEngine.Mochi) {
                    CompactSwitchSettingItem(
                        title = stringResource(R.string.mochi_nav_collapse_on_scroll),
                        description = stringResource(R.string.mochi_nav_collapse_on_scroll_summary),
                        checked = appShell.mochiNavCollapseOnScroll,
                        onCheckedChange = {
                            onIntent(ThemeConfigIntent.SetMochiNavCollapseOnScroll(it))
                        },
                    )
                }
                if (engine != ComposeEngine.Mochi && engine != ComposeEngine.Coui) {
                    SliderSettingItem(
                        title = stringResource(R.string.theme_config_bottom_bar_lens_radius),
                        description = stringResource(R.string.theme_config_bottom_bar_lens_radius_summary),
                        value = theme.bottomBarLensRadius,
                        defaultValue = 24f,
                        valueRange = 0f..50f,
                        onValueChange = { value ->
                            updateTheme { current -> current.copy(bottomBarLensRadius = value) }
                        },
                    )
                }
            }
        }
        if (blurEnabled && blurSupported && engine != ComposeEngine.Mochi && engine != ComposeEngine.Coui) {
            if (!miuixGlassStyle) {
                SliderSettingItem(
                    title = stringResource(R.string.theme_manage_top_bar_blur_radius),
                    description = stringResource(R.string.theme_config_blur_radius_performance_summary),
                    value = theme.topBarBlurRadius.toFloat(),
                    defaultValue = 24f,
                    valueRange = 0f..30f,
                    onValueChange = { value ->
                        updateTheme { current -> current.copy(topBarBlurRadius = value.toInt()) }
                    },
                )
            }
            SliderSettingItem(
                title = stringResource(R.string.theme_manage_bottom_bar_blur_radius),
                description = stringResource(R.string.theme_config_blur_radius_performance_summary),
                value = theme.bottomBarBlurRadius.toFloat(),
                defaultValue = 8f,
                valueRange = 0f..10f,
                onValueChange = { value ->
                    updateTheme { current -> current.copy(bottomBarBlurRadius = value.toInt()) }
                },
            )
            if (!miuixGlassStyle) {
                SliderSettingItem(
                    title = stringResource(R.string.theme_manage_top_bar_blur_opacity),
                    value = theme.topBarBlurAlpha.toFloat(),
                    defaultValue = 73f,
                    valueRange = 0f..100f,
                    onValueChange = { value ->
                        updateTheme { current -> current.copy(topBarBlurAlpha = value.toInt()) }
                    },
                )
            }
            SliderSettingItem(
                title = stringResource(R.string.theme_manage_bottom_bar_blur_opacity),
                value = theme.bottomBarBlurAlpha.toFloat(),
                defaultValue = 40f,
                valueRange = 0f..100f,
                onValueChange = { value ->
                    updateTheme { current -> current.copy(bottomBarBlurAlpha = value.toInt()) }
                },
            )
        } else if (!isMiuixEngine && (!blurEnabled || !blurSupported)) {
            SliderSettingItem(
                title = stringResource(R.string.top_bar_opacity),
                description = stringResource(
                    R.string.top_bar_opacity_summary,
                    theme.topBarOpacity
                ),
                value = theme.topBarOpacity.toFloat(),
                defaultValue = 100f,
                valueRange = 0f..100f,
                onValueChange = { value ->
                    updateTheme { current -> current.copy(topBarOpacity = value.toInt()) }
                },
            )
            if (!isCoui) {
                SliderSettingItem(
                    title = stringResource(R.string.bottom_bar_opacity),
                    description = stringResource(
                        R.string.bottom_bar_opacity_summary,
                        theme.bottomBarOpacity
                    ),
                    value = theme.bottomBarOpacity.toFloat(),
                    defaultValue = 100f,
                    valueRange = 0f..100f,
                    onValueChange = { value ->
                        updateTheme { current -> current.copy(bottomBarOpacity = value.toInt()) }
                    },
                )
            }
        }
    }
}
