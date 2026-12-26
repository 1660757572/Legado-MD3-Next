package io.legado.app.ui.main

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.graphics.drawscope.clipRect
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
import io.legado.app.domain.model.settings.NavigationAnimationCurve
import io.legado.app.domain.model.settings.NavigationAnimationStyle
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ui.feice.mochi.anim.MochiMotions
import ui.feice.mochi.theme.MochiGraphics
import ui.feice.mochi.navigation.rememberMochiScreenCorners
import ui.feice.mochi.shape.MochiRoundedRectangle
import kotlin.math.abs
import kotlin.math.roundToInt

private const val UnderPageTravel = 0.25f

/**
 * 侧推弹簧的响应时间（秒，未乘档位倍率）。
 *
 * 0.36s 是 3.27.64 的手感；临界阻尼弹簧在 Compose 里按 visibilityThreshold 提前收束，
 * 实际观感比名义时长更快，用户仍反馈「默认 / 优雅档一闪而过」。放到 0.46s：
 * 效率档 0.46s、默认档 0.67s、优雅档 0.83s，档位之间差距也更容易看出来。
 */
private const val SidePushResponseSeconds = 0.46f
private const val ScaleDurationMillis = 300
private const val ScaleFadeMillis = 120

/** 「系统」样式的位移基准（毫秒，未乘档位倍率）。 */
private const val SystemSlideMillis = 480

/**
 * 转场位移曲线：Material 3 emphasized decelerate（0.05, 0.7, 0.1, 1）。
 *
 * 旧的 FastOutSlowIn 前段加速太急、末段又收得很硬，观感上「一下就到位」；
 * emphasized decelerate 起步快、尾巴长，落位前还有一小段几乎静止的贴合期，
 * 看起来更柔和。进入/退出/替身页三段共用同一条曲线，避免速度错拍。
 */
internal val NavigationMotionEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/** 把外观设置里的曲线档位映射成实际的缓动函数（domain 层不依赖 Compose）。 */
internal fun NavigationAnimationCurve.toEasing(): Easing = when (this) {
    NavigationAnimationCurve.Emphasized -> NavigationMotionEasing
    // iOS：UIView 默认的 easeOut 曲线，减速尾巴比 Material 更长。
    NavigationAnimationCurve.Ios -> CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    // 标准减速：起步没那么猛，中段更均匀。
    NavigationAnimationCurve.Gentle -> CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    NavigationAnimationCurve.Linear -> LinearEasing
}

/**
 * 打断窗口（毫秒，未乘档位倍率）。
 *
 * AnimatedContent 的位移通道在中断时**不承接当前进度**：新 transition 的 offset 从 0 重新起算，
 * 于是「进入没跑完就返回」时，正在滑入的页会先跳回原位再反向飞——这就是用户看到的
 * 「动画错位 + 方向错位」。位移通道没法把当前值喂回给它，只能识别出「这是打断」并换一段
 * 不依赖位移承接的转场（短交叉淡入 + 一点方向暗示），错位才不会发生。
 */
private const val InterruptWindowMillis = 420f
private const val InterruptFadeMillis = 150

/**
 * 判断本次 transitionSpec 是否属于「上一次转场还没跑完就反向」。
 *
 * 两个条件同时成立才算打断：① 距上一次转场开始仍在窗口内；② 方向相反。
 * 只看时间会把「连着往下点两层」的正常前进也判成打断，用户会突然看不到推入动画。
 */
internal class NavigationInterruptGuard {
    private var lastForward = true
    private var lastAskKey: Any? = null
    private var lastAskForward = true
    private var lastAskUptime = 0L
    private var lastAnswer = false

    /**
     * 记录一次转场开始；返回 true 表示上一次转场确实还在运行、且这次是反向（打断）。
     *
     * 是否仍在运行由 [NavigationTransitionClock.isRunning] 按真实动画时长判断：只拿一个固定
     * 时间窗口既不匹配 System 样式的 480ms 基准，也会把「打断返回已经结束后紧接着再点进去」
     * 误判成打断。前进、返回两个方向都要识别打断：上一次转场没跑完就反向时，
     * AnimatedContent 的位移通道会从 0 重新起算，必须交由接管层承接当前位置。
     *
     * [key] 是本次转场的落点（目标场景的 contentKey）。同一次转场里如果多次询问，第二次直接
     * 沿用第一次答案（需方向也一致），避免重复调用把状态改乱。
     */
    fun begin(
        forward: Boolean,
        key: Any? = null,
        previousRunning: Boolean = false,
    ): Boolean {
        val now = android.os.SystemClock.uptimeMillis()
        if (key != null && key == lastAskKey && forward == lastAskForward &&
            now - lastAskUptime < 200L
        ) {
            return lastAnswer
        }
        val interrupted = previousRunning && forward != lastForward
        lastForward = forward
        if (key != null) {
            lastAskKey = key
            lastAskForward = forward
            lastAskUptime = now
        }
        lastAnswer = interrupted
        return interrupted
    }
}

internal fun interruptWindowMillis(durationScale: Float): Long =
    (InterruptWindowMillis * durationScale).toLong()

