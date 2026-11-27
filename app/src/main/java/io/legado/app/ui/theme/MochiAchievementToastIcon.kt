package io.legado.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon

/**
 * Mochi 提示里的成就徽章图标：圆底 + 实心符号，和成就页的徽章同一套图标名。
 * 圆底只用 tint 的低透明度，胶囊底色（inverseSurface）上仍然读得清。
 */
@Composable
internal fun MochiAchievementToastIcon(iconName: String, tint: Color) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        MochiIonicon(
            name = iconName,
            contentDescription = null,
            tint = tint,
            size = 20.dp,
            style = MochiIconStyle.Filled,
            optical = false,
        )
    }
}
