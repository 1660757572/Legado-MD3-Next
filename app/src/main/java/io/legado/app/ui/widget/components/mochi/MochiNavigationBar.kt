package io.legado.app.ui.widget.components.mochi

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import ui.feice.mochi.basic.MochiTabBar
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiTabBarScrollBehavior
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.theme.MochiTheme

@Composable
internal fun AppMochiNavigationBar(
    items: ImmutableList<MochiTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    alwaysShowLabel: Boolean = true,
    /** 「选中时显示」的排版：vertical = 图标下方，horizontal = 图标右侧。 */
    selectedLabelLayout: String = "vertical",
    floating: Boolean = false,
    glass: Boolean = true,
    /** MochiTabBar 自带的 bottomAccessory：固定贴在标签栏上方，和标签栏共用同一块玻璃。 */
    accessory: (@Composable (inline: Boolean) -> Unit)? = null,
    /** 内容向下滚动时收起成只显示当前图标的小胶囊；为 null 时不收起。 */
    scrollBehavior: MochiTabBarScrollBehavior? = null,
    /** 胶囊高度（Mochi 默认 64dp）。仅图标模式沿用同一个值。 */
    height: androidx.compose.ui.unit.Dp = 64.dp,
) {
    MochiTabBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        onReselect = onSelect,
        modifier = modifier
            .windowInsetsPadding(
                if (floating) WindowInsets(0) else MochiTabBarDefaults.windowInsets
            )
            .onKeyEvent { event ->
                val target = when (event.key) {
                    Key.DirectionLeft -> (selectedIndex - 1).coerceAtLeast(0)
                    Key.DirectionRight -> (selectedIndex + 1).coerceAtMost(items.lastIndex)
                    Key.Enter, Key.NumPadEnter, Key.Spacebar, Key.DirectionCenter -> selectedIndex
                    else -> return@onKeyEvent false
                }
                if (event.type == KeyEventType.KeyUp && target in items.indices) onSelect(target)
                true
            }
            .focusable(),
        // 只有图标时走库里的 iconOnlyBehavior：项宽收窄、选中块接近圆形，
        // 不再走「behavior(showLabels=false)」那种「高度不变、只藏字」的假仅图标。
        behavior = when {
            !showLabel -> MochiTabBarDefaults.iconOnlyBehavior(
                height = height,
                itemWidth = if (floating) 56.dp else 60.dp,
            )
            // 「选中时显示」横排：沿用 iconOnly 的圆形选中块，只让选中项在图标右侧长出标签。
            !alwaysShowLabel && selectedLabelLayout == "horizontal" ->
                MochiTabBarDefaults.iconOnlyBehavior(
                    height = height,
                    itemWidth = if (floating) 56.dp else 60.dp,
                    selectedLabelOnly = true,
                )
            else -> MochiTabBarDefaults.behavior(
                height = height,
                itemWidth = if (floating) 76.dp else 92.dp,
                showLabels = true,
                selectedLabelOnly = !alwaysShowLabel,
            )
        },
        windowInsets = WindowInsets(0),
        material = if (glass) MochiTheme.materials.bar else null,
        accessory = accessory,
        scrollBehavior = scrollBehavior,
    )
}