/**
 * 打断（上一次转场没跑完就反向）时用的兜底过渡。
 *
 * 只在拿不到上一段转场进度时使用（例如 App 刚起来还没有转场记录）。
 * 正常路径走 [navigationInterruptSpec]：按返回方向继续向右滑，而不是交叉淡入。
 */
internal fun navigationInterruptTransform(
    direction: Int,
    durationScale: Float,
): ContentTransform {
    val millis = (InterruptFadeMillis * durationScale).roundToInt().coerceAtLeast(60)
    val exitMillis = (millis * 1.4f).roundToInt()
    val enter = fadeIn(tween(millis, easing = LinearOutSlowInEasing)) +
        slideInHorizontally(tween(millis, easing = LinearOutSlowInEasing)) { fullWidth ->
            (fullWidth * 0.05f * direction).roundToInt()
        }
    val exit = fadeOut(tween(exitMillis, easing = LinearOutSlowInEasing))
    return enter togetherWith exit
}

/** 打断时接管的位移时长（毫秒，未乘档位倍率）。 */
private const val InterruptSlideMillis = 360f

/**
 * 打断转场（进入动画没跑完就返回）的位移接管。
 *
 * AnimatedContent 在打断时不会承接上一次过渡通道的当前值：新通道从 0 起算，页面先跳回起点再反向飞。
 * 这里在打断那一刻把两个页面的位置记下来，按返回方向继续滑完：
 * 上层页从当前位置一直向右滑出画面，下层页从当前位置滑回原位。
 * 位移写在 NavigationPageSurface 外层 graphicsLayer 上（延迟读取状态），每帧只改图层属性，
 * 不会让页面显示列表重录。
 */
internal object NavigationInterruptSlide {
    var enterKey: Any? by mutableStateOf(null)
        private set
    var exitKey: Any? by mutableStateOf(null)
        private set

    /** 进入页 / 离场页的当前接管位移（px）。读取发生在 graphicsLayer 块里，属于延迟读取。 */
    private var enterOffset by mutableFloatStateOf(0f)
    private var exitOffset by mutableFloatStateOf(0f)
    private var active by mutableStateOf(false)
    private var startedAtUptime = 0L
    private var expiresAtUptime = 0L
    private var job: Job? = null

    /**
     * 同一次转场里 AnimatedContent 会连续两次求 contentTransform（NavDisplay 源码里
     * `contentTransform(this)` 被调用了两次，分别取 targetContentEnter 与 initialContentExit）。
     * 第二次若用刚被重置的时钟再算一次进度，会把正在滑的页面起点覆盖掉（实测 1.0 → 0.05 跳变）。
     *
     * 判重只看「key 相同 + 接管还没过期」，不再卡毫秒窗口：主线程卡一帧就会让两次询问
     * 拉开几十毫秒，用时间窗判重就会漏判、把接管重启一遍（页面直接跳位）。
     */
    fun isDuplicateRequest(enterKey: Any?, exitKey: Any?): Boolean =
        active && android.os.SystemClock.uptimeMillis() <= expiresAtUptime &&
            this.enterKey == enterKey && this.exitKey == exitKey

    fun offsetFor(key: Any?): Float {
        if (!active || key == null) return 0f
        // 兜底过期：即使接管协程被外部取消，旧位移也绝不能残留到下一次转场。
        if (expiresAtUptime != 0L && android.os.SystemClock.uptimeMillis() > expiresAtUptime) return 0f
        return when (key) {
            enterKey -> enterOffset
            exitKey -> exitOffset
            else -> 0f
        }
    }

    fun begin(
        scope: CoroutineScope,
        enterKey: Any?,
        exitKey: Any?,
        enterFrom: Float,
        enterTo: Float,
        exitFrom: Float,
        exitTo: Float,
        durationMillis: Int,
        easing: Easing,
    ) {
        job?.cancel()
        val now = android.os.SystemClock.uptimeMillis()
        this.enterKey = enterKey
        this.exitKey = exitKey
        enterOffset = enterFrom
        exitOffset = exitFrom
        active = true
        startedAtUptime = now
        val duration = durationMillis.coerceAtLeast(60)
        expiresAtUptime = now + duration + 96L
        job = scope.launch {
            var startNanos = 0L
            while (true) {
                val finished = withFrameNanos { frameNanos ->
                    if (startNanos == 0L) startNanos = frameNanos
                    val raw = ((frameNanos - startNanos) / 1_000_000f / duration).coerceIn(0f, 1f)
                    // 起步用缓动曲线：duration 从第一帧开始算，避免每帧重复触发动画时起点漂移
                    val t = if (startNanos == frameNanos) 0f else easing.transform(raw)
                    enterOffset = if (enterKey != null) enterFrom + (enterTo - enterFrom) * t else 0f
                    exitOffset = if (exitKey != null) exitFrom + (exitTo - exitFrom) * t else 0f
                    raw >= 1f
                }
                if (finished) break
            }
            // 接管结束立即清空：否则旧 exitKey + exitOffset=W 会残留到下一次进入同一路由，
            // 新页面被额外地推到屏幕右侧外，整段推入动画只剩一条白边。取消时会在
            // withFrameNanos 抛 CancellationException 直接退出，不会跑到这里误清新一轮状态。
            if (job === coroutineContext[Job]) {
                active = false
                this@NavigationInterruptSlide.enterKey = null
                this@NavigationInterruptSlide.exitKey = null
                enterOffset = 0f
                exitOffset = 0f
                startedAtUptime = 0L
                expiresAtUptime = 0L
                job = null
            }
        }
    }

