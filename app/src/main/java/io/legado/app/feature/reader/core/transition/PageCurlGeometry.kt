package io.legado.app.feature.reader.core.transition

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/** 页面像素坐标系下的一个点（原点在画布左上角，单位与 Canvas 尺寸一致）。 */
data class CurlPoint(val x: Float, val y: Float) {
    /**
     * 坐标是否可用。折页算法里有除法与直线求交，退化情形（页宽为 0、两直线近乎平行、
     * 触点被夹到边界）可能算出 NaN / Inf，绘制前必须先过滤掉这些帧。
     */
    val isFinite: Boolean get() = x.isFinite() && y.isFinite()
}

/**
 * 折页背面（被翻起的纸背）所使用的仿射变换分量。
 *
 * 这些值按 2x3 矩阵形式写入 Compose `Matrix.values`：
 * `[scaleX skewX translateX; skewY scaleY translateY]`。
 * 它们并非「缩放 + 斜切」，而是「关于折缝直线做镜像」的线性部分
 * （见 PageCurlGeometry 中的 mirror 计算），行列式恒为 -1，所以纸背上的文字是反的，
 * 与真实纸张翻起的观感一致。
 */
data class CurlMirror(
    val scaleX: Float,
    val skewX: Float,
    val skewY: Float,
    val scaleY: Float,
    val translateX: Float,
    val translateY: Float,
)

/**
 * 一帧完整的折页几何结果，供绘制层直接消费（见 `ReaderCurlRenderPaths.update`）。
 *
 * 命名沿用原版 SimulationPageDelegate 的变量名：
 * - [touch]：手指位置（可能已被夹取或修正到页内/页外）
 * - [corner]：被掀起的那个角，四个角之一
 * - [control1] / [control2]：折缝两条贝塞尔曲线的控制点
 * - [start1] / [start2]：两条贝塞尔曲线的起点（贴在角所在的两条边上）
 * - [end1] / [end2]：两条贝塞尔曲线与折缝直线的交点，即折页的可见边缘终点
 * - [vertex1] / [vertex2]：贝塞尔曲线的中点，用来估算折页的「厚度」，也是阴影的定位参考
 * - [degrees]：折缝相对水平方向的旋转角，阴影矩形绕 [start1] 旋转这个角度
 * - [touchToCornerDistance]：触点与角的距离，阴影宽度等视觉量按它等比缩放
 * - [mirror]：纸背的镜像变换
 */
data class PageCurlFrame(
    val touch: CurlPoint,
    val corner: CurlPoint,
    val control1: CurlPoint,
    val control2: CurlPoint,
    val start1: CurlPoint,
    val start2: CurlPoint,
    val end1: CurlPoint,
    val end2: CurlPoint,
    val vertex1: CurlPoint,
    val vertex2: CurlPoint,
    val degrees: Float,
    val touchToCornerDistance: Float,
    val mirror: CurlMirror,
) {
    /** 全部点位都有限才可绘制；任一 NaN/Inf 都会让 Path/Matrix 失效并渲染出整屏异常。 */
    val isValid: Boolean get() = listOf(
        touch, corner, control1, control2, start1, start2, end1, end2, vertex1, vertex2,
    ).all(CurlPoint::isFinite)
}

/**
 * 折页三道阴影的峰值颜色。渐变结构与色相沿用原版 GradientDrawable
 * （0xFF111111 / 0x80111111 / 0xB0333333），峰值 alpha 整体按约六成调轻：
 * 全不透明的折缝黑边是"阴影偏重"观感的主要来源。
 * 3.27.67 在此基础上再降约 25%（0x99→0x73 / 0x4D→0x3A / 0x73→0x56），
 * 阴影只用来交代折页的体积，不应在正文上压出一块灰。
 * 3.27.88 三道阴影再削弱 15%（0x73→0x62 / 0x3A→0x31 / 0x56→0x49）。
 */
