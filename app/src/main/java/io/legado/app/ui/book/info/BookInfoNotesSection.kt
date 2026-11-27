package io.legado.app.ui.book.info

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.tabRow.CardTabRow
import io.legado.app.ui.widget.components.text.AppText

private const val NOTE_PAGE = 0
private const val BOOKMARK_PAGE = 1

/**
 * 详情页「笔记」分段：左笔记、右书签，内部再次用分段选择器区分。
 * 数据按书名+作者订阅，换源后仍能看到同一本书的笔记。
 */
@Composable
fun BookInfoNotesSection(
    bookmarks: List<BookInfoBookmarkUi>,
    notes: List<BookInfoNoteUi>,
    modifier: Modifier = Modifier,
    fillAvailableHeight: Boolean = false,
    onItemClick: (chapterIndex: Int, chapterPosition: Int) -> Unit = { _, _ -> },
) {
    var page by rememberSaveable { mutableIntStateOf(NOTE_PAGE) }

    Column(
        modifier = modifier
            .then(if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
    ) {
        CardTabRow(
            tabTitles = listOf(
                "${stringResource(R.string.marks)} ${notes.size}",
                "${stringResource(R.string.bookmark)} ${bookmarks.size}",
            ),
            selectedTabIndex = page,
            onTabSelected = { page = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            scrollable = false,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (fillAvailableHeight) {
                        Modifier.weight(1f).verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val currentSize = if (page == NOTE_PAGE) notes.size else bookmarks.size
            if (currentSize == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp)
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyMessage(
                        message = if (page == NOTE_PAGE) {
                            stringResource(R.string.book_info_notes_empty)
                        } else {
                            stringResource(R.string.no_bookmark)
                        }
                    )
                }
            } else if (page == NOTE_PAGE) {
                notes.forEach { note ->
                    NoteCard(
                        chapterName = note.chapterName,
                        quote = note.selectedText,
                        body = note.note.ifBlank { note.selectedText },
                        onClick = { onItemClick(note.chapterIndex, note.chapterPosition) },
                    )
                }
            } else {
                bookmarks.forEach { bookmark ->
                    NoteCard(
                        chapterName = bookmark.chapterName,
                        body = bookmark.text,
                        onClick = { onItemClick(bookmark.chapterIndex, bookmark.chapterPosition) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    chapterName: String,
    body: String,
    quote: String = "",
    onClick: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LegadoTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (chapterName.isNotBlank()) {
            AppText(
                text = chapterName,
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        if (quote.isNotBlank() && quote != body) {
            AppText(
                text = "「${quote.trim()}」",
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
        if (body.isNotBlank()) {
            AppText(
                text = body,
                style = LegadoTheme.typography.bodyMedium,
                color = LegadoTheme.colorScheme.onSurface,
            )
        }
    }
}
