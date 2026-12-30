package io.legado.app.ui.book.info

import android.net.Uri
import androidx.compose.runtime.Stable
import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.SearchBook
import io.legado.app.data.entities.readRecord.ReadRecordTimelineDay
import io.legado.app.domain.model.BookshelfConflict
import io.legado.app.domain.model.ConflictBookSummary
import io.legado.app.domain.model.PrivateAccessState
import io.legado.app.domain.usecase.ChangeSourceMigrationOptions
import io.legado.app.ui.widget.components.variable.VariableEditorUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf


@Stable
data class HighlightedTag(
    val matchedLabels: List<String>,
    val title: String?,
)

/** 详情页「笔记」分段里的书签条目。 */
@Stable
data class BookInfoBookmarkUi(
    val time: Long,
    val chapterName: String,
    val text: String,
    val chapterIndex: Int = 0,
    val chapterPosition: Int = 0,
)

/** 详情页「笔记」分段里的划线/高亮备注条目。 */
@Stable
data class BookInfoNoteUi(
    val id: String,
    val chapterName: String,
    val note: String,
    val updatedAt: Long,
    /** 划线原文；没有备注时用它兜底展示，也用于跳转定位。 */
    val selectedText: String = "",
    val chapterIndex: Int = 0,
    val chapterPosition: Int = 0,
)

data class BookInfoUiState(
    val book: BookInfoBookUi? = null,
    val hasChapters: Boolean = false,
    val tocLoadFailed: Boolean = false,
    /** 详情页内嵌「目录」分段用的章节列表；与 VM 里的缓存是同一个引用，不做拷贝。 */
    val tocChapters: List<BookChapter> = emptyList(),
    /** 目录里已缓存正文的章节下标；有字数时右侧显示字数标签。 */
    val cachedChapterIndices: ImmutableSet<Int> = persistentSetOf(),
    /** 逐章补齐的字数覆盖值；只刷新对应目录行，不整页重扫。 */
    val tocChapterWordCounts: ImmutableMap<Int, String> = persistentMapOf(),
    /** 正在下载的章节下标（显示转圈）。 */
    val downloadingChapterIndices: ImmutableSet<Int> = persistentSetOf(),
    /** 下载失败的章节下标（显示重试）。 */
    val failedChapterIndices: ImmutableSet<Int> = persistentSetOf(),
    val webFiles: List<BookInfoWebFile> = emptyList(),
    val highlightedTags: List<HighlightedTag> = emptyList(),
    val kindLabels: List<String> = emptyList(),
    /** 本书是否展示书源提供的分类标签；自定义标签不受影响。 */
    val showSourceTags: Boolean = true,
    val groupNames: String? = null,
    val hasCustomGroup: Boolean = false,
    val readRecordTotalTime: Long = 0L,
    val readRecordTimelineDays: List<ReadRecordTimelineDay> = emptyList(),
    val bookmarks: ImmutableList<BookInfoBookmarkUi> = persistentListOf(),
    val notes: ImmutableList<BookInfoNoteUi> = persistentListOf(),
    val inBookshelf: Boolean = false,
    val bookSource: BookSource? = null,
    val bookSourceUi: BookInfoSourceUi? = null,
    val relatedBooks: ImmutableList<RelatedBooksUi> = persistentListOf(),
    val characters: ImmutableList<BookInfoCharacterUi> = persistentListOf(),
    val relations: ImmutableList<BookInfoRelationUi> = persistentListOf(),
    val knowledgeEntries: ImmutableList<BookInfoKnowledgeUi> = persistentListOf(),
    val recentEvents: ImmutableList<BookInfoEventUi> = persistentListOf(),
    /** 当前书所属系列的全部成员 bookUrl（含自身）；空集表示未归纳。 */
    val seriesMemberUrls: ImmutableSet<String> = persistentSetOf(),
    /** 可用于系列书归纳/跳转的书架书（已排除私密书）。 */
    val seriesShelfBooks: ImmutableList<BookInfoSeriesBookUi> = persistentListOf(),
    val isTocLoading: Boolean = false,
    val isBusy: Boolean = false,
    val showGroupTag: Boolean = true,
    val deleteAlertEnabled: Boolean = true,
    val deleteOriginal: Boolean = false,
    val showAppLogSheet: Boolean = false,
    val sheet: BookInfoSheet = BookInfoSheet.None,
    val dialog: BookInfoDialog? = null,
    val bookInfoFollowCoverColor: Boolean = true,
    val bookInfoNetworkCoverBackground: String = "on",
    val bookInfoDefaultCoverBackground: String = "on",
    val loadCoverOnlyOnWifi: Boolean = false,
    val defaultCover: String = "",
    val defaultCoverDark: String = "",
    val showMangaUi: Boolean = true,
    /** 详情页「更多」sheet 的用户排序；空表示默认顺序。 */
    val moreActionOrder: ImmutableList<String> = persistentListOf(),
    /** 加入书架时发现的疑似重复；非空时由冲突 Sheet 决定共存还是迁移。 */
    val shelfConflict: BookshelfConflict? = null,
    val isResolvingShelfConflict: Boolean = false,

    /**
     * 书架里同一部作品的**其他**副本（不含本书自身）。
     *
     * 两种用途：
     * - 本书**未入架**且非空：入架会弹冲突 Sheet，书架按钮提前标成冲突态；
     * - 本书**已入架**且非空：由删除 Sheet 列出，供用户确认没删错副本 / 切到另一个副本。
     *
     * 判定口径与 [shelfConflict] 完全一致（同一个用例），因此「按钮是冲突态」⟺「点击真的会
     * 弹冲突 Sheet」；具体是哪几本仍由点击后的 Sheet 给出。
     */
    val shelfDuplicates: ImmutableList<ConflictBookSummary> = persistentListOf(),
    /** 本书是否私密（单本标记 ∪ 所属私密分组）；菜单里"标记/取消私密"读它 */
    val bookPrivate: Boolean = false,
    /** 进入本页时这本书是否需要验证（页面内刚标记私密不会立刻脱敏） */
    val privateLockedByEntry: Boolean = false,
    /** 本书为私密书籍且尚未解锁：详情页只显示锁定态 */
    val privateLocked: Boolean = false,
    val privateAccess: PrivateAccessState = PrivateAccessState(),
    /** 应用内密码解锁弹窗（生物不可用或用户选择密码时） */
    val showPrivatePasswordDialog: Boolean = false,
)

