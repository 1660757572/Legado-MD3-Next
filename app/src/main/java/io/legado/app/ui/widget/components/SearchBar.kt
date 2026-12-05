package io.legado.app.ui.widget.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.CoroutineScope
import top.yukonga.miuix.kmp.theme.MiuixTheme
import ui.feice.mochi.basic.MochiSearchBar
import ui.feice.mochi.effect.glass.LocalMochiBackdrop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchBar(
    modifier: Modifier = Modifier,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit = {},
    placeholder: String? = null,
    leadingIcon: @Composable (() -> Unit)? = {
        AppIcon(
            modifier = Modifier.padding(horizontal = 12.dp),
            imageVector = AppIcons.Search,
            contentDescription = null
        )
    },
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    scrollState: LazyListState? = null,
    scope: CoroutineScope = rememberCoroutineScope(),
    trailingIcon: @Composable (() -> Unit)? = null,
    autoFocus: Boolean = true,
    dropdownMenu: (@Composable (onDismiss: () -> Unit) -> Unit)? = null
) {
    val textFieldState = rememberTextFieldState(initialText = query)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var hasFocused by rememberSaveable { mutableStateOf(false) }

    val submitSearch: (String) -> Unit = { value ->
        onSearch(value)
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(autoFocus) {
        if (autoFocus && !hasFocused) {
            focusRequester.requestFocus()
            // 某些情况下需要手动调用 show() 确保键盘弹出
            keyboardController?.show()
            hasFocused = true
        } else if (!autoFocus && hasFocused) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    LaunchedEffect(query) {
        if (query != textFieldState.text.toString()) {
            textFieldState.edit {
                replace(0, length, query)
            }
        }
    }

    LaunchedEffect(textFieldState.text) {
        snapshotFlow { textFieldState.text.toString() }
            .collect { newText ->
                if (newText != query) {
                    onQueryChange(newText)
                }
            }
    }

    val isMiuix = LegadoTheme.composeEngine == ComposeEngine.Miuix
    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi
    // 背景统一降 20% 不透明度：Mochi 主题下输入框不再像一块实心灰砖，
    // 其他引擎也保持同一观感。
    val resolvedBackgroundColor = when {
        backgroundColor != Color.Unspecified -> backgroundColor.copy(alpha = backgroundColor.alpha * 0.8f)
        isMiuix -> MiuixTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f)
    }
    val resolvedPlaceholder = placeholder ?: stringResource(R.string.search_placeholder)

    if (isMochi) {
        // 搜索栏在书架等页面挂在顶栏的 bottomContent 里，那里能拿到页面背景来源，
        // MochiSearchBar 会把自己画成玻璃并带一层外阴影：出现瞬间先看到一块灰影再淡出。
        // 列表里的搜索框不需要玻璃，这里屏蔽背景来源，让它保持纯色胶囊。
        CompositionLocalProvider(LocalMochiBackdrop provides null) {
            MochiSearchBar(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = submitSearch,
                modifier = modifier
                    .fillMaxWidth()
                    // 上下各留一点间距，不再贴着标题/分类条；
                    // 下边比上边多留些，和下方的分组 chip 拉开距离。
                    .padding(top = 8.dp, bottom = 14.dp),
                placeholder = resolvedPlaceholder,
                cancelText = stringResource(R.string.clear),
            )
        }
        return
    }

    when (LegadoTheme.composeEngine) {
        ComposeEngine.Miuix -> {
            AppDenseTextField(
                state = textFieldState,
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .focusRequester(focusRequester),
                placeholder = { AppText(resolvedPlaceholder) },
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = {
                    submitSearch(textFieldState.text.toString())
                },
                lineLimits = TextFieldLineLimits.SingleLine,
                backgroundColor = resolvedBackgroundColor,
                miuixUseSearchBarInputField = true,
                miuixSearchBarLabel = resolvedPlaceholder,
                miuixOnSearch = submitSearch,
            )
        }
        ComposeEngine.Material, ComposeEngine.Mochi, ComposeEngine.Coui -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(32.dp),
                color = resolvedBackgroundColor
            ) {
                AppDenseTextField(
                    state = textFieldState,
                    modifier = modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    placeholder = { AppText(resolvedPlaceholder) },
                    placeholderText = resolvedPlaceholder,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = {
                        submitSearch(textFieldState.text.toString())
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    backgroundColor = Color.Transparent
                )
            }
        }
    }
}
