package io.legado.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.dynamicColorScheme
import io.legado.app.ui.theme.ThemeResolver.resolveColorSpecVersion

class CustomColorScheme(
    seed: Int,
    style: PaletteStyle,
    colorSpec: ThemeColorSpec = ThemeColorSpec.SPEC_2021,
    contrastLevel: Double = ThemeResolver.resolveContrastLevel(),
) : BaseColorScheme() {

    private val specVersion = resolveColorSpecVersion(colorSpec)
    private val seedColor = Color(seed)

    override val lightScheme: ColorScheme = dynamicColorScheme(
        seedColor = seedColor,
        isDark = false,
        isAmoled = false,
        style = style,
        contrastLevel = contrastLevel,
        specVersion = specVersion
    ).withVividPrimary()

    override val darkScheme: ColorScheme = dynamicColorScheme(
        seedColor = seedColor,
        isDark = true,
        isAmoled = false,
        style = style,
        contrastLevel = contrastLevel,
        specVersion = specVersion
    ).withVividPrimary()

    /**
     * Material 色彩方案会把种子色压到 tone 40/80 再作为 primary，
     * 鲜艳的橙、红、青实际会变成偏深的棕/灰，用户会觉得「选了颜色但没生效」。
     * 这里保留用户选中的种子色作为 primary，并按亮度自动选中黑/白前景，
     * 容器色与其余语义色仍由 Material 算法生成，保证页面层次不变。
     */
    private fun ColorScheme.withVividPrimary(): ColorScheme {
        val contentColor = if (seedColor.luminance() > 0.4f) Color.Black else Color.White
        return copy(
            primary = seedColor,
            onPrimary = contentColor,
            inversePrimary = seedColor,
        )
    }
}