@Stable
data class BookInfoBookUi(
    val bookUrl: String,
    val name: String,
    val author: String,
    val realAuthor: String,
    val origin: String,
    val originName: String,
    val coverPath: String?,
    val group: Long,
    val isLocal: Boolean,
    val type: Int,
    val canUpdate: Boolean,
    val disableReadRecord: Boolean,
    val splitLongChapter: Boolean,
    val durChapterTitle: String?,
    val latestChapterTitle: String?,
    val totalChapterNum: Int,
    val durChapterIndex: Int,
    val durChapterPos: Int,
    val remark: String?,
    val intro: String?,
) {
    /** 用户已标记「弃读」：菜单显示「取消弃读」，书架归到「已读」分组。 */
    val isDropped: Boolean get() = (type and BookType.drop) > 0

    fun toConflictSummary(): ConflictBookSummary = ConflictBookSummary(
        bookUrl = bookUrl,
        name = name,
        author = author,
        coverUrl = coverPath,
        customCoverUrl = null,
        origin = origin,
        sourceName = originName.ifBlank { origin },
        totalChapterNum = totalChapterNum,
        latestChapterTitle = latestChapterTitle,
    )
}

@Stable
data class BookInfoSourceUi(
    val sourceUrl: String,
    val hasLogin: Boolean,
    val hasCustomButton: Boolean,
)

