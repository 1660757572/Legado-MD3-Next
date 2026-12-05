package io.legado.app.ui.widget.components.checkBox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.ProvideAppContentColor
import io.legado.app.ui.widget.components.card.resolveBaseCardShape
import io.legado.app.ui.widget.components.text.AppText

@Composable
fun CheckboxItem(
    title: String,
    color: Color = LegadoTheme.colorScheme.onSheetContent,
    checked: Boolean,
    enabled: Boolean = true,
    description: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val alpha = if (enabled) 1f else 0.5f
    val checkedContainer = checked && enabled
    // 选中态是「强调容器」，底色必须原样呈现（现代黑白浅色=纯黑、深色=纯白）。
    // 走 GlassCard 时容器透明度 / 卡片背景图 / Mochi 浅色默认白底都可能把它盖成白色，
    // 浅色下就成了白底白字。这里直接画底色，并显式提供反色前景。
    val container = if (checkedContainer) {
        LegadoTheme.colorScheme.secondaryContainer
    } else {
        color
    }
    val content = if (checkedContainer) {
        LegadoTheme.colorScheme.onSecondaryContainer
    } else {
        LegadoTheme.colorScheme.onSurface
    }
    val shape = resolveBaseCardShape(12.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(container)
    ) {
        ProvideAppContentColor(content) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Checkbox,
                        onValueChange = onCheckedChange
                    )
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppCheckbox(
                    checked = checked,
                    onCheckedChange = null,
                    enabled = enabled,
                    includeStateSemantics = false,
                    modifier = Modifier
                        .alpha(alpha)
                        .clearAndSetSemantics { }
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    AppText(
                        text = title,
                        style = LegadoTheme.typography.bodyMediumEmphasized,
                        maxLines = 1,
                        modifier = Modifier.alpha(alpha)
                    )
                    if (description != null) {
                        AppText(
                            text = description,
                            style = LegadoTheme.typography.labelSmallEmphasized,
                            maxLines = 1,
                            modifier = Modifier
                                .alpha(alpha)
                        )
                    }
                }
            }
        }
    }
}
