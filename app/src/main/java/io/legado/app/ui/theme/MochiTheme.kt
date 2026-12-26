package io.legado.app.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextMotion
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.effect.glow.MochiGlowIndication
import ui.feice.mochi.effect.glow.MochiGlowSpec
import ui.feice.mochi.effect.overscroll.MochiOverscrollSpec
import ui.feice.mochi.effect.overscroll.ProvideMochiOverscroll
import ui.feice.mochi.theme.MochiColorScheme
import ui.feice.mochi.theme.LocalMochiControlPalette
import ui.feice.mochi.theme.MochiControlPalette
import ui.feice.mochi.theme.MochiTextStyles
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.defaultTextStyles
import ui.feice.mochi.ios.iosMaterials

internal val LocalMochiScrollBlurProgress = compositionLocalOf<MutableState<() -> Float>?> { null }

/** 主题揭开状态：设置页切明暗时用它在整棵界面外拍照并揭开新配色。 */
val LocalMochiThemeRevealState = compositionLocalOf<ui.feice.mochi.effect.content.MochiThemeRevealState?> { null }

/** Uses the app's resolved palette and fonts; the app host retains ownership of system bars. */
@Composable
internal fun ProvideMochiTheme(
    colorScheme: ColorScheme,
    isDark: Boolean,
    /** 现代黑白：Mochi 开关轨道默认吃 primary，深色下会和白色拇指糊成一片，需要单独给灰。 */
    monochrome: Boolean = false,
    content: @Composable () -> Unit,
) {
    val typography = MaterialTheme.typography
    val settings = LocalAppUiConfiguration.current
    val registry = LocalMochiBackdropRegistry.current ?: remember { MochiBackdropRegistry() }
    // 外观设置里的「容器不透明度」以前只乘在自家 Material 卡片的底色上，Mochi 自己的容器
    // （卡片、对话框、下拉面板、输入框、标签栏）读的是 surfaceContainer*，完全不看这个值，
    // 所以自定义背景会被这些实色容器挡住。这里把不透明度折进 Mochi 的容器色角色，
    // 页面底色（background/surface）保持不透明，只让「容器」透出背景。
    val containerAlpha = (settings.theme.containerOpacity / 100f).coerceIn(0.05f, 1f)
    val colors = remember(colorScheme, isDark, containerAlpha) {
        colorScheme.toMochiColorScheme(isDark).let { base ->
            if (containerAlpha >= 1f) base else base.withContainerAlpha(containerAlpha)
        }
    }
    val controlPalette = remember(colorScheme, isDark, monochrome) {
        if (!monochrome) {
            null
        } else {
            MochiControlPalette(
                thumb = Color.White,
                // 浅色：纯黑轨道 + 白拇指；深色：纯白轨道会把白拇指吞掉，改用中性灰。
                switchTrack = if (isDark) Color(0xFF636366) else colorScheme.primary,
            )
        }
    }
    val textStyles = remember(typography) { typography.toMochiTextStyles() }
    // 默认 0.65 的阻力在分类栏/分页器上拉出的越界太远，松手后的回弹也很抢眼；
    // 调到 0.30 后手指只能带出很小一段位移，滚动到头的感觉更接近 Mochi 官方。
    val overscrollSpec = remember { MochiOverscrollSpec(rubberBand = 0.30f) }
    // 外观设置里的按压高光强度：在 Mochi 默认松手/深色基准亮度上线性缩放，
    // 最终 alpha 夹在 0..1，避免 0% 或超过 100% 时画笔参数越界。
    val pressGlowStrength = settings.theme.mochiPressGlowStrength.coerceIn(0, 300) / 100f
    val pressGlowSpec = remember(isDark, pressGlowStrength) {
        val baseAlpha = if (isDark) 0.22f else 0.45f
        MochiGlowSpec(Color.White.copy(alpha = (baseAlpha * pressGlowStrength).coerceIn(0f, 1f)))
    }
    val pressGlowIndication = remember(pressGlowSpec) { MochiGlowIndication(pressGlowSpec) }
    val toastState = rememberMochiToastState()
    DisposableEffect(toastState) {
        MochiToastBridge.attach(toastState)
        onDispose { MochiToastBridge.detach(toastState) }
    }
    MochiTheme(
        colors = colors,
        textStyles = textStyles,
        systemBarAppearance = false,
        materials = iosMaterials(
            isDark = isDark,
            // Mochi 的材质决定栏、菜单、面板、弹窗的玻璃：以前只跟「悬浮底栏液态玻璃」联动，
            // 于是用户开了顶栏液态玻璃，sheet 仍然是实色。这里把「Mochi 顶栏液态玻璃」也算进来。
            glass = Build.VERSION.SDK_INT >= 33 && (
                settings.appShell.useFloatingBottomBarLiquidGlass ||
                    settings.theme.mochiTopBarLiquidGlass
                ),
            blur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && settings.theme.mochiScrollEdgeBlurEnabled,
            themeAccent = true,
        ),
        content = {
            CompositionLocalProvider(
                LocalIndication provides pressGlowIndication,
                LocalMochiBackdropRegistry provides registry,
                LocalMochiControlPalette provides controlPalette,
            ) {
                ProvideMochiOverscroll(spec = overscrollSpec) {
                    // MochiTheme 只管自己的文字样式，不写 Material 的 LocalContentColor；
                    // 不在这里补一层，AppText 取默认色会落到 material3 的默认黑，深色下变成黑字。
                    ProvideAppContentColor(colorScheme.onBackground) {
                        content()
                        MochiToastHost(toastState)
                    }
                }
            }
        },
    )
}

