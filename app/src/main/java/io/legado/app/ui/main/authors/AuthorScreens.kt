@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.legado.app.ui.main.authors

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.adaptiveHorizontalPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.image.cover.BookshelfCover
import io.legado.app.ui.widget.components.menu.AppAction
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.menu.AppActionMenu
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel
import java.text.Collator
import java.util.Locale

private enum class AuthorSortMode { Count, Alphabet }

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
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortMode by rememberSaveable { mutableStateOf(AuthorSortMode.Count) }
    val collator = remember { Collator.getInstance(Locale.CHINA) }
    val displayedAuthors = remember(authors, searchQuery, sortMode) {
        val query = searchQuery.trim()
        val filtered = if (query.isEmpty()) {
            authors
        } else {
            authors.filter { shelf ->
                shelf.author.contains(query, ignoreCase = true) ||
                    shelf.books.any { it.name.contains(query, ignoreCase = true) }
            }
        }
        when (sortMode) {
            AuthorSortMode.Count -> filtered.sortedWith(
                compareByDescending<AuthorShelfUi> { it.books.size }
                    .thenComparator { a, b -> collator.compare(a.author, b.author) }
            )
            AuthorSortMode.Alphabet -> filtered.sortedWith { a, b ->
                collator.compare(a.author, b.author)
            }
        }
    }
    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                GlassMediumFlexibleTopAppBar(
                    title = stringResource(R.string.author),
                    scrollBehavior = scrollBehavior,
                    navigationIcon = if (showBackButton) {
                        { TopBarNavigationButton(onClick = onBackClick) }
                    } else {
                        {}
                    },
                    actions = {
                        // 与笔记页同一套顶栏操作：排序走 AppActionMenu（Mochi 原生下拉），
                        // 搜索按钮在排序右侧，展开搜索框时由下方 AnimatedVisibility 滑出。
                        AppActionMenu(
                            groups = persistentListOf(
                                AppActionGroup(
                                    id = "author_sort",
                                    actions = persistentListOf(
                                        AppAction(
                                            id = "author_sort_count",
                                            label = stringResource(R.string.author_sort_by_count),
                                            selected = sortMode == AuthorSortMode.Count,
                                        ),
                                        AppAction(
                                            id = "author_sort_alphabet",
                                            label = stringResource(R.string.author_sort_by_alphabet),
                                            selected = sortMode == AuthorSortMode.Alphabet,
                                        ),
                                    ),
                                ),
                            ),
                            onAction = { id ->
                                sortMode = if (id == "author_sort_alphabet") {
                                    AuthorSortMode.Alphabet
                                } else {
                                    AuthorSortMode.Count
                                }
                            },
                        ) {
                            AppIcon(
                                imageVector = Icons.Default.Sort,
                                contentDescription = stringResource(R.string.author_sort),
                            )
                        }
                        TopBarActionButton(
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) searchQuery = ""
                            },
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.search),
                        )
                    },
                )
                AnimatedVisibility(
                    modifier = Modifier.adaptiveHorizontalPadding(),
                    visible = searchExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(R.string.author_search_hint),
                        autoFocus = true,
                    )
                }
            }
        },
    ) { padding ->
        if (authors.isEmpty()) {
            EmptyMessage(
                message = stringResource(R.string.author_books_empty),
                modifier = Modifier.padding(top = padding.calculateTopPadding() + 24.dp),
            )
        } else if (displayedAuthors.isEmpty()) {
            EmptyMessage(
                message = stringResource(R.string.author_search_no_result),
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
                items(displayedAuthors, key = { it.author }) { author ->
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
    onBookClick: (AuthorBookUi, sharedCoverKey: String) -> Unit,
    viewModel: AuthorListViewModel = koinViewModel(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val authors by viewModel.authors.collectAsStateWithLifecycle()
    val authorViewMode by viewModel.authorViewMode.collectAsStateWithLifecycle()
    val books = authors.firstOrNull { it.author == author }?.books.orEmpty()
    AuthorDetailScreen(
        author = author,
        books = books,
        viewMode = authorViewMode,
        onToggleViewMode = viewModel::toggleAuthorViewMode,
        onBackClick = onBackClick,
        onBookClick = onBookClick,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorDetailScreen(
    author: String,
    books: List<AuthorBookUi>,
    viewMode: String,
    onToggleViewMode: () -> Unit,
    onBackClick: () -> Unit,
    onBookClick: (AuthorBookUi, sharedCoverKey: String) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val isGridView = viewMode == "grid"
    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = author,
                navigationIcon = { TopBarNavigationButton(onClick = onBackClick) },
                actions = {
                    // 单个按钮在列表/网格间切换，避免两个独立图标同时出现；选择结果存设置。
                    TopBarActionButton(
                        onClick = onToggleViewMode,
                        imageVector = if (isGridView) {
                            Icons.AutoMirrored.Outlined.FormatListBulleted
                        } else {
                            Icons.Default.GridView
                        },
                        contentDescription = stringResource(
                            if (isGridView) R.string.author_view_list else R.string.author_view_grid
                        ),
                    )
                },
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
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                gridItems(books, key = { it.bookUrl }) { book ->
                    val sharedCoverKey = bookCoverSharedElementKey(book.bookUrl, AUTHOR_DETAIL_COVER_SOURCE)
                    AuthorBookGridItem(
                        book = book,
                        sharedCoverKey = sharedCoverKey,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onClick = { onBookClick(book, sharedCoverKey) },
                    )
                }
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
                    val sharedCoverKey = bookCoverSharedElementKey(book.bookUrl, AUTHOR_DETAIL_COVER_SOURCE)
                    AuthorBookRow(
                        book = book,
                        sharedCoverKey = sharedCoverKey,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onClick = { onBookClick(book, sharedCoverKey) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthorBookRow(
    book: AuthorBookUi,
    sharedCoverKey: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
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
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                sharedCoverKey = sharedCoverKey,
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

@Composable
private fun AuthorBookGridItem(
    book: AuthorBookUi,
    sharedCoverKey: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                sharedCoverKey = sharedCoverKey,
            )
        }
        AppText(
            text = book.name,
            style = LegadoTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val AUTHOR_PREVIEW_COUNT = 4
private const val AUTHOR_DETAIL_COVER_SOURCE = "author-detail"
