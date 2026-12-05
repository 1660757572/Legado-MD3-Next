package io.legado.app.ui.book.read

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.widget.components.card.NormalCard
import ui.feice.mochi.theme.MochiTheme
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.glassSurface

internal val LocalReaderSelectionBackdrop = compositionLocalOf<ReaderSelectionBackdrop?> { null }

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
        // Mochi 风格的菜单面板：亚克力面板 + 阅读层高斯模糊 + 顶部边缘高光。
        val shape = RoundedCornerShape(cornerRadius)
        val colors = MochiTheme.colorScheme
        val backdrop = LocalReaderSelectionBackdrop.current?.takeIf { it.hasRecordedContent }
        Box(
            modifier = modifier
                .shadow(elevation.coerceAtLeast(8.dp), shape, clip = false)
                .clip(shape)
                .drawWithContent {
                    drawContent()
                    // 顶部向内渐隐的一层白色光泽，让面板看起来有厚度。
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.18f),
                            0.36f to Color.White.copy(alpha = 0.04f),
                            1f to Color.Transparent,
                        ),
                    )
                    // 顶部 1dp 边缘高光：中间亮、两端淡出。
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.18f to Color.White.copy(alpha = 0.55f),
                            0.82f to Color.White.copy(alpha = 0.55f),
                            1f to Color.Transparent,
                        ),
                        start = Offset(0f, 0.5.dp.toPx()),
                        end = Offset(size.width, 0.5.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .border(0.7.dp, colors.outlineVariant.copy(alpha = 0.35f), shape),
        ) {
            if (backdrop != null) {
                // Popup 独立于阅读层，用预录制的阅读界面 GraphicsLayer 做真实背景采样。
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .blur(26.dp, BlurredEdgeTreatment.Unbounded),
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
                        colors.surfaceContainerHigh.copy(alpha = 0.90f),
                    ),
            )
            Column(content = content)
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
