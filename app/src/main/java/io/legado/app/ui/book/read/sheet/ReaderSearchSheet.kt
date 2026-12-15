package io.legado.app.ui.book.read.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.ui.book.searchContent.SearchContentEffect
import io.legado.app.ui.book.searchContent.SearchContentIntent
import io.legado.app.ui.book.searchContent.SearchContentUiState
import io.legado.app.ui.book.searchContent.SearchContentViewModel
import io.legado.app.ui.main.MainRouteSearchContent
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * 阅读页内的全文搜索 sheet。
 *
 * 之前全文搜索是一个独立的 Navigation 二级页，从阅读页跳转时整屏切换很生硬。
 * 这里沿用 [SearchContentViewModel] 的搜索与结果定位能力，只把呈现改为底部 sheet，
 * 结果回传仍走 [io.legado.app.ui.book.searchContent.SearchContentResult]。
 */
@Composable
fun ReaderSearchSheetHost(
    bookUrl: String,
    searchWord: String?,
    autoFocus: Boolean = false,
    onDismiss: () -> Unit,
    viewModel: SearchContentViewModel = koinViewModel(
        key = "reader-search-$bookUrl",
        parameters = { parametersOf(MainRouteSearchContent(bookUrl, searchWord, 0, autoFocus)) },
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            if (effect is SearchContentEffect.NavigateBack) onDismiss()
        }
    }
    LaunchedEffect(searchWord) {
        if (!searchWord.isNullOrBlank()) {
            viewModel.onIntent(SearchContentIntent.SubmitSearch(searchWord))
        }
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.onIntent(SearchContentIntent.LeaveSearch) }
    }
    ReaderSearchSheet(
        state = state,
        autoFocus = autoFocus,
        onIntent = viewModel::onIntent,
        onDismiss = onDismiss,
    )
}

@Composable
fun ReaderSearchSheet(
    state: SearchContentUiState,
    autoFocus: Boolean,
    onIntent: (SearchContentIntent) -> Unit,
    onDismiss: () -> Unit,
) {
    // Mochi 下让面板自带滚动（Compact）：正文高度跟随内容，键盘收起后不会有
    // 「列表被 520dp 截断、下面剩一整块面板底色」的白块。
    // 其他引擎仍走 HalfScreen + 固定高度滚动，避免 ModalBottomSheet 内的长列表被裁掉。
    val mochiScrollBody = LegadoTheme.composeEngine == ComposeEngine.Mochi
    AppModalBottomSheet(
        show = true,
        onDismissRequest = onDismiss,
        title = "全文搜索",
        mochiLayout = if (mochiScrollBody) {
            MochiSheetLayout.Compact
        } else {
            MochiSheetLayout.HalfScreen
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Compact 走 MochiSheetContent，它已经按面板头部按钮做了左右内缩，
                // 这里不再叠 16dp，否则正文比标题窄一截。
                .padding(
                    start = if (mochiScrollBody) 0.dp else 16.dp,
                    end = if (mochiScrollBody) 0.dp else 16.dp,
                    bottom = 16.dp,
                ),
        ) {
            SearchBar(
                modifier = Modifier.fillMaxWidth(),
                query = state.searchQuery,
                onQueryChange = { onIntent(SearchContentIntent.UpdateQuery(it)) },
                onSearch = { onIntent(SearchContentIntent.SubmitSearch(it)) },
                placeholder = stringResource(R.string.search_chapters),
                autoFocus = autoFocus,
            )
            if (state.isSearching) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
            // 搜索框和结果之间留 20dp，贴在一起时结果卡片像是输入框的一部分。
            Spacer(modifier = Modifier.height(20.dp))
            when {
                state.error != null -> AppText(
                    text = state.error.message ?: "搜索失败",
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 24.dp),
                )

                state.searchResults.isEmpty() && !state.isSearching -> AppText(
                    text = if (state.searchQuery.isBlank()) {
                        "输入关键词后搜索全书正文"
                    } else {
                        "全书没有找到“${state.searchQuery}”"
                    },
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                )

                else -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let {
                            if (mochiScrollBody) {
                                it
                            } else {
                                it.heightIn(max = 520.dp).verticalScroll(rememberScrollState())
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.searchResults.forEach { result ->
                        Card(
                            onClick = { onIntent(SearchContentIntent.OpenResult(result)) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = LegadoTheme.colorScheme.surfaceContainerHigh,
                            ),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                AppText(
                                    text = result.getTitleAnnotatedString(
                                        accentColor = LegadoTheme.colorScheme.primary,
                                        isEInkMode = state.isEInkMode,
                                    ),
                                    style = LegadoTheme.typography.titleSmall,
                                    color = LegadoTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(
                                    color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                AppText(
                                    text = result.getContentAnnotatedString(
                                        textColor = LegadoTheme.colorScheme.onSurface,
                                        accentColor = LegadoTheme.colorScheme.primary,
                                        backgroundColor = LegadoTheme.colorScheme.primaryContainer,
                                        isEInkMode = state.isEInkMode,
                                    ),
                                    style = LegadoTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
