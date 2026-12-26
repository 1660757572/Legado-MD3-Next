package io.legado.app.ui.widget.components.reader

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import io.legado.app.ui.animation.InteractiveHighlight

fun readerMenuLiquidGlassAvailable(backdrop: Backdrop?): Boolean {
    return backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
}

@Composable
fun Modifier.readerMenuLiquidGlass(
    backdrop: Backdrop?,
    shape: Shape,
    surfaceBrush: Brush,
    blurRadius: Dp,
    lensRadius: Dp,
    useLens: Boolean,
    interactive: Boolean = false,
): Modifier {
    if (!readerMenuLiquidGlassAvailable(backdrop)) return this

    val animationScope = rememberCoroutineScope()
    // 玻璃按钮的形变很小，加一声短促的 TICK 让「按下」这件事立刻被感知到；
    // 走 LocalHapticFeedback 也就同时受全局震动开关约束。
    val haptics = LocalHapticFeedback.current
    val interactiveHighlight = if (interactive) {
        remember(animationScope, haptics) {
            InteractiveHighlight(animationScope, intensity = 2f) { pressed ->
                if (pressed) {
                    // SegmentTick 是最短的一档「嗒」，比 SegmentFrequentTick 更干脆，
                    // 像实体键被按到底的那一下。
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
            }
        }
    } else {
        null
    }

    // 按钮不再做任何尺寸形变：按压反馈只靠玻璃高光（InteractiveHighlight）+ 触感 TICK。
    // 形变无论内缩还是外扩都要么被节点边界裁成直边，要么让相邻按钮互相顶到，收益不值得。

    return drawBackdrop(
        backdrop = backdrop!!,
        shape = { shape },
        effects = {
            vibrancy()
            blur(blurRadius.coerceAtLeast(0.dp).toPx())
            if (useLens) {
                lens(lensRadius.toPx(), lensRadius.toPx())
            }
        },
        highlight = { Highlight.Default },
        shadow = null,
        onDrawSurface = { drawRect(surfaceBrush) },
    )
        .then(interactiveHighlight?.modifier ?: Modifier)
        .then(interactiveHighlight?.gestureModifier ?: Modifier)
}
