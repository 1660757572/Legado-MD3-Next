package io.legado.app.ui.book.read

import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random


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

    /**
     * 0–5 档在中点附近本来就最难拨：把滑杆位置做成二次曲线，
     * 中点附近每 1% 轨道只改不到 0.2 档，越靠近两端才逐渐加快。
     */
    fun colorTemperatureToSliderPosition(temperature: Int): Float {
        val offset = (temperature.coerceIn(0, 100) - 50).toFloat()
        val sign = if (offset < 0f) -1f else 1f
        return 50f + sign * sqrt(abs(offset) / 50f) * 50f
    }

    fun sliderPositionToColorTemperature(position: Float): Int {
        val offset = position.coerceIn(0f, 100f) - 50f
        val sign = if (offset < 0f) -1f else 1f
        val normalized = abs(offset) / 50f
        return (50f + sign * normalized * normalized * 50f)
            .roundToInt()
            .coerceIn(0, 100)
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
        var red: Float
        var green: Float
        var blue: Float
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
        // 原矩阵在偏暖 5 档时就明显发黄；统一把偏离中性的幅度收 30%，
        // 偏暖/偏冷都更克制，高挡位仍保留可感知的冷暖倾向。
        val effectScale = 0.7f
        red = 1f + (red - 1f) * effectScale
        green = 1f + (green - 1f) * effectScale
        blue = 1f + (blue - 1f) * effectScale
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
 * 纸纹叠层。
 *
 * HyperOS 的 Paper Mode 是在合成结果上做逐像素的明暗抖动（dynamic grain），
 * 靠打散 OLED 画面的“过分锐利”来获得纸面观感，不是往屏幕上贴一张纤维图。
 * 这里按同样思路做，不再画纤维、纸屑和帘纹 —— 那些规则结构会被眼睛读成“贴图”，
 * 在高 ppi 屏上还会叠出条纹。
 *
 * - 颗粒来自一张可平铺的噪声：1px 等向残差叠 8px 等向残差，混出细砂与絮状起伏。
 * - 浅色背景用 [BlendMode.Multiply] 只压暗、不改色相；深色背景用 [BlendMode.Plus]
 *   稀疏提亮，对应纸在暗处只靠环境光反射的样子。
 * - 强度只改混合 alpha，贴图全局只生成一次，不随拖动滑杆重建。
 * - 颗粒相位取自单调时钟而不是动画：画面静止时不注册任何刷新帧；
 *   翻页、滚动、弹菜单这些本来就要重绘的时刻，图案会换一个偏移，看起来就是“活的”。
 */
@Composable
fun Modifier.eyeProtectionPaperOverlay(
    enabled: Boolean,
    strength: Int,
    isDark: Boolean,
): Modifier {
    if (!enabled || strength <= 0) return this
    val alpha = remember(strength, isDark) { PaperGrain.blendAlpha(strength, isDark) }
    if (alpha <= 0f) return this
    val brush = remember(isDark) { PaperGrain.brush(isDark) }
    val blendMode = if (isDark) BlendMode.Plus else BlendMode.Multiply
    return drawWithContent {
        drawContent()
        // 平移不超过一个贴图周期；绘制矩形向左上多铺一格，保证四边不露空。
        val drift = PaperGrain.driftOffset(
            (SystemClock.elapsedRealtime() / PaperGrain.PHASE_WINDOW_MS).toInt()
        )
        val tile = PaperGrain.TILE_SIZE.toFloat()
        drawRect(
            brush = brush,
            topLeft = Offset(-drift.x, -drift.y),
            size = Size(size.width + tile, size.height + tile),
            alpha = alpha,
            blendMode = blendMode,
        )
    }
}

/**
 * 文字柔化：模拟纸张漫反射，让字边不再是刀切一样的硬边。
 *
 * RenderEffect 的模糊只有 Android 12（API 31）以上支持；更低版本直接不生效，
 * 不伪装成“已支持”。半径很小，靠边缘羽化而不是整屏糊，避免牺牲可读性。
 */
@Composable
fun Modifier.eyeProtectionTextSoftening(enabled: Boolean): Modifier {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    val radius = with(LocalDensity.current) { TEXT_SOFTENING_RADIUS_DP.dp.toPx() }
    val effect = remember(radius) { BlurEffect(radius, radius, TileMode.Clamp) }
    return graphicsLayer {
        renderEffect = effect
    }
}

/** 文字柔化半径，单位 dp；再大就会明显降低小字可读性。 */
private const val TEXT_SOFTENING_RADIUS_DP = 0.6f

/**
 * 纸纹噪声本体。只在这里生成一次贴图，之后靠混合 alpha 调强度。
 *
 * 说明：噪声中心落在 1.0 以下，因此叠加后画面平均会略暗一点点，
 * 这是“纸面不是纯白”的固有特征，也让压暗在暗部仍然成立。
 */
internal object PaperGrain {
    const val TILE_SIZE = 512

    /** 贴图内最暗像素的亮度，即 1 - [GRAIN_DEPTH]。 */
    private const val GRAIN_DEPTH = 0.45f
    private const val LIGHT_MAX_ALPHA = 0.22f
    private const val DARK_MAX_ALPHA = 0.08f

    /** 强度曲线指数，让中低档位更快进入可见区间。 */
    private const val STRENGTH_CURVE = 0.65f
    private const val DEFAULT_SEED = 0x5EED1979

    /** 颗粒换相的窗口长度；它不是刷新周期，只是“两次重绘之间够不够久”的阈值。 */
    const val PHASE_WINDOW_MS = 4_000L

    /**
     * 四个相位偏移，都小于一个贴图周期。偏移只改变图案落点，
     * 因为贴图本身可平铺，平移后边界依旧无缝。
     */
    private val DRIFT = arrayOf(
        Offset(0f, 0f),
        Offset(151f, 47f),
        Offset(89f, 203f),
        Offset(233f, 121f),
    )

    fun driftOffset(phase: Int): Offset = DRIFT[phase and 3]

    fun blendAlpha(strength: Int, isDark: Boolean): Float {
        val normalized = strength.coerceIn(0, 100) / 100f
        if (normalized <= 0f) return 0f
        val max = if (isDark) DARK_MAX_ALPHA else LIGHT_MAX_ALPHA
        return max * normalized.pow(STRENGTH_CURVE)
    }

    /**
     * 生成 [size] × [size] 的可平铺颗粒，返回每个像素的亮度乘子。
     * 取值落在 [1 - [GRAIN_DEPTH], 1]，只压暗不抬亮；同一 seed 结果稳定。
     */
    fun grainValues(size: Int = TILE_SIZE, seed: Int = DEFAULT_SEED): FloatArray {
        require(size > 16) { "size must be greater than 16" }
        val random = Random(seed)
        val count = size * size
        val white = FloatArray(count) { random.nextFloat() }
        // 1px 等向模糊的残差：细砂；8px 等向模糊的残差：纸面絮状起伏。
        // 两次模糊都按环面索引取样，贴图左右/上下边界自然衔接，平铺不出接缝。
        val fineBlur = boxBlur(white, size, radiusX = 1, radiusY = 1)
        val coarseBlur = boxBlur(white, size, radiusX = 8, radiusY = 8)
        return FloatArray(count) { index ->
            val fine = ((white[index] - fineBlur[index]) / 0.27f).coerceIn(-1f, 1f)
            val coarse = ((coarseBlur[index] - 0.5f) / 0.05f).coerceIn(-1f, 1f)
            val grain = (fine * 0.62f + coarse * 0.38f).coerceIn(-1f, 1f)
            1f - GRAIN_DEPTH * (0.5f + 0.5f * grain)
        }
    }

    private val lightValues: FloatArray by lazy { grainValues() }
    private val lightBrush: Brush by lazy { buildBrush(lightValues) }
    private val darkBrush: Brush by lazy {
        val values = lightValues
        buildBrush(FloatArray(values.size) { 1f - values[it] })
    }

    fun brush(isDark: Boolean): Brush = if (isDark) darkBrush else lightBrush

    private fun buildBrush(values: FloatArray): Brush {
        val size = TILE_SIZE
        val pixels = IntArray(values.size)
        for (index in values.indices) {
            val level = (values[index] * 255f).roundToInt().coerceIn(0, 255)
            pixels[index] = (255 shl 24) or (level shl 16) or (level shl 8) or level
        }
        val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        return TileShaderBrush(
            ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated)
        )
    }

    private fun boxBlur(src: FloatArray, size: Int, radiusX: Int, radiusY: Int): FloatArray {
        val horizontal = if (radiusX > 0) blurAxis(src, size, radiusX, vertical = false) else src
        return if (radiusY > 0) blurAxis(horizontal, size, radiusY, vertical = true) else horizontal
    }

    private fun blurAxis(src: FloatArray, size: Int, radius: Int, vertical: Boolean): FloatArray {
        val out = FloatArray(src.size)
        val span = radius * 2 + 1
        val inv = 1f / span
        for (line in 0 until size) {
            var acc = 0f
            for (step in -radius..radius) {
                acc += src[indexOf(line, step, size, vertical)]
            }
            for (position in 0 until size) {
                out[indexOf(line, position, size, vertical)] = acc * inv
                acc += src[indexOf(line, position + radius + 1, size, vertical)]
                acc -= src[indexOf(line, position - radius, size, vertical)]
            }
        }
        return out
    }

    private fun indexOf(line: Int, position: Int, size: Int, vertical: Boolean): Int {
        val wrapped = ((position % size) + size) % size
        return if (vertical) wrapped * size + line else line * size + wrapped
    }

    private class TileShaderBrush(private val shader: Shader) : ShaderBrush() {
        override fun createShader(size: Size): Shader = shader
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