object ReaderCurlVisualPolicy {
    /** 纸背阴影（折起的那一面朝向读者的投影）峰值色，原版为全不透明 0xFF111111。 */
    val backShadowDarkArgb: Int = 0x62111111.toInt()

    /** 正面折页边缘的水平阴影峰值色，原版 0x80111111。 */
    val frontShadowDarkArgb: Int = 0x31111111.toInt()

    /** 折缝（两页贴合处）的阴影峰值色，原版 0xB0333333，色相偏灰以区别于折页阴影。 */
    val folderShadowDarkArgb: Int = 0x49333333.toInt()

    /**
     * 纸背（镜像的当前页）内容的不透明度。折起的那一面是纸的背面，
     * 内容应比正面淡一层；纸背底色仍按背景色不透明铺满，因此只淡内容、
     * 下层当前页不会透上来（避免正文重影）。
     *
     * 3.27.66 由 0.85 下调到 0.42（约降一半）：纸背文字过实会让折起的纸看起来像
     * 第二页正文而不是「纸的背面」，压淡后折页的层次更干净。
     * 3.27.88 再降低 15%：0.42 → 0.357。
     */
    val backContentAlpha: Float = 0.357f

    /**
     * 纸背阴影宽度相对「触点—被掀角距离」的比例系数（分母）。
     *
     * 分母越小阴影越宽：3.27.66 由 4 改为 3（宽度 +33%），同样的峰值 alpha 摊在更宽的
     * 渐变上，折页边缘的过渡更柔和，不再像一条硬黑边。
     */
    const val BACK_SHADOW_WIDTH_DIVISOR: Float = 3f
}

/**
 * 仿真折页的触点策略：把「手指 / 动画进度」映射成折页算法所需的触点坐标。
 *
 * 这些映射并非随手取值，而是逐条对齐旧版 View 实现（SimulationPageDelegate +
 * 各挡位翻页动画），保证 Compose 版的手感与旧版一致；因此下面多处出现
 * 1f / 页高、页宽的 90%、1/3 与 2/3 分界等「魔法数」，改动前请先看对应单测。
 */
object ReaderCurlTouchPolicy {
    /**
     * 收尾下限占基准的比例。
     *
     * 下限跟着基准走而不是写死 90ms：写死会让快速挡的短距离收尾慢得不成比例
     * （90 / 240 = 37%，而 90 / 540 只有 17%），换挡就不再是「整体快慢」。
     * 3.27.66 起基准为 300ms，下限即 75ms；四档整体同比加快约 20%。
     */
    private const val MIN_SETTLE_FRACTION = .25f

    /**
     * 仿真折页收尾时长：按剩余折页距离折算到 [baseDurationMillis]（由当前挡位给定，
     * 见 [ReaderPageTurnSpeed]）。
     *
     * @param currentX 当前折页边缘的 X
     * @param targetX 收尾目标 X（通常在页外，见 settledX）
     * @param pageWidth 页宽，作为「一整段折页行程」的基准
     */
    fun settleDurationMillis(
        currentX: Float,
        targetX: Float,
        pageWidth: Float,
        baseDurationMillis: Int = ReaderPageTurnSpeed.BASE_DURATION_MILLIS,
    ): Int {
        if (pageWidth <= 0f || baseDurationMillis <= 0) return 0
        val distance = abs(targetX - currentX)
        if (distance < .01f) return 0
        // 过去一两像素的收尾行程会被折算成 0ms，页面在 Compose 呈现最终折页帧之前就被提交。
        val minDurationMillis = (baseDurationMillis * MIN_SETTLE_FRACTION).toInt().coerceAtLeast(1)
        return (baseDurationMillis * distance / pageWidth).toInt().coerceAtLeast(minDurationMillis)
    }

