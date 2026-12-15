package io.legado.app.feature.reader.core.transition

import io.legado.app.feature.reader.core.model.ReaderPageId
import kotlin.math.abs
import kotlin.math.hypot

enum class ReaderTransitionMode {
    COVER,
    SLIDE,
    SIMULATION,
    IOS_CURL,
    SCROLL,
    FADE,
    NONE,
    GOOGLE_CURL,
    PARALLAX,
    /**
     * 水波纹：以触点为中心扩散，一圈圈波前把目标页推出来。
     */
    WATER_RIPPLE;

    companion object {
        fun fromPageAnim(value: Int): ReaderTransitionMode = when (value) {
            0 -> COVER
            1 -> SLIDE
            2 -> SIMULATION
            3 -> SCROLL
            4 -> FADE
            6 -> IOS_CURL
            7 -> GOOGLE_CURL
            8 -> PARALLAX
            9 -> WATER_RIPPLE
            else -> NONE
        }
    }
}

enum class ReaderTurnDirection { PREVIOUS, NEXT }

object ReaderCoverShadowPolicy {
    const val colorArgb: Int = 0x30111111
    const val widthDp: Float = 36f

    /** The cover shadow fades rightward from the moving page's trailing edge. */
    fun edgePx(direction: ReaderTurnDirection, displayOffsetPx: Float, pageWidthPx: Float): Float =
        when (direction) {
            ReaderTurnDirection.PREVIOUS -> displayOffsetPx
            ReaderTurnDirection.NEXT -> pageWidthPx + displayOffsetPx
        }
}

/** The lower sheet travels at 22% of the upper sheet's distance. */
object ReaderParallaxPolicy {
    const val movementFraction: Float = .22f
    const val shadowWidthDp: Float = 18f
    const val shadowColorArgb: Int = 0x55000000

    fun shadowFade(direction: ReaderTurnDirection, progress: Float, pageWidthPx: Float, shadowWidthPx: Float): Float {
        if (progress <= 0f || progress >= 1f || shadowWidthPx <= 0f) return 0f
        val movingFraction = if (direction == ReaderTurnDirection.NEXT) 1f - progress else progress
        return (pageWidthPx * movingFraction / shadowWidthPx).coerceIn(0f, 1f)
    }
}

/**
 * 水波纹翻页的波前几何（纯函数，画布只负责按半径画圆和描边）。
 *
 * 主波前从触点扩到「刚好盖住整页」，用来揭示目标页；波前之后跟两圈半径更小的
 * 同心波，像水面上一圈圈往外推的涟漪，让边界不只是一个大圆边。
 */
object ReaderWaterRipplePolicy {
    /** 主波前之后跟的同心波圈数。 */
    const val trailRings: Int = 2

    /** 每往外一圈，半径相对主波前缩小多少。 */
    const val trailStep: Float = 0.12f

    /** 主波前（波峰）描边透明度。 */
    const val crestAlpha: Float = 0.34f

    /** 拖尾波圈的描边透明度。 */
    const val trailAlpha: Float = 0.16f

    /** 波峰描边宽度（dp）。 */
    const val crestWidthDp: Float = 1.6f

    /** 触点离四角最远的距离：主波前扩到这个半径时整页都被盖住。 */
    fun farthestRadius(
        centerX: Float,
        centerY: Float,
        pageWidthPx: Float,
        pageHeightPx: Float,
    ): Float = maxOf(
        hypot(centerX, centerY),
        hypot(pageWidthPx - centerX, centerY),
        hypot(centerX, pageHeightPx - centerY),
        hypot(pageWidthPx - centerX, pageHeightPx - centerY),
    )

    /** 第 [index] 圈拖尾波相对主波前的半径比例（index 从 1 开始）。 */
    fun trailFraction(index: Int): Float =
        (1f - trailStep * index).coerceAtLeast(0.1f)

    /** 拖尾波圈随主波前一起变淡：快盖满整页时收掉，避免残圈。 */
    fun trailFade(progress: Float): Float =
        (1f - (progress * progress)).coerceIn(0f, 1f)
}

object ReaderProgrammaticTurnPolicy {
    /** Legacy PageDelegate.keyTurnPage ignores keys while a page animation is running. */
    fun shouldAccept(animationRunning: Boolean): Boolean = !animationRunning
}

/**
 * 已提交翻页的"保留帧"何时释放。
 *
 * 翻页提交后宿主当帧就返回新窗口，但组合要等下一帧，因此在这之间必须保留上一帧的位移与
 * 过渡状态，否则旧页会闪回原位（快速连翻时尤其明显）。
 *
 * 只在两种情况下释放：
 * ① 组合出来的正是已提交的新页（正常路径）；
 * ② 组合出来的窗口既不是已提交页、也不是提交前那一页（重新排版 / 外部跳转 / 边界情况
 *    导致换窗结果与本次翻页不一致）。少了 ②，[committedPageId] 会永远等不到命中，
 *    画布就永久停在提交后的偏移状态，之后任何手势都复位不了。
 */
