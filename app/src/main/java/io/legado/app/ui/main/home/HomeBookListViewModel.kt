package io.legado.app.ui.main.home

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.entities.Book
import io.legado.app.data.repository.BookGroupRepository
import io.legado.app.data.repository.BookRepository
import io.legado.app.domain.gateway.HomeDashboardGateway
import io.legado.app.domain.gateway.PrivateContentGateway
import io.legado.app.domain.model.isPrivateBook
import io.legado.app.help.book.isDropped
import io.legado.app.help.book.isNotShelf
import io.legado.app.help.config.BookRatings
import io.legado.app.help.config.ToReadList
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Stable
data class HomeBookListUiState(
    val toReadBooks: ImmutableList<HomeToReadBookUi> = persistentListOf(),
    val inProgressBooks: ImmutableList<HomeToReadBookUi> = persistentListOf(),
    val revisitBooks: ImmutableList<HomeToReadBookUi> = persistentListOf(),
    val listsReady: Boolean = false,
)

/**
 * 首页书列二级页（待读 / 在读清单）的轻量 ViewModel。
 *
 * 之前这里复用了完整的 [HomeViewModel]：每次进入清单页都要新建一份包含阅读总览全量聚合、
 * 回忆轮换、WebDAV 备份刷新和全部首页配置流的重对象，光是进入就会在主线程制造一次长任务。
 * 清单页只需要这两条列表流和打开书籍，单独收窄依赖即可。
 */
class HomeBookListViewModel(
    private val bookRepository: BookRepository,
    private val bookGroupRepository: BookGroupRepository,
    private val privateContentGateway: PrivateContentGateway,
    homeDashboardGateway: HomeDashboardGateway,
) : ViewModel() {

    private val _effects = MutableSharedFlow<HomeEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private val privateGroupMaskFlow = bookGroupRepository.flowAll()
        .map { groups ->
            groups.fold(0L) { acc, group ->
                if (group.groupId > 0 && group.isPrivate) acc or group.groupId else acc
            }
        }

    /** 待读清单：按用户加入顺序展示，只保留还没开始读的书。 */
    private val toReadBooks = combine(
        bookRepository.getAllBooks(),
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
        ToReadList.changes,
    ) { books, privateBookUrls, privateGroupMask, _ ->
        val byUrl = books.associateBy { it.bookUrl }
        ToReadList.entries().asSequence()
            .mapNotNull { entry ->
                byUrl[entry.bookUrl]
                    ?: books.firstOrNull { it.name == entry.name && it.author == entry.author }
            }
            .filter { book ->
                book.durChapterIndex == 0 && book.durChapterPos == 0 &&
                    !isPrivateBook(
                        bookUrl = book.bookUrl,
                        group = book.group,
                        privateBookUrls = privateBookUrls,
                        privateGroupMask = privateGroupMask,
                    )
            }
            .distinctBy { it.bookUrl }
            .take(TO_READ_LIST_CAPACITY)
            .map { it.toToReadUi() }
            .toList()
            .toImmutableList()
    }.distinctUntilChanged()

    /** 在读清单：书架「在读」动态分组，最后在 state 里剔除当前正在阅读的那一本。 */
    private val inProgressBooks = combine(
        bookRepository.getAllBooks(),
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
    ) { books, privateBookUrls, privateGroupMask ->
        books.asSequence()
            .filter { book ->
                book.totalChapterNum > 0 &&
                    book.durChapterIndex > 0 &&
                    book.durChapterIndex < book.totalChapterNum - 1 &&
                    !book.isDropped &&
                    !isPrivateBook(
                        bookUrl = book.bookUrl,
                        group = book.group,
                        privateBookUrls = privateBookUrls,
                        privateGroupMask = privateGroupMask,
                    )
            }
            .sortedByDescending { it.durChapterTime }
            .take(TO_READ_LIST_CAPACITY)
            .map { it.toToReadUi() }
            .toList()
            .toImmutableList()
    }.distinctUntilChanged()

    private val recentBookUrl = homeDashboardGateway.observeRecentBooks(1)
        .map { books -> books.firstOrNull()?.bookUrl }
        .distinctUntilChanged()

    /** 好书重温：书架上评分达到所选范围的书，按评分从高到低、同分按最近阅读排序。 */
    private val revisitBooks = combine(
        bookRepository.getAllBooks(),
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
        BookRatings.changes,
        homeDashboardGateway.observeRevisitMinRating(),
    ) { books, privateBookUrls, privateGroupMask, _, minRating ->
        val ratings = BookRatings.all()
        books.asSequence()
            .filter { book ->
                !book.isNotShelf &&
                    (ratings[book.bookUrl] ?: 0f) >= minRating &&
                    !isPrivateBook(
                        bookUrl = book.bookUrl,
                        group = book.group,
                        privateBookUrls = privateBookUrls,
                        privateGroupMask = privateGroupMask,
                    )
            }
            .sortedWith(
                compareByDescending<Book> { ratings[it.bookUrl] ?: 0f }
                    .thenByDescending { it.durChapterTime }
            )
            .take(TO_READ_LIST_CAPACITY)
            .map { it.toToReadUi() }
            .toList()
            .toImmutableList()
    }.distinctUntilChanged()

    val uiState = combine(
        toReadBooks,
        inProgressBooks,
        recentBookUrl,
        revisitBooks,
    ) { toRead, inProgress, recentUrl, revisit ->
        HomeBookListUiState(
            toReadBooks = toRead,
            inProgressBooks = inProgress
                .filter { book -> book.bookUrl != recentUrl }
                .toImmutableList(),
            revisitBooks = revisit,
            listsReady = true,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeBookListUiState(),
    )

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            is HomeIntent.RecentHistoryBookClick -> openBook(
                bookUrl = intent.bookUrl,
                fromToReadButton = intent.fromStartButton,
            )

            else -> Unit
        }
    }

    private fun openBook(
        bookUrl: String,
        fromToReadButton: Boolean = false,
    ) {
        viewModelScope.launch {
            bookRepository.getBook(bookUrl)?.let {
                _effects.emit(
                    HomeEffect.OpenBook(
                        book = it,
                        fromToReadButton = fromToReadButton,
                    )
                )
            }
        }
    }

    private fun Book.toToReadUi(): HomeToReadBookUi {
        val words = wordCount?.toIntOrNull() ?: 0
        val wordText = when {
            words >= 10000 -> String.format(
                java.util.Locale.US, "%.1f万字", words / 10000f,
            )
            words > 0 -> "${words}字"
            else -> null
        }
        return HomeToReadBookUi(
            bookUrl = bookUrl,
            name = name,
            author = author,
            origin = origin,
            coverPath = getDisplayCover(),
            wordCount = wordText,
            chapterTitle = durChapterTitle?.takeIf { it.isNotBlank() },
            chapterIndex = durChapterIndex,
        )
    }

    private companion object {
        const val TO_READ_LIST_CAPACITY = 200
    }
}