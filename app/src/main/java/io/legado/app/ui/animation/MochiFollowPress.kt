package io.legado.app.ui.animation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Mochi 的按压形变：缩小 + 朝手指方向位移。
 *
 * 两条按下信号并联：
 * - [interactionSource]：按钮自己的 `clickable` / `combinedClickable` 会发 Press 交互，
 *   宿主要求「按胶囊 = 整条胶囊一起缩」时，把同一份 source 传给所有成员按钮即可。
 * - `pointerInput`：只在 Initial 阶段观察、从不消费，用来拿到手指坐标做跟手位移；
 *   按钮自己的点击、长按、拖拽都不会被它影响。
 *
 * 形变只作用在当前这个节点上：谁被按到谁动，父容器和其它兄弟按钮都不跟着动。
 */
@Composable
fun Modifier.mochiFollowPress(
    enabled: Boolean = true,
    scale: Float = 0.94f,
    follow: Dp = 5.dp,
    interactionSource: InteractionSource? = null,
): Modifier {
    if (!enabled) return this
    var pointerPressed by remember { mutableStateOf(false) }
    var pointer by remember { mutableStateOf(Offset.Unspecified) }
    val sourcePressed = if (interactionSource != null) {
        interactionSource.collectIsPressedAsState().value
    } else {
        false
    }
    val pressed = pointerPressed || sourcePressed
    val progress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        // 阻尼再加大：按下就停住，几乎没有回弹/抖动，只保留一次干脆的位移。
        animationSpec = spring(dampingRatio = 0.95f, stiffness = 800f),
        label = "mochi-follow-press",
    )
    return this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial,
                )
                pointerPressed = true
                pointer = down.position
                // 按住期间一直记录手指位置：位移形变跟着手指走，不是固定方向的偏移。
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull() ?: break
                    if (!change.pressed) break
                    pointer = change.position
                }
                pointerPressed = false
            }
        }
        .graphicsLayer {
            val scaleValue = 1f + (scale - 1f) * progress
            scaleX = scaleValue
            scaleY = scaleValue
            if (progress > 0f && pointer != Offset.Unspecified) {
                // 手指相对中心的偏移，换算成 [-1, 1] 再乘以最大跟手距离（dp）。
                val maxShift = follow.toPx() * progress
                val nx = (pointer.x / size.width * 2f - 1f).coerceIn(-1f, 1f)
                val ny = (pointer.y / size.height * 2f - 1f).coerceIn(-1f, 1f)
                translationX = nx * maxShift
                translationY = ny * maxShift
            } else {
                translationX = 0f
                translationY = 0f
            }
        }
}
