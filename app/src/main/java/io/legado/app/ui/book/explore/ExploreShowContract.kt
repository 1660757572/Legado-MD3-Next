package io.legado.app.ui.book.explore

import androidx.compose.runtime.Stable
import io.legado.app.data.entities.SearchBook
import io.legado.app.data.entities.rule.ExploreKind
import io.legado.app.domain.model.BookShelfState
import io.legado.app.domain.model.BookshelfConflict
import io.legado.app.domain.model.ConflictBookSummary
import io.legado.app.domain.usecase.ChangeSourceMigrationOptions
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
data class ExploreShowUiState(
    val sourceUrl: String? = null,
    val books: ImmutableList<ExploreBookItemUi> = persistentListOf(),
    val kinds: ImmutableList<ExploreKind> = persistentListOf(),
    val selectedKindTitle: String? = null,
    val layoutState: Int = 0,
    /** 竖屏/横屏各自保存的网格列数；界面按当前方向取对应值，避免旋转后沿用旧方向的列数。 */
    val portraitGridCount: Int = 3,
    val landscapeGridCount: Int = 7,
    val gridCount: Int = 3,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isEnd: Boolean = false,
    val errorMsg: String? = null,
    val sheet: ExploreShowSheet = ExploreShowSheet.None,
    val filterStateId: Int = 0,
    val bookshelfConflict: BookshelfConflict? = null,
    val isResolvingBookshelfConflict: Boolean = false,
    val currentPage: Int = 1,
    val canJumpPage: Boolean = false,
    /** 发现页自己的网格视觉设置，不再跟随书架。 */
    val exploreGridStyle: Int = 0,
    val exploreTitleSmallFont: Boolean = false,
    val exploreTitleCenter: Boolean = true,
    val exploreTitleMaxLines: Int = 2,
    val exploreCoverShadow: Boolean = false,
    val exploreCoverShadowStrength: Int = 40,
    val exploreCoverCorner: Float = 4f,
)

@Stable
data class ExploreBookItemUi(
    val book: SearchBook,
    val shelfState: BookShelfState = BookShelfState.NOT_IN_SHELF,
)

sealed interface ExploreShowSheet {
    data object None : ExploreShowSheet
    data object KindSelect : ExploreShowSheet
    data object GridCount : ExploreShowSheet
}

sealed interface ExploreShowIntent {
    data class InitData(
        val sourceUrl: String,
        val exploreUrl: String?,
        val usePageParamFallback: Boolean = false,
    ) : ExploreShowIntent

    data object LoadMore : ExploreShowIntent
    data class JumpToPage(val page: Int) : ExploreShowIntent
    data object ForceLoadNext : ExploreShowIntent
    data object Refresh : ExploreShowIntent
    data class SwitchKind(val kind: ExploreKind) : ExploreShowIntent
    data object ToggleLayout : ExploreShowIntent
    data class SetGridOrientation(val landscape: Boolean) : ExploreShowIntent
    data class SaveGridCount(
        val count: Int,
        val landscape: Boolean,
    ) : ExploreShowIntent
    data class ShowSheet(val sheet: ExploreShowSheet) : ExploreShowIntent
    data class SaveGridVisual(
        val gridStyle: Int? = null,
        val titleSmallFont: Boolean? = null,
        val titleCenter: Boolean? = null,
        val titleMaxLines: Int? = null,
        val coverShadow: Boolean? = null,
        val coverShadowStrength: Int? = null,
        val coverCorner: Float? = null,
    ) : ExploreShowIntent
    data object DismissSheet : ExploreShowIntent
    data class OpenBook(val book: SearchBook, val sharedCoverKey: String?) : ExploreShowIntent
    data class AddToShelf(val book: SearchBook) : ExploreShowIntent
    data object DismissBookshelfConflict : ExploreShowIntent
    data class OpenBookshelfConflictBook(val summary: ConflictBookSummary) : ExploreShowIntent
    data class CoexistWithBookshelfConflict(
        val existingBookUrl: String,
        val options: ChangeSourceMigrationOptions,
    ) : ExploreShowIntent

    data class MigrateBookshelfConflict(
        val existingBookUrl: String,
        val options: ChangeSourceMigrationOptions,
    ) : ExploreShowIntent
}

sealed interface ExploreShowEffect {
    data class OpenBookInfo(
        val name: String,
        val author: String,
        val bookUrl: String,
        val origin: String?,
        val coverPath: String?,
        val sharedCoverKey: String?,
    ) : ExploreShowEffect

    data class ShowMessage(val message: String) : ExploreShowEffect
}
