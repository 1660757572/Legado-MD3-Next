package io.legado.app.feature.reader.components.ioscurl

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import io.legado.app.feature.reader.PageSnapshotBitmapPool
import io.legado.app.feature.reader.PageSnapshotKey
import io.legado.app.feature.reader.PageSnapshotLayer
import io.legado.app.feature.reader.drawPageSnapshot
import io.legado.app.feature.reader.core.transition.ioscurl.layout.CurlLayout
import io.legado.app.feature.reader.core.transition.ioscurl.control.CurlControl
import io.legado.app.feature.reader.core.transition.ioscurl.mesh.CurlColor
import io.legado.app.feature.reader.core.transition.ioscurl.mesh.CurlMaterial
import io.legado.app.feature.reader.core.transition.ioscurl.mesh.CurlMesh
import io.legado.app.feature.reader.core.transition.ioscurl.mesh.CurlMeshInput
import io.legado.app.feature.reader.core.transition.ioscurl.model.CurlConfig
import io.legado.app.feature.reader.core.transition.ioscurl.model.CurlValues
import io.legado.app.feature.reader.core.model.ReaderPage
import io.legado.app.feature.reader.core.model.ReaderPageWindow
import io.legado.app.feature.reader.core.transition.ReaderTurnDirection
import io.legado.app.feature.reader.platform.ioscurl.IosCurlRenderer
import io.legado.app.feature.reader.platform.ioscurl.IosCurlCanvasRenderer
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import timber.log.Timber

/**
 * iOS 风格翻页的渲染宿主。
 *
 * 页面栅格化（捕获为位图）只发生在换页或图片加载完成时，动画循环内仅更新网格与合成结果。
 * 渲染通道有两条：API 34+ 的硬件 Canvas 网格（[IosCurlCanvasRenderer]）与 GLES + TextureView
 * 窗口（[IosCurlRenderer]）；任一通道不可用时回退到静态页面快照。
 *
 * @param pages 当前可用的页面窗口（当前页 / 下一页 / 上一页）
 * @param direction 翻页方向；为 null 表示当前不在翻页动画中
 * @param turn 动画状态容器，提供 [IosCurlTurn.config] 与 [IosCurlTurn.values]
 * @param redrawSignal 递增信号，页面内容重绘后使已缓存的快照失效
 * @param snapshots 位图池，负责缓存与复用页面快照
 * @param baseLayer 当前页的记录图层，用于捕获快照
 * @param revealLayer 目标页的记录图层，用于捕获快照
 * @param background 页面背景色，用于决定卷曲背面与阴影的合成方式
 * @param snapshotKey 依据页面与视口尺寸生成快照键
 * @param settled 页面是否已完成排版；未完成时需要在下一帧后重新捕获
 * @param pageContent 页面内容绘制，在快照就绪前直接记录到图层
 */
