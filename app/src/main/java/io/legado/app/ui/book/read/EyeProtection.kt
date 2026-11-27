package io.legado.app.ui.book.read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import kotlinx.coroutines.delay
import java.time.LocalTime


object EyeProtection {
    const val MIN_INTENSITY = 0
    const val MAX_INTENSITY = 100

    private const val MIN_FILTER_TEMPERATURE = 2596
    private const val MAX_FILTER_TEMPERATURE = 5500

    private val coefficients = floatArrayOf(
        0f, 0f, 1f,
        -9.623533E-9f, 1.5304548E-4f, 0.39078277f,
        -1.8935904E-8f, 3.024122E-4f, -0.1986509f,
    )

    fun temperatureForIntensity(intensity: Int): Int {
        val normalized = ((intensity.coerceIn(MIN_INTENSITY, MAX_INTENSITY) - 50) / 50f)
            .coerceIn(0f, 1f)
        return (MAX_FILTER_TEMPERATURE - (MAX_FILTER_TEMPERATURE - MIN_FILTER_TEMPERATURE) * normalized / 1f)
            .toInt()
    }

    fun matrixValuesForIntensity(intensity: Int): FloatArray =
        matrixValuesForStyle(
            temperature = intensity,
            softTintEnabled = false,
            softTint = 0,
        )

