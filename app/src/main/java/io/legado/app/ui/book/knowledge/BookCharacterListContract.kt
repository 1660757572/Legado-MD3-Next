package io.legado.app.ui.book.knowledge

import androidx.compose.runtime.Stable
import io.legado.app.domain.model.AiReasoningLevel
import io.legado.app.ui.ai.chat.AiChatModelUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
data class CharacterListUiState(
    val bookUrl: String = "",
    val isLoading: Boolean = false,
    val roleFilter: String = "",
    val characters: ImmutableList<CharacterListItemUi> = persistentListOf(),
    val aiSheet: CharacterIdentifySheet? = null,
    val isAiSheetVisible: Boolean = false,
)

@Stable
data class CharacterIdentifySheet(
    val reasoningLevel: AiReasoningLevel = AiReasoningLevel.AUTO,
    val availableModels: ImmutableList<AiChatModelUi> = persistentListOf(),
    val loading: Boolean = false,
    val error: String? = null,
    val candidates: ImmutableList<CharacterIdentifyCandidateUi> = persistentListOf(),
    val reasoning: String = "",
    val toolNames: ImmutableList<String> = persistentListOf(),
    val startedAt: Long = 0L,
)

@Stable
data class CharacterIdentifyCandidateUi(
    val id: String,
    val name: String,
    val summary: String,
    val selected: Boolean = true,
    /** AI 给出的人物标签（身份/阵营/性格等），保存后写入人物档案 */
    val tags: ImmutableList<String> = persistentListOf(),
    /** AI 给出的关系条数，只用于在候选行里提示「会一并写入关系网」 */
    val relationCount: Int = 0,
)

@Stable
data class CharacterListItemUi(
    val id: String,
    val name: String,
    val avatarUri: String?,
    val role: String,
    val summary: String,
    val tags: String,
)

sealed interface CharacterListIntent {
    data class SetRoleFilter(val role: String) : CharacterListIntent
    data class OpenCharacter(val characterId: String) : CharacterListIntent
    data object AddCharacter : CharacterListIntent
    data object OpenAiIdentify : CharacterListIntent
    data object RunAiIdentify : CharacterListIntent
    data class SetAiIdentifyReasoningLevel(val level: AiReasoningLevel) : CharacterListIntent
    data class SelectAiIdentifyModel(val modelId: String) : CharacterListIntent
    data class ToggleAiCandidate(val id: String) : CharacterListIntent
    data object SaveAiCandidates : CharacterListIntent
    data object DismissAiIdentify : CharacterListIntent
}

sealed interface CharacterListEffect {
    data class OpenCharacterDetail(val bookUrl: String, val characterId: String?) :
        CharacterListEffect

    data class ShowToast(val message: String) : CharacterListEffect
}