@Composable
internal fun IosCurlPageStack(
    pages: ReaderPageWindow,
    direction: ReaderTurnDirection?,
    turn: IosCurlTurn,
    redrawSignal: State<Long>,
    snapshots: PageSnapshotBitmapPool,
    baseLayer: GraphicsLayer,
    revealLayer: GraphicsLayer,
    background: Color,
    snapshotKey: (ReaderPage, Int, Int) -> PageSnapshotKey,
    settled: (ReaderPage) -> Boolean,
    pageContent: @Composable (ReaderPage) -> Unit,
) {
    // 无当前页时无可绘制内容，直接退出。
    val current = pages.current ?: return
    // 只要该模式还在组合中（包括两次翻页之间的空闲期），就复用同一套网格/EGL/输出位图。
    // 视口变化由 prepare() 与 attach() 重建输出位图和窗口绑定；若在页面尺寸变化时替换持有者，
    // 只会让 TextureView 回调与进行中的捕获被孤立。退出该模式或阅读器时释放它。
    val graphics = remember { IosCurlGraphics() }
    // TextureView 回调只保存一次，因此通过 State 间接读取当前持有者，避免捕获旧实例。
    val currentGraphics = rememberUpdatedState(graphics)
    DisposableEffect(graphics) { onDispose { graphics.close() } }
    if (direction == null) {
        // 非翻页状态直接绘制页面内容，不参与卷曲渲染。
        pageContent(current)
        return
    }
    val target = (if (direction == ReaderTurnDirection.NEXT) pages.next else pages.previous)
    if (target == null) {
        // 没有可翻页的目标页（如首/末页），直接显示当前页并通知动画可以结束。
        pageContent(current)
        SideEffect { turn.rendererReady() }
        return
    }
    val revision = redrawSignal.value
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        // 以像素为单位的视口尺寸，快照与网格均按此尺寸生成。
        val width = with(density) { maxWidth.toPx() }.roundToInt().coerceAtLeast(1)
        val height = with(density) { maxHeight.toPx() }.roundToInt().coerceAtLeast(1)
        // 快照键包含页面与尺寸；换页或视口变化都会得到新的键并触发重新捕获。
        val currentKey = snapshotKey(current, width, height)
        val targetKey = snapshotKey(target, width, height)
        var currentBitmap by remember(currentKey, revision) { mutableStateOf(snapshots.get(currentKey)) }
        var targetBitmap by remember(targetKey, revision) { mutableStateOf(snapshots.get(targetKey)) }
        // 页面尚未排版完成时，快照可能不完整，需要在下一帧后重新捕获。
        val currentSettled = settled(current)
        val targetSettled = settled(target)
        // 两页位图都已上传到渲染器后才允许直接绘制卷曲效果。
        var prepared by remember(currentKey, targetKey, revision) { mutableStateOf(false) }
        LaunchedEffect(currentKey, targetKey, revision, currentSettled, targetSettled, graphics) {
            // 换页或图片加载完成都会重启本 effect。旧纹理必须等新的两页捕获完成后再替换：
            // 否则动画进行中会先掉回静态快照（闪烁），等重新捕获完才恢复卷曲。
            try {
                // 已缓存的页面可直接使用；只有新记录到图层的页面才需要先等一帧再捕获。
                if (currentBitmap == null) {
                    withFrameNanos { }
                    currentBitmap = snapshots.capture(baseLayer, currentKey, currentSettled)
                        ?: baseLayer.toImageBitmap()
                }
                if (targetBitmap == null) {
                    withFrameNanos { }
                    targetBitmap = snapshots.capture(revealLayer, targetKey, targetSettled)
                        ?: revealLayer.toImageBitmap()
                }
                val first = currentBitmap
                val second = targetBitmap
                // 上传期间先关闭直接绘制路径，避免用旧纹理渲染新页面。
                prepared = false
                if (first != null && second != null) {
                    // opaquePageBackground 决定 Canvas 通道能否启用不透明合成快路径。
                    graphics.prepare(first.asAndroidBitmap(), second.asAndroidBitmap(), background.alpha == 1f)
                    prepared = true
                }
            } catch (e: CancellationException) {
                // 组合重建导致的正常取消，必须继续向上抛出不吞掉。
                throw e
            } catch (e: RuntimeException) {
                Timber.tag("IosCurl").w(e, "Page capture unavailable; using recorded page layers")
            } catch (e: OutOfMemoryError) {
                Timber.tag("IosCurl").w(e, "Page capture exceeded available memory; using recorded page layers")
            }
            turn.rendererReady()
        }
        // 快照尚未就绪时，直接把页面内容记录进图层，作为可见的兜底画面。
        if (currentBitmap == null) PageSnapshotLayer(baseLayer, redrawSignal) { pageContent(current) }
        if (targetBitmap == null) PageSnapshotLayer(revealLayer, redrawSignal) { pageContent(target) }
        // TextureView 提供 GLES 通道的输出窗口；透明度由持有者按通道切换控制。
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                TextureView(context).apply {
                    isOpaque = false
                    isClickable = false
                    isFocusable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    // factory 只执行一次；回调必须读取当前持有者，而不是这里 lambda 的捕获值。
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                            currentGraphics.value.attach(this@apply, texture, width, height)
                        }
                        override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {
                            currentGraphics.value.attach(this@apply, texture, width, height)
                        }
                        override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                            currentGraphics.value.detach(this@apply)
                            return true
                        }
                        override fun onSurfaceTextureUpdated(texture: SurfaceTexture) {
                            currentGraphics.value.presented(this@apply)
                        }
                    }
                }
            },
            onRelease = {
                currentGraphics.value.detach(it)
                it.surfaceTextureListener = null
            },
        )
        // 叠加在 TextureView 之上的绘制层：优先输出卷曲结果，失败时回退到静态快照。
        Canvas(Modifier.fillMaxSize()) {
            val config = turn.config
            val values = turn.values // 动画状态只在绘制阶段读取，避免组合阶段频繁重组。
            val spreadNext = if (turn.doubleSided) direction == ReaderTurnDirection.NEXT else null
            if (!prepared || config == null || !graphics.draw(drawContext.canvas.nativeCanvas, config, values, background, spreadNext)) {
                // 图片加载中或 GL 资源不可用时不能露出空白画面，回退到静态页面快照。
                val endpoints = config?.let(CurlControl::endpoints)
                val progress = endpoints?.let { (values.time - it.from.time) / (it.to.time - it.from.time) } ?: 0.0
                val showTarget = progress >= .5 // 动画过半后改用目标页快照，保持与卷曲视觉一致。
                drawPageSnapshot(if (showTarget) targetBitmap else currentBitmap,
                    if (showTarget) revealLayer else baseLayer, width, height)
            }
        }
    }
}

