package io.legado.app.ui.book.knowledge

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.R
import io.legado.app.data.entities.BookCharacterEvent
import io.legado.app.data.entities.BookCharacterProfile
import io.legado.app.data.entities.resolvedCharacterIds
import io.legado.app.data.repository.BookRepository
import io.legado.app.domain.gateway.BookKnowledgeGateway
import io.legado.app.utils.GSON
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import splitties.init.appCtx
import kotlin.uuid.Uuid

class BookEventDetailViewModel(
    bookUrl: String,
    eventId: String?,
    private val bookKnowledgeGateway: BookKnowledgeGateway,
    private val bookRepository: BookRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EventDetailUiState(
            bookUrl = bookUrl,
            eventId = eventId,
            isLoading = true,
        )
    )
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<EventDetailEffect>(extraBufferCapacity = 8)
    val effects = _effects.asSharedFlow()

    private var currentEvent: BookCharacterEvent? = null

    init {
        load()
    }

    fun onIntent(intent: EventDetailIntent) {
        when (intent) {
            is EventDetailIntent.SetCharacterName -> _uiState.update { it.copy(characterName = intent.value) }
            is EventDetailIntent.SetSelectedCharacters -> _uiState.update {
                it.copy(selectedCharacterIds = intent.ids.distinct().toImmutableList())
            }
            is EventDetailIntent.SetChapterTitle -> _uiState.update { it.copy(chapterTitle = intent.value) }
            is EventDetailIntent.SetChapter -> _uiState.update {
                it.copy(chapterIndex = intent.index, chapterTitle = intent.title)
            }
            is EventDetailIntent.SetEventTimeText -> _uiState.update { it.copy(eventTimeText = intent.value) }
            is EventDetailIntent.SetContent -> _uiState.update { it.copy(content = intent.value) }
            is EventDetailIntent.SetImportance -> _uiState.update { it.copy(importance = intent.value) }
            EventDetailIntent.Save -> save()
        }
    }

    private fun load() {
        val state = _uiState.value
        val eventId = state.eventId
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val profiles = withContext(Dispatchers.IO) {
                    bookKnowledgeGateway.getCharacterProfiles(state.bookUrl, 500)
                }
                val chapters = withContext(Dispatchers.IO) {
                    runCatching { bookRepository.getChapters(state.bookUrl) }.getOrDefault(emptyList())
                }
                val profileOptions = profiles.map { EventCharacterOption(it.id, it.name) }.toImmutableList()
                val chapterOptions = chapters.map { EventChapterOption(it.index, it.title) }.toImmutableList()
                if (eventId == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            characterOptions = profileOptions,
                            chapterOptions = chapterOptions,
                        )
                    }
                    return@launch
                }
                val events = withContext(Dispatchers.IO) {
                    bookKnowledgeGateway.getCharacterEvents(
                        bookUrl = state.bookUrl,
                        characterId = null,
                        maxChapterIndex = null,
                        limit = 80,
                    )
                }
                val event = events.find { it.id == eventId }
                currentEvent = event
                if (event != null) {
                    val ids = event.resolvedCharacterIds()
                    val nameMap = profiles.associate { it.id to it.name }
                    val matchedIndex = event.chapterIndex
                        ?: chapters.firstOrNull { it.title.trim() == event.chapterTitle.trim() }?.index
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            characterOptions = profileOptions,
                            selectedCharacterIds = ids.toImmutableList(),
                            characterName = ids.mapNotNull { id -> nameMap[id] }.joinToString("、"),
                            chapterOptions = chapterOptions,
                            chapterIndex = matchedIndex,
                            chapterTitle = event.chapterTitle,
                            eventTimeText = event.eventTimeText,
                            content = event.content,
                            importance = event.importance,
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _effects.tryEmit(EventDetailEffect.ShowToast(appCtx.getString(R.string.event_not_found)))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update { it.copy(isLoading = false) }
                _effects.tryEmit(
                    EventDetailEffect.ShowToast(
                        e.localizedMessage ?: appCtx.getString(R.string.load_failed)
                    )
                )
            }
        }
    }

    private fun save() {
        val state = _uiState.value
        val content = state.content.trim()
        if (content.isBlank()) {
            _effects.tryEmit(EventDetailEffect.ShowToast(appCtx.getString(R.string.event_content_empty)))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val selectedIds = state.selectedCharacterIds.toMutableList()
                // 角色池为空时才允许手动输入角色名
                if (selectedIds.isEmpty() && state.characterName.trim().isNotBlank()) {
                    val charName = state.characterName.trim()
                    val character = bookKnowledgeGateway.getCharacterProfile(state.bookUrl, charName)
                        ?: withContext(Dispatchers.IO) {
                            val now = System.currentTimeMillis()
                            val profile = BookCharacterProfile(
                                id = Uuid.random().toString(),
                                bookUrl = state.bookUrl,
                                name = charName,
                                source = BookCharacterProfile.SOURCE_USER,
                                createdAt = now,
                                updatedAt = now,
                            )
                            bookKnowledgeGateway.upsertCharacterProfile(profile)
                            profile
                        }
                    selectedIds.add(character.id)
                }

                val now = System.currentTimeMillis()
                val existing = currentEvent
                // 保留已有但本次未在角色池里出现的旧角色 id，避免编辑内容时丢数据
                val mergedIds = (selectedIds + existing?.resolvedCharacterIds().orEmpty())
                    .distinct()
                    .filter { id ->
                        // 当前池中可见的选择优先；如果旧 id 在池里未被保留则仍保留（兼容旧数据）
                        selectedIds.contains(id) || state.characterOptions.none { it.id == id }
                    }
                val event = BookCharacterEvent(
                    id = existing?.id ?: state.eventId ?: Uuid.random().toString(),
                    bookUrl = state.bookUrl,
                    characterId = mergedIds.firstOrNull().orEmpty(),
                    characterIdsJson = GSON.toJson(mergedIds),
                    chapterIndex = state.chapterIndex,
                    chapterTitle = state.chapterTitle.trim(),
                    eventTimeText = state.eventTimeText.trim(),
                    content = content,
                    importance = state.importance,
                    source = existing?.source ?: BookCharacterProfile.SOURCE_USER,
                    confidence = existing?.confidence ?: 1f,
                    schemaVersion = existing?.schemaVersion ?: 1,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                )
                withContext(Dispatchers.IO) {
                    bookKnowledgeGateway.upsertCharacterEvent(event)
                }
                currentEvent = event
                _uiState.update {
                    it.copy(
                        eventId = event.id,
                        isSaving = false,
                    )
                }
                _effects.tryEmit(EventDetailEffect.ShowToast(appCtx.getString(R.string.knowledge_saved)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update { it.copy(isSaving = false) }
                _effects.tryEmit(
                    EventDetailEffect.ShowToast(
                        e.localizedMessage ?: appCtx.getString(R.string.save_failed)
                    )
                )
            }
        }
    }
}