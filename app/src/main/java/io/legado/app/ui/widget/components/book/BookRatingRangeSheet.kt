package io.legado.app.ui.widget.components.book

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.domain.model.BOOK_RATING_RANGE_OPTIONS
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppRadioButton
import io.legado.app.ui.widget.components.card.SelectionItemCard
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import kotlin.math.abs

/** 评分档位文案：3星以上 / 4星以上 / 4.5星以上 / 5星。 */
@Composable
fun bookRatingRangeLabel(minRating: Float): String = when {
    minRating <= 3f -> stringResource(R.string.rating_range_3_plus)
    minRating <= 4f -> stringResource(R.string.rating_range_4_plus)
    minRating <= 4.5f -> stringResource(R.string.rating_range_4_5_plus)
    else -> stringResource(R.string.rating_range_5)
}

@Composable
fun BookRatingRangeSheet(
    show: Boolean,
    selectedMinRating: Float,
    onDismissRequest: () -> Unit,
    onSelect: (Float) -> Unit,
) {
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.rating_range_select_title),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BOOK_RATING_RANGE_OPTIONS.forEach { option ->
                val selected = abs(option - selectedMinRating) < 0.01f
                SelectionItemCard(
                    title = bookRatingRangeLabel(option),
                    isSelected = selected,
                    inSelectionMode = false,
                    onToggleSelection = {
                        onSelect(option)
                        onDismissRequest()
                    },
                    leadingContent = {
                        AppRadioButton(
                            selected = selected,
                            onClick = null,
                        )
                    },
                    containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
                    contentColor = LegadoTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
