package io.legado.app.ui.book.info

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.CompactSearchField
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.card.SelectionItemCard
import io.legado.app.ui.widget.components.image.cover.BookshelfCover
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText

/** 书籍详情页「系列书籍」Sheet：列出当前书所属系列的其他书，点击跳转到对应详情页。 */
@Composable
fun BookInfoSeriesSheet(
    show: Boolean,
    seriesBooks: List<BookInfoSeriesBookUi>,
    onDismissRequest: () -> Unit,
    onBookClick: (BookInfoSeriesBookUi) -> Unit,
    onOrganizeClick: () -> Unit,
) {
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.book_info_series_books),
        startAction = {
            MediumTonalButton(
                onClick = onOrganizeClick,
                icon = Icons.Default.Tune,
                contentDescription = stringResource(R.string.book_info_series_organize),
            )
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (seriesBooks.isEmpty()) {
                AppText(
                    text = stringResource(R.string.book_info_series_empty),
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(seriesBooks, key = { it.bookUrl }) { book ->
                        SelectionItemCard(
                            title = book.name,
                            subtitle = book.author.takeIf { it.isNotBlank() },
                            inSelectionMode = false,
                            onToggleSelection = { onBookClick(book) },
                            leadingContent = {
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .aspectRatio(5f / 7f),
                                ) {
                                    BookshelfCover(
                                        name = book.name,
                                        author = book.author,
                                        path = book.coverPath,
                                        sourceOrigin = book.origin,
                                        radius = 8.dp,
                                        modifier = Modifier.fillMaxSize(),
                                        coverModifier = Modifier.fillMaxSize(),
                                        bookUrl = book.bookUrl,
                                        crossfadeOnLoad = false,
                                        showSpine = false,
                                    )
                                }
                            },
                            containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

/** 「系列书归纳」选择 Sheet：在当前书架的其他书中多选同系列成员。 */
@Composable
fun BookInfoSeriesPickerSheet(
    show: Boolean,
    currentBookUrl: String?,
    candidates: List<BookInfoSeriesBookUi>,
    initialSelected: Set<String>,
    onDismissRequest: () -> Unit,
    onConfirm: (List<String>) -> Unit,
) {
    val candidateUrls = remember(candidates) { candidates.map { it.bookUrl }.toSet() }
    var selected by remember(show, currentBookUrl, initialSelected, candidateUrls) {
        mutableStateOf<Set<String>>(
            initialSelected.filter { it != currentBookUrl && it in candidateUrls }.toSet()
        )
    }
    var query by remember(show, currentBookUrl) { mutableStateOf("") }
    val filteredCandidates = remember(candidates, query) {
        val keyword = query.trim()
        if (keyword.isEmpty()) {
            candidates
        } else {
            candidates.filter { book ->
                book.name.contains(keyword, ignoreCase = true) ||
                    book.author.contains(keyword, ignoreCase = true)
            }
        }
    }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.book_info_series_picker_title),
        endAction = {
            MediumTonalButton(
                onClick = { onConfirm(selected.toList()) },
                icon = Icons.Default.Check,
                contentDescription = stringResource(R.string.confirm),
            )
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CompactSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = stringResource(R.string.book_info_series_search_placeholder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
            )
            AppText(
                text = stringResource(R.string.book_info_series_picker_summary, selected.size),
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            if (candidates.isEmpty()) {
                AppText(
                    text = stringResource(R.string.book_info_series_none_candidates),
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                )
            } else if (filteredCandidates.isEmpty()) {
                AppText(
                    text = stringResource(R.string.book_info_series_search_empty),
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredCandidates, key = { it.bookUrl }) { book ->
                        val isSelected = book.bookUrl in selected
                        SelectionItemCard(
                            title = book.name,
                            subtitle = book.author.takeIf { it.isNotBlank() },
                            isSelected = isSelected,
                            inSelectionMode = true,
                            onToggleSelection = {
                                selected = if (isSelected) {
                                    selected - book.bookUrl
                                } else {
                                    selected + book.bookUrl
                                }
                            },
                            selectionLeadingContent = {
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .aspectRatio(5f / 7f),
                                ) {
                                    BookshelfCover(
                                        name = book.name,
                                        author = book.author,
                                        path = book.coverPath,
                                        sourceOrigin = book.origin,
                                        radius = 8.dp,
                                        modifier = Modifier.fillMaxSize(),
                                        coverModifier = Modifier.fillMaxSize(),
                                        bookUrl = book.bookUrl,
                                        crossfadeOnLoad = false,
                                        showSpine = false,
                                    )
                                }
                            },
                            containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