@Stable
data class BookInfoCharacterUi(
    val id: String,
    val name: String,
    val avatarUri: String?,
    val role: String,
    val tags: String,
    val summary: String,
)

@Stable
data class BookInfoRelationUi(
    val id: String,
    val fromName: String,
    val toName: String,
    val relationType: String,
    val summary: String,
    val attitude: String,
)

@Stable
data class BookInfoKnowledgeUi(
    val id: String,
    val type: String,
    val title: String,
    val summary: String,
)

@Stable
data class BookInfoEventUi(
    val id: String,
    val chapterTitle: String,
    val eventTimeText: String,
    val content: String,
    val characterName: String,
)

@Stable
data class BookInfoSeriesBookUi(
    val bookUrl: String,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
)

sealed interface BookInfoSheet {
    data object None : BookInfoSheet
    data object CoverPicker : BookInfoSheet
    data object GroupPicker : BookInfoSheet

    /** 已入架书籍的删除 Sheet：其他副本 / 分组 / 删除确认。 */
    data object ShelfDelete : BookInfoSheet
    data class SourcePicker(val oldBook: Book) : BookInfoSheet
    data object ReadRecord : BookInfoSheet
    data object ManualReadRecord : BookInfoSheet
    data object SeriesBooks : BookInfoSheet
    data object SeriesPicker : BookInfoSheet
    data class WebFiles(val openAfterImport: Boolean) : BookInfoSheet
    data class ArchiveEntries(
        val archiveUri: Uri,
        val entries: List<String>,
        val openAfterImport: Boolean,
    ) : BookInfoSheet
    data class Variable(val editor: VariableEditorUiState) : BookInfoSheet
}

sealed interface BookInfoDialog {
    data class EditRemark(val remark: String?) : BookInfoDialog
    data class PhotoPreview(val path: String) : BookInfoDialog
    data class UnsupportedWebFile(
        val webFile: BookInfoWebFile,
        val openAfterImport: Boolean,
    ) : BookInfoDialog
}

data class BookInfoWebFile(
    val url: String,
    val name: String,
) {
    override fun toString(): String = name
}

data class RelatedBooksUi(
    val key: String,
    val title: String,
    val url: String,
    val resolvedUrl: String,
    val books: ImmutableList<SearchBook>,
)

sealed interface BookInfoIntent {
    data object DismissSheet : BookInfoIntent
    data object DismissDialog : BookInfoIntent
    data object DismissAppLogSheet : BookInfoIntent
    data class UpdateVariable(val value: String) : BookInfoIntent
    data object SaveVariable : BookInfoIntent
    data class MenuAction(val action: BookInfoMenuAction) : BookInfoIntent
    /** 保存详情页「更多」sheet 的调整后顺序，未列出的动作按默认顺序排在后面。 */
    data class SaveMoreActionOrder(val ids: List<String>) : BookInfoIntent
    data class AddManualReadRecords(
        val dates: List<String>,
        val minutesPerDay: Int,
        val startMinuteOfDay: Int?,
    ) : BookInfoIntent
    data class AuthorClick(val longClick: Boolean, val author: String? = null) : BookInfoIntent
    data class BookNameClick(val longClick: Boolean) : BookInfoIntent
    data object OriginClick : BookInfoIntent
    data object ReadClick : BookInfoIntent
    data object ShelfClick : BookInfoIntent
    data object SeriesBooksClick : BookInfoIntent
    data class SeriesBookClick(val bookUrl: String) : BookInfoIntent
    data class SaveSeriesMembers(val bookUrls: List<String>) : BookInfoIntent
    data object TocClick : BookInfoIntent