    fun clear() {
        job?.cancel()
        job = null
        active = false
        enterKey = null
        exitKey = null
        enterOffset = 0f
        exitOffset = 0f
        startedAtUptime = 0L
        expiresAtUptime = 0L
    }
}

/**
 * 一段转场的水平几何（px，坐标原点是 NavDisplay 容器左边）。
 *
 * - [enterFrom] / [enterTo]：进入页在转场开始 / 结束时的 x；
 * - [exitFrom] / [exitTo]：离场页在转场开始 / 结束时的 x；
 * - 位移通道要么走 tween（[durationMillis] + [easing]），要么走临界阻尼弹簧
 *   （[springResponseSeconds] > 0 时优先）。
 *
 * 打断时全靠它：接管层要知道「打断那一刻两个页面真实在哪」，就必须先知道上一段转场的几何，
 * 再乘上当时的进度。以前这里是按样式硬编码的几套假设（默认样式那套还把时长写成 300ms，
 * 真实是 560ms），进度一旦算大，页面就会被放到偏左的位置——用户看到的「下一次动画向左移」。
 */
internal class NavigationTransitionGeometry(
    val enterFrom: Float,
    val enterTo: Float,
    val exitFrom: Float,
    val exitTo: Float,
    /** 位移通道时长（毫秒）；0 表示这段转场不产生位移。 */
    val durationMillis: Long = 0L,
    /** 位移通道缓动；走弹簧时忽略。 */
    val easing: Easing = NavigationMotionEasing,
    /** 临界阻尼弹簧的响应时间（秒）；> 0 表示位移由弹簧驱动。 */
    val springResponseSeconds: Float = 0f,
) {
    /** 这段转场大致还要多久（毫秒）。弹簧没有精确时长，用与运行判定同一套经验系数。 */
    val totalMillis: Long
        get() = if (springResponseSeconds > 0f) {
            (springResponseSeconds * 1600f).toLong()
        } else {
            durationMillis
        }

    /** 转场开始后 [elapsedMillis] 毫秒时的位移进度（0f~1f）。 */
    fun progressAt(elapsedMillis: Long): Float {
        if (springResponseSeconds > 0f) {
            // 临界阻尼弹簧：x(t) = 1 - (1 + ωt)·e^(-ωt)，ω = 2π / response
            val omega = (2.0 * Math.PI / springResponseSeconds).toFloat()
            val t = elapsedMillis / 1000f
            if (t > springResponseSeconds * 1.6f) return 1f
            return (1f - (1f + omega * t) * kotlin.math.exp(-omega * t)).coerceIn(0f, 1f)
        }
        if (durationMillis <= 0L) return 1f
        return easing.transform((elapsedMillis.toFloat() / durationMillis).coerceIn(0f, 1f))
            .coerceIn(0f, 1f)
    }

    fun enterXAt(progress: Float): Float = enterFrom + (enterTo - enterFrom) * progress

    fun exitXAt(progress: Float): Float = exitFrom + (exitTo - exitFrom) * progress
}

/**
 * 按样式与方向算出这段转场的水平几何。
 *
 * 关键点：**时长必须和真正跑的动画一致**。默认样式的兜底动画用的是
 * [NAV_SLIDE_DURATION_MILLIS]（560ms），早先这里错记成 [ScaleDurationMillis]（300ms），
 * 于是时钟比动画短 375ms：这段时间里的打断识别不出来（页面跳回起点），
 * 就算识别出来进度也偏大（页面被放到偏左的位置）。
 */
