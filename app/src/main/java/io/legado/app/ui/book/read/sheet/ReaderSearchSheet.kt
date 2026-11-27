package io.legado.app.ui.book.read.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.ui.book.searchContent.SearchContentEffect
import io.legado.app.ui.book.searchContent.SearchContentIntent
import io.legado.app.ui.book.searchContent.SearchContentUiState
import io.legado.app.ui.book.searchContent.SearchContentViewModel
import io.legado.app.ui.book.searchContent.SearchResultItem
import io.legado.app.ui.main.MainRouteSearchContent
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout
import io.legado.app.ui.widget.components.text.AppText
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
    autoFocus: Boolean,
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
    AppModalBottomSheet(
        show = true,
        onDismissRequest = onDismiss,
        title = "全文搜索",
        mochiLayout = MochiSheetLayout.HalfScreen,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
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
                    modifier = Modifier.padding(vertical = 24.dp),
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(
                        items = state.searchResults,
                        key = { index, result ->
                            "${result.chapterIndex}-${result.queryIndexInChapter}-$index"
                        },
                    ) { _, result ->
                        SearchResultItem(
                            modifier = Modifier,
                            result = result,
                            isEInkMode = state.isEInkMode,
                            isCurrentChapter = result.chapterIndex == state.durChapterIndex,
                            onClick = { onIntent(SearchContentIntent.OpenResult(result)) },
                        )
                    }
                }
            }
        }
    }
}
