package io.legado.app.ui.widget.components.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.roundToIntRect
import io.legado.app.ui.theme.rememberMochiOverlayBackdrop
import io.legado.app.ui.widget.components.icon.AppIcon
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.MochiDropdownDefaults
import ui.feice.mochi.basic.MochiDropdownMenu
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.theme.MochiTheme

/**
 * Mochi 列表里的下拉选择行：直接渲染 [MochiListRow]，并把锚点菜单挂在同一行上，
 * 使该行保持 MochiListCard 的直接子项，分隔线、首末留白与其它行完全一致。
 */
@Composable
fun MochiListChoiceRow(
    title: String,
    options: ImmutableList<AppChoiceOption>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    displayValue: String? = options.firstOrNull { it.id == selectedId }?.label,
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(IntRect.Zero) }
    val overlayBackdrop = rememberMochiOverlayBackdrop(expanded && enabled)
    val items = remember(options) {
        options.map { option ->
            val iconSlot: (@Composable (androidx.compose.ui.graphics.Color) -> Unit)? =
                option.icon?.let { vector ->
                    { tint -> AppIcon(imageVector = vector, contentDescription = null, tint = tint) }
                }
            MochiItem(
                label = option.label,
                id = option.id,
                enabled = option.enabled,
                icon = iconSlot,
                dividerBefore = option.dividerBefore,
            )
        }.toImmutableList()
    }
    MochiListRow(
        title = title,
        subtitle = subtitle,
        value = displayValue,
        enabled = enabled,
        chevron = true,
        onClick = { if (enabled) expanded = true },
        modifier = modifier.onGloballyPositioned {
            anchorBounds = it.boundsInWindow().roundToIntRect()
        },
    )
    CompositionLocalProvider(LocalMochiBackdrop provides overlayBackdrop) {
        MochiDropdownMenu(
            anchorBounds = anchorBounds,
            expanded = expanded && enabled,
            onExpandedChange = { expanded = it },
            items = items,
            onItemClick = { index -> onSelect(options[index].id) },
            selectedIndex = options.indexOfFirst { it.id == selectedId },
            motion = MochiTheme.motionScheme.menu,
            menuWidth = MochiDropdownDefaults.MenuWidth,
        )
    }
}