internal fun navigationTransitionGeometry(
    style: NavigationAnimationStyle,
    forward: Boolean,
    widthPx: Float,
    durationScale: Float,
    curveEasing: Easing,
): NavigationTransitionGeometry {
    val travel = widthPx * UnderPageTravel
    val sidePushMillis = (SidePushResponseSeconds * durationScale)
    return when (style) {
        NavigationAnimationStyle.Miuix -> if (forward) {
            NavigationTransitionGeometry(
                enterFrom = widthPx, enterTo = 0f,
                exitFrom = 0f, exitTo = -travel,
                springResponseSeconds = sidePushMillis,
            )
        } else {
            NavigationTransitionGeometry(
                enterFrom = -travel, enterTo = 0f,
                exitFrom = 0f, exitTo = widthPx,
                springResponseSeconds = sidePushMillis,
            )
        }

        NavigationAnimationStyle.Mochi -> if (forward) {
            NavigationTransitionGeometry(
                enterFrom = widthPx, enterTo = 0f,
                exitFrom = 0f, exitTo = -travel,
                springResponseSeconds = sidePushMillis,
            )
        } else {
            // mochi 返回：下层页回到原位，上层页原地缩小淡出（x 不动）。
            NavigationTransitionGeometry(
                enterFrom = -travel, enterTo = 0f,
                exitFrom = 0f, exitTo = 0f,
                springResponseSeconds = 0.42f * durationScale,
            )
        }

        NavigationAnimationStyle.Scale -> if (forward) {
            NavigationTransitionGeometry(
                enterFrom = widthPx, enterTo = 0f,
                exitFrom = 0f, exitTo = -travel,
                springResponseSeconds = sidePushMillis,
            )
        } else {
            // scale 返回：下层页原地不动，上层页向右滑出并缩小。
            NavigationTransitionGeometry(
                enterFrom = 0f, enterTo = 0f,
                exitFrom = 0f, exitTo = widthPx,
                durationMillis = (ScaleDurationMillis * durationScale).toLong(),
                easing = QuickExitEasing,
            )
        }

        NavigationAnimationStyle.System -> if (forward) {
            NavigationTransitionGeometry(
                enterFrom = widthPx, enterTo = 0f,
                exitFrom = 0f, exitTo = -travel,
                durationMillis = (SystemSlideMillis * durationScale).toLong(),
                easing = curveEasing,
            )
        } else {
            NavigationTransitionGeometry(
                enterFrom = -travel, enterTo = 0f,
                exitFrom = 0f, exitTo = widthPx,
                durationMillis = (SystemSlideMillis * durationScale).toLong(),
                easing = curveEasing,
            )
        }

        else -> if (forward) {
            // 默认样式的兜底推入：新页从右侧进来，下层页左移 1/4 屏。
            NavigationTransitionGeometry(
                enterFrom = widthPx, enterTo = 0f,
                exitFrom = 0f, exitTo = -travel,
                durationMillis = (NAV_SLIDE_DURATION_MILLIS * durationScale).toLong(),
                easing = curveEasing,
            )
        } else {
            // 默认样式的兜底返回：新页从 -1/4 屏回到原位，上层页原地缩小淡出（x 不动）。
            NavigationTransitionGeometry(
                enterFrom = -travel, enterTo = 0f,
                exitFrom = 0f, exitTo = 0f,
                durationMillis = (NAV_SLIDE_DURATION_MILLIS * durationScale).toLong(),
                easing = curveEasing,
            )
        }
    }
}

/**
 * 记录最近一段转场的几何与起点，用来还原「被打断那一刻」两个页面已经跑到哪里。
 *
 * 做成全局单例：双栏场景（ListDetailScene）自带 metadata 转场，NavDisplay 只看目标场景的
 * metadata，那条路**不会**走 app 的 transitionSpec，时钟也就没机会更新。
 * 双栏那边必须能直接把时钟作废（见 [reset]），否则下一次打断会拿到更早一段转场的旧位置，
 * 把页面放到错的地方——就是「打断后下一次动画向左移」。
 */
internal object NavigationTransitionClock {
    private var startUptime = 0L
    private var geometry: NavigationTransitionGeometry? = null

    /** 记录一段转场开始。 */
    fun record(
        geometry: NavigationTransitionGeometry,
        now: Long = android.os.SystemClock.uptimeMillis(),
    ) {
        this.geometry = geometry
        startUptime = now
    }

    /** 作废记录：这一段转场不是 app 发的，页面位置无从得知。 */
    fun reset() {
        geometry = null
        startUptime = 0L
    }

    /** 最近一次记录的转场是否还在运行（按该转场自己的时长判断）。 */
    fun isRunning(now: Long = android.os.SystemClock.uptimeMillis()): Boolean {
        val current = geometry ?: return false
        if (startUptime == 0L) return false
        val elapsed = now - startUptime
        if (elapsed < 0L) return false
        return elapsed < current.totalMillis
    }

    /**
     * 打断那一刻两个页面各自的 x：先返回「上一段转场的进入页」，再返回「离场页」。
     *
     * 返回 null 表示还没有任何转场记录（拿不到位置，只能退回交叉淡入）。
     */
    fun positionsAt(now: Long = android.os.SystemClock.uptimeMillis()): Pair<Float, Float>? {
        val current = geometry ?: return null
        if (startUptime == 0L) return null
        val elapsed = now - startUptime
        if (elapsed < 0L) return null
        val progress = current.progressAt(elapsed)
        return current.enterXAt(progress) to current.exitXAt(progress)
    }
}

/**
 * 转场期间全局冻结玻璃取样。
 *
 * 页面在动时玻璃节点若跟着重采/重录，UI 线程每帧要多花十几毫秒录制显示列表，
 * 这是二级页返回转场掉帧的主要来源。转场开始时冻结，动画落定后再解冻，
 * 但解冻本身不再强制整页玻璃同帧重录（见 [MochiGraphics.glassBackdropFrozen]）。
 */
internal object NavigationGlassFreeze {
    private var job: Job? = null

    fun hold(scope: CoroutineScope, durationScale: Float) {
        if (!MochiGraphics.glassBackdropFrozen) MochiGraphics.glassBackdropFrozen = true
        if (!MochiGraphics.glassTransitionActive) MochiGraphics.glassTransitionActive = true
        job?.cancel()
        val base = (SidePushResponseSeconds * 1000f).coerceAtLeast(SystemSlideMillis * 1.15f)
        val holdMillis = (base * durationScale * 1.6f).toLong().coerceAtLeast(500L)
        job = scope.launch {
            delay(holdMillis)
            if (MochiGraphics.glassHomeHold) return@launch
            MochiGraphics.glassTransitionActive = false
            MochiGraphics.glassBackdropFrozen = false
        }
    }
}