object ReaderCommittedTurnPolicy {
    fun shouldRelease(
        composedPageId: ReaderPageId,
        committedPageId: ReaderPageId?,
        committedOriginPageId: ReaderPageId?,
    ): Boolean {
        if (committedPageId == null) return false
        if (composedPageId == committedPageId) return true
        // 没有 origin（提交时拿不到当前页）时不做猜测，只按命中释放，避免丢掉保留帧。
        return committedOriginPageId != null && composedPageId != committedOriginPageId
    }
}

data class ReaderPageTransition(
    val direction: ReaderTurnDirection? = null,
    val offsetPx: Float = 0f,
    val pageExtentPx: Float = 0f,
    val dragging: Boolean = false,
) {
    val progress: Float
        get() = if (pageExtentPx <= 0f) 0f else (abs(offsetPx) / pageExtentPx).coerceIn(0f, 1f)
}

data class ReaderTransitionDecision(
    val targetOffsetPx: Float,
    val commit: Boolean,
)

/** Direction is captured at touch-slop, while visible displacement starts at that capture point. */
data class ReaderHorizontalDrag(
    val originPx: Float,
    val direction: ReaderTurnDirection,
) {
    fun transition(
        totalDeltaPx: Float,
        pageExtentPx: Float,
        hasPrevious: Boolean,
        hasNext: Boolean,
    ): ReaderPageTransition = ReaderPageTransitionPolicy.drag(
        deltaPx = totalDeltaPx - originPx,
        pageExtentPx = pageExtentPx,
        hasPrevious = hasPrevious,
        hasNext = hasNext,
        lockedDirection = direction,
    )

    companion object {
        fun capture(totalDeltaPx: Float): ReaderHorizontalDrag? = when {
            totalDeltaPx > 0f -> ReaderHorizontalDrag(totalDeltaPx, ReaderTurnDirection.PREVIOUS)
            totalDeltaPx < 0f -> ReaderHorizontalDrag(totalDeltaPx, ReaderTurnDirection.NEXT)
            else -> null
        }

    }
}

object ReaderPageTransitionPolicy {
    /** Keep the final animation frame until the committed page owns the composed window. */
    fun forComposedWindow(
        transition: ReaderPageTransition,
        composedCurrentPageId: ReaderPageId,
        committedPageId: ReaderPageId?,
    ): ReaderPageTransition = if (composedCurrentPageId == committedPageId) {
        ReaderPageTransition()
    } else transition

    /**
     * 翻页收尾动画的基准时长，取全动画共用的 [ReaderPageTurnSpeed.BASE_DURATION_MILLIS]。
     *
     * 点击与外部按键（音量键 / 媒体键 / 空格 / D-pad）在画布层已合并到同一条收尾路径
     * （`externalPageTurns -> dispatchTapAction -> tapPageTurn`），因此两者共用这一个基准；
     * 旧 View 中按键固定 100ms 的独立档位随之消失。
     */
    private const val BASE_DURATION_MILLIS = ReaderPageTurnSpeed.BASE_DURATION_MILLIS

    fun settleDurationMillis(
        mode: ReaderTransitionMode,
        currentOffsetPx: Float,
        targetOffsetPx: Float,
        pageExtentPx: Float,
        baseDurationMillis: Int = BASE_DURATION_MILLIS,
    ): Int {
        if (pageExtentPx <= 0f || baseDurationMillis <= 0 || currentOffsetPx == targetOffsetPx) return 0
        // FadePageDelegate animates its normalized alpha for the full configured duration.
        // Horizontal/curl delegates scale duration by their remaining scroll distance.
        // 水波纹的揭示进度同样按整段时长走完，避免收尾只剩半圈时动画被压缩。
        return if (
            mode == ReaderTransitionMode.FADE ||
            mode == ReaderTransitionMode.WATER_RIPPLE
        ) {
            baseDurationMillis
        } else {
            settleDurationMillis(currentOffsetPx, targetOffsetPx, pageExtentPx, baseDurationMillis)
        }
    }

    fun settleDurationMillis(
        currentOffsetPx: Float,
        targetOffsetPx: Float,
        pageExtentPx: Float,
        baseDurationMillis: Int = BASE_DURATION_MILLIS,
    ): Int {
        if (pageExtentPx <= 0f || baseDurationMillis <= 0) return 0
        return (baseDurationMillis * abs(targetOffsetPx - currentOffsetPx) / pageExtentPx)
            .toInt().coerceIn(0, baseDurationMillis)
    }

