package io.legado.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.legado.app.R

/**
 * 应用自带的思源宋体（Noto Serif SC Regular）。
 *
 * 首页「回忆」这类引文需要稳定的宋体观感，而 `FontFamily.Serif` 在部分国产 ROM 上
 * 的中文回退目标是黑体，看起来和设计稿不符；这里把字重随包内置，不再依赖系统衬线字体。
 */
val AppSerifFontFamily: FontFamily = FontFamily(
    Font(R.font.noto_serif_sc, FontWeight.Normal),
)