/** 打断时刻两个页面各自的位移起点/终点（px）。 */
internal data class InterruptSlidePlan(
    val enterKey: Any?,
    val enterFrom: Float,
    val enterTo: Float,
    val exitKey: Any?,
    val exitFrom: Float,
    val exitTo: Float,
)

/**
 * 按上一段转场结束时两个页面真实所在的 x，算出打断后接管层该从哪里接着走。
 *
 * 前进与返回会交换两个页面的身份：**上一段的「进入页」就是这一段的「离场页」**，
 * 反过来也一样。所以：
 * - 新的离场页（[exitKey]）从 [previousEnterX] 接着走；
 * - 新的进入页（[enterKey]）从 [previousExitX] 接着走。
 *
 * 终点按新转场的方向定：
 * - 返回（[forward] = false）：离场页继续向右滑出画面，进入页滑回原位；
 * - 推入（[forward] = true）：离场页继续左移到下层位（-1/4 屏），进入页滑回原位。
 *
 * 以前这里靠「上一段进度 p」加硬编码公式反推位置，默认样式那套公式还和真实动画
 * 对不上（时长记成 300ms、真实 560ms），算出来的起点偏左——用户看到的「向左移」。
 * 现在直接用上一段转场的几何乘真实进度，位置一定对得上。
 */
internal fun interruptSlidePlan(
    forward: Boolean,
    previousEnterX: Float,
    previousExitX: Float,
    widthPx: Float,
    enterKey: Any?,
    exitKey: Any?,
): InterruptSlidePlan {
    val travel = widthPx * UnderPageTravel
    return InterruptSlidePlan(
        enterKey = enterKey,
        enterFrom = previousExitX,
        enterTo = 0f,
        exitKey = exitKey,
        exitFrom = previousEnterX,
        exitTo = if (forward) -travel else widthPx,
    )
}

/** 打断接管位移的总时长（毫秒）。 */
internal fun interruptSlideMillis(durationScale: Float): Int =
    (InterruptSlideMillis * durationScale).roundToInt().coerceAtLeast(80)

/**
 * 打断时的转场：把两个页面的位移接管起来继续滑完。
 *
 * [positions] 是上一段转场在打断那一刻两个页面真实所在的 x（先进入页、再离场页）；
 * 拿不到时回退到 [navigationInterruptTransform] 的短交叉淡入。
 *
 * 位移**全部**由接管层完成：AnimatedContent 的 ENTER/EXIT 通道只保留「画面不变」的淡入淡出。
 * 这样接管层的时长不必和任何样式的动画时长对齐，也就不会出现两层位移互相打架
 * （以前返回方向用纯位移通道、推入方向用样式原本的通道，两条路的时长对不上，
 * 接管层先结束、位移通道还在跑，页面就在半路跳一下）。
 */
internal fun interruptTransformOrFallback(
    forward: Boolean,
    durationScale: Float,
    widthPx: Float,
    positions: Pair<Float, Float>?,
    scope: CoroutineScope,
    initialKey: Any?,
    targetKey: Any?,
    recordClock: (NavigationTransitionGeometry) -> Unit,
): ContentTransform {
    if (positions == null) {
        return navigationInterruptTransform(if (forward) 1 else -1, durationScale)
    }
    val millis = interruptSlideMillis(durationScale)
    val (previousEnterX, previousExitX) = positions
    val plan = interruptSlidePlan(
        forward = forward,
        previousEnterX = previousEnterX,
        previousExitX = previousExitX,
        widthPx = widthPx,
        enterKey = targetKey,
        exitKey = initialKey,
    )
    if (!NavigationInterruptSlide.isDuplicateRequest(plan.enterKey, plan.exitKey)) {
        NavigationInterruptSlide.begin(
            scope = scope,
            enterKey = plan.enterKey,
            exitKey = plan.exitKey,
            enterFrom = plan.enterFrom,
            enterTo = plan.enterTo,
            exitFrom = plan.exitFrom,
            exitTo = plan.exitTo,
            durationMillis = millis,
            easing = NavigationMotionEasing,
        )
        // 时钟记的是接管层自己的几何：连续打断时才能算出下一次该从哪里接着走。
        recordClock(
            NavigationTransitionGeometry(
                enterFrom = plan.enterFrom,
                enterTo = plan.enterTo,
                exitFrom = plan.exitFrom,
                exitTo = plan.exitTo,
                durationMillis = millis.toLong(),
                easing = NavigationMotionEasing,
            )
        )
    }
    // 位移完全由接管层完成：ENTER/EXIT 通道保持视觉不变（1→1），
    // 只为了让 AnimatedContent 在滑动期间继续保留离场场景。
    val hold = tween<Float>(millis, easing = LinearEasing)
    return fadeIn(hold, initialAlpha = 1f) togetherWith fadeOut(hold, targetAlpha = 1f)
}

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
/**
 * 判定本次转场是前进还是返回。
 *
 * 只靠返回栈深度并不可靠：弹栈时离场场景已经不在栈里（深度 0），而目标场景在部分
 * 路由（Tab 根页、带参数重建的路由）里也可能查不到 contentKey（同样 0）。
 * 旧写法 `targetDepth >= initialDepth` 在「两个都查不到」时返回 true，于是**返回被当成前进播**，
 * 表现为页面向左飞、下一层页从右边盖上来——就是把返回动画做成了推入动画。
 *
 * 这里显式区分四种组合，两个都查不到时才回落到 spec 身份（transitionSpec = 前进，其余 = 返回）。
 */