/**
 * 跨组合存活的光栅化持有者，负责在 Canvas 通道与 GLES 通道之间切换。
 *
 * 生命周期：随 [IosCurlPageStack] 一起创建，退出该模式时 [close]。内部资源（渲染器、输出位图、
 * 窗口 Surface）在 [prepare] 时按视口尺寸重建，渲染失败后 [failed] 置位并在下一次 [prepare] 恢复。
 */
internal class IosCurlGraphics : AutoCloseable {
    // GLES 渲染器，首次需要时惰性创建，关闭时释放。
    private var renderer: IosCurlRenderer? = null
    // API 34+ 的硬件 Canvas 网格渲染器，不可用时为 null。
    private var canvasRenderer: IosCurlCanvasRenderer? = null
    // Canvas 通道的设备级能力开关；只有真正的驱动/构造失败才会永久置为 false。
    private var canvasAvailable = Build.VERSION.SDK_INT >= 34
    // GLES 通道的离屏输出位图，窗口不可用时直接绘制到 Canvas。
    private var output: Bitmap? = null
    // 复用的网格构建器与位图绘制画笔，避免每帧分配对象。
    private val mesh = CurlMesh()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    // 输出位图的目标矩形，尺寸变化时随 prepare() 更新。
    private val outputRect = RectF()
    // 某一帧渲染失败后置位，使 draw() 直接回退到快照，直到下一次 prepare() 重建资源。
    private var failed = false
    // 当前绑定的 TextureView 及其输出窗口 Surface。
    private var view: TextureView? = null
    private var window: Surface? = null
    // 窗口是否可用（GLES 渲染器成功绑定 Surface）。
    private var windowReady by mutableStateOf(false)
    // 是否已有提交的帧真正被 TextureView 锁存显示，避免快照与窗口重复可见。
    private var windowPresented by mutableStateOf(false)
    // 已提交到窗口的帧参数，用于跳过参数未变化的重绘请求。
    private var submittedValues: CurlValues? = null
    private var submittedConfig: CurlConfig? = null
    private var submittedBackground: Color? = null
    private var submittedSpreadNext: Boolean? = null
    // 用于把渲染线程的错误回调切回主线程处理。
    private val main = Handler(Looper.getMainLooper())
    // 窗口代次，用于丢弃过期的异步渲染错误回调。
    private var windowGeneration = 0L
    // 已永久关闭；之后所有入口都应直接返回。
    private var closed = false

