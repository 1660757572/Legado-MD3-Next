package io.legado.app.ui.widget.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.LegadoTheme

/**
 * 全应用统一的底部提示：保留 Material [SnackbarHostState] 的排队与 action 语义，
 * 但外观换成 Mochi 的深色胶囊（和 MochiToast 同一套配色与圆角语言）。
 *
 * 纯文字提示也可以继续走 [io.legado.app.utils.toastOnUi] 的顶部 MochiToast；
 * 需要 action（重试、撤销等）的场景由本组件承载。
 */
@Composable
fun MochiSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        MochiSnackbar(data)
    }
}

@Composable
private fun MochiSnackbar(data: SnackbarData) {
    val visuals = data.visuals
    val colors = LegadoTheme.colorScheme
    val typography = LegadoTheme.typography
    val container = colors.inverseSurface
    val content = colors.inverseOnSurface
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(container)
                .border(0.5.dp, Color.White.copy(alpha = 0.14f), shape)
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = visuals.message,
                modifier = Modifier.weight(1f),
                style = typography.bodyMedium,
                color = content,
            )
            visuals.actionLabel?.let { label ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.primary)
                        .clickable { data.performAction() }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = typography.bodyMediumEmphasized,
                        color = colors.onPrimary,
                    )
                }
            }
        }
    }
}
