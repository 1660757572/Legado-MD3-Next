package io.legado.app.ui.widget.components.bookmark

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.data.entities.Bookmark
import io.legado.app.ui.widget.components.AppTextFieldSurface
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import ui.feice.mochi.basic.MochiTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkEditSheet(
    show: Boolean,
    bookmark: Bookmark,
    onDismiss: () -> Unit,
    onSave: (Bookmark) -> Unit,
    onDelete: (Bookmark) -> Unit
) {
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var bookText by remember(bookmark) { mutableStateOf(bookmark.bookText) }
    var content by remember(bookmark) { mutableStateOf(bookmark.content) }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        title = bookmark.chapterName,
        startAction = {
            MediumTonalButton(
                onClick = { showDeleteConfirmDialog = true },
                icon = AppIcons.Delete,
                contentDescription = stringResource(R.string.delete)
            )
        },
        endAction = {
            MediumTonalButton(
                onClick = {
                    val newBookmark = bookmark.apply {
                        this.bookText = bookText
                        this.content = content
                    }
                    onSave(newBookmark)
                },
                icon = AppIcons.Check,
                contentDescription = stringResource(R.string.action_save)
            )
        }
    ) {
        BookmarkEditContent(
            bookmark = bookmark,
            bookText = bookText,
            onBookTextChange = { bookText = it },
            content = content,
            onContentChange = { content = it },
        )
    }

    AppAlertDialog(
        show = showDeleteConfirmDialog,
        onDismissRequest = { showDeleteConfirmDialog = false },
        title = stringResource(R.string.confirm_delete_bookmark),
        text = stringResource(R.string.delete_bookmark_message),
        confirmText = stringResource(R.string.delete),
        onConfirm = {
            showDeleteConfirmDialog = false
            onDelete(bookmark)
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { showDeleteConfirmDialog = false }
    )
}

@Composable
fun BookmarkEditContent(
    bookmark: Bookmark,
    bookText: String,
    onBookTextChange: (String) -> Unit,
    content: String,
    onContentChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        BookmarkField(
            value = bookText,
            onValueChange = onBookTextChange,
            label = stringResource(R.string.bookmark_original_text),
        )

        Spacer(modifier = Modifier.height(12.dp))

        BookmarkField(
            value = content,
            onValueChange = onContentChange,
            label = stringResource(R.string.bookmark_note),
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun BookmarkField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
) {
    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppText(
                text = label,
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
            MochiTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = label,
                singleLine = false,
                maxLines = Int.MAX_VALUE,
                maxLength = null,
                clearButton = true,
            )
        }
    } else {
        AppTextFieldSurface(
            value = value,
            onValueChange = onValueChange,
            label = label,
            modifier = Modifier.fillMaxWidth(),
            maxLines = Int.MAX_VALUE,
        )
    }
}
