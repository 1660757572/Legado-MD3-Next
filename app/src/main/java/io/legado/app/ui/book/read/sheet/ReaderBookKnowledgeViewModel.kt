package io.legado.app.ui.book.read.sheet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.entities.BookCharacterProfile
import io.legado.app.domain.gateway.BookKnowledgeGateway
import io.legado.app.ui.book.info.BookInfoCharacterUi
import io.legado.app.ui.book.info.BookInfoEventUi
import io.legado.app.ui.book.info.BookInfoKnowledgeUi
import io.legado.app.ui.book.info.BookInfoRelationUi
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 阅读菜单「知识」分段的数据源。
 *
 * 书籍详情页的「知识」页读的是 BookInfoViewModel 的内部状态，阅读抽屉拿不到；
 * 这里只把同样的四个查询（人物 / 关系 / 知识条目 / 事件）抽出来，映射成详情页同一套 UI 模型，
 * 于是详情页与阅读菜单共用同一份列表组件，样式不会走偏。
 */
class ReaderBookKnowledgeViewModel(
    private val bookKnowledgeGateway: BookKnowledgeGateway,
) : ViewModel() {

    private val _state = MutableStateFlow(ReaderBookKnowledgeUiState())
    val state: StateFlow<ReaderBookKnowledgeUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun load(bookUrl: String?) {
        if (bookUrl.isNullOrBlank()) {
            _state.value = ReaderBookKnowledgeUiState(isLoading = false)
            return
        }
        loadJob?.cancel()
        _state.update { it.copy(isLoading = true) }
        loadJob = viewModelScope.launch {
            val characters = runCatchingWithIo {
                bookKnowledgeGateway.getCharacterProfiles(bookUrl, limit = 50)
            }.sortedBy { ROLE_ORDER[it.role] ?: 99 }
                .map { profile ->
                    val tags = GSON.fromJsonArray<String>(profile.tagsJson).getOrNull().orEmpty()
                    BookInfoCharacterUi(
                        id = profile.id,
                        name = profile.name,
                        avatarUri = profile.avatarUri,
                        role = profile.role,
                        tags = tags.joinToString(" | "),
                        summary = profile.summary,
                    )
                }
            val nameMap = characters.associate { it.id to it.name }
            val relations = runCatchingWithIo {
                bookKnowledgeGateway.getBookCharacterRelations(bookUrl, limit = 80)
            }.mapNotNull { relation ->
                val fromName = nameMap[relation.fromCharacterId] ?: return@mapNotNull null
                val toName = nameMap[relation.toCharacterId] ?: return@mapNotNull null
                BookInfoRelationUi(
                    id = relation.id,
                    fromName = fromName,
                    toName = toName,
                    relationType = relation.relationType,
                    summary = relation.summary,
                    attitude = relation.attitude,
                )
            }
            val entries = runCatchingWithIo {
                bookKnowledgeGateway.searchKnowledgeEntries(bookUrl, "", null, null, 10)
            }.map { entry ->
                BookInfoKnowledgeUi(
                    id = entry.id,
                    type = entry.type,
                    title = entry.title,
                    summary = entry.content.take(80),
                )
            }
            val events = runCatchingWithIo {
                bookKnowledgeGateway.getCharacterEvents(bookUrl, null, null, 10)
            }.map { event ->
                BookInfoEventUi(
                    id = event.id,
                    chapterTitle = event.chapterTitle,
                    eventTimeText = event.eventTimeText,
                    content = event.content.take(80),
                    characterName = nameMap[event.characterId].orEmpty(),
                )
            }
            _state.value = ReaderBookKnowledgeUiState(
                characters = characters.toImmutableList(),
                relations = relations.toImmutableList(),
                knowledgeEntries = entries.toImmutableList(),
                events = events.toImmutableList(),
                isLoading = false,
            )
        }
    }

    private suspend fun <T> runCatchingWithIo(block: suspend () -> List<T>): List<T> = try {
        withContext(IO) { block() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        emptyList()
    }

    private companion object {
        val ROLE_ORDER = mapOf(
            BookCharacterProfile.ROLE_MALE_LEAD to 0,
            BookCharacterProfile.ROLE_FEMALE_LEAD to 1,
            BookCharacterProfile.ROLE_MALE_SUPPORTING to 2,
            BookCharacterProfile.ROLE_FEMALE_SUPPORTING to 3,
        )
    }
}

data class ReaderBookKnowledgeUiState(
    val characters: ImmutableList<BookInfoCharacterUi> = persistentListOf(),
    val relations: ImmutableList<BookInfoRelationUi> = persistentListOf(),
    val knowledgeEntries: ImmutableList<BookInfoKnowledgeUi> = persistentListOf(),
    val events: ImmutableList<BookInfoEventUi> = persistentListOf(),
    val isLoading: Boolean = true,
)
