package io.legado.app.feature.reader.core.transition

import io.legado.app.feature.reader.core.model.ReaderElement
import io.legado.app.feature.reader.core.model.ReaderPage

/**
 * 平板横屏双页仿真翻页触发策略。
 *
 * 双栏生效且非滚动（由 [doubleColumnActive] 给出）时，「模拟」与「iOS 仿真」升级为中缝双页仿真；
 * 大图/漫画页回退为普通整页卷曲，避免跨页大图被中缝撕开。
 */
object SpreadCurlPolicy {
    /** 允许升级为中缝双页仿真的动画模式。 */
    fun supportsMode(mode: ReaderTransitionMode): Boolean =
        mode == ReaderTransitionMode.SIMULATION || mode == ReaderTransitionMode.IOS_CURL

    /** 双栏下走 iOS 双面卷曲手势与渲染管线的条件（与具体单/双页卷曲面解耦）。 */
    fun usesCurlPipeline(mode: ReaderTransitionMode, doubleColumnActive: Boolean): Boolean =
        mode == ReaderTransitionMode.IOS_CURL ||
            (mode == ReaderTransitionMode.SIMULATION && doubleColumnActive)

    /**
     * 判定某一次翻页手势是否采用中缝双页曲面。结果只在手势 `begin` 时读取一次并锁存到动画会话，
     * 保证单回合内模式不随外部窗口状态变化而中途切换。
     */
    fun shouldUseSpreadTurn(
        mode: ReaderTransitionMode,
        doubleColumnActive: Boolean,
        current: ReaderPage?,
        target: ReaderPage?,
    ): Boolean {
        if (!doubleColumnActive || !supportsMode(mode)) return false
        if (current == null || target == null) return false
        if (isImageDominant(current) || isImageDominant(target)) return false
        return true
    }

    /**
     * 大图主导页（纯图片章/漫画页或跨页大图）识别：仅依赖元素几何，与文字行内小插图区分。
     * 满足任一条件即视为大图页：
     * 1. 非行内独立图片高度超过正文区域高度的 60%，且图片面积超过整页面积的 25%；
     * 2. 非行内独立图片宽度超过 0.62 倍页宽（明显大于单栏栏宽，横跨中缝），不限面积占比。
     */
    fun isImageDominant(page: ReaderPage): Boolean {
        val contentHeight = (page.contentBottomPx - page.contentTopPx).coerceAtLeast(1f)
        val pageArea = (page.widthPx.toFloat() * page.heightPx.toFloat()).coerceAtLeast(1f)
        val images = page.elements.filterIsInstance<ReaderElement.Image>().filter { !it.inline }
        if (images.isEmpty()) return false
        return images.any { image ->
            val w = image.bounds.width
            val h = image.bounds.height
            val areaRatio = (w * h) / pageArea
            val tallBlock = h > contentHeight * 0.6f && areaRatio > 0.25f
            val wideAcrossColumns = w > page.widthPx * 0.62f
            tallBlock || wideAcrossColumns
        }
    }
}
