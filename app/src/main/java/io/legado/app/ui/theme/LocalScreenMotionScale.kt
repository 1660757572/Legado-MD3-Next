package io.legado.app.ui.theme

import androidx.compose.runtime.compositionLocalOf

/**
 * 当前页面内弹窗、面板、下拉菜单等过渡动画的时长倍率。
 *
 * 默认 1f；需要把页面内组件统一到外观「动画速率」设置的页面（如书籍信息编辑页）显式提供。
 */
val LocalScreenMotionScale = compositionLocalOf { 1f }