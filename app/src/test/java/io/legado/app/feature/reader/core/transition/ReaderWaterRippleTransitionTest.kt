package io.legado.app.feature.reader.core.transition

import com.google.gson.Gson
import io.legado.app.constant.PageAnim
import io.legado.app.help.config.ReadBookConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderWaterRippleTransitionTest {

    @Test fun waterRippleSettingRoundTripsAndMapsToItsCanvasMode() {
        val gson = Gson()
        val config = ReadBookConfig.Config(pageAnim = PageAnim.waterRipplePageAnim)
        val restored = gson.fromJson(gson.toJson(config), ReadBookConfig.Config::class.java)
        assertEquals(PageAnim.waterRipplePageAnim, restored.getPageAnim())
        assertEquals(
            ReaderTransitionMode.WATER_RIPPLE,
            ReaderTransitionMode.fromPageAnim(restored.getPageAnim()),
        )
    }

    /** 海浪已下线：旧配置里的 10 不能落回任何带位移的模式。 */
    @Test fun retiredSeaWaveValueFallsBackToNone() {
        assertEquals(ReaderTransitionMode.NONE, ReaderTransitionMode.fromPageAnim(10))
    }

    @Test fun waterRippleOverlaysDestinationWithoutMovingPages() {
        for (delta in listOf(-200f, 200f)) {
            val turn = ReaderPageTransitionPolicy.drag(delta, 800f, true, true)
                .transforms(ReaderTransitionMode.WATER_RIPPLE)
            val destination = turn.previous ?: turn.next!!
            assertEquals(0f, destination.translationX)
            assertEquals(1f, destination.alpha, 0f)
            assertEquals(1f, turn.current.alpha)
            assertFalse(turn.currentOnTop)
        }
    }

    @Test fun waterRippleSettleUsesTheFullBaseDurationAtEverySpeed() {
        for (speed in ReaderPageTurnSpeed.entries) {
            val duration = speed.baseDurationMillis
            assertEquals(duration, ReaderPageTransitionPolicy.settleDurationMillis(
                ReaderTransitionMode.WATER_RIPPLE, 0f, -800f, 800f, duration))
            assertEquals(duration, ReaderPageTransitionPolicy.settleDurationMillis(
                ReaderTransitionMode.WATER_RIPPLE, -400f, -800f, 800f, duration))
            assertEquals(duration, ReaderPageTransitionPolicy.settleDurationMillis(
                ReaderTransitionMode.WATER_RIPPLE, -400f, 0f, 800f, duration))
        }
    }

    /** 波前半径必须覆盖到四角最远处，否则 progress=1 时页面角落会残留上一页。 */
    @Test fun crestReachesEveryCornerOfThePage() {
        val width = 800f
        val height = 1200f
        for (cx in listOf(0f, 40f, width / 2f, width)) {
            for (cy in listOf(0f, 60f, height / 2f, height)) {
                val reach = ReaderWaterRipplePolicy.farthestRadius(cx, cy, width, height)
                for (cornerX in listOf(0f, width)) {
                    for (cornerY in listOf(0f, height)) {
                        val distance = kotlin.math.hypot(cornerX - cx, cornerY - cy)
                        assertTrue(
                            "reach=$reach distance=$distance",
                            reach + 0.01f >= distance,
                        )
                    }
                }
            }
        }
    }

    @Test fun trailRingsSitInsideTheCrestAndFadeOutAtTheEnd() {
        var last = 1f
        for (index in 1..ReaderWaterRipplePolicy.trailRings) {
            val fraction = ReaderWaterRipplePolicy.trailFraction(index)
            assertTrue(fraction < last)
            assertTrue(fraction > 0f)
            last = fraction
        }
        assertEquals(1f, ReaderWaterRipplePolicy.trailFade(0f), 0f)
        assertEquals(0f, ReaderWaterRipplePolicy.trailFade(1f), 0f)
    }
}
