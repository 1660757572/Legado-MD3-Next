package io.legado.app.ui.book.readRecord

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.repository.BookGroupRepository
import io.legado.app.data.repository.BookRepository
import io.legado.app.data.repository.ReadRecordRepository
import io.legado.app.domain.gateway.HomeDashboardGateway
import io.legado.app.domain.gateway.PrivateContentGateway
import io.legado.app.domain.model.DEFAULT_BOOK_RATING_RANGE_MIN
import io.legado.app.domain.usecase.readRecord.GetReadRecordOverviewUseCase
import io.legado.app.help.config.BookRatings
import io.legado.app.ui.book.readRecord.component.ReadFavoriteBookUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

@Stable
data class FavoriteBooksUiState(
    val isLoading: Boolean = true,
    val books: List<ReadFavoriteBookUi> = emptyList(),
    val minRating: Float = DEFAULT_BOOK_RATING_RANGE_MIN,
)

class FavoriteBooksViewModel(
    private val repository: ReadRecordRepository,
    private val bookRepository: BookRepository,
    private val bookGroupRepository: BookGroupRepository,
    private val privateContentGateway: PrivateContentGateway,
    private val homeDashboardGateway: HomeDashboardGateway,
    private val getReadRecordOverviewUseCase: GetReadRecordOverviewUseCase,
) : ViewModel() {

    private val params = MutableStateFlow<Pair<ReadPeriod, LocalDate>?>(null)

    private val source = combine(
        repository.getAllRecordDetails(""),
        bookRepository.getAllBooks(),
    ) { details, books -> details to books }

    private val privateGroupMaskFlow = bookGroupRepository.flowAll()
        .map { groups ->
            groups.fold(0L) { acc, group ->
                if (group.groupId > 0 && group.isPrivate) acc or group.groupId else acc
            }
        }

    private val favoriteConfig = combine(
        homeDashboardGateway.observeFavoriteMinRating(),
        BookRatings.changes,
        privateContentGateway.flowPrivateBookUrls(),
        privateGroupMaskFlow,
    ) { minRating, _, privateBookUrls, privateGroupMask ->
        FavoriteBooksConfig(
            minRating = minRating,
            ratings = BookRatings.all(),
            privateBookUrls = privateBookUrls,
            privateGroupMask = privateGroupMask,
        )
    }

    val uiState: StateFlow<FavoriteBooksUiState> = combine(
        params,
        source,
        favoriteConfig,
    ) { loadParams, data, config ->
        if (loadParams == null) {
            FavoriteBooksUiState()
        } else {
            val (period, referenceDate) = loadParams
            FavoriteBooksUiState(
                isLoading = false,
                books = computeFavoriteBooks(
                    allBooks = data.second,
                    details = data.first,
                    config = config,
                    period = period,
                    referenceDate = referenceDate,
                    periodRange = getReadRecordOverviewUseCase::periodRange,
                ),
                minRating = config.minRating,
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = FavoriteBooksUiState(),
        )

    fun load(period: ReadPeriod, referenceDate: LocalDate) {
        params.value = period to referenceDate
    }
}
