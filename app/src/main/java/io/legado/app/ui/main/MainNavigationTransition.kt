package io.legado.app.ui.main

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.scene.SceneDecoratorStrategyScope
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import io.legado.app.domain.model.settings.NavigationAnimationStyle
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import ui.feice.mochi.anim.MochiMotions
import ui.feice.mochi.navigation.rememberMochiScreenCorners
import ui.feice.mochi.shape.MochiRoundedRectangle
import kotlin.math.abs
import kotlin.math.roundToInt

private const val UnderPageTravel = 0.25f
private const val SidePushResponseSeconds = 0.36f
private const val ScaleDurationMillis = 260
private const val ScaleFadeMillis = 100

/**
 * 预测性返回的 seek 时长。
 *
 * NavDisplay 把手势进度按「动画总时长」做 seek，进度映射本身是线性的，
 * 但松手后的收尾也复用这条 spec——所以时长越短，返回动画启动越快、收得越干脆。
 * 之前 300/320ms 在 Pad 上手感偏慢，压到 170ms。
 */
private const val PredictiveSeekMillis = 170

/**
 * 场景在返回栈里的深度（1 起）。
 *
 * 连续快速 pop、或弹窗层与主场景交替时，nav3 交给 transitionSpec 的 initial/target 角色
 * 有时和真实的前进/返回相反；用返回栈深度判断谁更深，方向就不会跟着角色翻转。
 */
internal fun sceneDepth(
    scene: Scene<NavKey>,
    backStack: List<NavKey>,
): Int {
    val key = scene.entries.lastOrNull()?.contentKey ?: return 0
    val index = backStack.indexOfFirst { it == key }
    return if (index >= 0) index + 1 else 0
}

internal fun AnimatedContentTransitionScope<Scene<NavKey>>.navigationPreset(
    style: NavigationAnimationStyle,
    forward: Boolean,
    layoutDirection: LayoutDirection,
    swipeEdge: Int? = null,
): ContentTransform? {
    if (initialState !is NavigationPageScene || targetState !is NavigationPageScene) return null
    val direction = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
    // 返回方向永远固定按书写方向（LTR 向右退场），不跟起手边缘走：
    // 右边缘起手会先看到系统预览向左，松手后再统一往右收，这是预期行为，不做镜像。
    val backDirection = direction
    return when (style) {
        NavigationAnimationStyle.Default -> null
        NavigationAnimationStyle.Miuix -> sidePushTransform(forward, if (forward) direction else backDirection, swipeEdge != null)
        NavigationAnimationStyle.Scale -> if (forward) sidePushTransform(true, direction, false)
            else scaleTransform(backDirection, swipeEdge)
        NavigationAnimationStyle.Mochi -> if (forward) {
            sidePushTransform(true, direction, swipeEdge != null)
        } else {
            mochiBackTransform(backDirection, swipeEdge)
        }

        NavigationAnimationStyle.System -> systemBackTransform(forward, if (forward) direction else backDirection, swipeEdge)
    }
}

/**
 * 「跟随系统」预测性返回的近似实现。
 *
 * Navigation 3 的 NavDisplay 没有读取系统预测性返回动画的入口，真正的系统动画只对
 * Activity/Fragment 生效；这里按 AOSP 的观感复刻：返回手势时上一页从左侧轻微滑入，
 * 当前页向右滑出四分一屏并淡出，不做缩放/圆角，以贴近系统默认行为。
 */
private fun systemBackTransform(
    forward: Boolean,
    direction: Int,
    swipeEdge: Int?,
): ContentTransform {
    val motion = if (swipeEdge != null) {
        tween<IntOffset>(durationMillis = PredictiveSeekMillis, easing = LinearEasing)
    } else {
        tween(durationMillis = ScaleDurationMillis, easing = FastOutSlowInEasing)
    }
    return if (forward) {
        slideInHorizontally(motion) { width -> direction * width / 3 } togetherWith
            slideOutHorizontally(motion) { width -> -direction * width / 3 }
    } else {
        // 跟手阶段淡入淡出也要线性，否则透明度会抢跑，和位移对不上。
        val fadeMotion = if (swipeEdge != null) {
            tween<Float>(durationMillis = PredictiveSeekMillis, easing = LinearEasing)
        } else {
            tween<Float>(ScaleDurationMillis, easing = FastOutSlowInEasing)
        }
        (slideInHorizontally(motion) { width -> -direction * width / 3 } +
            fadeIn(fadeMotion)) togetherWith
            (slideOutHorizontally(motion) { width -> direction * width / 4 } +
                fadeOut(fadeMotion))
    }
}