    /**
     * 色温以 50 为中性原点：0 最冷、50 不偏色、100 最暖。
     * 淡彩按饱和度矩阵叠加在色温之后，两者共用一个 ColorMatrix，避免两层图层。
     */
    fun matrixValuesForStyle(
        temperature: Int,
        softTintEnabled: Boolean,
        softTint: Int,
    ): FloatArray {
        val t = temperature.coerceIn(0, 100)
        val red: Float
        val green: Float
        val blue: Float
        if (t == 50) {
            red = 1f
            green = 1f
            blue = 1f
        } else if (t > 50) {
            val cct = temperatureForIntensity(t).toFloat()
            val cctSquared = cct * cct
            red = (cctSquared * coefficients[0] + cct * coefficients[1] + coefficients[2])
                .coerceIn(0.35f, 1.08f)
            green = (cctSquared * coefficients[3] + cct * coefficients[4] + coefficients[5])
                .coerceIn(0.35f, 1.05f)
            blue = (cctSquared * coefficients[6] + cct * coefficients[7] + coefficients[8])
                .coerceIn(0.35f, 1.05f)
        } else {
            val f = (50 - t) / 50f
            red = 1f - 0.18f * f
            green = 1f - 0.05f * f
            blue = 1f + 0.16f * f
        }
        if (!softTintEnabled || softTint <= 0) {
            return floatArrayOf(
                red, 0f, 0f, 0f, 0f,
                0f, green, 0f, 0f, 0f,
                0f, 0f, blue, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        }
        val s = (1f - 0.82f * (softTint.coerceIn(0, 100) / 100f)).coerceIn(0.18f, 1f)
        val inv = 1f - s
        val lr = 0.299f
        val lg = 0.587f
        val lb = 0.114f
        return floatArrayOf(
            red * (lr * inv + s), red * (lg * inv), red * (lb * inv), 0f, 0f,
            green * (lr * inv), green * (lg * inv + s), green * (lb * inv), 0f, 0f,
            blue * (lr * inv), blue * (lg * inv), blue * (lb * inv + s), 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    /**
     * 计算护眼在给定时刻是否应生效。全 App 共用这一处判定，不落盘、不回写总开关。
     * - 手动开关开启，或「跟随深色模式」开启且当前为深色 → 进入护眼候选状态；
     * - 未启用定时 → 上一条为真即生效；
     * - 启用定时但时间无法解析 → 退化为不看时段；
     * - 启用定时 → 仅在 [startTime, endTime) 时段内生效（支持跨零点，如 22:00–07:00）。
     */
    fun isActiveAt(
        enabled: Boolean,
        autoNight: Boolean,
        isDark: Boolean,
        schedule: Boolean,
        startTime: String,
        endTime: String,
        now: LocalTime,
    ): Boolean {
        if (!(enabled || (autoNight && isDark))) return false
        if (!schedule) return true
        val start = parseTime(startTime) ?: return true
        val end = parseTime(endTime) ?: return true
        if (start == end) return true
        return if (start < end) {
            now >= start && now < end
        } else {
            now >= start || now < end
        }
    }

    private fun parseTime(value: String): LocalTime? = runCatching {
        val normalized = buildString {
            value.trim().forEach { char ->
                val digit = Character.digit(char, 10)
                append(if (digit >= 0) ('0'.code + digit).toChar() else char)
            }
        }
        LocalTime.parse(normalized)
    }.getOrNull()

    private val IDENTITY_MATRIX = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )
}

@Composable
fun Modifier.eyeProtectionColorFilter(
    enabled: Boolean,
    temperature: Int,
    softTintEnabled: Boolean,
    softTint: Int,
): Modifier {
    val cachedColorFilter = remember(enabled, temperature, softTintEnabled, softTint) {
        if (enabled) {
            ColorFilter.colorMatrix(
                ComposeColorMatrix(
                    EyeProtection.matrixValuesForStyle(
                        temperature = temperature,
                        softTintEnabled = softTintEnabled,
                        softTint = softTint,
                    )
                )
            )
        } else {
            null
        }
    }
    if (cachedColorFilter == null) return this

    return graphicsLayer {
        colorFilter = cachedColorFilter
    }
}

/**
 * 纸纹叠层。用确定性的短纤维和细颗粒画出纸张手感，不引入位图资源；
 * 只在护眼模式开启且用户打开「模拟纸纹」时参与绘制。
 */
fun Modifier.eyeProtectionPaperOverlay(
    enabled: Boolean,
    strength: Int,
    isDark: Boolean,
): Modifier {
    if (!enabled || strength <= 0) return this
    return drawWithContent {
        drawContent()
        val amount = (strength / 100f).coerceIn(0f, 1f)
        val fiberColor = if (isDark) Color.White else Color(0xFF6A4C31)
        val fiberAlpha = (0.018f + 0.08f * amount) * if (isDark) 0.75f else 1f
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@drawWithContent
        val fiberCount = 360
        repeat(fiberCount) { index ->
            val fx = ((index * 0.61803399f) % 1f) * width
            val fy = ((index * 0.75487766f) % 1f) * height
            val length = 2f + (index % 7) * 1.1f
            drawLine(
                color = fiberColor.copy(alpha = fiberAlpha * (0.55f + (index % 5) * 0.1f)),
                start = Offset(fx, fy),
                end = Offset(fx + length, fy + 0.55f),
                strokeWidth = 0.7f,
            )
        }
        val speckCount = 180
        repeat(speckCount) { index ->
            val sx = ((index * 0.41421356f) % 1f) * width
            val sy = ((index * 0.73205081f) % 1f) * height
            drawCircle(
                color = fiberColor.copy(alpha = fiberAlpha * 0.7f),
                radius = 0.8f,
                center = Offset(sx, sy),
            )
        }
    }
}

/**
 * 解析护眼当前是否生效，启用定时时按分钟自动重算，使时段边界能实时切换。
 */
@Composable
fun rememberEyeProtectionActive(
    enabled: Boolean,
    autoNight: Boolean,
    isDark: Boolean,
    schedule: Boolean,
    startTime: String,
    endTime: String,
): Boolean {
    if (!(enabled || (autoNight && isDark))) return false
    if (!schedule) return true
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(startTime, endTime) {
        while (true) {
            now = LocalTime.now()
            delay(60_000L)
        }
    }
    return EyeProtection.isActiveAt(
        enabled = enabled,
        autoNight = autoNight,
        isDark = isDark,
        schedule = schedule,
        startTime = startTime,
        endTime = endTime,
        now = now,
    )
}