    /** 绑定新的 TextureView 与 SurfaceTexture，并重建 Surface 与窗口绑定。 */
    fun attach(next: TextureView, texture: SurfaceTexture, width: Int, height: Int) {
        if (closed) return
        // 尺寸非法时解绑，等待下一次有效回调。
        if (width <= 0 || height <= 0) {
            detach(next)
            return
        }
        try {
            // 先断开旧窗口，再为新尺寸重建 SurfaceTexture 缓冲与 Surface。
            detachWindow()
            view = next
            texture.setDefaultBufferSize(width, height)
            window = Surface(texture)
            bindWindow()
        } catch (error: RuntimeException) {
            unavailableWindow(error)
        } catch (error: OutOfMemoryError) {
            unavailableWindow(error)
        }
    }

    /** 窗口绑定失败时清理资源并隐藏 TextureView，改走位图输出路径。 */
    private fun unavailableWindow(error: Throwable) {
        Timber.tag("IosCurl").w(error, "Window attachment unavailable; using bitmap output")
        detachWindow()
        view?.alpha = 0f
    }

    /** 解绑指定的 TextureView；只处理当前绑定的实例，避免旧回调误清理新窗口。 */
    fun detach(previous: TextureView) {
        if (view !== previous) return
        detachWindow()
        view = null
    }

    /** TextureView 已锁存一帧新内容，此时才可以隐藏快照层。 */
    fun presented(source: TextureView) {
        // 较早排队的缓冲区不能揭开新捕获的页面组合。
        if (view === source && windowReady && submittedValues != null) windowPresented = true
    }

    /** 重建窗口绑定：递增代次、清空已提交帧状态，并按通道选择 TextureView 的透明度。 */
    private fun bindWindow() {
        windowGeneration++
        windowReady = canvasRenderer == null && window?.let { renderer?.bindWindow(it) } == true
        windowPresented = false
        submittedValues = null
        view?.alpha = if (canvasRenderer != null) 0f else if (windowReady || renderer == null) 1f else 0f
    }

    /** 释放窗口 Surface 并失效其代次，使进行中的异步渲染结果被丢弃。 */
    private fun detachWindow() {
        windowGeneration++
        renderer?.bindWindow(null)
        window?.release()
        window = null
        windowReady = false
        windowPresented = false
        submittedValues = null
    }

    /**
     * 上传当前页与目标页位图，并按内容条件选择渲染通道。
     *
     * 优先使用 API 34+ 的硬件 Canvas 通道；不满足条件或构造失败时回退到 GLES 通道。
     * 每次调用都会重建输出尺寸与窗口绑定，因此视口变化无需重新创建本对象。
     */
    fun prepare(current: Bitmap, target: Bitmap, opaquePageBackground: Boolean) {
        if (closed) return
        canvasRenderer = null
        // 背景透明度是逐帧的内容条件而非设备能力：下方分支每次 prepare() 都会重新判断。
        // 若把它锁存进 canvasAvailable，会让持有者在本次模式剩余时间内永久离开 Canvas 快路径。
        outputRect.set(0f, 0f, current.width.toFloat(), current.height.toFloat())
        if (opaquePageBackground && canvasAvailable && Build.VERSION.SDK_INT >= 34) {
            try {
                // Canvas 通道直接绘制到传入的 Canvas，无需窗口绑定。
                renderer?.bindWindow(null)
                canvasRenderer = IosCurlCanvasRenderer(current, target)
                bindWindow()
                failed = false
                return
            } catch (error: RuntimeException) {
                unavailableCanvas(error)
            } catch (error: OutOfMemoryError) {
                unavailableCanvas(error)
            }
        }
        prepareGl(current, target)
    }

