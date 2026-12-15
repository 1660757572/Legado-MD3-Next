package io.legado.app.ui.main.home

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.MochiGlow
import io.legado.app.ui.theme.forGlowTint
import io.legado.app.ui.theme.rememberImageSeedColor
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.button.series.SmallTonalButton
import io.legado.app.ui.widget.components.image.cover.BookshelfCover
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.toastOnUi
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import ui.feice.mochi.basic.MochiSkeleton
import ui.feice.mochi.shape.MochiRoundedRectangle

/**
 * 首页书列清单的独立二级页（原先是全高 sheet）。
 *
 * 数据与首页共用 [HomeViewModel]：待读 / 在读两条清单本来就是同一份 Book 流派生出来的，
 * 单独复制一套查询会引入两份不一致的排序与私密过滤规则。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeBookListRouteScreen(
    kind: HomeBookListKind,
    onBackClick: () -> Unit,
    onOpenBook: (Book) -> Unit,
    onOpenBookInfo: (HomeCarouselBookUi, sharedCoverKey: String?) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val books = when (kind) {
        HomeBookListKind.ToRead -> state.toReadBooks
        HomeBookListKind.InProgress -> state.inProgressBooks
    }
    val titleRes = when (kind) {
        HomeBookListKind.ToRead -> R.string.to_read_list
        HomeBookListKind.InProgress -> R.string.reading_list_in_progress
    }
    val startTextRes = when (kind) {
        HomeBookListKind.ToRead -> R.string.start
        HomeBookListKind.InProgress -> R.string.continue_read
    }
    val emptyTextRes = when (kind) {
        HomeBookListKind.ToRead -> R.string.reading_list_empty
        HomeBookListKind.InProgress -> R.string.reading_list_in_progress_empty
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.OpenBook -> onOpenBook(effect.book)
                is HomeEffect.ShowMessage -> {
                    context.toastOnUi(
                        buildString {
                            append(context.getString(effect.messageRes))
                            effect.detail?.takeIf { it.isNotBlank() }?.let {
                                append('\n')
                                append(it)
                            }
                        }
                    )
                }

                else -> Unit
            }
        }
    }

    val listState = rememberLazyListState()
    // 顶部柔光：颜色取排在第一本书的封面，随上滑距离淡出，滑过约 320dp 完全消失。
    val imageLoader = koinInject<ImageLoader>()
    val glowCoverPath = books.firstOrNull()?.coverPath
    val glowSeed = rememberImageSeedColor(
        imageLoader = imageLoader,
        data = glowCoverPath,
        requestKey = glowCoverPath,
    )
    val glowTint = (glowSeed ?: LegadoTheme.colorScheme.primary)
        .forGlowTint(LegadoTheme.isDark)
    val dark = LegadoTheme.isDark
    val glowFadeDistancePx = with(LocalDensity.current) { GLOW_FADE_DISTANCE.toPx() }
    // 上滑距离要把「已经滑过去的整行」算进来：只看 firstVisibleItemScrollOffset 时，
    // 第一行一出顶就归零，看起来像直接消失。行高取当前首个可见行的高度做估算。
    val glowAlpha by remember(listState, glowFadeDistancePx) {
        derivedStateOf {
            val first = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                ?: return@derivedStateOf 0f
            val rowHeight = first.size.takeIf { it > 0 }?.toFloat() ?: glowFadeDistancePx
            val scrolled = listState.firstVisibleItemIndex * rowHeight +
                listState.firstVisibleItemScrollOffset
            (1f - scrolled / glowFadeDistancePx).coerceIn(0f, 1f)
        }
    }

    AppScaffold(
        // 把列表滚动接到顶栏：大标题随之折叠、顶栏渐进模糊。
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(titleRes),
                scrollBehavior = scrollBehavior,
                navigationIcon = { TopBarNavigationButton(onClick = onBackClick) },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize(),
        ) {
            if (MochiGlow.enabled && books.isNotEmpty() && glowAlpha > 0f) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(52.dp.toPx(), padding.calculateTopPadding().toPx() + 54.dp.toPx())
                    // 柔光尺寸在 156dp 基础上放大 35%。
                    val radius = 210.6.dp.toPx()
                    val strength = (if (dark) 0.24375f else 0.192f) * glowAlpha
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to glowTint.copy(alpha = strength),
                            0.55f to glowTint.copy(alpha = strength * 0.45f),
                            1f to glowTint.copy(alpha = 0f),
                            center = center,
                            radius = radius,
                        ),
                        center = center,
                        radius = radius,
                    )
                }
            }
            when {
                // 冷启动还没拿到书架流：先画骨架，不要先闪一屏「还没有书」。
                !state.listsReady -> BookListSkeleton(padding)
                books.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = stringResource(emptyTextRes),
                        style = LegadoTheme.typography.bodyMedium,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.76.dp),
                ) {
                    itemsIndexed(books, key = { _, book -> book.bookUrl }) { index, book ->
                        val sharedCoverKey = listBookCoverKey(kind, book.bookUrl)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            BookListRow(
                                book = book,
                                index = index,
                                showProgress = kind == HomeBookListKind.InProgress,
                                startText = stringResource(startTextRes),
                                sharedCoverKey = sharedCoverKey,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                onOpenInfo = {
                                    onOpenBookInfo(book.toCarouselUi(), sharedCoverKey)
                                },
                                onStart = {
                                    viewModel.onIntent(
                                        HomeIntent.RecentHistoryBookClick(
                                            book.bookUrl,
                                            fromStartButton = kind == HomeBookListKind.ToRead,
                                        )
                                    )
                                },
                            )
                            if (index != books.lastIndex) {
                                ListDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 列表分割线：宽度占行的 80% 并水平居中，两端留白一致，不再从文字列开始拉到右边。
 */
