package io.legado.app.ui.main.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * 首页卡片滚出可视区后跳过绘制。
 *
 * 首页组件区是普通 Column（不是 Lazy 列表），滚动时所有卡片每帧都会重画一次；
 * 已经滚出屏幕的卡片虽然被裁掉看不见，GPU 仍要为它们跑玻璃收尾着色器、圆角阴影和
 * 柔光渐变。这里按窗口坐标判断，完全离开可视区（上下各留一屏余量，避免边缘闪白）
 * 就不画内容，滚回来再画——观感完全不变，滑动时省掉的是看不见的那部分像素。
 */
fun Modifier.drawOnlyWhenNearViewport(marginScreens: Float = 1f): Modifier = composed {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val windowHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val marginPx = windowHeightPx * marginScreens
    var bounds by remember { mutableStateOf(Rect.Zero) }
    this
        .onGloballyPositioned { coordinates -> bounds = coordinates.boundsInWindow() }
        .drawWithContent {
            val visible = bounds.bottom >= -marginPx && bounds.top <= windowHeightPx + marginPx
            if (visible) drawContent()
        }
}