internal fun resolveForward(
    initialDepth: Int,
    targetDepth: Int,
    defaultForward: Boolean,
): Boolean = when {
    initialDepth > 0 && targetDepth > 0 -> targetDepth >= initialDepth
    initialDepth == 0 && targetDepth > 0 -> false
    initialDepth > 0 && targetDepth == 0 -> true
    else -> defaultForward
}

/**
 * Navigation3 1.2 给条目生成的 contentKey 字符串：`"$key:${key::class}"`。
 * `Scene.entries[*].contentKey` 里存的是这个字符串而不是路由对象本身，
 * 直接和 backStack 里的路由比较永远不相等（sceneDepth 会恒为 0）。
 */
internal fun routeContentKey(route: Any): String = "$route:${route::class}"

internal fun sceneDepth(
    scene: Scene<NavKey>,
    backStack: List<NavKey>,
): Int {
    val key = scene.entries.lastOrNull()?.contentKey ?: return 0
    val index = backStack.indexOfFirst { routeContentKey(it) == key }
    return if (index >= 0) index + 1 else 0
}

/** 场景落点（contentKey），用来给打断判定去重：同一次返回可能被多个 spec 先后询问。 */
internal fun Scene<NavKey>.landingKey(): Any? = entries.lastOrNull()?.contentKey

