package io.legado.app.ui.book.read.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import coil3.compose.AsyncImage
import io.legado.app.R
import io.legado.app.constant.PageAnim
import io.legado.app.data.repository.ReadPreferences
import io.legado.app.domain.model.settings.ReadStyleItem
import io.legado.app.help.config.ReadStyleResolver
import io.legado.app.model.ReadBook
import io.legado.app.ui.book.read.ConfigUpdate
import io.legado.app.ui.book.read.ReadBookIntent
import io.legado.app.ui.book.read.ReadBookMenuRoute
import io.legado.app.ui.book.read.ReadBookSheet
import io.legado.app.ui.book.read.ReadBookStyleConfig
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.ProvideAppDensity
import io.legado.app.ui.theme.fadingEdge
import io.legado.app.ui.widget.components.button.series.SmallTonalButton
import io.legado.app.ui.widget.components.card.CompactCardCornerRadius
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.card.resolveBaseCardShape
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.settingItem.TinySettingItem
import io.legado.app.ui.widget.components.settingItem.TinySliderSettingItem
import io.legado.app.ui.widget.components.text.AppText
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon

// ========== Page 0: Global & Theme ==========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalThemePage(
    onToggleDayNight: () -> Unit,
    eyeProtectionEnabled: Boolean,
    onOpenBgTextConfig: (Int) -> Unit,
    onOpenTypographyConfig: () -> Unit,
    onOpenPaddingConfig: () -> Unit,
    onShareLayoutChange: (Boolean) -> Unit,
    onStyleSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onIntent: (ReadBookIntent) -> Unit,
    styleConfig: ReadBookStyleConfig = ReadBookStyleConfig(),
    preferences: ReadPreferences = ReadPreferences(),
) {
    // Derive values directly from styleConfig (reactive state)
    val textSize = styleConfig.textSize
    val styleSelect = styleConfig.styleSelect
    val shareLayout = styleConfig.shareLayout
    val isNightTheme = LegadoTheme.isDark
    val themeMode = LocalAppUiConfiguration.current.appShell.themeMode
    val themeModeIcon = when (themeMode) {
        "1" -> Icons.Default.LightMode
        "2" -> Icons.Default.DarkMode
        else -> Icons.Default.BrightnessAuto
    }
    val themeModeLabel = stringResource(
        when (themeMode) {
            "1" -> R.string.light_mode
            "2" -> R.string.dark_mode
            else -> R.string.system_mode
        }
    )

    val configList = styleConfig.styleItems

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TinySliderSettingItem(
                title = stringResource(R.string.text_size),
                value = textSize.toFloat(),
                valueRange = 5f..50f,
                steps = 44,
                modifier = Modifier.weight(1f),
                onValueChange = { value ->
                    onIntent(ReadBookIntent.UpdateConfig(ConfigUpdate.TextSize(value.toInt())))
                },
            )
            NormalCard(
                onClick = onOpenTypographyConfig,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .height(ReadMenuContainerHeight)
                    .aspectRatio(1f),
                containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
                cornerRadius = ReadMenuContainerCornerRadius
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    AppIcon(
                        imageVector = Icons.Default.TextFields,
                        contentDescription = stringResource(R.string.compose_type),
                        tint = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Style section label + Day/Night
        NormalCard(
            containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
            cornerRadius = ReadMenuContainerCornerRadius
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = ReadMenuContainerPadding,
                        end = ReadMenuContainerPadding,
                        top = ReadMenuContainerVerticalPadding,
                    ),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = stringResource(R.string.text_bg_style),
                        style = LegadoTheme.typography.titleSmallEmphasized
                    )
                    AppText(
                        text = stringResource(R.string.long_click_to_custom),
                        style = LegadoTheme.typography.labelSmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // 两个按钮都做成「左图标 + 右名称」的胶囊，间距 8dp 防止误触。
                val capsulePadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                SmallTonalButton(
                    onClick = { onIntent(ReadBookIntent.ToggleEyeProtection) },
                    onLongClick = {
                        onIntent(ReadBookIntent.ShowSheet(ReadBookSheet.EyeProtection))
                    },
                    selected = eyeProtectionEnabled,
                    icon = Icons.Default.Visibility,
                    text = stringResource(R.string.eye_protection_short),
                    contentColor = LegadoTheme.colorScheme.onSurfaceVariant,
                    containerColor = LegadoTheme.colorScheme.surfaceContainerHigh,
                    contentPadding = capsulePadding,
                    contentDescription = stringResource(R.string.eye_protection_short),
                )
                SmallTonalButton(
                    onClick = onToggleDayNight,
                    icon = themeModeIcon,
                    text = themeModeLabel,
                    contentColor = LegadoTheme.colorScheme.onSurfaceVariant,
                    containerColor = LegadoTheme.colorScheme.surfaceContainerHigh,
                    selectedContainerColor = LegadoTheme.colorScheme.surfaceContainerHigh,
                    selectedContentColor = LegadoTheme.colorScheme.onSurfaceVariant,
                    contentPadding = capsulePadding,
                    contentDescription = themeModeLabel,
                )
            }

            Spacer(Modifier.height(8.dp))

            // Style cards: [shareLayout] [cards...]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = ReadMenuContainerPadding,
                        end = ReadMenuContainerPadding,
                        bottom = ReadMenuContainerVerticalPadding,
                    ),
            ) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        TooltipAnchorPosition.Above
                    ),
                    tooltip = {
                        ProvideAppDensity {
                            PlainTooltip(
                                containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
                                contentColor = LegadoTheme.colorScheme.onSurface,
                            ) {
                                AppText(
                                    text = stringResource(R.string.share_layout),
                                    style = LegadoTheme.typography.bodyMedium,
                                )
                            }
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    NormalCard(
                        onClick = {
                            val newShareLayout = !shareLayout
                            onIntent(ReadBookIntent.UpdateConfig(ConfigUpdate.ShareLayout(newShareLayout)))
                            onShareLayoutChange(newShareLayout)
                        },
                        modifier = Modifier
                            .width(40.dp)
                            .height(56.dp),
                        cornerRadius = ReadMenuContainerCornerRadius,
                        containerColor = if (shareLayout) {
                            LegadoTheme.colorScheme.secondaryContainer
                        } else {
                            LegadoTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            LegadoTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                        ),
                        contentColor = if (shareLayout) LegadoTheme.colorScheme.onSecondaryContainer else null
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIcon(
                                Icons.Default.GridView,
                                contentDescription = stringResource(R.string.share_layout),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                val styleListState = rememberLazyListState()

                // Auto-scroll to selected item (position as 2nd visible card)
                LaunchedEffect(styleSelect) {
                    styleListState.animateScrollToItem(maxOf(0, styleSelect - 1))
                }

                // Auto-scroll to newly added style config (skip initial composition)
                var previousSize by remember { mutableStateOf(configList.size) }
                LaunchedEffect(configList.size) {
                    if (configList.size > previousSize) {
                        styleListState.animateScrollToItem(configList.size)
                    }
                    previousSize = configList.size
                }

                LazyRow(
                    state = styleListState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                        .fadingEdge(styleListState),
                ) {
                    itemsIndexed(configList) { index, config ->
                        StyleCard(
                            config = config,
                            isSelected = styleSelect == index,
                            isNightTheme = isNightTheme,
                            // 与展开弹窗同一律：完整显示背景图（不裁切）
                            imageContentScale = ContentScale.FillBounds,
                            onClick = {
                                onIntent(ReadBookIntent.UpdateConfig(ConfigUpdate.StyleSelect(index)))
                                onStyleSelect(index)
                            },
                            onLongClick = {
                                onIntent(ReadBookIntent.UpdateConfig(ConfigUpdate.StyleSelect(index)))
                                onStyleSelect(index)
                                onOpenBgTextConfig(index)
                            },
                        )
                    }
                    item {
                        NormalCard(
                            onClick = {
                                onIntent(ReadBookIntent.AddReadStyleConfig)
                            },
                            modifier = Modifier
                                .width(40.dp)
                                .height(56.dp),
                            containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
                            cornerRadius = ReadMenuContainerCornerRadius,
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                AppIcon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
                // 打开阅读主题列表弹窗（固定在最右，不随卡片滑动）
                NormalCard(
                    onClick = {
                        onIntent(ReadBookIntent.OpenReadMenuRoute(ReadBookMenuRoute.ThemeList))
                    },
                    modifier = Modifier
                        .width(40.dp)
                        .height(56.dp)
                        .padding(start = 4.dp),
                    cornerRadius = ReadMenuContainerCornerRadius,
                    containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
                    // 与左边"共用布局"按钮同款：同底色 + 同一条柔和描边（不然没开全局线框时这个 `>` 会光秃秃的）
                    border = BorderStroke(
                        1.dp,
                        LegadoTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    ),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon(
                            Icons.Default.ChevronRight,
                            contentDescription = stringResource(R.string.text_bg_style),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 翻页动画与速度合并为一个入口，点进二级菜单用分段选择器调整。
            NormalCard(
                onClick = {
                    onIntent(ReadBookIntent.OpenReadMenuRoute(ReadBookMenuRoute.PageTurn))
                },
                modifier = Modifier
                    .weight(1f)
                    .height(ReadMenuContainerHeight),
                containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
                cornerRadius = ReadMenuContainerCornerRadius,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = ReadMenuContainerPadding,
                            vertical = ReadMenuContainerVerticalPadding,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(
                        text = pageTurnSummaryText(styleConfig),
                        style = LegadoTheme.typography.titleSmallEmphasized,
                        color = LegadoTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                        MochiIonicon(
                            name = "copy",
                            contentDescription = null,
                            tint = LegadoTheme.colorScheme.onSurfaceVariant,
                            size = 22.dp,
                            style = MochiIconStyle.Outline,
                            optical = false,
                        )
                    } else {
                        AppIcon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = LegadoTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            NormalCard(
                onClick = onOpenPaddingConfig,
                modifier = Modifier
                    .height(ReadMenuContainerHeight)
                    .aspectRatio(1f),
                containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
                cornerRadius = ReadMenuContainerCornerRadius,
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                        MochiIonicon(
                            name = "expand",
                            contentDescription = stringResource(R.string.padding),
                            tint = LegadoTheme.colorScheme.onSurfaceVariant,
                            size = 22.dp,
                            style = MochiIconStyle.Outline,
                            optical = false,
                        )
                    } else {
                        AppIcon(
                            imageVector = Icons.Default.SpaceBar,
                            contentDescription = stringResource(R.string.padding),
                            tint = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ========== Shared Components ==========

@Composable
fun StyleCard(
    config: ReadStyleItem,
    isSelected: Boolean,
    isNightTheme: Boolean,
    // 默认尺寸 = 原横排卡 44×56；弹窗网格传自己的 modifier 铺满格子
    modifier: Modifier = Modifier
        .width(44.dp)
        .height(56.dp),
    imageContentScale: ContentScale = ContentScale.Crop,
    onClick: () -> Unit,
    // 传 null 才不装内层长按监听（管理模式的长按要留给外层拖动）
    onLongClick: (() -> Unit)? = null,
) {
    val mode = ReadStyleResolver.currentMode(isNightTheme)
    val bgType = when (mode) {
        ReadStyleResolver.ReadStyleMode.Day -> config.bgType
        ReadStyleResolver.ReadStyleMode.Night -> config.bgTypeNight
        ReadStyleResolver.ReadStyleMode.EInk -> config.bgTypeEInk
    }
    val bgValue = when (mode) {
        ReadStyleResolver.ReadStyleMode.Day -> config.bgValue
        ReadStyleResolver.ReadStyleMode.Night -> config.bgValueNight
        ReadStyleResolver.ReadStyleMode.EInk -> config.bgValueEInk
    }
    val bgColor = if (bgType == 0) {
        try {
            Color(bgValue.toColorInt())
        } catch (_: Exception) {
            LegadoTheme.colorScheme.surface
        }
    } else {
        LegadoTheme.colorScheme.surface
    }
    val textColor = Color(
        when (mode) {
            ReadStyleResolver.ReadStyleMode.Day -> config.textColor
            ReadStyleResolver.ReadStyleMode.Night -> config.textColorNight
            ReadStyleResolver.ReadStyleMode.EInk -> config.textColorEInk
        }
    )
    val name = config.name.ifBlank { stringResource(R.string.text_bg_style) }
    val bgPath = ReadStyleResolver.backgroundPath(bgType, bgValue)

    NormalCard(
        modifier = modifier,
        cornerRadius = ReadMenuContainerCornerRadius,
        containerColor = bgColor,
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bgPath != null) {
                AsyncImage(
                    model = bgPath,
                    contentDescription = null,
                    contentScale = imageContentScale,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            AppText(
                text = name,
                style = LegadoTheme.typography.labelSmall,
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp),
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(12.dp)
                        // 柔和容器色横条 + 反色勾（与阅读菜单"全局"Tab 选中态同色）；
                        // 对比由 secondaryContainer/onSecondaryContainer 这对配色保证（日=淡底深勾 / 夜=深底淡勾），
                        // 且不依赖卡片边框 ⇒ 全局"覆盖卡片边框"开着也照样一眼认出"正在使用"
                        .background(
                            color = LegadoTheme.colorScheme.secondaryContainer
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = LegadoTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}
