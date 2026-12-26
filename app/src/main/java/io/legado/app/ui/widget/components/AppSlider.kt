package io.legado.app.ui.widget.components

import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.legado.app.ui.widget.components.mochi.AppMochiSlider
import io.legado.app.ui.widget.components.coui.AppCouiSlider
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme.composeEngine
import top.yukonga.miuix.kmp.basic.Slider as MiuixSlider

/** 阅读界面滑块刻度开关；由阅读页按“显示滑块刻度”统一提供。 */
val LocalSliderShowTicks = staticCompositionLocalOf { true }

@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    accessibilityLabel: String? = null,
    accessibilityValue: String? = null,
    showTicks: Boolean = LocalSliderShowTicks.current,
) {
    val sliderModifier = modifier.sliderAccessibility(
        label = accessibilityLabel,
        value = accessibilityValue,
    )
    when (composeEngine) {
        ComposeEngine.Miuix -> {
            MiuixSlider(
                value = value,
                onValueChange = onValueChange,
                modifier = sliderModifier,
                enabled = enabled,
                valueRange = valueRange,
                steps = steps,
                onValueChangeFinished = onValueChangeFinished,
                showKeyPoints = showTicks && steps > 0,
            )
        }
        ComposeEngine.Mochi -> {
            AppMochiSlider(
                value, onValueChange, sliderModifier, enabled, valueRange, steps, onValueChangeFinished,
                showTicks = showTicks,
            )
        }
        ComposeEngine.Coui -> {
            AppCouiSlider(
                value, onValueChange, sliderModifier, enabled, valueRange, steps, onValueChangeFinished
            )
        }
        ComposeEngine.Material -> {
            Slider(
                value = value,
                onValueChange = onValueChange,
                modifier = sliderModifier,
                enabled = enabled,
                valueRange = valueRange,
                steps = steps,
                onValueChangeFinished = onValueChangeFinished,
                colors = if (showTicks) {
                    SliderDefaults.colors()
                } else {
                    SliderDefaults.colors(
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                    )
                },
            )
        }
    }
}

internal fun Modifier.sliderAccessibility(
    label: String?,
    value: String?,
): Modifier {
    if (label == null && value == null) return this
    return semantics {
        label?.let { contentDescription = it }
        value?.let { stateDescription = it }
    }
}
