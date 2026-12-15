package io.legado.app.ui.main

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Trace
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.legado.app.R
import io.legado.app.ui.theme.LocalAppUiConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot
import kotlin.math.max

/**
 * 开屏交接动画：系统 splash 只画到应用第一帧，之后由这一层接手。
 *
 * 关键顺序是「先把重活干完，再播动画」：
 * 1. 首页首帧只组合前两个组件（见 HomeDashboardContent），其余组件在这层还盖着的时候补完；
 * 2. 首页全部组合完并稳定上屏后发出 [SplashRevealState.contentWarm] 信号；
 * 3. 模块流（整屏 Lazy/Pager）首帧上屏后再发 [SplashRevealState.modulesWarm]；
 * 4. 这层收到两个信号（或超时兜底）才开始圆形展开——动画期间界面已经静止，不再和组合、
 *    着色器编译抢主线程，圆形展开才顺。
 *
 * 背景色与 `windowSplashScreenBackground` 同色、图标同一张 mipmap，从系统 splash 换过来视觉连续。
 * 圆形用单遍 even-odd 路径（整屏矩形+圆）挖出来：不挂离屏图层、不用混合模式，每帧只一遍填充；
 * progress 只在 draw/graphicsLayer 阶段读取，动画每帧不触发重组。
 */
@Composable
fun SplashRevealOverlay(background: Color) {
    if (SplashRevealState.consumed) return
    var progress by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    // 自定义遮罩背景图：外观设置里选的那张图会被裁成屏幕尺寸的位图，用 ImageShader 直接铺满，
    // 圆形挖洞仍然是同一条 even-odd 路径，只把填充从纯色换成图，揭开的几何完全不变。
    val maskPath = LocalAppUiConfiguration.current.theme.splashMaskImage
    val maskWidthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }.coerceAtLeast(1)
    val maskHeightPx = with(density) { configuration.screenHeightDp.dp.roundToPx() }.coerceAtLeast(1)
    // 解码放到后台线程：开屏第一帧不能被一张大图卡住，图没准备好之前先显示主题底色。
    val maskBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        maskPath,
        maskWidthPx,
        maskHeightPx,
    ) {
        value = if (maskPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching { decodeMaskBitmap(maskPath, maskWidthPx, maskHeightPx) }.getOrNull()
            }
        }
    }
    val maskBrush = remember(maskBitmap) {
        maskBitmap?.let { ShaderBrush(ImageShader(it, TileMode.Clamp, TileMode.Clamp)) }
    }
    // 注意不能用 painterResource：ic_launcher_round 是 adaptive-icon 的 XML，
    // Compose 的 painterResource 只认 VectorDrawable 和位图，会直接抛异常。
    // 这里把 Drawable 按显示尺寸栅格化一次；失败就只画背景色，开屏装饰绝不拖垮启动。
    // 挖洞路径复用同一个对象：动画每帧只 reset+重加两个轮廓，不分配。
    val holePath = remember { Path().apply { fillType = PathFillType.EvenOdd } }
    val iconBitmap: ImageBitmap? = remember(context, density) {
        runCatching {
            val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round)
                ?: return@runCatching null
            val sizePx = with(density) { SPLASH_ICON_SIZE.roundToPx() }.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }

    LaunchedEffect(Unit) {
        // 等第一帧真正上屏：这之前用户看到的是系统 splash。
        withFrameNanos { }
        // 等首页把全部组件组合完（重活在这层还盖着时干）。非首页启动路由等不到信号，
        // 超时兜底照常揭开，不会把开屏挂死。
        withTimeoutOrNull(SPLASH_WARMUP_TIMEOUT_MILLIS) {
            snapshotFlow { SplashRevealState.contentWarm }.first { it }
        }
        // 再等模块流（整屏 Lazy 列表/Pager）也组合上屏：它比组件区晚一步，
        // 不等它就会在圆形展开期间组合抢主线程，揭开动画看起来像缺帧。
        withTimeoutOrNull(SPLASH_MODULES_TIMEOUT_MILLIS) {
            snapshotFlow { SplashRevealState.modulesWarm }.first { it }
        }
        // 再等「真的有空闲帧」才播：模块流首帧之后还要解码封面、上传纹理、现编玻璃着色器，
        // 固定等两帧经常正好卡在这段重活里，圆还没长开就被掉帧吃掉几帧（看起来像动画缺失）。
        // 这里改成盯帧间隔：连续几帧都按时上屏才开机；一直不空闲就按上限兜底，不会把开屏挂死。
        awaitSettledFrames()
        delay(SPLASH_HOLD_MILLIS)
        Trace.beginSection("SplashReveal.animate")
        try {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SPLASH_REVEAL_MILLIS,
                    easing = LinearOutSlowInEasing,
                ),
            ) { value, _ -> progress = value }
        } finally {
            Trace.endSection()
        }
        SplashRevealState.consumed = true
        SplashRevealState.revealFinished = true
        finished = true
    }

    if (finished) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            // 动画期间吃掉触摸：别让用户在还没揭开的首页上误点。
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
            .drawWithContent {
                // 单遍 even-odd 路径挖圆洞：整屏矩形+圆一次填充， hole 之外全是不透明背景色。
                // 以前用离屏图层+BlendMode.Clear，每帧多一整屏的离屏合成与混合 pass，
                // 揭开动画的掉帧主要就来自这里；改路径后像素结果完全一致、只画一遍。
                if (progress > 0f) {
                    val radius = hypot(size.width, size.height) / 2f * progress
                    holePath.reset()
                    holePath.addRect(Rect(0f, 0f, size.width, size.height))
                    holePath.addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
                    drawPath(holePath, maskBrush ?: SolidColor(background))
                } else {
                    val brush = maskBrush
                    if (brush != null) drawRect(brush) else drawRect(background)
                }
                drawContent()
            },
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(SPLASH_ICON_SIZE)
                    // 圆形一长出来就把图标淡掉；在 graphicsLayer 阶段读 progress，不逐帧重组。
                    .graphicsLayer { alpha = (1f - progress * 3f).coerceIn(0f, 1f) },
            )
        }
    }
}