    /**
     * 横向拖拽捕获后，让第一帧可见折页与锁定的角保持一点距离。
     *
     * 这样折页会以一次小而确定的「吸附」进入可绘制的折叠状态，而不是在手指仍停在
     * 页边时就让贝塞尔控制点塌缩到退化位置。
     *
     * @param snapFraction 初始折页偏离角的距离，占页宽比例
     */
    fun dragX(
        direction: ReaderTurnDirection,
        rawX: Float,
        pageWidth: Float,  // 页宽
        snapFraction: Float = .04f,  // 4% 页宽
    ): Float {
        if (pageWidth <= 0f) return rawX
        val inset = (pageWidth * snapFraction).coerceAtLeast(1f)
        return when (direction) {
            ReaderTurnDirection.PREVIOUS -> rawX.coerceIn(inset, pageWidth)
            ReaderTurnDirection.NEXT -> rawX.coerceIn(0f, pageWidth - inset)
        }
    }

    /**
     * 把折页从角的位置插值展开到目标触点，让进入的新页不会「啪」地整块弹出。
     *
     * @param revealProgress 0 = 仍贴在角上（折页尚未展开），1 = 到达目标触点
     */
    fun revealX(
        direction: ReaderTurnDirection,
        targetX: Float,
        pageWidth: Float,
        revealProgress: Float,
    ): Float {
        if (pageWidth <= 0f) return targetX
        val cornerX = if (direction == ReaderTurnDirection.NEXT) pageWidth else 0f
        val progress = revealProgress.coerceIn(0f, 1f)
        return cornerX + (targetX - cornerX) * progress
    }

    /** 程序化翻页（点击 / 按键）的触点 X：上一页从左边 0 起手，下一页落在 90% 页宽。 */
    fun programmaticX(
        direction: ReaderTurnDirection,
        pageWidth: Float,
    ): Float = when (direction) {
        ReaderTurnDirection.PREVIOUS -> 0f
        ReaderTurnDirection.NEXT -> pageWidth * .9f
    }

    /** 收尾动画终点：提交翻页时把折页整个送出屏幕，取消时回到起始边。 */
    fun settledX(
        direction: ReaderTurnDirection,
        committed: Boolean,
        pageWidth: Float,
    ): Float = when (direction) {
        ReaderTurnDirection.PREVIOUS -> if (committed) pageWidth else -pageWidth
        ReaderTurnDirection.NEXT -> if (committed) -pageWidth else pageWidth
    }

    /**
     * 被掀角点的 Y 坐标。
     *
     * 上一页总是掀右下角；下一页按触点在上/下半屏决定掀右上角还是右下角。
     */
    fun cornerY(
        direction: ReaderTurnDirection,
        capturedY: Float,
        pageHeight: Float,
    ): Float = when (direction) {
        ReaderTurnDirection.PREVIOUS -> pageHeight
        ReaderTurnDirection.NEXT -> if (capturedY <= pageHeight / 2f) 0f else pageHeight
    }

    /** 收尾时的角 Y：贴到上下边缘内侧 1px，避免 0 值让贝塞尔退化。 */
    fun settledY(cornerY: Float, pageHeight: Float): Float =
        if (cornerY <= pageHeight / 2f) 1f else pageHeight

    /**
     * 拖拽中的触点 Y。
     *
     * 上一页固定掀下角；下一页在中间三分之一区域会「跳」到最近的上/下边缘，
     * 这正是旧版的手感：手指在中段轻微移动即可让折角贴边，避免折页角度歪斜。
     */
    fun dragY(
        direction: ReaderTurnDirection,
        capturedY: Float,
        currentY: Float,
        pageHeight: Float,
    ): Float {
        if (pageHeight <= 0f) return currentY
        if (direction == ReaderTurnDirection.PREVIOUS) return pageHeight
        return when {
            capturedY > pageHeight / 3f && capturedY < pageHeight / 2f -> 1f
            capturedY >= pageHeight / 2f && capturedY < pageHeight * 2f / 3f -> pageHeight
            else -> currentY
        }
    }

