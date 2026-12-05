package io.legado.app.ui.main.bookshelf

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.DragScope
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.domain.model.settings.BookshelfHeaderStyle
import io.legado.app.ui.main.bookshelf.dimensional.DimensionalBookshelf
import io.legado.app.ui.main.bookshelf.dimensional.DimensionalShelfBook
import io.legado.app.ui.widget.components.image.cover.BookshelfCover
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.filterNotNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 斜向封面顶部展示的书目：只保留渲染需要的最小字段。 */
@Stable
data class BookshelfHeaderBook(
    val bookUrl: String,
    val title: String,
    val author: String,
    val cover: String?,
    val origin: String?,
)

private val DiagonalHeaderFadeHeight = 64.dp
private val DiagonalCoverMinWidth = 100.dp
private const val LoopBufferRows = 512
private const val CoverAspectRatio = 5f / 7f
private val CoverSpacing = 1.dp

/**
 * 书架顶部展示：立体书架 / 斜向封面。
 *
 * 斜向封面是一整块可上下滑动的倾斜封面墙：整体逆时针转 12°，列与列错半格，
 * 上下边缘做渐隐，滑动时双向循环（滑到边界从另一头接上），不占用下方网格的滚动。
 */
@Composable
fun BookshelfHeader(
    style: BookshelfHeaderStyle,
    books: ImmutableList<BookshelfHeaderBook>,
    diagonalHeight: Dp,
    onOpen: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** 斜向封面自动缓慢向下滚动（首页组件可开启）。 */
    autoScroll: Boolean = false,
    /** 顶部是否做渐隐；首页「斜向封面排第一 + 关闭标题」时关掉，让封面直接顶到状态栏。 */
    fadeTopEdge: Boolean = true,
    /** 底部渐隐额外加宽的高度，只在需要更柔和的底部过渡时使用。 */
    bottomFadeExtra: Dp = 0.dp,
) {
    if (books.isEmpty()) return
    when (style) {
        BookshelfHeaderStyle.Hidden -> Unit
        BookshelfHeaderStyle.Dimensional -> DimensionalHeader(
            books = books,
            onOpen = onOpen,
            onPreview = onPreview,
            modifier = modifier,
        )
        BookshelfHeaderStyle.Diagonal -> if (diagonalHeight > 0.dp) {
            DiagonalCoverGrid(
                books, diagonalHeight, onOpen, onPreview, modifier, autoScroll, fadeTopEdge, bottomFadeExtra,
            )
        }
    }
}

