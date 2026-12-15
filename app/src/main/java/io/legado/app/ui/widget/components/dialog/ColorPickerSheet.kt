package io.legado.app.ui.widget.components.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import io.legado.app.R
import ui.feice.mochi.basic.MochiSheetDetent
import ui.feice.mochi.basic.rememberMochiSheetState
import ui.feice.mochi.picker.MochiColorPickerSheet

/**
 * 全应用统一的颜色选择器：直接用 Mochi 的选色面板（网格 / 色谱 / 滑块 + 不透明度 + 最近使用）。
 *
 * 面板有半屏 / 全屏两档：默认半屏，内容显示不全时可以上拉到全屏（面板内也能滚动）。
 * 颜色是边选边预览的，关闭面板时才把最终颜色回传给 [onColorSelected]。
 */
@Composable
fun ColorPickerSheet(
    show: Boolean,
    initialColor: Int,
    onDismissRequest: () -> Unit,
    onColorSelected: (Int) -> Unit,
) {
    val sheetState = rememberMochiSheetState(
        listOf(MochiSheetDetent.Medium, MochiSheetDetent.Large),
        initial = MochiSheetDetent.Medium,
    )
    var currentColor by remember { mutableStateOf(Color(initialColor)) }

    LaunchedEffect(show, initialColor) {
        if (show) {
            currentColor = Color(initialColor)
            sheetState.show()
        } else if (sheetState.isVisible) {
            // 外部把 show 收回去（离开页面等）时同步收起面板。
            sheetState.hide()
        }
    }

    MochiColorPickerSheet(
        state = sheetState,
        color = currentColor,
        onColorChange = { currentColor = it },
        title = stringResource(R.string.select_color),
        onDismiss = {
            // Mochi 面板没有单独的「保存」：收起时统一提交当前颜色。
            onColorSelected(currentColor.toArgb())
            onDismissRequest()
        },
    )
}