    /** 详情页内嵌目录里点了某一章：直接跳到该章阅读。 */
    data class ChapterClick(val index: Int) : BookInfoIntent
    /** 从书签/笔记条目点进阅读：章节 + 章内字符位置。 */
    data class OpenChapterAt(val index: Int, val position: Int) : BookInfoIntent
    /** 下载目录里的单章（详情页内嵌目录用）。 */
    data class DownloadChapter(val index: Int) : BookInfoIntent
    /** 一键缓存目录里所有还没缓存的章节。 */
    data object DownloadAllChapters : BookInfoIntent
    /** 删除详情页内嵌目录里选中章节的本地缓存。 */
    data class DeleteSelectedChapterCache(val indices: Set<Int>) : BookInfoIntent
    data object CoverClick : BookInfoIntent
    data object CoverLongClick : BookInfoIntent
    data object GroupClick : BookInfoIntent
    data object ChangeSourceClick : BookInfoIntent
    data object ReadRecordClick : BookInfoIntent
    data object RemarkClick : BookInfoIntent
    data class SaveCover(val path: String) : BookInfoIntent
    data class UpdateRemark(val remark: String) : BookInfoIntent
    data class SelectGroup(val groupId: Long) : BookInfoIntent
    data class SelectCover(val coverUrl: String) : BookInfoIntent
    data class ReplaceWithSource(
        val source: BookSource,
        val book: Book,
        val toc: List<BookChapter>,
        val options: ChangeSourceMigrationOptions,
    ) : BookInfoIntent
    data class AddSourceAsNewBook(
        val book: Book,
        val toc: List<BookChapter>,
    ) : BookInfoIntent

    data object DismissShelfConflict : BookInfoIntent
    data class OpenShelfConflictBook(val summary: ConflictBookSummary) : BookInfoIntent

    /** 删除 Sheet：切到同名同作者的其他副本。 */
    data class OpenShelfDuplicate(val summary: ConflictBookSummary) : BookInfoIntent

    /** 删除 Sheet：确认删除本书（Sheet 即确认框，不再弹二次确认）。 */
    data class ShelfDeleteConfirm(val deleteOriginal: Boolean) : BookInfoIntent
    data class CoexistWithShelfConflict(
        val existingBookUrl: String,
        val options: ChangeSourceMigrationOptions,
    ) : BookInfoIntent

    data class MigrateShelfConflict(
        val existingBookUrl: String,
        val options: ChangeSourceMigrationOptions,
    ) : BookInfoIntent

    data class ReplaceConflictingBook(
        val oldBook: Book,
        val source: BookSource,
        val book: Book,
        val toc: List<BookChapter>,
        val options: ChangeSourceMigrationOptions,
    ) : BookInfoIntent

    data class SelectWebFile(
        val webFile: BookInfoWebFile,
        val openAfterImport: Boolean,
    ) : BookInfoIntent
    data class OpenUnsupportedWebFile(
        val webFile: BookInfoWebFile,
    ) : BookInfoIntent
    data class SelectArchiveEntry(
        val archiveUri: Uri,
        val entryName: String,
        val openAfterImport: Boolean,
    ) : BookInfoIntent

    data class RelatedBookClick(val book: SearchBook) : BookInfoIntent
    data class RelatedBooksMore(val title: String, val url: String) : BookInfoIntent
    data class CharacterClick(val characterId: String) : BookInfoIntent
    data object AddCharacterClick : BookInfoIntent
    data object CharacterNetworkClick : BookInfoIntent
    data class RelationClick(val relationId: String) : BookInfoIntent
    data object CharacterListClick : BookInfoIntent
    data object KnowledgeListClick : BookInfoIntent
    data object EventListClick : BookInfoIntent
    data class SetDefaultBookTreeUri(val value: String) : BookInfoIntent

    /** 简介 HTML 中 `<button>名称@onclick:脚本</button>` 的点击。 */
    data class IntroButtonClick(val name: String, val click: String) : BookInfoIntent

    /** 简介 HTML 图片携带 {"click":"脚本"} 参数时的点击。 */
    data class IntroImageClick(val click: String) : BookInfoIntent

    /** 简介 HTML 图片长按。 */
    data class IntroImageLongClick(val source: String) : BookInfoIntent