internal fun AnimatedContentTransitionScope<Scene<NavKey>>.navigationPreset(
    style: NavigationAnimationStyle,
    forward: Boolean,
    layoutDirection: LayoutDirection,
    swipeEdge: Int? = null,
    /**
     * 转场速率档位的时长倍率（1f = 3.27.64 及以前的「效率」手感）。
     * 只乘在时长/弹簧 response 上，位移比例、缩放比例与缓动曲线都不变，
     * 所以调档不会改变动画形状，只是整体放慢或收紧。
     */
    durationScale: Float = 1f,
    /** 位移曲线档位（外观设置），只影响 tween 类转场的缓动形状。 */
    easing: Easing = NavigationMotionEasing,
): ContentTransform? {
    if (initialState !is NavigationPageScene || targetState !is NavigationPageScene) return null
    val direction = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
    // 返回方向永远固定按书写方向（LTR 向右退场），不跟起手边缘走：
    // 右边缘起手会先看到系统预览向左，松手后再统一往右收，这是预期行为，不做镜像。
    val backDirection = direction
    return when (style) {
        NavigationAnimationStyle.Default -> null
        NavigationAnimationStyle.Miuix -> sidePushTransform(
            forward, if (forward) direction else backDirection, swipeEdge != null, durationScale
        )
        NavigationAnimationStyle.Scale -> if (forward) sidePushTransform(true, direction, false, durationScale)
            else scaleTransform(backDirection, swipeEdge, durationScale)
        NavigationAnimationStyle.Mochi -> if (forward) {
            sidePushTransform(true, direction, swipeEdge != null, durationScale)
        } else {
            mochiBackTransform(backDirection, swipeEdge, durationScale)
        }

        NavigationAnimationStyle.System -> systemBackTransform(
            forward, if (forward) direction else backDirection, swipeEdge, durationScale, easing
        )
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
    durationScale: Float,
    easing: Easing = NavigationMotionEasing,
): ContentTransform {
    val seekMillis = (PredictiveSeekMillis * durationScale).roundToInt()
    // 「系统」样式之前跟缩放类转场共用 300ms，用户反馈明显比 Miuix 快；给它单独的基准。
    val slideMillis = (SystemSlideMillis * durationScale).roundToInt()
    val motion = if (swipeEdge != null) {
        tween<IntOffset>(durationMillis = seekMillis, easing = LinearEasing)
    } else {
        tween(durationMillis = slideMillis, easing = easing)
    }
    return if (forward) {
        slideInHorizontally(motion) { width -> direction * width / 3 } togetherWith
            slideOutHorizontally(motion) { width -> -direction * width / 3 }
    } else {
        // 跟手阶段淡入淡出也要线性，否则透明度会抢跑，和位移对不上。
        val fadeMotion = if (swipeEdge != null) {
            tween<Float>(durationMillis = seekMillis, easing = LinearEasing)
        } else {
            tween<Float>(slideMillis, easing = easing)
        }
        (slideInHorizontally(motion) { width -> -direction * width / 3 } +
            fadeIn(fadeMotion)) togetherWith
            (slideOutHorizontally(motion) { width -> direction * width / 4 } +
                fadeOut(fadeMotion))
    }
}

private fun sidePushTransform(
    forward: Boolean,
    direction: Int,
    predictive: Boolean,
    durationScale: Float,
): ContentTransform {
    // NavDisplay seeks the transition by gesture progress. Linear motion keeps that mapping direct.
    val motion = if (predictive) {
        tween<IntOffset>(
            durationMillis = (PredictiveSeekMillis * durationScale).roundToInt(),
            easing = LinearEasing,
        )
    } else {
        spring(
            dampingRatio = 1f,
            // response 直接乘倍率：弹簧整体变慢，但阻尼比 1f 不变，所以不会多出回弹。
            stiffness = MochiMotions.stiffnessFor(SidePushResponseSeconds * durationScale),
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
private fun mochiBackTransform(direction: Int, swipeEdge: Int?, durationScale: Float): ContentTransform {
    // 手势拖动期间所有通道都必须线性：NavDisplay 直接把手指进度喂给动画，
    // 一旦把手势曲线（GestureEasing）叠进去，页面就会跑在手指前面，看起来「不跟手」。
    val enterMotion = if (swipeEdge != null) {
        tween<IntOffset>(
            durationMillis = (PredictiveSeekMillis * durationScale).roundToInt(),
            easing = LinearEasing,
        )
    } else {
        spring(
            dampingRatio = 1f,
            stiffness = MochiMotions.stiffnessFor(0.42f * durationScale),
            visibilityThreshold = IntOffset(1, 1),
        )
    }
    val enter = slideInHorizontally(enterMotion) { width -> (-direction * width * UnderPageTravel).roundToInt() }
    // 跟手阶段缩放/淡出也用短时长，否则缩放通道会拖在位移后面，看起来是「慢半拍」。
    val exitMillis = if (swipeEdge != null) {
        (PredictiveSeekMillis * durationScale).roundToInt()
    } else {
        (ScaleDurationMillis * durationScale).roundToInt()
    }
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
            easing = if (swipeEdge != null) LinearEasing else NavigationMotionEasing,
        )
    )
    return enter togetherWith exit
}

private fun scaleTransform(direction: Int, swipeEdge: Int?, durationScale: Float): ContentTransform {
    val pivot = TransformOrigin(if (swipeEdge == NavigationEvent.EDGE_LEFT) 0.8f else 0.2f, 0.5f)
    val seekMillis = (PredictiveSeekMillis * durationScale).roundToInt()
    val scaleMillis = (ScaleDurationMillis * durationScale).roundToInt()
    val fadeMillis = (ScaleFadeMillis * durationScale).roundToInt()
    val exit = if (swipeEdge != null) {
        // 同上：跟手阶段线性，松手后（swipeEdge == null）才走手势曲线收尾。
        scaleOut(tween(seekMillis, easing = LinearEasing), targetScale = 0.85f, transformOrigin = pivot) +
            fadeOut(tween(
                durationMillis = fadeMillis,
                delayMillis = seekMillis - fadeMillis,
                easing = LinearEasing,
            ))
    } else {
        scaleOut(tween(scaleMillis, easing = QuickExitEasing), targetScale = 0.85f, transformOrigin = pivot) +
            slideOutHorizontally(tween(scaleMillis, easing = QuickExitEasing)) { direction * it }
    }
    return EnterTransition.None togetherWith exit
}

/**
 * 「系统」样式的页面转场：只做位移，不做淡入淡出，下层靠 NavigationPageSurface 的颜色遮罩压暗。
 *
 * 之前 System 走的是带 fadeIn/fadeOut 的兜底动画，观感上整页在闪，而且转角是直角；
 * 这里按 iOS 的做法：进场页从侧边滑入，离场页整幅滑出，透明度全程为 1。
 */
internal fun systemStyleTransform(
    forward: Boolean,
    swipeEdge: Int?,
    durationScale: Float,
    curveEasing: Easing = NavigationMotionEasing,
): ContentTransform {
    val millis = if (swipeEdge != null) {
        (PredictiveSeekMillis * durationScale).roundToInt()
    } else {
        (SystemSlideMillis * durationScale).roundToInt()
    }
    val easing = if (swipeEdge != null) LinearEasing else curveEasing
    val spec = tween<IntOffset>(millis, easing = easing)
    val enterStart = if (forward) 1f else -UnderPageTravel
    val exitEnd = if (forward) -UnderPageTravel else 1f
    val enter = slideInHorizontally(spec) { width -> (width * enterStart).roundToInt() }
    val exit = slideOutHorizontally(spec) { width -> (width * exitEnd).roundToInt() }
    return enter togetherWith exit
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
        val appShell = LocalAppUiConfiguration.current.appShell
        val style = appShell.navigationAnimationStyle
        val durationScale = appShell.navigationAnimationSpeed.durationScale
        // 打断接管按场景的落点 key 匹配：同一次转场里的两个场景 key 不同。
        val sceneKey = scene.entries.lastOrNull()?.contentKey
        val modifier = when (style) {
            NavigationAnimationStyle.Default -> Modifier
            NavigationAnimationStyle.Scale -> Modifier.fillMaxSize().scalePageCorners(durationScale)
            else -> Modifier
        }
        if (style == NavigationAnimationStyle.Miuix || style == NavigationAnimationStyle.Mochi) {
            // Miuix 侧推 / Mochi 预测性返回共用同一套表面：页面本体只走 graphicsLayer，
            // 压暗层是独立绘制节点（见 NavigationPageSurface 的注释）。
            NavigationPageSurface(sceneKey, displayLeft) { scene.content() }
        } else if (style == NavigationAnimationStyle.System) {
            // 系统样式：不加阴影、不做淡入淡出，页面按机型圆角裁，下层只叠一层颜色遮罩。
            NavigationPageSurface(sceneKey, displayLeft, alwaysClip = true) { scene.content() }
        } else {
            Box(modifier, propagateMinConstraints = true) { scene.content() }
        }
    }
}

@Composable
private fun Modifier.scalePageCorners(durationScale: Float): Modifier {
    val corner = LocalNavAnimatedContentScope.current.transition.animateFloat(
        transitionSpec = { tween((ScaleDurationMillis * durationScale).roundToInt(), easing = LinearEasing) },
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

/**
 * Miuix 侧推 / Mochi 预测性返回的页面表面。
 *
 * 三个兄弟节点：页面本体、阴影带、压暗层。
 * - 页面本体只用 graphicsLayer 承接位移、圆角与打断补偿，转场期间它的显示列表不会被重录；
 * - 阴影带与压暗层是各自独立的纯绘制节点，读位移只会让自己那一小块失效。
 *
 * 上一版把阴影和压暗都写在页面的 drawWithContent 里：位移每帧变一次，整页的绘制就要重跑一遍
 * （首页那种整屏玻璃的页面最贵），这是「进出二级页卡顿」的直接原因之一。
 */
@Composable
private fun NavigationPageSurface(
    sceneKey: Any?,
    displayLeft: FloatState,
    alwaysClip: Boolean = false,
    content: @Composable () -> Unit,
) {
    val position = remember { mutableFloatStateOf(0f) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val direction = if (rtl) -1f else 1f
    val density = LocalDensity.current
    val scrimAlpha = if (LegadoTheme.isDark) 0.4f else 0.18f
    val screenCorners = rememberMochiScreenCorners()
    // rememberMochiScreenCorners() 给的是 px（WindowInsets.getRoundedCorner().radius），
    // 必须显式 px→dp：把 px 当 dp 用会把圆角放大 density 倍，真机上就是「圆角大得离谱」。
    val cornerRadiusPx = maxOf(
        screenCorners.topLeft,
        screenCorners.topRight,
        screenCorners.bottomRight,
        screenCorners.bottomLeft,
    )
    val cornerRadiusDp = with(density) { cornerRadiusPx.toDp().value }
    val cornerRampPx = with(density) { 14.dp.toPx() }

    fun visualX(): Float = (position.floatValue - displayLeft.floatValue) * direction

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                // 打断接管位移：放在最外层，onGloballyPositioned 才能把这段位移算进 position，
                // 圆角和压暗才会跟着一起变。状态在 graphicsLayer 块里延迟读取，每帧只改图层属性。
                .then(
                    if (sceneKey != null) Modifier.graphicsLayer {
                        // 必须无条件赋值：接管结束后 offsetFor 返回 0 时若跳过赋值，
                        // 图层会永久保留上一轮的 translationX。
                        translationX = NavigationInterruptSlide.offsetFor(sceneKey)
                    } else Modifier
                )
                .onGloballyPositioned { coordinates ->
                    // 只记录转场位移通道给出的位置。不要在这里做任何「打断补偿」的位移修正：
                    // 位移通道在打断时不给当前值，用测量差去反推补偿会形成反馈环，实测会把整页推离屏幕。
                    position.floatValue = coordinates.positionInRoot().x
                }
                .graphicsLayer {
                    // 只有「往退场方向移动」的页才收圆角：下层页（首页/上一级）位移是负的，
                    // 给它整页圆角裁剪等于每帧进一层离屏图层，而且那半张页本来就被上层盖住。
                    // System 样式例外：页面任何时候都按机型圆角裁，否则转角处露出直角。
                    // alwaysClip 分支不能提前读 visualX()：它的结果是常量圆角，读位移状态只会让
                    // 每页的内层图层在整段转场里每帧失效重设裁剪（系统样式下白白拖慢转场）。
                    if (alwaysClip) {
                        applyPageCorner(1f, cornerRadiusDp)
                    } else {
                        val x = visualX()
                        if (x > 0f) {
                            applyPageCorner(x / cornerRampPx, cornerRadiusDp)
                        } else {
                            shape = RectangleShape
                            clip = false
                        }
                    }
                },
            propagateMinConstraints = true,
        ) {
            content()
        }

        // 压暗层：盖住整个页面槽位（不跟着位移走——跟位移会在页边留出一条没压暗的亮边，
        // 看起来就是一条突兀的竖缝）。转场结束后位移归零，alpha 自然回到 0。
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    val x = visualX()
                    if (x < 0f && size.width > 0f) {
                        val covered = (-x / (size.width * UnderPageTravel)).coerceIn(0f, 1f)
                        drawRect(Color.Black, alpha = scrimAlpha * easeCornerProgress(covered))
                    }
                },
        )
    }
}

private fun easeCornerProgress(raw: Float): Float {
    val p = raw.coerceIn(0f, 1f)
    return p * p * (3f - 2f * p)
}
