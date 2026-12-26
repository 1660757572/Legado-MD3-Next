package io.legado.app.ui.ai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout

/** Shared shell for AI task results that need loading, error, and user confirmation content. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiTaskResultSheet(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    startAction: @Composable (() -> Unit)? = null,
    endAction: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = title,
        startAction = startAction,
        endAction = endAction,
        // Mochi 下交给 MochiSheetContent 统一按内容高度停靠并滚动，避免内层固定限高
        // 之后面板被拉满、下方留下大片空白块遮住列表。
        mochiLayout = if (isMochi) MochiSheetLayout.FitContent else MochiSheetLayout.HalfScreen,
        // MochiSheet 自己会给导航栏留底部安全区，这里再叠一层会多出一截空白挡住列表尾部。
        contentWindowInsets = {
            if (isMochi) WindowInsets(0) else BottomSheetDefaults.modalWindowInsets
        },
        content = {
            if (isMochi) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    content = content,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                    content = content,
                )
            }
        },
    )
}