    /** 私密书籍未解锁时的验证入口 */
    data object RequestPrivateUnlock : BookInfoIntent
    data object ShowPrivatePassword : BookInfoIntent
    data class SubmitPrivatePassword(val password: String) : BookInfoIntent
    data object DismissPrivatePassword : BookInfoIntent
}

sealed interface BookInfoEffect {
    data class ShowMessage(val message: String) : BookInfoEffect

    /** 交给宿主弹出系统生物验证框（需要 FragmentActivity） */
    data object RequestBiometricUnlock : BookInfoEffect

    /** 私密功能需要本地密码：引导去设置页 */
    data object NavigateToLocalPasswordSettings : BookInfoEffect

    data class Finish(
        val resultCode: Int? = null,
        val afterTransition: Boolean = false,
    ) : BookInfoEffect

    data class OpenBookInfoEdit(val bookUrl: String) : BookInfoEffect
    data class OpenToc(val bookUrl: String) : BookInfoEffect
    data class OpenReader(
        val book: Book,
        val inBookshelf: Boolean,
        val chapterChanged: Boolean,
    ) : BookInfoEffect
    data class OpenBookSourceEdit(val sourceUrl: String) : BookInfoEffect
    data class OpenSourceLogin(val sourceUrl: String) : BookInfoEffect
    data object OpenSelectBooksDir : BookInfoEffect
    data class OpenFile(val uri: Uri, val mimeType: String) : BookInfoEffect
    data class RunSourceCallback(
        val event: String,
        val source: BookSource?,
        val book: Book,
        val action: BookInfoCallbackAction,
    ) : BookInfoEffect
    data class NavigateToBookInfo(
        val name: String?,
        val author: String?,
        val bookUrl: String,
        val origin: String?,
        val coverPath: String?,
    ) : BookInfoEffect
    data class NavigateToExploreShow(
        val title: String?,
        val sourceUrl: String,
        val exploreUrl: String?,
    ) : BookInfoEffect

    data class OpenCharacterDetail(
        val bookUrl: String,
        val characterId: String?,
    ) : BookInfoEffect

    data class OpenCharacterNetwork(
        val bookUrl: String,
    ) : BookInfoEffect

    data class OpenRelationDetail(
        val bookUrl: String,
        val relationId: String,
    ) : BookInfoEffect

    data class OpenCharacterList(
        val bookUrl: String,
    ) : BookInfoEffect

    data class OpenKnowledgeList(
        val bookUrl: String,
    ) : BookInfoEffect

    data class OpenEventList(
        val bookUrl: String,
    ) : BookInfoEffect

    /** 简介按钮/图片触发的书源 JS 执行，由宿主（持有 Activity）用 SourceLoginJsExtensions 运行。 */
    data class RunIntroJs(
        val name: String,
        val click: String,
        val source: BookSource?,
        val book: Book,
    ) : BookInfoEffect
}

sealed interface BookInfoCallbackAction {
    data class Search(val keyword: String) : BookInfoCallbackAction
    data class ShareText(val chooserTitle: String, val text: String) : BookInfoCallbackAction
    data class CopyText(val text: String) : BookInfoCallbackAction
    data object ClearCache : BookInfoCallbackAction
    data object None : BookInfoCallbackAction
}

enum class BookInfoMenuAction {
    CustomButton,
    Edit,
    Share,
    Upload,
    SyncRemote,
    Refresh,
    ReadRecord,
    ManualReadRecord,
    ToggleReadRecordDisabled,
    Login,
    Top,
    SetSourceVariable,
    SetBookVariable,
    CopyBookUrl,
    CopyTocUrl,
    ToggleCanUpdate,
    ToggleSplitLongChapter,
    ToggleDeleteAlert,
    ToggleShowGroupTag,
    ClearCache,
    ShowLog,
    TogglePrivate,
    ToggleDropped,
    ToggleMemoryExclusion,
    ToggleToReadList,
    OrganizeSeries,
}
