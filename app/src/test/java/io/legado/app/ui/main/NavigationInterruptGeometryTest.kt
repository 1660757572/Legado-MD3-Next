package io.legado.app.ui.main

import android.app.Application
import io.legado.app.domain.model.settings.NavigationAnimationStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 打断转场的几何测试。
 *
 * 这里钉住的是用户报的「快速打断后，下一次动画会向左移」：
 * 打断那一刻接管层必须从**页面真实所在的位置**接着走，而不是从估算出来的位置走。
 * 位置一旦估偏，页面就会先跳一下再继续——这就是「向左移」。
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class NavigationInterruptGeometryTest {

    private val width = 1080f
    private val travel = width * 0.25f
    private val styles = listOf(
        NavigationAnimationStyle.Default,
        NavigationAnimationStyle.Miuix,
        NavigationAnimationStyle.Mochi,
        NavigationAnimationStyle.Scale,
        NavigationAnimationStyle.System,
    )

    @Before
    fun resetClock() {
        NavigationTransitionClock.reset()
    }

    private fun geometry(
        style: NavigationAnimationStyle,
        forward: Boolean,
        durationScale: Float = 1f,
    ) = navigationTransitionGeometry(
        style = style,
        forward = forward,
        widthPx = width,
        durationScale = durationScale,
        curveEasing = NavigationMotionEasing,
    )

    /**
     * 默认样式的兜底动画跑的是 [NAV_SLIDE_DURATION_MILLIS]，时钟必须记同一个时长。
     *
     * 早先把这里错记成 300ms（[ScaleDurationMillis]），于是时钟比真实动画短 260ms：
     * 这段时间里的打断**根本识别不出来**，AnimatedContent 的位移通道从起点重算，
     * 页面直接跳回起点；就算识别出来，进度也估大了，页面被放到偏左的位置。
     */
    @Test
    fun defaultStyleUsesTheRealFallbackDuration() {
        val geometry = geometry(NavigationAnimationStyle.Default, forward = true)
        assertEquals(NAV_SLIDE_DURATION_MILLIS.toLong(), geometry.durationMillis)
        assertTrue(geometry.durationMillis > 300L)
    }

    /** 动画还在跑就必须判定为「还在跑」，否则打断会被当成普通转场。 */
    @Test
    fun clockKeepsReportingRunningUntilTheAnimationEnds() {
        NavigationTransitionClock.reset()
        val start = 10_000L
        NavigationTransitionClock.record(
            geometry(NavigationAnimationStyle.Default, forward = true),
            now = start,
        )
        assertTrue(NavigationTransitionClock.isRunning(start + 400))
        assertTrue(NavigationTransitionClock.isRunning(start + 500))
        assertFalse(NavigationTransitionClock.isRunning(start + NAV_SLIDE_DURATION_MILLIS + 1))
    }

    /** 进度必须按真实时长算：估大了页面就会被放到偏左的位置。 */
    @Test
    fun estimatedProgressMatchesTheRealAnimation() {
        NavigationTransitionClock.reset()
        val start = 20_000L
        NavigationTransitionClock.record(
            geometry(NavigationAnimationStyle.Default, forward = true),
            now = start,
        )
        val elapsed = 200L
        val (enterX, exitX) = NavigationTransitionClock.positionsAt(start + elapsed)!!
        val trueProgress = NavigationMotionEasing.transform(elapsed / NAV_SLIDE_DURATION_MILLIS.toFloat())
        // 进入页从 +W 滑到 0；离场页从 0 滑到 -0.25W。
        assertEquals(width * (1f - trueProgress), enterX, 1f)
        assertEquals(-travel * trueProgress, exitX, 1f)
        // 旧实现按 300ms 算进度：进入页的起点会偏出几十像素，页面在打断瞬间先跳一下。
        val wrongProgress = NavigationMotionEasing.transform(elapsed / 300f)
        val positionError = width * (wrongProgress - trueProgress)
        assertTrue("位置误差 ${positionError}px 应该肉眼可见", positionError > 20f)
    }

    /** 推入方向四个样式的几何一致：新页从右侧进来，下层页左移 1/4 屏。 */
    @Test
    fun pushGeometryIsConsistentAcrossStyles() {
        styles.forEach { style ->
            val geometry = geometry(style, forward = true)
            assertEquals(style.name, width, geometry.enterFrom, 0.5f)
            assertEquals(style.name, 0f, geometry.enterTo, 0.5f)
            assertEquals(style.name, 0f, geometry.exitFrom, 0.5f)
            assertEquals(style.name, -travel, geometry.exitTo, 0.5f)
        }
    }

    /**
     * 返回方向的几何按样式区分：
     * - miuix / system：上层页向右滑出画面；
     * - mochi：上层页原地缩小淡出（x 不动）；
     * - scale：下层页原地不动，上层页向右滑出。
     */
    @Test
    fun returnGeometryFollowsEachStyle() {
        val miuix = geometry(NavigationAnimationStyle.Miuix, forward = false)
        assertEquals(-travel, miuix.enterFrom, 0.5f)
        assertEquals(width, miuix.exitTo, 0.5f)

        val system = geometry(NavigationAnimationStyle.System, forward = false)
        assertEquals(-travel, system.enterFrom, 0.5f)
        assertEquals(width, system.exitTo, 0.5f)

        val mochi = geometry(NavigationAnimationStyle.Mochi, forward = false)
        assertEquals(-travel, mochi.enterFrom, 0.5f)
        assertEquals(0f, mochi.exitFrom, 0.5f)
        assertEquals(0f, mochi.exitTo, 0.5f)

        val scale = geometry(NavigationAnimationStyle.Scale, forward = false)
        assertEquals(0f, scale.enterFrom, 0.5f)
        assertEquals(width, scale.exitTo, 0.5f)
    }

    /**
     * 核心不变量：打断时接管层的起点必须等于页面当时真实所在的 x。
     *
     * 前进与返回会交换两个页面的身份——上一段的「进入页」就是这一段的「离场页」。
     * 只要这一步接错，页面就会在打断的瞬间跳位。
     */
    @Test
    fun takeoverStartsExactlyWhereThePagesActuallyAre() {
        styles.forEach { style ->
            listOf(true, false).forEach { previousForward ->
                listOf(40L, 120L, 260L, 420L).forEach { elapsed ->
                    NavigationTransitionClock.reset()
                    val start = 30_000L
                    val previous = geometry(style, previousForward)
                    NavigationTransitionClock.record(previous, now = start)
                    val (previousEnterX, previousExitX) =
                        NavigationTransitionClock.positionsAt(start + elapsed)!!
                    val forward = !previousForward
                    val plan = interruptSlidePlan(
                        forward = forward,
                        previousEnterX = previousEnterX,
                        previousExitX = previousExitX,
                        widthPx = width,
                        enterKey = "enter",
                        exitKey = "exit",
                    )
                    val label = "${style.name}/prev=$previousForward/t=$elapsed"
                    // 新的离场页 = 上一段的进入页；新的进入页 = 上一段的离场页。
                    assertEquals(label, previousEnterX, plan.exitFrom, 0.5f)
                    assertEquals(label, previousExitX, plan.enterFrom, 0.5f)
                }
            }
        }
    }

    /** 终点：返回时离场页滑出画面；推入时离场页落到下层位，进入页回到原位。 */
    @Test
    fun takeoverTargetsTheRightRestingPlaces() {
        val returning = interruptSlidePlan(
            forward = false,
            previousEnterX = width * 0.4f,
            previousExitX = -travel * 0.3f,
            widthPx = width,
            enterKey = "enter",
            exitKey = "exit",
        )
        assertEquals(width, returning.exitTo, 0.5f)
        assertEquals(0f, returning.enterTo, 0.5f)

        val pushing = interruptSlidePlan(
            forward = true,
            previousEnterX = -travel * 0.3f,
            previousExitX = width * 0.4f,
            widthPx = width,
            enterKey = "enter",
            exitKey = "exit",
        )
        assertEquals(-travel, pushing.exitTo, 0.5f)
        assertEquals(0f, pushing.enterTo, 0.5f)
    }

    /** 连续打断：上一段是接管层自己，时钟记的必须是接管层的几何。 */
    @Test
    fun consecutiveInterruptsKeepTheirOwnGeometry() {
        NavigationTransitionClock.reset()
        val start = 40_000L
        NavigationTransitionClock.record(
            navigationTransitionGeometry(
                style = NavigationAnimationStyle.Default,
                forward = true,
                widthPx = width,
                durationScale = 1f,
                curveEasing = NavigationMotionEasing,
            ),
            now = start,
        )
        val (previousEnterX, previousExitX) = NavigationTransitionClock.positionsAt(start + 150)!!
        val plan = interruptSlidePlan(
            forward = false,
            previousEnterX = previousEnterX,
            previousExitX = previousExitX,
            widthPx = width,
            enterKey = "enter",
            exitKey = "exit",
        )
        NavigationTransitionClock.record(
            NavigationTransitionGeometry(
                enterFrom = plan.enterFrom,
                enterTo = plan.enterTo,
                exitFrom = plan.exitFrom,
                exitTo = plan.exitTo,
                durationMillis = interruptSlideMillis(1f).toLong(),
                easing = NavigationMotionEasing,
            ),
            now = start + 150,
        )
        // 第二次打断必须从接管层结束的位置接着算，而不是回到最初那段推入。
        val (secondEnterX, secondExitX) = NavigationTransitionClock.positionsAt(start + 300)!!
        assertTrue(secondExitX > plan.exitFrom)
        assertTrue(secondEnterX > plan.enterFrom)
    }

    /** 时钟被作废后拿不到位置，只能退回交叉淡入——不能拿旧位置硬接。 */
    @Test
    fun resetClockDropsStalePositions() {
        NavigationTransitionClock.reset()
        val start = 50_000L
        NavigationTransitionClock.record(
            geometry(NavigationAnimationStyle.Default, forward = true),
            now = start,
        )
        assertTrue(NavigationTransitionClock.positionsAt(start + 100) != null)
        NavigationTransitionClock.reset()
        assertEquals(null, NavigationTransitionClock.positionsAt(start + 100))
        assertFalse(NavigationTransitionClock.isRunning(start + 100))
    }
}