@Composable
private fun ListDivider() {
    Box(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth(LIST_DIVIDER_WIDTH_FRACTION)
                .align(Alignment.Center),
            color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun BookListRow(
    book: HomeToReadBookUi,
    index: Int,
    showProgress: Boolean,
    startText: String,
    sharedCoverKey: String?,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    onOpenInfo: () -> Unit,
    onStart: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenInfo)
            // 行距再在上一版基础上加 15%（7.2 → 8.28），列表间距另算。
            .padding(horizontal = 2.dp, vertical = 8.28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppText(
            text = "${index + 1}",
            style = LegadoTheme.typography.labelMedium,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(20.dp),
        )
        Box(
            modifier = Modifier
                .width(43.2.dp)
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
                // 与书籍详情页封面同一个 key：进详情展开、返回收回都是这一块封面。
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                sharedCoverKey = sharedCoverKey,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            AppText(
                text = book.name,
                style = LegadoTheme.typography.bodyMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AppText(
                text = listOfNotNull(
                    book.author.takeIf { it.isNotBlank() },
                    book.wordCount,
                ).joinToString(" · "),
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showProgress) {
                // 在读清单补一行「读到哪一章」：章名缺失时回退成章节序号。
                val chapterText = book.chapterTitle
                    ?: book.chapterIndex.takeIf { it > 0 }?.let {
                        stringResource(R.string.chapter_index_format, it + 1)
                    }
                if (chapterText != null) {
                    AppText(
                        text = chapterText,
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        SmallTonalButton(
            onClick = onStart,
            modifier = Modifier
                .width(84.dp)
                .height(36.dp),
            text = startText,
            containerColor = LegadoTheme.colorScheme.surfaceContainerHigh,
            contentColor = LegadoTheme.colorScheme.onSurface,
        )
    }
}

/**
 * 书架流第一次发射前占位：行结构照着真实行画灰块，数据到达时骨架直接换成内容。
 */
@Composable
private fun BookListSkeleton(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(2.76.dp),
    ) {
        repeat(SKELETON_ROW_COUNT) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 8.28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SkeletonBlock(width = 12.dp, height = 12.dp)
                SkeletonBlock(width = 43.2.dp, height = 60.48.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SkeletonBlock(width = 132.dp, height = 14.dp)
                    SkeletonBlock(width = 84.dp, height = 11.dp)
                }
                SkeletonBlock(
                    width = 84.dp,
                    height = 36.dp,
                    shape = MochiRoundedRectangle(18.dp),
                )
            }
            if (index != SKELETON_ROW_COUNT - 1) {
                ListDivider()
            }
        }
    }
}

@Composable
private fun SkeletonBlock(
    width: Dp,
    height: Dp,
    shape: Shape = MochiRoundedRectangle(6.dp),
) {
    MochiSkeleton(
        loading = true,
        shape = shape,
        modifier = Modifier.size(width, height),
    ) {
        Spacer(modifier = Modifier.size(width, height))
    }
}

private const val SKELETON_ROW_COUNT = 6

/**
 * 清单行封面的共享元素 key：待读 / 在读两条清单各自一套来源标记，
 * 避免同一个 bookUrl 在两条清单里同屏时出现两个持有者。
 */
private fun listBookCoverKey(kind: HomeBookListKind, bookUrl: String): String =
    bookCoverSharedElementKey(bookUrl, "home-list:${kind.name}")

/** 分割线宽度占行宽的比例（居中放置，两端留白一致）。 */
private const val LIST_DIVIDER_WIDTH_FRACTION = 0.8f

/** 顶部柔光随滚动淡出的距离。 */
private val GLOW_FADE_DISTANCE = 320.dp