    /** GLES 通道：上传纹理、按尺寸重建输出位图，并重新绑定窗口。 */
    private fun prepareGl(current: Bitmap, target: Bitmap) {
        try {
            val next = renderer ?: IosCurlRenderer().also { renderer = it }
            // 两页位图作为纹理上传，窗口不可用时再渲染到 output。
            next.upload(current, target)
            if (output?.width != current.width || output?.height != current.height) {
                val bitmap = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
                output = bitmap
                next.bindOutput(bitmap)
            }
            outputRect.set(0f, 0f, current.width.toFloat(), current.height.toFloat())
            bindWindow()
            failed = false
        } catch (e: RuntimeException) {
            fail(e)
        } catch (e: OutOfMemoryError) {
            fail(e)
        }
    }

    /**
     * 绘制一帧卷曲效果。
     *
     * @return true 表示本帧已由硬件 Canvas 或 TextureView 窗口输出；false 表示调用方应回退到页面快照。
     */
    fun draw(
        canvas: android.graphics.Canvas,
        config: CurlConfig,
        inputValues: CurlValues,
        background: Color,
        spreadNext: Boolean? = null,
    ): Boolean {
        if (closed || failed) return false
        var direct = windowReady && renderer?.hasWindow == true
        val values = inputValues.renderValues()
        // TextureView 的重绘回调不能变成第二个动画时钟：参数未变时直接返回上一次结果。
        if (direct && spreadNext == submittedSpreadNext && submittedValues == values && submittedConfig == config && submittedBackground == background) {
            return windowPresented
        }
        try {
            // 双页中缝采用双面独立纹理，不走单页 CurlLayout 槽位计划；非双页保持原有单页逻辑。
            val material = if (spreadNext != null) {
                CurlMaterial().copy(
                    back = CurlColor(background.red.toDouble(), background.green.toDouble(),
                        background.blue.toDouble(), 0.0),
                    // 双页投影保持轻薄柔和，避免宽灰影带压过页脚与底边。
                    shadow = CurlColor(0.0, 0.0, 0.0, .30),
                )
            } else {
                CurlMaterial().copy(
                    back = CurlColor(background.red.toDouble(), background.green.toDouble(),
                        background.blue.toDouble(), .6), // 原始为背面颜色透明度为 80%
                    shadow = CurlColor(0.0, 0.0, 0.0, .405), // 阴影削弱 10%（0.45 → 0.405）
                )
            }
            // 按输出位图与实际视口的比例缩放网格，避免不同分辨率下卷曲幅度失真。
            val scale = (outputRect.width() / config.width).coerceIn(.1, 4.0)  // 限制缩放比例在 10% 到 400% 之间
            // 双页按半页宽生成网格，配合 SpreadCurlMeshMapper 的 1:1 平移让卷曲弧度与单页 iOS 仿真一致。
            val meshWidth = if (spreadNext != null) config.width * 0.5 else config.width
            // 极端边界（手指贴齐边缘）下原生 update 半径可能为 0，内核要求 radius > 0，统一兜底 1dp。
            val safeValues = if (values.radius > 0.0) values else values.copy(radius = 1.0)
            val frame = mesh.build(CurlMeshInput(safeValues, meshWidth, config.height,
                scale, material = material, shadowSoftness = if (spreadNext != null) 1.1 else 1.0),
                coalesceTriangleStrips = true)
            val (texture, underlays) = if (spreadNext != null) {
                0 to emptyList()
            } else {
                val layout = CurlLayout.build(config)
                val singleTexture = if (layout.passes.single().source.nativeValue < 2) 0 else 1
                singleTexture to layout.underlays.map { (if (it.source.nativeValue < 2) 0 else 1) to it.frame }
            }
            val native = canvasRenderer
            if (Build.VERSION.SDK_INT >= 34 && native != null) {
                if (canvas.isHardwareAccelerated && native.canDraw(config.width, config.height,
                        underlays, background.alpha == 1f, spreadNext)) {
                    try {
                        // 阅读页 Canvas 会在内容之前记录完整背景，因此可启用不透明合成。
                        native.draw(canvas, frame, config.width, config.height, texture,
                            1 - texture, underlays, opaquePageBackground = background.alpha == 1f, spreadNext = spreadNext)
                        return true
                    } catch (error: RuntimeException) {
                        unavailableCanvas(error)
                    } catch (error: OutOfMemoryError) {
                        unavailableCanvas(error)
                    }
                } else if (spreadNext == null) {
                    unavailableCanvas()
                } else {
                    // 双页仅因背景半透明等条件不满足而回退 GLES，不关闭 Canvas 能力。
                    canvasRenderer = null
                }
                // Canvas 通道不可用，改走 GLES 通道。
                prepareGl(native.current, native.target)
                if (failed) return false
                direct = windowReady && renderer?.hasWindow == true
            }
            val renderer = renderer ?: return false
            val bitmap = output ?: return false
            if (direct) {
                // 窗口可用时异步渲染，错误回调需校验代次与渲染器实例，避免误伤新窗口。
                val generation = windowGeneration
                renderer.renderAsync(frame, config.width.toFloat(), config.height.toFloat(), texture,
                    1 - texture, underlays, spreadNext) { error ->
                    if (error != null) main.post {
                        if (generation == windowGeneration && this.renderer === renderer) {
                            unavailableWindow(error)
                        }
                    }
                }
                submittedValues = values
                submittedConfig = config
                submittedBackground = background
                submittedSpreadNext = spreadNext
                // 在首个缓冲区被锁存前保持快照位于窗口之上。
                return windowPresented
            }
            // 无窗口时渲染到离屏位图，再翻转 Y 轴贴到 Canvas（GL 输出原点在左下）。
            renderer.render(frame, config.width.toFloat(), config.height.toFloat(), texture,
                1 - texture, underlays, spreadNext)
            val saved = canvas.save()
            try {
                canvas.translate(0f, outputRect.height())
                canvas.scale(1f, -1f)
                canvas.drawBitmap(bitmap, null, outputRect, paint)
            } finally {
                canvas.restoreToCount(saved)
            }
            return true
        } catch (e: RuntimeException) {
            // 绘制失败时同步释放并置位失败标记，交由上层回退到快照。
            fail(e)
        } catch (e: OutOfMemoryError) {
            fail(e)
        }
        return false
    }