/**
 * 把遮罩图片按「居中裁切 + 填满」栅格化成屏幕像素尺寸的位图。
 *
 * 预先缩放的理由：ImageShader 是 1:1 贴图的，运行时不做缩放矩阵；开屏动画每一帧只做一次
 * 路径填充，位图已经在内存里，动画期间没有解码/缩放开销。
 * 失败（文件被删、格式不支持）返回 null，开屏退回纯色，绝不让装饰图拖垮启动。
 */
private fun decodeMaskBitmap(path: String, widthPx: Int, heightPx: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= widthPx && bounds.outHeight / (sample * 2) >= heightPx) {
        sample *= 2
    }
    val decoded = BitmapFactory.decodeFile(
        path,
        BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        },
    ) ?: return null
    val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val scale = max(
        widthPx.toFloat() / decoded.width,
        heightPx.toFloat() / decoded.height,
    )
    val dx = (widthPx - decoded.width * scale) / 2f
    val dy = (heightPx - decoded.height * scale) / 2f
    canvas.save()
    canvas.translate(dx, dy)
    canvas.scale(scale, scale)
    canvas.drawBitmap(decoded, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
    canvas.restore()
    decoded.recycle()
    return out.asImageBitmap()
}

/**
 * 等到「帧管线真的空闲」再揭开。
 *
 * 只数帧数不够：首页刚组合完的那几帧照样可能 30ms+（解码封面、上传纹理、现编着色器），
 * 固定等两帧经常正好踩在这段重活里。这里看连续帧间隔，达到 [SPLASH_STABLE_FRAMES] 帧
 * 才算稳定；最多等 [SPLASH_SETTLE_TIMEOUT_MILLIS]，等不到也照常揭开。
 */
private suspend fun awaitSettledFrames() {
    var previous = 0L
    var streak = 0
    withTimeoutOrNull(SPLASH_SETTLE_TIMEOUT_MILLIS) {
        while (true) {
            withFrameNanos { now ->
                if (previous != 0L) {
                    val intervalMillis = (now - previous) / 1_000_000f
                    if (intervalMillis <= SPLASH_STABLE_FRAME_MILLIS) {
                        streak++
                    } else {
                        streak = 0
                    }
                }
                previous = now
            }
            if (streak >= SPLASH_STABLE_FRAMES) return@withTimeoutOrNull
        }
    }
}

/**
 * 开屏与首页之间的握手。只影响冷启动这一次：
 * [contentWarm] 由首页在全部组件组合完后置位；[revealFinished] 供柔光等常驻动画
 * 在揭开完成前先停着，避免动画期间叠加无谓的每帧重绘。
 */
internal object SplashRevealState {
    var consumed: Boolean = false
    var contentWarm by mutableStateOf(false)

    /** 模块流（整屏 Lazy/Pager）首帧上屏后置位；开屏等它再播揭开，避免动画期间组合抢帧。 */
    var modulesWarm by mutableStateOf(false)
    var revealFinished by mutableStateOf(false)
}

/** 等首页组合完的最长时间：超时就照常揭开（比如启动路由不是首页）。 */
private const val SPLASH_WARMUP_TIMEOUT_MILLIS = 2_500L

/** 等模块流组合完的最长时间：超时兜底照常揭开，不会把开屏挂死。 */
private const val SPLASH_MODULES_TIMEOUT_MILLIS = 2_000L

/** 组合完成后额外停留一点：让首批封面解码的纹理上传赶在揭开之前完成。 */
private const val SPLASH_HOLD_MILLIS = 80L

/** 连续多少帧都按时上屏，才认为帧管线空闲、可以开始揭开。 */
private const val SPLASH_STABLE_FRAMES = 10

/** 单帧间隔超过这个值就算「还没空闲」：60Hz 下 16.7ms，留一点余量。 */
private const val SPLASH_STABLE_FRAME_MILLIS = 20f

/**
 * 等空闲帧的上限：一直不空闲也照常揭开，开屏不能挂死。
 * 真实数据（50 本书）冷启动时，首帧之后的封面解码、纹理上传和玻璃着色器编译能持续卡 1s 以上；
 * 上限原来只有 1.2s，经常等不到空闲就开播，圆形展开被切成一跳一跳。
 * 宁可让遮罩多盖几百毫秒，也要保证展开动画是连贯的。
 */
private const val SPLASH_SETTLE_TIMEOUT_MILLIS = 3_000L

/** 圆形展开时长。 */
private const val SPLASH_REVEAL_MILLIS = 600

private val SPLASH_ICON_SIZE = 88.dp
