package io.legado.app.ui.main.authors

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.R
import io.legado.app.data.repository.BookGroupRepository
import io.legado.app.data.repository.BookRepository
import io.legado.app.domain.gateway.AppShellSettingsGateway
import io.legado.app.domain.gateway.PrivateContentGateway
import io.legado.app.domain.model.isPrivateBook
import io.legado.app.help.book.isNotShelf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import splitties.init.appCtx

@Stable
data class AuthorBookUi(
    val bookUrl: String,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
)

@Stable
data class AuthorShelfUi(
    val author: String,
    val books: List<AuthorBookUi>,
)

/** 「我的 → 作者」：按作者归组书架中未隐藏、非私密的书籍。 */
class AuthorListViewModel(
    bookRepository: BookRepository,
    bookGroupRepository: BookGroupRepository,
    privateContentGateway: PrivateContentGateway,
    private val appShellSettingsGateway: AppShellSettingsGateway,
) : ViewModel() {

    /** 作者详情页书籍布局；保存在 AppShellSettings，退出重进保持上次选择。 */
    val authorViewMode: StateFlow<String> = appShellSettingsGateway.settings
        .map { it.authorViewMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = appShellSettingsGateway.currentSettings.authorViewMode,
        )

    fun toggleAuthorViewMode() {
        viewModelScope.launch {
            appShellSettingsGateway.update { current ->
                current.copy(
                    authorViewMode = if (current.authorViewMode == "grid") "list" else "grid",
                )
            }
        }
    }

    private val privateGroupMaskFlow = bookGroupRepository.flowAll()
        .map { groups ->
            groups.fold(0L) { acc, group ->
                if (group.groupId > 0 && group.isPrivate) acc or group.groupId else acc
            }
        }

    val authors: StateFlow<List<AuthorShelfUi>> = combine(
        bookRepository.getAllBooks(),
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
    ) { books, privateBookUrls, privateGroupMask ->
        val unknownAuthor = appCtx.getString(R.string.unknown_author)
        books.asSequence()
            .filter { book ->
                !book.isNotShelf &&
                    !isPrivateBook(
                        bookUrl = book.bookUrl,
                        group = book.group,
                        privateBookUrls = privateBookUrls,
                        privateGroupMask = privateGroupMask,
                    )
            }
            .groupBy { book -> book.author.trim().ifBlank { unknownAuthor } }
            .map { (author, authorBooks) ->
                AuthorShelfUi(
                    author = author,
                    books = authorBooks
                        .sortedWith(
                            compareByDescending<io.legado.app.data.entities.Book> { it.durChapterTime }
                                .thenBy { it.name }
                        )
                        .map { book ->
                            AuthorBookUi(
                                bookUrl = book.bookUrl,
                                name = book.name,
                                author = author,
                                origin = book.origin,
                                coverPath = book.getDisplayCover(),
                            )
                        },
                )
            }
            .sortedWith(
                compareByDescending<AuthorShelfUi> { it.books.size }
                    .thenBy { it.author }
            )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )
}
