package io.legado.app.ui.widget.components.settingItem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.SplicedColumnDivider
import io.legado.app.ui.widget.components.icon.AppIcon
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference

@Composable
fun ClickableSettingItem(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    option: String? = null,
    imageVector: ImageVector? = null,
    onLongClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val composeEngine = LegadoTheme.composeEngine
    SplicedColumnDivider()

    when (composeEngine) {
        ComposeEngine.Miuix -> {
            ArrowPreference(
                title = title,
                summary = description,
                insideMargin = BasicComponentDefaults.InsideMargin,
                onClick = onClick,
                enabled = enabled,
            )
        }
        ComposeEngine.Material, ComposeEngine.Mochi, ComposeEngine.Coui -> {
            SettingItem(
                modifier = modifier,
                title = title,
                description = description,
                option = option,
                imageVector = imageVector,
                trailingContent = trailingContent ?: {
                    AppIcon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = LegadoTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = onClick,
                onLongClick = onLongClick,
                enabled = enabled,
            )
        }
    }
}
