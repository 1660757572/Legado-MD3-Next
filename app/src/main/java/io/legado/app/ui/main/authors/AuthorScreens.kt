package io.legado.app.ui.main.authors

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.image.cover.BookshelfCover
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorListRouteScreen(
    onBackClick: () -> Unit,
    onAuthorClick: (String) -> Unit,
    showBackButton: Boolean = true,
    viewModel: AuthorListViewModel = koinViewModel(),
) {
    val authors by viewModel.authors.collectAsStateWithLifecycle()
    AuthorListScreen(
        authors = authors,
        onBackClick = onBackClick,
        onAuthorClick = onAuthorClick,
        showBackButton = showBackButton,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorListScreen(
    authors: List<AuthorShelfUi>,
    onBackClick: () -> Unit,
    onAuthorClick: (String) -> Unit,
    showBackButton: Boolean = true,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.author),
                navigationIcon = if (showBackButton) {
                    { TopBarNavigationButton(onClick = onBackClick) }
                } else {
                    {}
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        if (authors.isEmpty()) {
            EmptyMessage(
                message = stringResource(R.string.author_books_empty),
                modifier = Modifier.padding(top = padding.calculateTopPadding() + 24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(authors, key = { it.author }) { author ->
                    AuthorCard(
                        author = author,
                        onClick = { onAuthorClick(author.author) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthorCard(
    author: AuthorShelfUi,
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppText(
                    text = author.author,
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                AppText(
                    text = stringResource(R.string.books_format, author.books.size),
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                author.books.take(AUTHOR_PREVIEW_COUNT).forEach { book ->
                    Box(
                        modifier = Modifier
                            .width(64.dp)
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
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorDetailRouteScreen(
    author: String,
    onBackClick: () -> Unit,
    onBookClick: (AuthorBookUi) -> Unit,
    viewModel: AuthorListViewModel = koinViewModel(),
) {
    val authors by viewModel.authors.collectAsStateWithLifecycle()
    val books = authors.firstOrNull { it.author == author }?.books.orEmpty()
    AuthorDetailScreen(
        author = author,
        books = books,
        onBackClick = onBackClick,
        onBookClick = onBookClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorDetailScreen(
    author: String,
    books: List<AuthorBookUi>,
    onBackClick: () -> Unit,
    onBookClick: (AuthorBookUi) -> Unit,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = author,
                navigationIcon = { TopBarNavigationButton(onClick = onBackClick) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        if (books.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding()),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = stringResource(R.string.author_books_empty),
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(books, key = { it.bookUrl }) { book ->
                    AuthorBookRow(book = book, onClick = { onBookClick(book) })
                }
            }
        }
    }
}

@Composable
private fun AuthorBookRow(
    book: AuthorBookUi,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(51.84.dp)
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
        AppText(
            text = book.name,
            style = LegadoTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private const val AUTHOR_PREVIEW_COUNT = 4
