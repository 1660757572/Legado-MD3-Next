package io.legado.app.ui.book.read

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class PaperGrainTest {

    @Test
    fun `强度为零时不叠加`() {
        assertEquals(0f, PaperGrain.blendAlpha(0, isDark = false), 0f)
        assertEquals(0f, PaperGrain.blendAlpha(0, isDark = true), 0f)
        assertEquals(0f, PaperGrain.blendAlpha(-10, isDark = false), 0f)
    }

    @Test
    fun `强度越高压得越明显且深色更克制`() {
        val steps = listOf(10, 30, 60, 100)
        val light = steps.map { PaperGrain.blendAlpha(it, isDark = false) }
        light.zipWithNext().forEach { (low, high) ->
            assertTrue("light alpha should grow: $low -> $high", high > low)
        }
        steps.forEach { strength ->
            assertTrue(
                "dark alpha must stay below light alpha at $strength",
                PaperGrain.blendAlpha(strength, isDark = true) <
                    PaperGrain.blendAlpha(strength, isDark = false),
            )
        }
        // 上限不能把正文压脏：最高档仍是两位数百分比以内
        assertTrue(PaperGrain.blendAlpha(100, isDark = false) < 0.3f)
    }

    @Test
    fun `颗粒只压暗且保持可见幅度`() {
        val values = PaperGrain.grainValues()
        assertTrue("颗粒亮度不得超过原亮度", values.all { it <= 1.0001f })
        assertTrue("最深不超过 55%", values.all { it >= 0.5499f })

        val mean = values.average()
        assertTrue("平均应略暗而非均匀，mean=$mean", mean in 0.72..0.83)

        val variance = values.sumOf { (it - mean) * (it - mean) } / values.size
        val deviation = sqrt(variance)
        assertTrue("颗粒幅度需要可见，std=$deviation", deviation > 0.08)
        assertTrue("颗粒不能变成大面积斑块，std=$deviation", deviation < 0.2)
    }

    @Test
    fun `同一随机种子生成同一张贴图`() {
        val first = PaperGrain.grainValues(size = 64, seed = 42)
        val second = PaperGrain.grainValues(size = 64, seed = 42)
        assertTrue(first.contentEquals(second))
    }

    @Test
    fun `不同种子生成不同贴图`() {
        val first = PaperGrain.grainValues(size = 64, seed = 1)
        val second = PaperGrain.grainValues(size = 64, seed = 2)
        assertFalse(first.contentEquals(second))
    }
}