    fun drag(
        deltaPx: Float,
        pageExtentPx: Float,
        hasPrevious: Boolean,
        hasNext: Boolean,
        lockedDirection: ReaderTurnDirection? = null,
    ): ReaderPageTransition {
        if (pageExtentPx <= 0f || (deltaPx == 0f && lockedDirection == null)) return ReaderPageTransition(pageExtentPx = pageExtentPx)
        val direction = lockedDirection ?: if (deltaPx > 0f) ReaderTurnDirection.PREVIOUS else ReaderTurnDirection.NEXT
        val available = if (direction == ReaderTurnDirection.PREVIOUS) hasPrevious else hasNext
        return ReaderPageTransition(
            direction = direction,
            offsetPx = if (!available) 0f else when (direction) {
                ReaderTurnDirection.PREVIOUS -> deltaPx.coerceIn(0f, pageExtentPx)
                ReaderTurnDirection.NEXT -> deltaPx.coerceIn(-pageExtentPx, 0f)
            },
            pageExtentPx = pageExtentPx,
            dragging = available,
        )
    }

    fun release(
        transition: ReaderPageTransition,
        velocityPxPerSecond: Float,
        commitProgress: Float = 0.35f,
        flingVelocityPxPerSecond: Float = 900f,
        cancelled: Boolean = false,
        lastDragDeltaPx: Float? = null,
    ): ReaderTransitionDecision {
        val direction = transition.direction
            ?: return ReaderTransitionDecision(targetOffsetPx = 0f, commit = false)
        val velocityCommits = when (direction) {
            ReaderTurnDirection.PREVIOUS -> velocityPxPerSecond >= flingVelocityPxPerSecond
            ReaderTurnDirection.NEXT -> velocityPxPerSecond <= -flingVelocityPxPerSecond
        }
        // Horizontal View delegates decide from the final non-zero drag direction.
        val movingForward = lastDragDeltaPx?.takeIf { it != 0f }?.let {
            if (direction == ReaderTurnDirection.NEXT) it < 0f else it > 0f
        }
        val commit = !cancelled && transition.dragging &&
            (movingForward ?: (transition.progress >= commitProgress || velocityCommits))
        val target = if (!commit) 0f else when (direction) {
            ReaderTurnDirection.PREVIOUS -> transition.pageExtentPx
            ReaderTurnDirection.NEXT -> -transition.pageExtentPx
        }
        return ReaderTransitionDecision(targetOffsetPx = target, commit = commit)
    }
}

data class ReaderPageTransform(
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val alpha: Float = 1f,
)

data class ReaderTransitionTransforms(
    val previous: ReaderPageTransform? = null,
    val current: ReaderPageTransform = ReaderPageTransform(),
    val next: ReaderPageTransform? = null,
    val currentOnTop: Boolean = false,
)

fun ReaderPageTransition.transforms(mode: ReaderTransitionMode): ReaderTransitionTransforms {
    val width = pageExtentPx
    return when (direction) {
        ReaderTurnDirection.PREVIOUS -> when (mode) {
            ReaderTransitionMode.FADE -> ReaderTransitionTransforms(
                previous = ReaderPageTransform(alpha = progress),
            )
            // 水波纹：目标页盖在当前页上，由外层按扩散的波前裁剪揭示，这里只声明「谁参与绘制」。
            ReaderTransitionMode.WATER_RIPPLE -> ReaderTransitionTransforms(
                previous = ReaderPageTransform(),
            )
            ReaderTransitionMode.COVER, ReaderTransitionMode.PARALLAX -> ReaderTransitionTransforms(
                previous = ReaderPageTransform(translationX = -width + offsetPx),
                current = ReaderPageTransform(translationX =
                    if (mode == ReaderTransitionMode.PARALLAX) offsetPx * ReaderParallaxPolicy.movementFraction else 0f),
            )
            ReaderTransitionMode.SLIDE -> ReaderTransitionTransforms(
                previous = ReaderPageTransform(translationX = -width + offsetPx),
                current = ReaderPageTransform(translationX = offsetPx),
            )
            else -> ReaderTransitionTransforms()
        }
        ReaderTurnDirection.NEXT -> when (mode) {
            ReaderTransitionMode.FADE -> ReaderTransitionTransforms(
                next = ReaderPageTransform(alpha = progress),
            )
            ReaderTransitionMode.WATER_RIPPLE -> ReaderTransitionTransforms(
                next = ReaderPageTransform(),
            )
            ReaderTransitionMode.COVER, ReaderTransitionMode.PARALLAX -> ReaderTransitionTransforms(
                current = ReaderPageTransform(translationX = offsetPx),
                next = ReaderPageTransform(translationX = if (mode == ReaderTransitionMode.PARALLAX)
                    (width + offsetPx) * ReaderParallaxPolicy.movementFraction else 0f),
                currentOnTop = true,
            )
            ReaderTransitionMode.SLIDE -> ReaderTransitionTransforms(
                current = ReaderPageTransform(translationX = offsetPx),
                next = ReaderPageTransform(translationX = width + offsetPx),
                // SlidePageDelegate draws the destination first, then the current page.
                currentOnTop = true,
            )
            else -> ReaderTransitionTransforms()
        }
        null -> ReaderTransitionTransforms()
    }
}
