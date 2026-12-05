package io.legado.app.ui.book.read

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 当前是否有阅读界面在场。
 *
 * 「仅在阅读时启用护眼」需要在 Activity 根部判断，而根部拿不到阅读页的 Composition；
 * 阅读路由在进入/离开时登记一次计数即可。计数而不是布尔，是因为多栏/预加载可能同时
 * 组合多个阅读页，只要还有一个在，就应当继续护眼。
 */
object ReadSessionPresence {
    private var count = 0
    private val activeState = MutableStateFlow(false)

    val active: StateFlow<Boolean> = activeState.asStateFlow()

    fun enter() {
        count += 1
        if (count == 1) activeState.value = true
    }

    fun exit() {
        if (count == 0) return
        count -= 1
        if (count == 0) activeState.value = false
    }
}