    /** 停用 Canvas 通道：仅真实失败才关闭能力，逐帧条件不满足时保持下次可重试。 */
    private fun unavailableCanvas(error: Throwable? = null) {
        if (error != null) {
            Timber.tag("IosCurl").w(error, "Canvas mesh unavailable; using GLES")
            // 只有真正的驱动/构造失败才禁用该能力；逐帧的 underlay 或软件 Canvas 条件
            // 必须在下次 prepare() 时仍可重试。
            canvasAvailable = false
        }
        canvasRenderer = null
    }

    /** 渲染失败时释放资源并置位 failed，下次 prepare() 可重新构建。 */
    private fun fail(error: Throwable) {
        Timber.tag("IosCurl").w(error, "Curl rendering unavailable; using the page snapshot")
        // 失败帧保持可恢复：释放资源，但让下一次 prepare() 重建。
        release()
        failed = true
    }

    /** 永久关闭本持有者；重复调用安全。 */
    override fun close() {
        if (closed) return
        closed = true
        release()
    }

    /** 释放所有通道资源：Canvas 渲染器、窗口绑定、GLES 渲染器与输出位图。 */
    private fun release() {
        canvasRenderer = null
        detachWindow()
        view?.alpha = 0f
        view = null
        renderer?.close()
        renderer = null
        // Canvas 可能仍引用最后一次输出；让位图生命周期跟随其引用。
        output = null
    }
}