private fun sidePushTransform(forward: Boolean, direction: Int, predictive: Boolean): ContentTransform {
    // NavDisplay seeks the transition by gesture progress. Linear motion keeps that mapping direct.
    val motion = if (predictive) {
        tween<IntOffset>(durationMillis = PredictiveSeekMillis, easing = LinearEasing)
    } else {
        spring(
            dampingRatio = 1f,
            stiffness = MochiMotions.stiffnessFor(SidePushResponseSeconds),
            visibilityThreshold = IntOffset(1, 1),
        )
    }
    return if (forward) {
        slideInHorizontally(motion) { width -> direction * width } togetherWith
            slideOutHorizontally(motion) { width -> (-direction * width * UnderPageTravel).roundToInt() }
    } else {
        slideInHorizontally(motion) { width -> (-direction * width * UnderPageTravel).roundToInt() } togetherWith
            slideOutHorizontally(motion) { width -> direction * width }
    }
}

// Gesture and exit curves from InstallerX Revived's Scale preset.
private val GestureEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private val QuickExitEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * Mochi 预测性返回：退场页向后缩小并收成圆角，新页从侧向轻微推入。
 *
 * 手势拖动时用线性时长，让 NavDisplay 的进度 seek 与手指位移一一对应；
 * 松手后（swipeEdge == null）用 Mochi 的弹簧手感收尾。
 */
private fun mochiBackTransform(direction: Int, swipeEdge: Int?): ContentTransform {
    // 手势拖动期间所有通道都必须线性：NavDisplay 直接把手指进度喂给动画，
    // 一旦把手势曲线（GestureEasing）叠进去，页面就会跑在手指前面，看起来「不跟手」。
    val enterMotion = if (swipeEdge != null) {
        tween<IntOffset>(durationMillis = PredictiveSeekMillis, easing = LinearEasing)
    } else {
        spring(
            dampingRatio = 1f,
            stiffness = MochiMotions.stiffnessFor(0.42f),
            visibilityThreshold = IntOffset(1, 1),
        )
    }
    val enter = slideInHorizontally(enterMotion) { width -> (-direction * width * UnderPageTravel).roundToInt() }
    // 跟手阶段缩放/淡出也用短时长，否则缩放通道会拖在位移后面，看起来是「慢半拍」。
    val exitMillis = if (swipeEdge != null) PredictiveSeekMillis else ScaleDurationMillis
    val exit = scaleOut(
        tween(
            exitMillis,
            easing = if (swipeEdge != null) LinearEasing else QuickExitEasing,
        ),
        targetScale = 0.9f,
        transformOrigin = TransformOrigin.Center,
    ) + fadeOut(
        tween(
            exitMillis,
            easing = if (swipeEdge != null) LinearEasing else FastOutSlowInEasing,
        )
    )
    return enter togetherWith exit
}

private fun scaleTransform(direction: Int, swipeEdge: Int?): ContentTransform {
    val pivot = TransformOrigin(if (swipeEdge == NavigationEvent.EDGE_LEFT) 0.8f else 0.2f, 0.5f)
    val exit = if (swipeEdge != null) {
        // 同上：跟手阶段线性，松手后（swipeEdge == null）才走手势曲线收尾。
        scaleOut(tween(PredictiveSeekMillis, easing = LinearEasing), targetScale = 0.85f, transformOrigin = pivot) +
            fadeOut(tween(
                durationMillis = ScaleFadeMillis,
                delayMillis = PredictiveSeekMillis - ScaleFadeMillis,
                easing = LinearEasing,
            ))
    } else {
        scaleOut(tween(ScaleDurationMillis, easing = QuickExitEasing), targetScale = 0.85f, transformOrigin = pivot) +
            slideOutHorizontally(tween(ScaleDurationMillis, easing = QuickExitEasing)) { direction * it }
    }
    return EnterTransition.None togetherWith exit
}

internal class NavigationPageSceneDecorator(private val displayLeft: FloatState) : SceneDecoratorStrategy<NavKey> {
    override fun SceneDecoratorStrategyScope<NavKey>.decorateScene(scene: Scene<NavKey>): Scene<NavKey> {
        if (scene is ListDetailScene || scene.entries.size != 1 ||
            scene.metadata[NavDisplay.TransitionKey] != null ||
            scene.metadata[NavDisplay.PopTransitionKey] != null ||
            scene.metadata[NavDisplay.PredictivePopTransitionKey] != null
        ) return scene
        return NavigationPageScene(scene, displayLeft)
    }
}

