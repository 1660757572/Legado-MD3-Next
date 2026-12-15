package io.legado.app.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import coil3.ImageLoader
import coil3.asDrawable
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import com.materialkolor.quantize.QuantizerCelebi
import com.materialkolor.score.Score
import io.legado.app.help.config.LocalConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private const val IMAGE_COLOR_EXTRACT_SIZE_PX = 128
private const val IMAGE_QUANTIZE_BITMAP_MAX_SIZE = 64
private const val IMAGE_MAX_QUANTIZE_COLORS = 64
private const val IMAGE_FALLBACK_SEED_COLOR = 0xFF4285F4.toInt()

/** 柔光色饱和度整体缩放：0.85 = 降 15%，明暗两套共用。 */
private const val GLOW_SATURATION_SCALE = 0.85f

/** 取色并发上限：冷启动十几张卡同时取色会占满 IO/Default 线程，和首帧组合抢 CPU；限 2 路排队做。 */
private val seedColorSemaphore = Semaphore(2)

suspend fun ImageLoader.extractSeedColor(
    context: Context,
    data: Any,
    configureRequest: ImageRequest.Builder.() -> Unit = {},
): Color? = seedColorSemaphore.withPermit {
    val request = ImageRequest.Builder(context)
        .data(data)
        .allowHardware(false)
        .size(Size(IMAGE_COLOR_EXTRACT_SIZE_PX, IMAGE_COLOR_EXTRACT_SIZE_PX))
        // 取色用的是 128px 软件位图，绝不能和封面显示请求共用内存缓存键，
        // 否则显示请求可能命中这张小图，封面发虚。
        .memoryCacheKey("seed-color:$data")
        .apply(configureRequest)
        .build()

    val result = withContext(Dispatchers.IO) {
        execute(request)
    } as? SuccessResult ?: return@withPermit null

    withContext(Dispatchers.Default) {
        val bitmap = result.image.asDrawable(context.resources)
            .toSafeBitmap(IMAGE_COLOR_EXTRACT_SIZE_PX)
        Color(bitmap.extractSeedColor())
    }
}

@Composable
fun rememberImageSeedColor(
    imageLoader: ImageLoader,
    data: Any?,
    requestKey: Any? = data,
    configureRequest: ImageRequest.Builder.() -> Unit = {},
): Color? {
    val context = LocalContext.current
    // 进程内命中过的颜色直接作为初值：返回首页/二级页时柔光第一帧就是正确颜色，不闪默认色。
    var seedColor by remember(requestKey) {
        mutableStateOf(
            requestKey?.toString()?.let(SeedColorStore::peekMemory)?.let { Color(it) }
        )
    }

    LaunchedEffect(imageLoader, requestKey) {
        if (data == null) {
            seedColor = null
            return@LaunchedEffect
        }
        val cacheKey = requestKey?.toString()
        // 持久缓存命中：同一本书的封面取色只做一次，之后每次冷启动都直接读结果，
        // 不再为每张卡片重复「解码 128px 软件位图 + 量化取色」。
        val cached = cacheKey?.let { SeedColorStore.get(it) }
        if (cached != null) {
            seedColor = Color(cached)
            return@LaunchedEffect
        }
        val extracted = imageLoader.extractSeedColor(
            context = context,
            data = data,
            configureRequest = configureRequest
        )
        if (extracted != null) {
            seedColor = extracted
            if (cacheKey != null) {
                SeedColorStore.put(cacheKey, extracted.toArgb())
            }
        }
    }
    return seedColor
}

/**
 * 柔光取色结果缓存：内存 LRU + SharedPreferences 持久层，键是封面地址。
 * 封面地址不变颜色就不变；换了自定义封面地址会变，自然重新取色。
 */
private object SeedColorStore {
    private const val PREF_KEY = "imageSeedColorCache"
    private const val MAX_ENTRIES = 200

    private val memory = LruCache<String, Int>(256)
    private var disk: LinkedHashMap<String, Int>? = null

    fun peekMemory(key: String): Int? = memory.get(key)

    private fun diskMap(): LinkedHashMap<String, Int> {
        disk?.let { return it }
        // accessOrder=true：读到的条目挪到队尾，淘汰时先丢最久没用的。
        val map = LinkedHashMap<String, Int>(16, 0.75f, true)
        runCatching {
            LocalConfig.getString(PREF_KEY, null)?.lineSequence()?.forEach { line ->
                val sep = line.indexOf('|')
                if (sep > 0) {
                    val argb = line.substring(0, sep).toIntOrNull() ?: return@forEach
                    map[line.substring(sep + 1)] = argb
                }
            }
        }
        disk = map
        return map
    }