/**
 * 把「容器不透明度」折进 Mochi 的容器色角色。
 *
 * 只动 surfaceVariant / surfaceContainer* 这一组（卡片、对话框、下拉面板、输入框、标签栏读的就是它们），
 * background / surface / surfaceBright / surfaceDim 保持不透明：那是页面底色，跟着变会让整页
 * 都透出壁纸，文字对比度也会一起崩。
 */
private fun MochiColorScheme.withContainerAlpha(alpha: Float): MochiColorScheme = copy(
    surfaceVariant = surfaceVariant.copy(alpha = alpha),
    surfaceContainerLowest = surfaceContainerLowest.copy(alpha = alpha),
    surfaceContainerLow = surfaceContainerLow.copy(alpha = alpha),
    surfaceContainer = surfaceContainer.copy(alpha = alpha),
    surfaceContainerHigh = surfaceContainerHigh.copy(alpha = alpha),
    surfaceContainerHighest = surfaceContainerHighest.copy(alpha = alpha),
)

/** 阅读页 override：弹窗/下拉菜单必须保持实色底，不受全局「容器不透明度」影响。 */
internal fun MochiColorScheme.withOpaqueContainers(): MochiColorScheme = withContainerAlpha(1f)

/**
 * 给非 Mochi 引擎兜底的 Mochi 风格 Toast 宿主。
 *
 * 用户要求「所有 toast 都走 Mochi 样式，即使当前不是 Mochi 主题」，而 MochiToastHost
 * 原本只挂在 [ProvideMochiTheme] 里，Material/Coui/Miuix 引擎下 toastOnUi 会退回系统 Toast。
 * 这里只铺一层 Mochi 主题局部 + Host，配色仍取当前 Material ColorScheme，保证明暗一致。
 */
@Composable
internal fun MochiToastLayer(colorScheme: ColorScheme, isDark: Boolean) {
    val toastState = rememberMochiToastState()
    val colors = remember(colorScheme, isDark) { colorScheme.toMochiColorScheme(isDark) }
    val typography = MaterialTheme.typography
    val textStyles = remember(typography) { typography.toMochiTextStyles() }
    val materials = remember(isDark) {
        iosMaterials(isDark = isDark, glass = false, blur = false, themeAccent = true)
    }
    DisposableEffect(toastState) {
        MochiToastBridge.attach(toastState)
        onDispose { MochiToastBridge.detach(toastState) }
    }
    MochiTheme(
        colors = colors,
        textStyles = textStyles,
        systemBarAppearance = false,
        materials = materials,
    ) {
        MochiToastHost(toastState)
    }
}

internal fun ColorScheme.toMochiColorScheme(isDark: Boolean): MochiColorScheme = MochiColorScheme(
    isDark = isDark,
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    inversePrimary = inversePrimary,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = onTertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    surfaceTint = surfaceTint,
    inverseSurface = inverseSurface,
    inverseOnSurface = inverseOnSurface,
    error = error,
    onError = onError,
    errorContainer = errorContainer,
    onErrorContainer = onErrorContainer,
    outline = outline,
    outlineVariant = outlineVariant,
    scrim = scrim,
    shadow = Color.Black,
    surfaceBright = surfaceBright,
    surfaceDim = surfaceDim,
    surfaceContainerLowest = surfaceContainerLowest,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHighest,
)

private fun Typography.toMochiTextStyles(): MochiTextStyles {
    val defaults = defaultTextStyles()
    fun TextStyle.animated() = copy(textMotion = TextMotion.Animated)
    return defaults.copy(
        displayLarge = displayLarge.animated(),
        displayMedium = displayMedium.animated(),
        displaySmall = displaySmall.animated(),
        headlineLarge = headlineLarge.animated(),
        headlineMedium = headlineMedium.animated(),
        headlineSmall = headlineSmall.animated(),
        titleLarge = titleLarge.animated(),
        titleMedium = titleMedium.animated(),
        titleSmall = titleSmall.animated(),
        bodyLarge = bodyLarge.animated(),
        bodyMedium = bodyMedium.animated(),
        bodySmall = bodySmall.animated(),
        labelLarge = labelLarge.animated(),
        labelMedium = labelMedium.animated(),
        labelSmall = labelSmall.animated(),
        largeTitle = defaults.largeTitle.copy(fontFamily = bodyLarge.fontFamily),
        navTitle = defaults.navTitle.copy(fontFamily = bodyLarge.fontFamily),
        body = defaults.body.copy(fontFamily = bodyLarge.fontFamily),
        subhead = defaults.subhead.copy(fontFamily = bodyLarge.fontFamily),
        footnote = defaults.footnote.copy(fontFamily = bodyLarge.fontFamily),
    )
}