    /** 程序化翻页的触点 Y：上一页掀下角，下一页按源页位置掀 90% 处或顶边内侧 1px。 */
    fun programmaticY(
        direction: ReaderTurnDirection,
        sourceY: Float,
        pageHeight: Float,
    ): Float = when (direction) {
        ReaderTurnDirection.PREVIOUS -> pageHeight
        ReaderTurnDirection.NEXT -> if (sourceY > pageHeight / 2f) pageHeight * .9f else 1f
    }
}

/**
 * 纯折页几何：把「触点 + 被掀的角」换算成一帧可绘制的贝塞尔折页。
 *
 * 移植自旧版成熟实现 SimulationPageDelegate（calcPoints / getCross / getMirror），
 * 不含任何 Android 依赖，因此可以在 JVM 单测里直接验证（见 `PageCurlGeometryTest`）。
 *
 * 几何直觉：折页是「把纸沿折缝对折」的结果，所以折缝由两条二次贝塞尔曲线围出，
 * 纸背内容则通过关于折缝的镜像变换绘制。
 */
object PageCurlGeometry {
    /**
     * 计算一帧折页几何。
     *
     * @param width 画布宽度（像素），与 [height] 任一非正数时直接返回 null
     * @param height 画布高度（像素）
     * @param inputX 触点 X；允许超出 `[0, width]`（收尾动画会把折页送出页外）
     * @param inputY 触点 Y
     * @param lockedCorner 锁定的被掀角；为 null 时按触点落在哪个象限自动选取
     * @return 合法的一帧，或几何退化时返回 null（调用方需保留底页兜底）
     */
    fun calculate(
        width: Float,
        height: Float,
        inputX: Float,
        inputY: Float,
        lockedCorner: CurlPoint? = null,
    ): PageCurlFrame? {
        if (width <= 0f || height <= 0f) return null
        // 未锁定时：触点所在象限的角被掀起。
        val corner = lockedCorner ?: CurlPoint(
            if (inputX <= width / 2f) 0f else width,
            if (inputY <= height / 2f) 0f else height,
        )
        // 收尾动画把触点送出页外让折页连同阴影滑出屏幕；页外触点保持原值走原始
        // 贝塞尔计算（对照原版 calcPoints 仅在触点页内时做收拢修正），页内仍收敛
        // 到 .1f 边界避免 0 值退化。
        var touch = CurlPoint(
            if (inputX < 0f || inputX > width) inputX else inputX.coerceIn(.1f, width - .1f),
            inputY.coerceIn(.1f, height - .1f),
        )
        // 由「角—触点」的中点与法向距离推出两条贝塞尔曲线的控制点。
        fun controls(point: CurlPoint): Pair<CurlPoint, CurlPoint> {
            val middleX = (point.x + corner.x) / 2f
            val middleY = (point.y + corner.y) / 2f
            // dx/dy 的极小值兜底：中点与角重合时公式会除以 0。
            val dx = (corner.x - middleX).takeUnless { abs(it) < .0001f } ?: .0001f
            val dy = (corner.y - middleY).takeUnless { abs(it) < .0001f } ?: .1f
            return CurlPoint(middleX - (corner.y - middleY) * (corner.y - middleY) / dx, corner.y) to
                CurlPoint(corner.x, middleY - (corner.x - middleX) * (corner.x - middleX) / dy)
        }
        var (control1, control2) = controls(touch)
        var start1 = CurlPoint(control1.x - (corner.x - control1.x) / 2f, corner.y)
        // 触点仍在页内、但贝塞尔起点被甩出页外时，按原版公式把触点收拢回页内，
        // 否则折页会从屏幕外凭空出现。页外触点（收尾阶段）不做此修正。
        if (touch.x > 0f && touch.x < width && start1.x !in 0f..width) {
            if (start1.x < 0f) start1 = CurlPoint(width - start1.x, start1.y)
            val f1 = abs(corner.x - touch.x).coerceAtLeast(.1f)
            val f2 = width * f1 / start1.x
            val adjustedX = abs(corner.x - f2)
            val f3 = abs(corner.x - adjustedX) * abs(corner.y - touch.y) / f1
            touch = CurlPoint(adjustedX, abs(corner.y - f3))
            val controls = controls(touch)
            control1 = controls.first
            control2 = controls.second
            start1 = CurlPoint(control1.x - (corner.x - control1.x) / 2f, corner.y)
        }
        val start2 = CurlPoint(corner.x, control2.y - (corner.y - control2.y) / 2f)
        // 两条贝塞尔曲线的终点＝与折缝直线的交点；平行等退化情形返回 null。
        val end1 = cross(touch, control1, start1, start2) ?: return null
        val end2 = cross(touch, control2, start1, start2) ?: return null
        // 曲线中点（t = 0.5）作为折页「厚度」与阴影定位的参考点。
        val vertex1 = CurlPoint((start1.x + 2f * control1.x + end1.x) / 4f, (2f * control1.y + start1.y + end1.y) / 4f)
        val vertex2 = CurlPoint((start2.x + 2f * control2.x + end2.x) / 4f, (2f * control2.y + start2.y + end2.y) / 4f)
        // 触点与角的直线距离：阴影宽度等视觉量按它等比缩放。
        val distance = hypot((touch.x - corner.x).toDouble(), (touch.y - corner.y).toDouble()).toFloat()
        // 折缝的倾角：由控制点到角的两个分量求 atan2，阴影矩形据此绕 start1 旋转。
        val degrees = (atan2((control1.x - corner.x).toDouble(), (control2.y - corner.y).toDouble()) * 180.0 / PI).toFloat()
        val mirror = mirror(corner, control1, control2)
        return PageCurlFrame(touch, corner, control1, control2, start1, start2, end1, end2, vertex1, vertex2, degrees, distance, mirror).takeIf(PageCurlFrame::isValid)
    }

