package io.legado.app.ui.book.readRecord.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.theme.adaptiveHorizontalPadding
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.AppThemeMode
import io.legado.app.ui.widget.components.book.bookRatingRangeLabel
import io.legado.app.ui.widget.components.button.series.SmallPlainButton
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.image.cover.BookshelfCover
import io.legado.app.ui.widget.components.text.AppText
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon

@Stable
data class ReadFavoriteBookUi(
    val bookUrl: String,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
)

/** 阅读总览「我的最爱」卡片：按评分范围筛选书架书，3 列网格，书名压在封面内。 */
@Composable
fun MyFavoriteBooksCard(
    books: List<ReadFavoriteBookUi>,
    minRating: Float,
    onBookClick: (ReadFavoriteBookUi) -> Unit,
    onEditRating: () -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp? = null,
) {
    val previewBooks = books.take(FAVORITE_GRID_COLUMNS * FAVORITE_GRID_MAX_ROWS)
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .adaptiveHorizontalPadding(vertical = 8.dp, horizontal = horizontalPadding),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MochiIonicon(
                    name = "star",
                    contentDescription = null,
                    style = MochiIconStyle.Filled,
                    tint = LegadoTheme.colorScheme.primary,
                    size = 20.dp,
                )
                AppText(
                    text = stringResource(R.string.read_record_my_favorites),
                    style = LegadoTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.weight(1f))
                TextCard(
                    text = bookRatingRangeLabel(minRating),
                    backgroundColor = LegadoTheme.colorScheme.secondaryContainer,
                    contentColor = LegadoTheme.colorScheme.onSecondaryContainer,
                    cornerRadius = 6.dp,
                    horizontalPadding = 6.dp,
                    verticalPadding = 2.dp,
                )
                SmallPlainButton(
                    onClick = onEditRating,
                    icon = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.rating_range),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (books.isEmpty()) {
                AppText(
                    text = stringResource(R.string.read_record_my_favorites_empty),
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    previewBooks.chunked(FAVORITE_GRID_COLUMNS).forEach { rowBooks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowBooks.forEach { book ->
                                FavoriteBookCell(
                                    book = book,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onBookClick(book) },
                                )
                            }
                            repeat(FAVORITE_GRID_COLUMNS - rowBooks.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (books.size > previewBooks.size) {
                        val monochrome =
                            ThemeResolver.resolveThemeMode(
                                LocalAppUiConfiguration.current.theme.appTheme
                            ) == AppThemeMode.Monochrome
                        val lightBackground =
                            LegadoTheme.colorScheme.background.luminance() > 0.5f
                        val moreContainer = when {
                            !monochrome -> LegadoTheme.colorScheme.primary
                            lightBackground -> Color.Black
                            else -> Color.White
                        }
                        val moreContent = when {
                            !monochrome -> LegadoTheme.colorScheme.onPrimary
                            lightBackground -> Color.White
                            else -> Color.Black
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(moreContainer)
                                .clickable { onOpenMore() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            AppText(
                                text = stringResource(R.string.to_read_list_view_more),
                                style = LegadoTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = moreContent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteBookCell(
    book: ReadFavoriteBookUi,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    val description = if (book.author.isBlank()) book.name else "${book.name}, ${book.author}"
    Box(
        modifier = modifier
            .aspectRatio(5f / 7f)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        BookshelfCover(
            name = book.name,
            author = book.author,
            path = book.coverPath,
            radius = 10.dp,
            modifier = Modifier.fillMaxSize(),
            coverModifier = Modifier.fillMaxSize(),
            sourceOrigin = book.origin,
            bookUrl = book.bookUrl,
            crossfadeOnLoad = false,
            showSpine = false,
            showLoadingPlaceholder = true,
        )
        // 底部暗色渐变保证书名在浅色封面上依然可读，和书架紧凑样式一致。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.74f),
                    )
                )
        )
        AppText(
            text = book.name,
            style = LegadoTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
        )
    }
}

private const val FAVORITE_GRID_COLUMNS = 3
private const val FAVORITE_GRID_MAX_ROWS = 2