@Composable
private fun DimensionalHeader(
    books: ImmutableList<BookshelfHeaderBook>,
    onOpen: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shelfBooks = remember(books) {
        books.map { book ->
            DimensionalShelfBook(
                key = book.bookUrl,
                bookUrl = book.bookUrl,
                title = book.title,
                author = book.author,
                cover = book.cover,
                origin = book.origin,
            )
        }.toImmutableList()
    }
    DimensionalBookshelf(
        books = shelfBooks,
        onOpen = onOpen,
        onPreview = onPreview,
        modifier = modifier,
        preferCache = true,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DiagonalCoverGrid(
    books: ImmutableList<BookshelfHeaderBook>,
    height: Dp,
    onOpen: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    modifier: Modifier = Modifier,
    autoScroll: Boolean = false,
    fadeTopEdge: Boolean = true,
    bottomFadeExtra: Dp = 0.dp,
) {
    val gridLabel = stringResource(R.string.bookshelf_header_diagonal)
    val openLabel = stringResource(R.string.dimensional_bookshelf_open_book)
    val previewLabel = stringResource(R.string.dimensional_bookshelf_preview_book)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer(clip = true, compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithCache {
                if (size.height == 0f) return@drawWithCache onDrawWithContent { drawContent() }
                val fadeHeight = DiagonalHeaderFadeHeight.toPx().coerceAtMost(size.height / 2)
                val fadeFraction = fadeHeight / size.height
                val bottomFadeHeight = (DiagonalHeaderFadeHeight + bottomFadeExtra).toPx()
                    .coerceAtMost(size.height / 2)
                val bottomFadeFraction = bottomFadeHeight / size.height
                // 用 DstIn 擦除上下边缘：不依赖底色，深浅主题与图片背景都不会出现色带。
                val mask = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0f),
                    fadeFraction to Color.Black,
                    1f - fadeFraction to Color.Black,
                    1f to Color.Black.copy(alpha = 0f),
                    startY = 0f,
                    endY = size.height,
                )
                val bottomMask = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0f),
                    bottomFadeFraction to Color.Black,
                    1f - bottomFadeFraction to Color.Black,
                    1f to Color.Black.copy(alpha = 0f),
                    startY = 0f,
                    endY = size.height,
                )
                val fadeSize = Size(size.width, fadeHeight)
                val bottomFadeSize = Size(size.width, bottomFadeHeight)
                val bottom = Offset(0f, size.height - bottomFadeHeight)
                onDrawWithContent {
                    drawContent()
                    if (fadeTopEdge) {
                        drawRect(brush = mask, size = fadeSize, blendMode = BlendMode.DstIn)
                    }
                    drawRect(
                        brush = bottomMask,
                        size = bottomFadeSize,
                        topLeft = bottom,
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
            .semantics { contentDescription = gridLabel },
        contentAlignment = Alignment.Center,
    ) {
        // 旋转角随画面变宽收敛，避免横屏时左上角露出空白。
        val angle = 12f * (360.dp / maxWidth).coerceAtMost(1f)
        val radians = angle * (PI / 180)
        // 反向放大网格尺寸，保证旋转后仍然铺满可视区域。
        val cosine = cos(radians).toFloat()
        val sine = sin(radians).toFloat()
        val gridWidth = maxWidth * cosine + maxHeight * sine + 2.dp
        val gridHeight = maxWidth * sine + maxHeight * cosine + 2.dp
        val columns = ((gridWidth + CoverSpacing) / (DiagonalCoverMinWidth + CoverSpacing))
            .toInt().coerceAtLeast(1)
        val coverWidth = (gridWidth - CoverSpacing * (columns - 1)) / columns
        val stagger = (coverWidth / CoverAspectRatio + CoverSpacing) / 2
        // 一个循环周期要同时对齐书目顺序与奇偶列错位。
        val period = books.size * columns
        val middle = period * (LoopBufferRows / books.size).coerceAtLeast(1)
        val itemCount = 2 * middle + period
        val cacheWindow = remember(stagger) {
            val rowHeight = stagger * 2
            LazyLayoutCacheWindow(ahead = rowHeight, behind = rowHeight)
        }
        val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = middle)
        // 自动缓慢向下滚动：每帧不到 1dp，视觉上是"封面墙在呼吸"。
        // 手指一碰就暂停 3 秒再继续，用户在滑的时候不和自动滚动抢滚动锁。
        val density = androidx.compose.ui.platform.LocalDensity.current
        val lastUserTouch = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
        LaunchedEffect(autoScroll, gridState, itemCount) {
            if (!autoScroll) return@LaunchedEffect
            val step = with(density) { 0.45.dp.toPx() }
            while (true) {
                kotlinx.coroutines.delay(16)
                val idle = android.os.SystemClock.uptimeMillis() - lastUserTouch.longValue
                if (idle < 3000) continue
                // 用户拖拽期间 scroll 会抛出取消；这里吞掉继续下一帧，避免整段自动滚动被取消掉。
                runCatching { gridState.scroll { scrollBy(step) } }
            }
        }
        LaunchedEffect(gridState, middle, period) {
            snapshotFlow {
                val index = gridState.firstVisibleItemIndex
                val nearEdge = index < middle / 2 || index >= itemCount - middle / 2
                if (nearEdge && !gridState.isScrollInProgress) {
                    index to gridState.firstVisibleItemScrollOffset
                } else {
                    null
                }
            }.filterNotNull().collect { (index, offset) ->
                if (!gridState.isScrollInProgress) {
                    gridState.requestScrollToItem(middle + index % period, offset)
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            cacheWindow = cacheWindow,
            // 滚动交给外层自定义手势，保证这块循环网格独立于下方书架。
            userScrollEnabled = false,
            modifier = Modifier
                // 用户的任何触摸都记录时间，自动滚动据此暂停 3 秒。
                .pointerInput(autoScroll) {
                    if (!autoScroll) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent()
                            lastUserTouch.longValue = android.os.SystemClock.uptimeMillis()
                        }
                    }
                }
                .diagonalCoverScroll(gridState)
                // 起点多留一格，错位列向上偏移后不会缺角。
                .requiredSize(gridWidth, gridHeight + stagger)
                .graphicsLayer {
                    val overscan = stagger.toPx() / 2
                    rotationZ = -angle
                    translationX = -sine * overscan
                    translationY = -cosine * overscan
                }
                .semantics {
                    collectionInfo = CollectionInfo(rowCount = -1, columnCount = columns)
                },
            horizontalArrangement = Arrangement.spacedBy(CoverSpacing),
            verticalArrangement = Arrangement.spacedBy(CoverSpacing),
        ) {
            items(count = itemCount) { index ->
                val bookIndex = index % books.size
                val book = books[bookIndex]
                val columnOffset = if (index % columns % 2 == 1) stagger else 0.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = columnOffset)
                        .aspectRatio(CoverAspectRatio)
                        .combinedClickable(
                            role = Role.Button,
                            onClickLabel = openLabel,
                            onLongClickLabel = previewLabel,
                            onLongClick = { onPreview(bookIndex) },
                            onClick = { onOpen(bookIndex) },
                        )
                        .semantics { contentDescription = book.title },
                ) {
                    BookshelfCover(
                        name = book.title,
                        author = book.author,
                        path = book.cover,
                        radius = 0.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .clearAndSetSemantics {},
                        coverModifier = Modifier.fillMaxSize(),
                        sourceOrigin = book.origin,
                        bookUrl = book.bookUrl,
                        showLoadingPlaceholder = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.diagonalCoverScroll(gridState: LazyGridState): Modifier {
    val dragState = remember(gridState) {
        object : DraggableState {
            override suspend fun drag(
                dragPriority: MutatePriority,
                block: suspend DragScope.() -> Unit,
            ) {
                gridState.scroll(dragPriority) {
                    val scrollScope = this
                    val dragScope = object : DragScope {
                        override fun dragBy(pixels: Float) {
                            scrollScope.scrollBy(pixels)
                        }
                    }
                    dragScope.block()
                }
            }

            override fun dispatchRawDelta(delta: Float) {
                gridState.dispatchRawDelta(delta)
            }
        }
    }
    val flingBehavior = ScrollableDefaults.flingBehavior()
    // 父级会先吃到滚动：这块网格自己处理拖拽与惯性，不和下方书架抢手势。
    return draggable(
        state = dragState,
        orientation = Orientation.Vertical,
        reverseDirection = true,
        startDragImmediately = gridState.isScrollInProgress,
        onDragStopped = { velocity ->
            if (velocity != 0f) {
                gridState.scroll {
                    with(flingBehavior) { performFling(velocity) }
                }
            }
        },
    )
}
