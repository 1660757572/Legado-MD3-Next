package io.legado.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * 现代黑白 / 纯黑种子。
 *
 * Material 的配色算法在种子无色相时会把色相当成 0（红）并沿用 TonalSpot 的固定彩度，
 * 于是「选纯黑」算出来是一整片粉紫（FAB、Tonal 按钮、标签容器都会偏色），
 * 之前尝试过整体换成 Neutral 方案，结果是灰扑扑一片而不是纯黑纯白。
 *
 * 这里改成只重写「强调色 + 中性层次」两类角色：
 * - 强调色收成纯黑（浅色）/ 纯白（深色），并强制反色作为前景，保证按钮、选中态的字读得清；
 * - 中性层次全部走灰阶，页面底色、卡片、边框仍保留 Material 的层次关系，不会糊成一片。
 * 错误色保持原配色方案里的红色语义，不参与黑白化。
 */
internal fun ColorScheme.toMonochrome(darkTheme: Boolean): ColorScheme {
    return if (darkTheme) copy(
        primary = Color.White,
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF232323),
        onPrimaryContainer = Color.White,
        inversePrimary = Color.Black,
        secondary = Color.White,
        onSecondary = Color.Black,
        secondaryContainer = Color.White,
        onSecondaryContainer = Color.Black,
        tertiary = Color.White,
        onTertiary = Color.Black,
        tertiaryContainer = Color(0xFF333333),
        onTertiaryContainer = Color.White,
        background = Color(0xFF0D0D0D),
        onBackground = Color(0xFFF2F2F2),
        surface = Color(0xFF101010),
        onSurface = Color(0xFFF2F2F2),
        surfaceVariant = Color(0xFF2A2A2A),
        onSurfaceVariant = Color(0xFFBFBFBF),
        surfaceTint = Color.White,
        surfaceDim = Color(0xFF050505),
        surfaceBright = Color(0xFF333333),
        surfaceContainerLowest = Color(0xFF050505),
        // 深色下也要分层：背景 0D、卡片 1A、分组 20、浮起 27/2F，
        // 原来 08/15/1C/24/2D 在 OLED 上太接近，列表行和背景直接糊在一起。
        surfaceContainerLow = Color(0xFF1A1A1A),
        surfaceContainer = Color(0xFF202020),
        surfaceContainerHigh = Color(0xFF272727),
        surfaceContainerHighest = Color(0xFF2F2F2F),
        inverseSurface = Color(0xFFF2F2F2),
        inverseOnSurface = Color(0xFF1A1A1A),
        outline = Color(0xFF8C8C8C),
        outlineVariant = Color(0xFF3C3C3C),
        scrim = Color.Black,
    ) else copy(
        primary = Color.Black,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE8E8E8),
        onPrimaryContainer = Color.Black,
        inversePrimary = Color.White,
        secondary = Color.Black,
        onSecondary = Color.White,
        secondaryContainer = Color.Black,
        onSecondaryContainer = Color.White,
        tertiary = Color.Black,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDCDCDC),
        onTertiaryContainer = Color.Black,
        // 页面底色压成浅灰、卡片用纯白：之前 background F9 / surface FBFB / low FAFA
        // 三层几乎同色，书源、替换规则这些列表页的容器完全看不出层次。
        background = Color(0xFFF2F2F3),
        onBackground = Color(0xFF111111),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111111),
        surfaceVariant = Color(0xFFE6E6E6),
        onSurfaceVariant = Color(0xFF474747),
        surfaceTint = Color.Black,
        surfaceDim = Color(0xFFE4E4E6),
        surfaceBright = Color.White,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFF7F7F8),
        surfaceContainerHigh = Color(0xFFEFEFF1),
        surfaceContainerHighest = Color(0xFFE8E8EA),
        inverseSurface = Color(0xFF1F1F1F),
        inverseOnSurface = Color(0xFFF5F5F5),
        outline = Color(0xFF737373),
        outlineVariant = Color(0xFFC8C8C8),
        scrim = Color.Black,
    )
}

/** 种子没有彩度（纯黑、纯白、各种灰）时按黑白处理。 */
internal fun Color.isAchromaticSeed(): Boolean {
    val maxChannel = maxOf(red, green, blue)
    val minChannel = minOf(red, green, blue)
    // ≈ 13/255 以内视为灰阶，接近纯黑的极深色也会落进来。
    return maxChannel - minChannel <= 0.05f
}