    /** 求两条直线（p1→p2 与 p3→p4）的交点；近似垂直或平行等退化情形返回 null。 */
    private fun cross(p1: CurlPoint, p2: CurlPoint, p3: CurlPoint, p4: CurlPoint): CurlPoint? {
        val dx1 = p2.x - p1.x
        val dx2 = p4.x - p3.x
        if (abs(dx1) < .0001f || abs(dx2) < .0001f) return null
        val a1 = (p2.y - p1.y) / dx1
        val b1 = p1.y - a1 * p1.x
        val a2 = (p4.y - p3.y) / dx2
        val b2 = p3.y - a2 * p3.x
        if (abs(a1 - a2) < .0001f) return null
        val x = (b2 - b1) / (a1 - a2)
        return CurlPoint(x, a1 * x + b1)
    }

    /**
     * 关于折缝直线的镜像变换（供纸背使用）。
     *
     * 折缝方向由 (corner.x - c1.x, c2.y - corner.y) 归一化得到单位向量 (f8, f9)，
     * 二维中关于过原点、方向为 (f8, f9) 的直线的镜像矩阵即
     * `[1-2f9², 2f8f9; 2f8f9, 1-2f8²]`；再补上把 c1 固定住的平移量，
     * 使纸背与被翻起的那一页在折缝处严丝合缝。行列式恒为 -1（见单测）。
     */
    private fun mirror(corner: CurlPoint, c1: CurlPoint, c2: CurlPoint): CurlMirror {
        val distance = hypot((corner.x - c1.x).toDouble(), (c2.y - corner.y).toDouble()).toFloat().coerceAtLeast(.0001f)
        val f8 = (corner.x - c1.x) / distance
        val f9 = (c2.y - corner.y) / distance
        val sx = 1f - 2f * f9 * f9
        val skew = 2f * f8 * f9
        val sy = 1f - 2f * f8 * f8
        return CurlMirror(sx, skew, skew, sy, c1.x - (sx * c1.x + skew * c1.y), c1.y - (skew * c1.x + sy * c1.y))
    }
}