package io.legado.app.ui.widget.components.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.text.AppText
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon

@Composable
fun ReaderMenuActionSquare(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    mochiIconName: String? = null,
    selected: Boolean = false,
    hasMore: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    /** 宽高比（宽/高）；大于 1 时格子更扁，阅读更多菜单用它压低按钮高度。 */
    cellAspectRatio: Float = 1f,
) {
    // 「已启用」用 secondaryContainer 铺底时必须显式换成 onSecondaryContainer 前景：
    // 现代黑白主题里 secondaryContainer 与 onSurface 同为白色，靠默认 tint 会白底白图标。
    val contentColor = if (selected) {
        LegadoTheme.colorScheme.onSecondaryContainer
    } else {
        LegadoTheme.colorScheme.onSurface
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(cellAspectRatio)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) LegadoTheme.colorScheme.secondaryContainer
                else LegadoTheme.colorScheme.surfaceContainerLow
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (mochiIconName != null && LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                MochiIonicon(
                    name = mochiIconName,
                    contentDescription = null,
                    size = 20.dp,
                    style = MochiIconStyle.Filled,
                    optical = false,
                    tint = contentColor,
                )
            } else {
                AppIcon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = contentColor,
                )
            }
            Spacer(Modifier.height(if (hasMore) 6.dp else 8.dp))
            AppText(
                text = text,
                style = LegadoTheme.typography.labelSmall,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        if (hasMore && onMoreClick != null) {
            HorizontalDivider(
                color = if (selected) {
                    contentColor.copy(alpha = 0.12f)
                } else {
                    LegadoTheme.colorScheme.surfaceContainer
                }
            )
            Box(
                modifier = Modifier.fillMaxWidth().height(24.dp).clickable(enabled = enabled, role = Role.Button, onClick = onMoreClick),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = stringResource(R.string.more_actions),
                    modifier = Modifier.size(14.dp),
                    tint = contentColor,
                )
            }
        }
    }
}
