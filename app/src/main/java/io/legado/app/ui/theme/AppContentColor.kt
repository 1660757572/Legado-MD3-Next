package io.legado.app.ui.theme

import androidx.compose.material3.LocalContentColor as MaterialLocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import top.yukonga.miuix.kmp.theme.LocalContentColor as MiuixLocalContentColor
import ui.feice.mochi.theme.LocalContentColor as MochiLocalContentColor

/**
 * 主题根写入的内容色，用来判断 material3 的 [MaterialLocalContentColor] 是否被更具体的
 * 容器（Surface、反色卡片）改写过。见 [appContentColor]。
 */
val LocalAppRootContentColor = staticCompositionLocalOf { Color.Unspecified }

@Composable
fun ProvideAppContentColor(
    contentColor: Color,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        MaterialLocalContentColor provides contentColor,
        MiuixLocalContentColor provides contentColor,
        MochiLocalContentColor provides contentColor,
        LocalAppRootContentColor provides contentColor,
        content = content
    )
}

/**
 * 文本 / 图标的默认前景色。
 *
 * material3 的内容色被具体容器改写过（Surface 给了 onSecondaryContainer、白卡片给了黑字等）时
 * 一律优先用它；没被改写过（还是主题根色）时才跟随当前引擎的组件体系：
 * Mochi 按钮 / Mochi 卡片只写自己的 `LocalContentColor`，不会写 material3 的，
 * 反过来取会拿到主题根色——现代黑白深色下就是白底白图标。
 */
@Composable
fun appContentColor(): Color {
    val material = MaterialLocalContentColor.current
    val root = LocalAppRootContentColor.current
    val overriddenByContainer = root.isSpecified && material != root
    if (!overriddenByContainer) {
        val engineColor = when (LegadoTheme.composeEngine) {
            ComposeEngine.Mochi -> MochiLocalContentColor.current
            ComposeEngine.Miuix -> MiuixLocalContentColor.current
            else -> Color.Unspecified
        }
        if (engineColor.isSpecified) return engineColor
    }
    return material
}
