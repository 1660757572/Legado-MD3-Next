package io.legado.app.ui.book.knowledge

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.R
import io.legado.app.data.entities.AiArtifact
import io.legado.app.data.entities.resolvedCharacterIds
import io.legado.app.domain.gateway.AiProfileGateway
import io.legado.app.domain.gateway.BookKnowledgeGateway
import io.legado.app.domain.model.AiImageModels
import io.legado.app.domain.model.AiReasoningLevel
import io.legado.app.domain.model.AiTaskType
import io.legado.app.domain.usecase.IdentifyBookEventsUseCase
import io.legado.app.ui.ai.chat.AiChatModelUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import splitties.init.appCtx

class BookEventListViewModel(
    bookUrl: String,
    private val bookKnowledgeGateway: BookKnowledgeGateway,
    private val identifyBookEvents: IdentifyBookEventsUseCase,
    private val aiProfileGateway: AiProfileGateway,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EventListUiState(bookUrl = bookUrl, isLoading = true)
    )
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<EventListEffect>(extraBufferCapacity = 8)
    val effects = _effects.asSharedFlow()

    private var identifiedCandidates: List<IdentifyBookEventsUseCase.Candidate> = emptyList()
    private var availableModels: ImmutableList<AiChatModelUi> = persistentListOf()

    init {
        load()
        loadPersistedCandidates()
        observeIdentifyTask()
        observeAvailableModels()
    }

    fun onIntent(intent: EventListIntent) {
        when (intent) {
            is EventListIntent.OpenEvent -> {
                val bookUrl = _uiState.value.bookUrl
                _effects.tryEmit(EventListEffect.OpenEventDetail(bookUrl, intent.eventId))
            }

            EventListIntent.AddEvent -> {
                val bookUrl = _uiState.value.bookUrl
                _effects.tryEmit(EventListEffect.OpenEventDetail(bookUrl, null))
            }

            EventListIntent.OpenAiIdentify -> _uiState.update {
                it.copy(
                    aiSheet = (it.aiSheet ?: EventIdentifySheet(availableModels = availableModels)).copy(availableModels = availableModels),
                    isAiSheetVisible = true,
                )
            }

            EventListIntent.DismissAiIdentify -> _uiState.update { it.copy(isAiSheetVisible = false) }
            EventListIntent.RunAiIdentify -> identifyEvents()
            is EventListIntent.SetAiIdentifyReasoningLevel -> _uiState.update { state ->
                state.copy(aiSheet = state.aiSheet?.copy(reasoningLevel = intent.level))
            }
            is EventListIntent.SelectAiIdentifyModel -> selectAiModel(intent.modelId)
            is EventListIntent.ToggleAiCandidate -> _uiState.update { state ->
                state.copy(aiSheet = state.aiSheet?.copy(candidates = state.aiSheet.candidates.map { candidate ->
                    if (candidate.id == intent.id) candidate.copy(selected = !candidate.selected) else candidate
                }.toImmutableList()))
            }
            EventListIntent.SaveAiCandidates -> saveIdentifiedCandidates()
        }
    }

    fun refresh() {
        load()
    }

    private fun load() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val events = withContext(Dispatchers.IO) {
                    bookKnowledgeGateway.getCharacterEvents(
                        bookUrl = state.bookUrl,
                        characterId = null,
                        maxChapterIndex = null,
                        limit = 80,
                    )
                }
                val profiles = withContext(Dispatchers.IO) {
                    bookKnowledgeGateway.getCharacterProfiles(state.bookUrl, 500)
                }
                val nameMap = profiles.associate { it.id to it.name }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        entries = events.map { event ->
                            EventListItemUi(
                                id = event.id,
                                chapterTitle = event.chapterTitle,
                                eventTimeText = event.eventTimeText,
                                content = event.content,
                                importance = event.importance,
                                characterName = event.resolvedCharacterIds()
                                    .mapNotNull { id -> nameMap[id] }
                                    .distinct()
                                    .joinToString("、"),
                            )
                        }.toImmutableList(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update { it.copy(isLoading = false) }
                _effects.tryEmit(
                    EventListEffect.ShowToast(
                        e.localizedMessage ?: appCtx.getString(R.string.event_list_load_failed)
                    )
                )
            }
        }
    }

    private fun loadPersistedCandidates() {
        val bookUrl = _uiState.value.bookUrl
        viewModelScope.launch {
            val candidates = runCatching {
                withContext(Dispatchers.IO) {
                    identifyBookEvents.loadLatest(bookUrl)
                }
            }.getOrElse { emptyList() }
            if (candidates.isEmpty()) return@launch
            identifiedCandidates = candidates
            val mapped = runCatching { candidates.toCandidateUi() }.getOrElse { return@launch }
            _uiState.update { state ->
                val sheet = state.aiSheet
                if (sheet?.loading == true || sheet?.candidates?.isNotEmpty() == true) state else {
                    state.copy(
                        aiSheet = sheet?.copy(candidates = mapped)
                            ?: EventIdentifySheet(availableModels = availableModels, candidates = mapped)
                    )
                }
            }
        }
    }

    private fun observeIdentifyTask() {
        val bookUrl = _uiState.value.bookUrl
        viewModelScope.launch {
            identifyBookEvents.observeTask(bookUrl).collectLatest { task ->
                when (task?.status) {
                    AiArtifact.STATUS_RUNNING -> _uiState.update { state ->
                        val sheet = state.aiSheet ?: EventIdentifySheet(availableModels = availableModels)
                        state.copy(
                            aiSheet = sheet.copy(
                                loading = true,
                                error = null,
                                reasoning = task.reasoning,
                                toolNames = task.toolNames.toImmutableList(),
                                startedAt = if (sheet.startedAt == 0L) System.currentTimeMillis() else sheet.startedAt,
                            )
                        )
                    }

                    AiArtifact.STATUS_SUCCESS -> {
                        identifiedCandidates = identifyBookEvents.decodeCandidates(task.output)
                        _uiState.update { state ->
                            state.copy(
                                aiSheet = (state.aiSheet ?: EventIdentifySheet(availableModels = availableModels)).copy(
                                    loading = false,
                                    error = null,
                                    candidates = identifiedCandidates.toCandidateUi(),
                                    reasoning = task.reasoning,
                                    toolNames = task.toolNames.toImmutableList(),
                                )
                            )
                        }
                    }

                    AiArtifact.STATUS_FAILED -> _uiState.update { state ->
                        state.copy(
                            aiSheet = (state.aiSheet ?: EventIdentifySheet(availableModels = availableModels)).copy(
                                loading = false,
                                error = task.errorMessage ?: appCtx.getString(R.string.load_failed),
                            )
                        )
                    }

                    else -> Unit
                }
            }
        }
    }

    private fun observeAvailableModels() {
        viewModelScope.launch {
            combine(
                aiProfileGateway.observeModels(),
                aiProfileGateway.observeProviders(),
            ) { models, providers -> models to providers }
                .collect { (models, providers) ->
                    val preset = runCatching {
                        aiProfileGateway.getTaskPreset(AiTaskType.IDENTIFY_EVENTS)
                    }.getOrNull()
                    val selectedId = preset?.model?.id.orEmpty()
                    val providerNames = providers.associate { it.id to it.name }
                    val providersById = providers.associateBy { it.id }
                    val textModels = models.filter { model ->
                        model.enabled && providersById[model.providerId]?.let { provider ->
                            AiImageModels.isTextModel(
                                provider.protocol,
                                model.modelId,
                                model.capabilities
                            )
                        } == true
                    }.map { model ->
                        AiChatModelUi(
                            id = model.id,
                            displayName = model.displayName.ifBlank { model.modelId },
                            providerName = providerNames[model.providerId].orEmpty(),
                            selected = model.id == selectedId
                        )
                    }.toImmutableList()
                    availableModels = textModels
                    _uiState.update { state ->
                        state.copy(aiSheet = state.aiSheet?.copy(availableModels = textModels))
                    }
                }
        }
    }

    private fun selectAiModel(modelId: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    aiProfileGateway.setTaskModel(AiTaskType.IDENTIFY_EVENTS, modelId)
                }
            }.onSuccess {
                availableModels = availableModels.map { model ->
                    model.copy(selected = model.id == modelId)
                }.toImmutableList()
                _uiState.update { state ->
                    state.copy(aiSheet = state.aiSheet?.copy(availableModels = availableModels))
                }
            }.onFailure { error ->
                _effects.tryEmit(
                    EventListEffect.ShowToast(error.message ?: appCtx.getString(R.string.load_failed))
                )
            }
        }
    }

    private fun identifyEvents() {
        val bookUrl = _uiState.value.bookUrl
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    aiSheet = EventIdentifySheet(
                        reasoningLevel = _uiState.value.aiSheet?.reasoningLevel ?: AiReasoningLevel.AUTO,
                        availableModels = availableModels,
                        loading = true,
                        startedAt = System.currentTimeMillis()
                    ),
                    isAiSheetVisible = true,
                )
            }
            try {
                withContext(Dispatchers.IO) {
                    identifyBookEvents.start(
                        bookUrl,
                        _uiState.value.aiSheet?.reasoningLevel ?: AiReasoningLevel.AUTO,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        aiSheet = EventIdentifySheet(
                            availableModels = availableModels,
                            error = e.localizedMessage ?: appCtx.getString(R.string.load_failed)
                        ),
                        isAiSheetVisible = true,
                    )
                }
            }
        }
    }

    private fun saveIdentifiedCandidates() {
        val sheet = _uiState.value.aiSheet ?: return
        val selected = sheet.candidates.filter { it.selected }.mapNotNull { item ->
            identifiedCandidates.getOrNull(item.id.toIntOrNull() ?: -1)
        }
        if (selected.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(aiSheet = sheet.copy(loading = true)) }
            try {
                withContext(Dispatchers.IO) {
                    identifyBookEvents.save(_uiState.value.bookUrl, selected)
                }
                _uiState.update { it.copy(aiSheet = null, isAiSheetVisible = false) }
                load()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        aiSheet = sheet.copy(
                            loading = false,
                            error = e.localizedMessage ?: appCtx.getString(R.string.save_failed)
                        )
                    )
                }
            }
        }
    }
}

private fun List<IdentifyBookEventsUseCase.Candidate>.toCandidateUi() =
    mapIndexed { index, candidate ->
        val characterText = candidate.characters.orEmpty().joinToString("、")
        EventIdentifyCandidateUi(
            id = index.toString(),
            title = listOf(candidate.chapterTitle, candidate.eventTimeText, characterText)
                .filter(String::isNotBlank)
                .joinToString(" · ")
                .ifBlank { candidate.content.take(24) },
            summary = candidate.content,
        )
    }.toImmutableList()