internal data class NavigationPageScene(
    private val scene: Scene<NavKey>,
    private val displayLeft: FloatState,
) : Scene<NavKey> by scene {
    override val content: @Composable () -> Unit = {
        val style = LocalAppUiConfiguration.current.appShell.navigationAnimationStyle
        val modifier = when (style) {
            NavigationAnimationStyle.Default -> Modifier
            NavigationAnimationStyle.Miuix -> Modifier.fillMaxSize().sidePushSurface(displayLeft)
            NavigationAnimationStyle.Scale -> Modifier.fillMaxSize().scalePageCorners()
            // Mochi 预测性返回：退场页缩小并收圆角，同侧的玻璃投影/裁剪沿用 sidePush 的表面。
            NavigationAnimationStyle.Mochi -> Modifier.fillMaxSize().sidePushSurface(displayLeft)
            // 系统样式：不做额外表面处理，交给系统观感的滑入滑出。
            NavigationAnimationStyle.System -> Modifier
        }
        Box(modifier, propagateMinConstraints = true) { scene.content() }
    }
}

@Composable
private fun Modifier.scalePageCorners(): Modifier {
    val corner = LocalNavAnimatedContentScope.current.transition.animateFloat(
        transitionSpec = { tween(ScaleDurationMillis, easing = LinearEasing) },
        label = "page-corner-progress",
    ) { state -> if (state == EnterExitState.Visible) 0f else 1f }
    val screenCorners = rememberMochiScreenCorners()
    val cornerRadiusDp = with(LocalDensity.current) {
        maxOf(
            screenCorners.topLeft,
            screenCorners.topRight,
            screenCorners.bottomRight,
            screenCorners.bottomLeft,
        ).toDp().value
    }
    return graphicsLayer { applyPageCorner(corner.value, cornerRadiusDp) }
}

private fun GraphicsLayerScope.applyPageCorner(progress: Float, maxRadiusDp: Float) {
    val p = progress.coerceIn(0f, 1f)
    val eased = p * p * (3f - 2f * p)
    val radiusDp = maxRadiusDp * eased
    shape = if (radiusDp <= 0.5f) RectangleShape else MochiRoundedRectangle(radiusDp.dp)
    clip = radiusDp > 0.5f
}

@Composable
private fun Modifier.sidePushSurface(displayLeft: FloatState): Modifier {
    val position = remember { mutableFloatStateOf(0f) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val direction = if (rtl) -1f else 1f
    val scrimAlpha = if (LegadoTheme.isDark) 0.4f else 0.18f
    val screenCorners = rememberMochiScreenCorners()
    val cornerRadiusDp = with(LocalDensity.current) {
        maxOf(
            screenCorners.topLeft,
            screenCorners.topRight,
            screenCorners.bottomRight,
            screenCorners.bottomLeft,
        ).toDp().value
    }
    // The slide is applied to an ancestor by AnimatedContent. Compare positions in the same root.
    return onGloballyPositioned { position.floatValue = it.positionInRoot().x }
        .drawWithCache {
            val shadowWidth = 32.dp.toPx()
            // Cubic falloff keeps the outer edge from reading as a second vertical seam.
            val shadowStops = Array(9) { index ->
                val strength = index / 8f
                strength to Color.Black.copy(alpha = strength * strength * strength)
            }
            val shadow = Brush.horizontalGradient(
                *shadowStops,
                startX = if (rtl) size.width + shadowWidth else -shadowWidth,
                endX = if (rtl) size.width else 0f,
            )
            onDrawWithContent {
                val x = (position.floatValue - displayLeft.floatValue) * direction
                if (x > 0f && size.width > 0f) {
                    // 阴影带必须跟着页面的圆角走。原来直接画一个满高的矩形渐变，
                    // 页面收圆角后阴影仍停在方角上——退场卡片左上/左下就会露出一对直角阴影。
                    val progress = (x / 14.dp.toPx()).coerceIn(0f, 1f)
                    val eased = progress * progress * (3f - 2f * progress)
                    val radiusPx = cornerRadiusDp * eased
                    val bandLeft = if (rtl) size.width else -shadowWidth
                    val bandRight = if (rtl) size.width + shadowWidth else 0f
                    clipPath(
                        Path().apply {
                            addRoundRect(
                                RoundRect(
                                    Rect(bandLeft, 0f, bandRight, size.height),
                                    radiusPx,
                                    radiusPx,
                                )
                            )
                        }
                    ) {
                        drawRect(
                            brush = shadow,
                            topLeft = Offset(bandLeft, 0f),
                            size = Size(shadowWidth, size.height),
                            alpha = 0.14f * (1f - x / size.width).coerceIn(0f, 1f),
                        )
                    }
                }
                drawContent()
            }
        }
        .graphicsLayer {
            applyPageCorner(
                abs(position.floatValue - displayLeft.floatValue) / 14.dp.toPx(),
                cornerRadiusDp,
            )
        }
        .drawWithContent {
            drawContent()
            val x = (position.floatValue - displayLeft.floatValue) * direction
            if (x < 0f && size.width > 0f) {
                val covered = (-x / (size.width * UnderPageTravel)).coerceIn(0f, 1f)
                val easedCoverage = covered * covered * (3f - 2f * covered)
                drawRect(Color.Black, alpha = scrimAlpha * easedCoverage)
            }
        }
}
