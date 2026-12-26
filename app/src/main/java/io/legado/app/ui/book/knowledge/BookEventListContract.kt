package io.legado.app.ui.book.knowledge

import androidx.compose.runtime.Stable
import io.legado.app.domain.model.AiReasoningLevel
import io.legado.app.ui.ai.chat.AiChatModelUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
data class EventListUiState(
    val bookUrl: String = "",
    val isLoading: Boolean = false,
    val entries: ImmutableList<EventListItemUi> = persistentListOf(),
    val aiSheet: EventIdentifySheet? = null,
    val isAiSheetVisible: Boolean = false,
)

@Stable
data class EventIdentifySheet(
    val reasoningLevel: AiReasoningLevel = AiReasoningLevel.AUTO,
    val availableModels: ImmutableList<AiChatModelUi> = persistentListOf(),
    val loading: Boolean = false,
    val error: String? = null,
    val candidates: ImmutableList<EventIdentifyCandidateUi> = persistentListOf(),
    val reasoning: String = "",
    val toolNames: ImmutableList<String> = persistentListOf(),
    val startedAt: Long = 0L,
)

@Stable
data class EventIdentifyCandidateUi(
    val id: String,
    val title: String,
    val summary: String,
    val selected: Boolean = true,
)

@Stable
data class EventListItemUi(
    val id: String,
    val chapterTitle: String,
    val eventTimeText: String,
    val content: String,
    val importance: Int,
    val characterName: String,
)

@Stable
data class EventCharacterOption(
    val id: String,
    val name: String,
)

@Stable
data class EventChapterOption(
    val index: Int,
    val title: String,
)

sealed interface EventListIntent {
    data class OpenEvent(val eventId: String) : EventListIntent
    data object AddEvent : EventListIntent
    data object OpenAiIdentify : EventListIntent
    data object RunAiIdentify : EventListIntent
    data class SetAiIdentifyReasoningLevel(val level: AiReasoningLevel) : EventListIntent
    data class SelectAiIdentifyModel(val modelId: String) : EventListIntent
    data class ToggleAiCandidate(val id: String) : EventListIntent
    data object SaveAiCandidates : EventListIntent
    data object DismissAiIdentify : EventListIntent
}

sealed interface EventListEffect {
    data class OpenEventDetail(val bookUrl: String, val eventId: String?) : EventListEffect
    data class ShowToast(val message: String) : EventListEffect
}

@Stable
data class EventDetailUiState(
    val bookUrl: String = "",
    val eventId: String? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val characterName: String = "",
    val characterOptions: ImmutableList<EventCharacterOption> = persistentListOf(),
    val selectedCharacterIds: ImmutableList<String> = persistentListOf(),
    val chapterTitle: String = "",
    val chapterIndex: Int? = null,
    val chapterOptions: ImmutableList<EventChapterOption> = persistentListOf(),
    val eventTimeText: String = "",
    val content: String = "",
    val importance: Int = 0,
)

sealed interface EventDetailIntent {
    data class SetCharacterName(val value: String) : EventDetailIntent
    data class SetSelectedCharacters(val ids: List<String>) : EventDetailIntent
    data class SetChapterTitle(val value: String) : EventDetailIntent
    data class SetChapter(val index: Int, val title: String) : EventDetailIntent
    data class SetEventTimeText(val value: String) : EventDetailIntent
    data class SetContent(val value: String) : EventDetailIntent
    data class SetImportance(val value: Int) : EventDetailIntent
    data object Save : EventDetailIntent
}

sealed interface EventDetailEffect {
    data class ShowToast(val message: String) : EventDetailEffect
}