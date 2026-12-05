package io.legado.app.ui.widget.components.icon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme

/**
 * 1. 基础 AppIcon 实现
 */
@Composable
fun AppIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val defaultTintColor = io.legado.app.ui.theme.appContentColor()
    val finalTint = tint.takeOrElse { defaultTintColor }

    val colorFilter = remember(finalTint) {
        if (finalTint == Color.Unspecified) null else ColorFilter.tint(finalTint)
    }

    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }

    Box(
        modifier
            .defaultIconSize(painter)
            .paint(painter, colorFilter = colorFilter, contentScale = ContentScale.Fit)
            .then(semantics)
    )
}

@Composable
fun AppIcon(
    imageVector: ImageVector?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    if (imageVector == null) return

    // 所有走 AppIcon 的 Material 图标在 Mochi 主题下统一换成 filled Ionicons；
    // 映射表没有的图标仍保留原图，调用方不需要逐个判断引擎。
    val resolved = AppIcons.mochiOrNull(imageVector) ?: imageVector
    // Mochi 的 chevron 字形在 20dp 槽位里明显偏大，箭头类图标统一按 64.7% 缩放绘制
    //（51.75% 基础上再放大 25%），布局尺寸不变，只调整可见笔画。
    val chevronScale = LegadoTheme.composeEngine == ComposeEngine.Mochi && resolved.isChevronIcon()
    AppIcon(
        painter = rememberVectorPainter(resolved),
        contentDescription = contentDescription,
        modifier = if (chevronScale) {
            modifier.graphicsLayer {
                scaleX = 0.646875f
                scaleY = 0.646875f
            }
        } else {
            modifier
        },
        tint = tint,
    )
}

/** 箭头类图标（Material 的键盘箭头 / Mochi 的 chevron-*）判定，见本文件顶部说明。 */
private fun ImageVector.isChevronIcon(): Boolean =
    name.substringAfterLast('.') in CHEVRON_ICON_NAMES

private val CHEVRON_ICON_NAMES = setOf(
    "KeyboardArrowUp",
    "KeyboardArrowDown",
    "KeyboardArrowLeft",
    "KeyboardArrowRight",
    "ArrowBack",
    "ArrowForward",
    "ExpandMore",
    "ExpandLess",
    "ArrowDropUp",
    "ArrowDropDown",
    "chevron-up",
    "chevron-down",
    "chevron-back",
    "chevron-forward",
)

/**
 * 3. 辅助扩展函数：处理图标的默认尺寸
 * M3 和 MIUIX 内部都有 defaultSizeFor，如果 painter 没有固有尺寸，默认设为 24.dp
 */
private fun Modifier.defaultIconSize(painter: Painter): Modifier {
    return this.then(
        if (painter.intrinsicSize == Size.Unspecified || painter.intrinsicSize.isUnspecified) {
            Modifier.size(24.dp)
        } else {
            Modifier
        }
    )
}