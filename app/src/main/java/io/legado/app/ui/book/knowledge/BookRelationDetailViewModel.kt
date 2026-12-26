package io.legado.app.ui.book.knowledge

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.R
import io.legado.app.data.entities.BookCharacterRelation
import io.legado.app.domain.gateway.BookKnowledgeGateway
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

@Stable
data class RelationDetailUiState(
    val bookUrl: String = "",
    val relationId: String = "",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val relation: CharacterRelationEditorUi? = null,
)

sealed interface RelationDetailIntent {
    data class SetRelationType(val value: String) : RelationDetailIntent
    data class SetRelationSummary(val value: String) : RelationDetailIntent
    data class SetRelationAttitude(val value: String) : RelationDetailIntent
    data object Save : RelationDetailIntent
    data object Delete : RelationDetailIntent
}

sealed interface RelationDetailEffect {
    data class ShowToast(val message: String) : RelationDetailEffect
    data object NavigateBack : RelationDetailEffect
}

class BookRelationDetailViewModel(
    bookUrl: String,
    relationId: String,
    private val bookKnowledgeGateway: BookKnowledgeGateway,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RelationDetailUiState(
            bookUrl = bookUrl,
            relationId = relationId,
            isLoading = true,
        )
    )
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<RelationDetailEffect>(extraBufferCapacity = 8)
    val effects = _effects.asSharedFlow()

    private var rawRelation: BookCharacterRelation? = null

    init {
        load()
    }

    fun onIntent(intent: RelationDetailIntent) {
        when (intent) {
            is RelationDetailIntent.SetRelationType -> updateRelation {
                it.copy(relationType = intent.value)
            }

            is RelationDetailIntent.SetRelationSummary -> updateRelation {
                it.copy(summary = intent.value)
            }

            is RelationDetailIntent.SetRelationAttitude -> updateRelation {
                it.copy(attitude = intent.value)
            }

            RelationDetailIntent.Save -> saveRelation()
            RelationDetailIntent.Delete -> deleteRelation()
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
                val relation = withContext(Dispatchers.IO) {
                    bookKnowledgeGateway.getCharacterRelation(state.relationId)
                }?.takeIf { it.bookUrl == state.bookUrl }
                val profiles = if (relation != null) {
                    withContext(Dispatchers.IO) {
                        bookKnowledgeGateway.getCharacterProfiles(state.bookUrl, 500)
                    }
                } else {
                    emptyList()
                }
                rawRelation = relation
                val profileMap = profiles.associateBy { it.id }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        relation = relation?.let { item ->
                            CharacterRelationEditorUi(
                                id = item.id,
                                fromCharacterId = item.fromCharacterId,
                                toCharacterId = item.toCharacterId,
                                fromName = profileMap[item.fromCharacterId]?.name
                                    ?: appCtx.getString(R.string.character_deleted),
                                toName = profileMap[item.toCharacterId]?.name
                                    ?: appCtx.getString(R.string.character_deleted),
                                relationType = item.relationType,
                                summary = item.summary,
                                attitude = item.attitude,
                            )
                        },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update { it.copy(isLoading = false) }
                _effects.tryEmit(
                    RelationDetailEffect.ShowToast(
                        e.localizedMessage ?: appCtx.getString(R.string.relation_network_load_failed)
                    )
                )
            }
        }
    }

    private fun updateRelation(transform: (CharacterRelationEditorUi) -> CharacterRelationEditorUi) {
        _uiState.update { state ->
            state.copy(relation = state.relation?.let(transform))
        }
    }

    private fun saveRelation() {
        val existing = rawRelation ?: return
        val editor = _uiState.value.relation ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val updated = existing.copy(
                    relationType = editor.relationType.trim(),
                    summary = editor.summary.trim(),
                    attitude = editor.attitude.trim(),
                    source = io.legado.app.data.entities.BookCharacterProfile.SOURCE_USER,
                    updatedAt = System.currentTimeMillis(),
                )
                withContext(Dispatchers.IO) {
                    bookKnowledgeGateway.upsertCharacterRelation(updated)
                }
                rawRelation = updated
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        relation = it.relation?.copy(
                            relationType = updated.relationType,
                            summary = updated.summary,
                            attitude = updated.attitude,
                        ),
                    )
                }
                _effects.tryEmit(
                    RelationDetailEffect.ShowToast(appCtx.getString(R.string.relation_saved))
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update { it.copy(isSaving = false) }
                _effects.tryEmit(
                    RelationDetailEffect.ShowToast(
                        e.localizedMessage ?: appCtx.getString(R.string.relation_save_failed)
                    )
                )
            }
        }
    }

    private fun deleteRelation() {
        if (rawRelation == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                withContext(Dispatchers.IO) {
                    bookKnowledgeGateway.deleteCharacterRelation(_uiState.value.relationId)
                }
                _uiState.update { it.copy(isSaving = false) }
                _effects.tryEmit(RelationDetailEffect.NavigateBack)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _uiState.update { it.copy(isSaving = false) }
                _effects.tryEmit(
                    RelationDetailEffect.ShowToast(
                        e.localizedMessage ?: appCtx.getString(R.string.delete_failed)
                    )
                )
            }
        }
    }
}