package io.legado.app.ui.widget.components.book

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon

/** 评分星颜色，与参考图一致的金黄色。 */
val RatingStarColor = androidx.compose.ui.graphics.Color(0xFFFFB300)

/**
 * 5 星评分展示，支持半星。
 * [onRate] 非空时点击左半颗为半星、右半颗为整星。
 */
@Composable
fun RatingStars(
    rating: Float,
    modifier: Modifier = Modifier,
    starSize: Dp = 18.dp,
    onRate: ((Float) -> Unit)? = null,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (index in 0 until 5) {
            val threshold = index + 1
            val style = when {
                rating >= threshold -> MochiIconStyle.Filled
                rating >= threshold - 0.5f -> MochiIconStyle.Filled
                else -> MochiIconStyle.Outline
            }
            val name = if (rating >= threshold) "star" else if (rating >= threshold - 0.5f) "star-half" else "star"
            MochiIonicon(
                name = name,
                contentDescription = null,
                style = style,
                tint = if (rating >= threshold - 0.5f) RatingStarColor
                else io.legado.app.ui.theme.LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                size = starSize,
                modifier = Modifier.then(
                    if (onRate != null) {
                        Modifier.pointerInput(index) {
                            detectTapGestures { offset ->
                                val half = offset.x < size.width / 2f
                                onRate(index + if (half) 0.5f else 1f)
                            }
                        }
                    } else Modifier
                ),
            )
        }
    }
}
