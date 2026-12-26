package io.legado.app.ui.book.read

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.widget.components.card.NormalCard
import ui.feice.mochi.theme.MochiTheme
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.glassSurface

internal val LocalReaderSelectionBackdrop = compositionLocalOf<ReaderSelectionBackdrop?> { null }

/** 选区菜单的指向小三角落在面板的哪一侧。 */
internal enum class SelectionMenuTailSide { Top, Bottom }

/**
 * iOS 风格选区菜单的指向小三角。
 *
 * [anchorX] 是期望的三角尖端相对面板左侧的 px 位置；真正绘制时会按圆角收进面板范围内。
 */
internal data class SelectionMenuTail(
    val side: SelectionMenuTailSide,
    val anchorX: Float,
)

private val SelectionTailHeight = 8.dp
private val SelectionTailHalfWidth = 9.dp

/**
 * 面板 + 指向小三角的单轮廓形状。
 * 三角直接拼进圆角矩形的外轮廓（而不是追加子路径），这样填充和描边都不会在
 * 三角底边留下接缝，箭头看起来是一个完整、锐利的三角形。
 */
private fun iosMenuShape(
    cornerPx: Float,
    tail: SelectionMenuTail?,
    tailHeightPx: Float,
    tailHalfPx: Float,
): Shape = GenericShape { size, _ ->
    val panelTop = if (tail?.side == SelectionMenuTailSide.Top) tailHeightPx else 0f
    val panelBottom = size.height - if (tail?.side == SelectionMenuTailSide.Bottom) tailHeightPx else 0f
    val radius = minOf(cornerPx, size.width / 2f, (panelBottom - panelTop) / 2f).coerceAtLeast(0f)
    if (tail == null) {
        addRoundRect(
            RoundRect(
                left = 0f,
                top = panelTop,
                right = size.width,
                bottom = panelBottom,
                cornerRadius = CornerRadius(radius),
            )
        )
        return@GenericShape
    }

    val margin = radius + tailHalfPx
    val cx = if (size.width > margin * 2f) {
        tail.anchorX.coerceIn(margin, size.width - margin)
    } else {
        size.width / 2f
    }
    val half = minOf(
        tailHalfPx,
        (cx - radius).coerceAtLeast(0f),
        (size.width - radius - cx).coerceAtLeast(0f),
    )
    val tipY = if (tail.side == SelectionMenuTailSide.Top) 0f else size.height

    val path = Path().apply {
        if (tail.side == SelectionMenuTailSide.Top) {
            moveTo(radius, panelTop)
            if (half > 0f) {
                lineTo(cx - half, panelTop)
                lineTo(cx, tipY)
                lineTo(cx + half, panelTop)
            }
            lineTo(size.width - radius, panelTop)
            arcTo(
                Rect(size.width - radius * 2f, panelTop, size.width, panelTop + radius * 2f),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            lineTo(size.width, panelBottom - radius)
            arcTo(
                Rect(size.width - radius * 2f, panelBottom - radius * 2f, size.width, panelBottom),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            lineTo(radius, panelBottom)
            arcTo(
                Rect(0f, panelBottom - radius * 2f, radius * 2f, panelBottom),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            lineTo(0f, panelTop + radius)
            arcTo(
                Rect(0f, panelTop, radius * 2f, panelTop + radius * 2f),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
        } else {
            moveTo(radius, panelTop)
            lineTo(size.width - radius, panelTop)
            arcTo(
                Rect(size.width - radius * 2f, panelTop, size.width, panelTop + radius * 2f),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            lineTo(size.width, panelBottom - radius)
            arcTo(
                Rect(size.width - radius * 2f, panelBottom - radius * 2f, size.width, panelBottom),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            if (half > 0f) {
                lineTo(cx + half, panelBottom)
                lineTo(cx, tipY)
                lineTo(cx - half, panelBottom)
            }
            lineTo(radius, panelBottom)
            arcTo(
                Rect(0f, panelBottom - radius * 2f, radius * 2f, panelBottom),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            lineTo(0f, panelTop + radius)
            arcTo(
                Rect(0f, panelTop, radius * 2f, panelTop + radius * 2f),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
        }
        close()
    }
    addPath(path, Offset.Zero)
}

// Selection menus retain their Popup windows for focus, IME, and dismissal. Use screen
// coordinates to sample the reader layer across the two Compose roots.
internal class ReaderSelectionBackdrop(private val layer: GraphicsLayer) : Backdrop {
    private var sourceCoordinates: LayoutCoordinates? = null
    private var targetCoordinates: LayoutCoordinates? = null
    var hasRecordedContent by mutableStateOf(false)
        private set

    override val isCoordinatesDependent = true

    /** 在 Popup 内按屏幕坐标画出阅读层，供高斯模糊后作为亚克力底。 */
    fun Modifier.drawReaderBackdrop(): Modifier = this
        .onGloballyPositioned { targetCoordinates = it }
        .drawBehind {
            val source = sourceCoordinates?.takeIf { it.isAttached } ?: return@drawBehind
            val target = targetCoordinates?.takeIf { it.isAttached } ?: return@drawBehind
            val offset = target.positionOnScreen() - source.positionOnScreen()
            if (!offset.isSpecified) return@drawBehind
            withTransform({
                translate(-offset.x, -offset.y)
            }) {
                drawLayer(layer)
            }
        }

    fun Modifier.recordReaderWhileSelecting(menuState: State<TextMenuState?>): Modifier = this
        .onGloballyPositioned { sourceCoordinates = it }
        .drawWithContent {
            if (menuState.value != null) {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
                if (!hasRecordedContent) hasRecordedContent = true
            } else {
                drawContent()
            }
        }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float,
    ) {
        val source = sourceCoordinates?.takeIf { it.isAttached } ?: return
        val target = coordinates?.takeIf { it.isAttached } ?: return
        val offset = target.positionOnScreen() - source.positionOnScreen()
        if (!offset.isSpecified) return
        val scaleFactor = 1f / downscaleFactor.coerceAtLeast(1f)
        withTransform({
            translate(-offset.x * scaleFactor, -offset.y * scaleFactor)
            scale(scaleFactor, scaleFactor, Offset.Zero)
        }) {
            drawLayer(layer)
        }
    }
}

@Composable
internal fun ReaderSelectionMenuSurface(
    modifier: Modifier,
    cornerRadius: Dp,
    elevation: Dp,
    tail: SelectionMenuTail? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LegadoTheme.composeEngine == ComposeEngine.Miuix &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LocalAppUiConfiguration.current.theme.useHyperOs4Components
    ) {
        val surface = glassSurface(
            backdrop = LocalReaderSelectionBackdrop.current?.takeIf { it.hasRecordedContent },
            visuals = GlassPopupDefaults.visuals(),
        )
        Column(modifier.then(surface(RoundedCornerShape(cornerRadius))), content = content)
    } else if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        // iOS 风格选区菜单：磨砂半透明面板 + 细描边 + 指向选区的小三角。
        // 去掉了旧的顶部光泽渐变和 1dp 高光线（那层「高光」是 Mochi 亚克力观感，不是 iOS 的）。
        val dark = LegadoTheme.isDark
        val density = LocalDensity.current
        val tailHeightPx = with(density) { SelectionTailHeight.toPx() }
        val tailHalfPx = with(density) { SelectionTailHalfWidth.toPx() }
        val cornerPx = with(density) { cornerRadius.toPx() }
        val shape = remember(cornerPx, tail, tailHeightPx, tailHalfPx) {
            iosMenuShape(cornerPx, tail, tailHeightPx, tailHalfPx)
        }
        // iOS 系统材质色：浅色近白、深色中性深灰，都是高模糊 + 约 80% 不透明度的磨砂。
        val panelColor = if (dark) {
            Color(0xFF2B2B2E).copy(alpha = 0.80f)
        } else {
            Color(0xFFF7F7F9).copy(alpha = 0.78f)
        }
        val hairline = if (dark) {
            Color.White.copy(alpha = 0.12f)
        } else {
            Color.Black.copy(alpha = 0.08f)
        }
        val backdrop = LocalReaderSelectionBackdrop.current?.takeIf { it.hasRecordedContent }
        val tailTop = tail?.side == SelectionMenuTailSide.Top
        val tailBottom = tail?.side == SelectionMenuTailSide.Bottom
        Box(
            modifier = modifier
                .shadow(elevation, shape, clip = false)
                .clip(shape),
        ) {
            if (backdrop != null) {
                // Popup 独立于阅读层，用预录制的阅读界面 GraphicsLayer 做真实背景采样。
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .blur(20.dp, BlurredEdgeTreatment.Unbounded),
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .then(with(backdrop) { Modifier.drawReaderBackdrop() }),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        // 没有可采样的阅读层时（极少数路径）调高不透明度，保证文字可读。
                        if (backdrop != null) panelColor else panelColor.copy(alpha = 0.96f),
                    ),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(0.5.dp, hairline, shape),
            )
            Column(
                modifier = Modifier.padding(
                    top = if (tailTop) SelectionTailHeight else 0.dp,
                    bottom = if (tailBottom) SelectionTailHeight else 0.dp,
                ),
                content = content,
            )
        }
    } else {
        NormalCard(
            modifier = modifier,
            cornerRadius = cornerRadius,
            elevation = elevation,
            containerColor = LegadoTheme.colorScheme.surfaceBright,
            content = content,
        )
    }
}