    suspend fun get(key: String): Int? = withContext(Dispatchers.IO) {
        memory.get(key) ?: synchronized(this) { diskMap()[key] }?.also { memory.put(key, it) }
    }

    suspend fun put(key: String, argb: Int) {
        memory.put(key, argb)
        withContext(Dispatchers.IO) {
            val serialized = synchronized(this) {
                val map = diskMap()
                map[key] = argb
                while (map.size > MAX_ENTRIES) {
                    val oldest = map.keys.firstOrNull() ?: break
                    map.remove(oldest)
                }
                map.entries.joinToString("\n") { (k, v) -> "$v|$k" }
            }
            LocalConfig.edit { putString(PREF_KEY, serialized) }
        }
    }
}

/**
 * 封面取到的种子色经常偏灰偏浅，直接按原色画柔光在浅色模式几乎看不见，深色模式则会发白。
 * 明暗两套用同一条饱和度下限，只对亮度上限做深浅适配，保证同一本书在浅色是紫色、
 * 深色也还是紫色，而不是被提亮成白色。
 */
internal fun Color.forGlowTint(isDark: Boolean): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(toArgb(), hsl)
    // 柔光整体降 15% 饱和（深浅色同一套）：原来 0.58 的饱和度下限在浅色下偏艳，
    // 压到 0.49 后同一本书的光晕更接近 Mochi 的淡彩，色相和明度不变。
    hsl[1] = hsl[1].coerceAtLeast(0.58f) * GLOW_SATURATION_SCALE
    hsl[2] = if (isDark) {
        hsl[2].coerceIn(0.36f, 0.62f)
    } else {
        hsl[2].coerceAtMost(0.56f)
    }
    return Color(ColorUtils.HSLToColor(hsl))
}

internal fun Bitmap.extractSeedColor(
    maxColors: Int = IMAGE_MAX_QUANTIZE_COLORS,
    fallbackColorArgb: Int = IMAGE_FALLBACK_SEED_COLOR,
): Int {
    val needsScaling =
        width > IMAGE_QUANTIZE_BITMAP_MAX_SIZE || height > IMAGE_QUANTIZE_BITMAP_MAX_SIZE

    val scaledBitmap = if (needsScaling) {
        val scale = minOf(
            IMAGE_QUANTIZE_BITMAP_MAX_SIZE.toFloat() / width,
            IMAGE_QUANTIZE_BITMAP_MAX_SIZE.toFloat() / height
        )
        scale(
            (width * scale).toInt().coerceAtLeast(1),
            (height * scale).toInt().coerceAtLeast(1)
        )
    } else {
        this
    }

    return try {
        val pixels = IntArray(scaledBitmap.width * scaledBitmap.height)
        scaledBitmap.getPixels(
            pixels,
            0,
            scaledBitmap.width,
            0,
            0,
            scaledBitmap.width,
            scaledBitmap.height
        )

        val quantized = QuantizerCelebi.quantize(pixels, maxColors)
        Score.score(quantized, 1, fallbackColorArgb, true).first()
    } finally {
        if (scaledBitmap !== this) {
            scaledBitmap.recycle()
        }
    }
}

internal fun Drawable.toSafeBitmap(maxSizePx: Int): Bitmap {
    if (this is BitmapDrawable && bitmap != null) {
        val rawBitmap = bitmap
        if (rawBitmap.width <= maxSizePx && rawBitmap.height <= maxSizePx) {
            return rawBitmap
        }

        val scale = minOf(
            1f,
            maxSizePx.toFloat() / rawBitmap.width,
            maxSizePx.toFloat() / rawBitmap.height
        )
        return rawBitmap.scale(
            (rawBitmap.width * scale).toInt().coerceAtLeast(1),
            (rawBitmap.height * scale).toInt().coerceAtLeast(1)
        )
    }

    val rawWidth = intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
    val rawHeight = intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
    val scale = minOf(1f, maxSizePx.toFloat() / rawWidth, maxSizePx.toFloat() / rawHeight)

    return toBitmap(
        width = (rawWidth * scale).toInt().coerceAtLeast(1),
        height = (rawHeight * scale).toInt().coerceAtLeast(1)
    )
}
