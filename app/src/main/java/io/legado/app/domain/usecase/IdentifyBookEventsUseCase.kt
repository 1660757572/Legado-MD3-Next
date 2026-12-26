package io.legado.app.domain.usecase

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.legado.app.data.entities.AiArtifact
import io.legado.app.data.entities.BookCharacterEvent
import io.legado.app.data.entities.BookCharacterProfile
import io.legado.app.data.repository.BookRepository
import io.legado.app.domain.gateway.AiArtifactGateway
import io.legado.app.domain.gateway.AiProfileGateway
import io.legado.app.domain.gateway.BookKnowledgeGateway
import io.legado.app.domain.model.AiGenerateRequest
import io.legado.app.domain.model.AiMessage
import io.legado.app.domain.model.AiMessageRole
import io.legado.app.domain.model.AiReasoningLevel
import io.legado.app.domain.model.AiTaskType
import io.legado.app.domain.model.AiToolContext
import io.legado.app.utils.GSON
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.genericType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlin.uuid.Uuid

/**
 * AI 识别主要剧情事件：模板与人物识别保持一致（只读本地章节工具 + 结构化 JSON 产物）。
 */
class IdentifyBookEventsUseCase(
    private val aiProfileGateway: AiProfileGateway,
    private val aiToolAwareGenerationUseCase: AiToolAwareGenerationUseCase,
    private val aiArtifactGateway: AiArtifactGateway,
    private val aiTaskManager: AiTaskManager,
    private val bookKnowledgeGateway: BookKnowledgeGateway,
    private val bookRepository: BookRepository,
) {
    data class Candidate(
        val chapterTitle: String = "",
        val characters: List<String>? = emptyList(),
        val eventTimeText: String = "",
        val content: String = "",
        val importance: Int = 0,
        val evidence: String = "",
        val confidence: Float = 0f,
    )

    sealed interface Progress {
        data class Reasoning(val text: String) : Progress
        data class ToolCall(val name: String) : Progress
        data class Done(val candidates: List<Candidate>) : Progress
    }

    suspend fun loadLatest(bookUrl: String): List<Candidate> {
        val artifact =
            aiArtifactGateway.observeBookArtifacts(bookUrl, AiTaskType.IDENTIFY_EVENTS)
                .first()
                .firstOrNull { it.status == AiArtifact.STATUS_SUCCESS && !it.output.isNullOrBlank() }
                ?: return emptyList()
        return decodeCandidates(artifact.output)
    }

    fun observeTask(bookUrl: String) = aiTaskManager.observeBookTask(
        bookUrl = bookUrl,
        taskType = AiTaskType.IDENTIFY_EVENTS,
    )

    suspend fun start(
        bookUrl: String,
        reasoningLevel: AiReasoningLevel = AiReasoningLevel.AUTO,
    ): String {
        val identifyPreset = aiProfileGateway.getTaskPreset(AiTaskType.IDENTIFY_EVENTS)
        val preset = identifyPreset
            ?: aiProfileGateway.getTaskPreset(AiTaskType.CHAT)
            ?: error("No AI model configured for event identification")
        val prompt = identifyPreset?.promptTemplate?.takeIf(String::isNotBlank)
            ?: defaultPrompt()
        val now = System.currentTimeMillis()
        val contentHash = MD5Utils.md5Encode(bookUrl)
        val promptHash =
            MD5Utils.md5Encode(prompt + AiToolAwareGenerationUseCase.CACHE_PROMPT_VERSION)
        val artifact = AiArtifact(
            id = "${contentHash}_${AiTaskType.IDENTIFY_EVENTS}_${promptHash}_${preset.model.id}",
            taskType = AiTaskType.IDENTIFY_EVENTS,
            bookUrl = bookUrl,
            contentHash = contentHash,
            promptHash = promptHash,
            modelProfileId = preset.model.id,
            createdAt = now,
            updatedAt = now,
        )
        return aiTaskManager.submit(artifact) {
            var candidates = emptyList<Candidate>()
            identifyStream(bookUrl, reasoningLevel).collect { progress ->
                when (progress) {
                    is Progress.Reasoning -> appendReasoning(progress.text)
                    is Progress.ToolCall -> reportToolCall(progress.name)
                    is Progress.Done -> candidates = progress.candidates
                }
            }
            GSON.toJson(candidates)
        }
    }

    fun decodeCandidates(output: String?): List<Candidate> =
        output?.let { json ->
            runCatching {
                GSON.fromJson<List<Candidate>>(json, genericType<List<Candidate>>())
            }.getOrNull()
        }.orEmpty()

    fun identifyStream(
        bookUrl: String,
        reasoningLevel: AiReasoningLevel = AiReasoningLevel.AUTO,
    ): Flow<Progress> = flow {
        val identifyPreset = aiProfileGateway.getTaskPreset(AiTaskType.IDENTIFY_EVENTS)
        val preset = identifyPreset
            ?: aiProfileGateway.getTaskPreset(AiTaskType.CHAT)
            ?: error("No AI model configured for event identification")
        val prompt = identifyPreset?.promptTemplate?.takeIf(String::isNotBlank)
            ?: defaultPrompt()
        val response = StringBuilder()
        val reasoning = StringBuilder()
        aiToolAwareGenerationUseCase.generateStream(
            AiGenerateRequest(
                model = preset.model,
                messages = listOf(
                    AiMessage(AiMessageRole.SYSTEM, prompt),
                    AiMessage(
                        AiMessageRole.USER,
                        "识别本书已下载章节中的主要剧情事件，并关联出场角色。请先用工具读取已缓存章节，再只返回要求的 JSON。"
                    ),
                ),
                params = preset.params.copy(
                    temperature = 0f,
                    reasoningLevel = reasoningLevel.takeUnless { it == AiReasoningLevel.AUTO }
                        ?: preset.params.reasoningLevel,
                ),
                toolContext = AiToolContext(bookUrl = bookUrl),
            )
        ).collect { event ->
            when (event) {
                is io.legado.app.domain.gateway.AiStreamEvent.Content -> response.append(event.text)
                is io.legado.app.domain.gateway.AiStreamEvent.Reasoning -> {
                    reasoning.append(event.text)
                    emit(Progress.Reasoning(event.text))
                }

                is io.legado.app.domain.gateway.AiStreamEvent.ToolCallDelta -> {
                    event.name?.takeIf(String::isNotBlank)?.let { emit(Progress.ToolCall(it)) }
                }
            }
        }
        val raw = response.toString().ifBlank { reasoning.toString() }
        val json = extractJsonPayload(raw)
            ?: error(
                "Event identification did not return a JSON object. " +
                    "Raw tail: " + raw.takeLast(300)
            )
        val root = JsonParser.parseString(json).let { element ->
            if (element.isJsonArray) {
                JsonObject().apply { add("events", element.asJsonArray) }
            } else {
                element.asJsonObject
            }
        }
        val candidates = root.getAsJsonArray("events")?.map { element ->
            val item = if (element.isJsonObject) element.asJsonObject else JsonObject()
            Candidate(
                chapterTitle = item.get("chapterTitle")?.asString.orEmpty().trim(),
                characters = item.getAsJsonArray("characters")
                    ?.mapNotNull { it.asStringOrNull()?.trim() }
                    ?.filter(String::isNotBlank)
                    ?.distinct()
                    .orEmpty(),
                eventTimeText = item.get("eventTimeText")?.asString.orEmpty().trim(),
                content = item.get("content")?.asString.orEmpty().trim(),
                importance = item.get("importance")?.let { runCatching { it.asInt }.getOrNull() } ?: 0,
                evidence = item.get("evidence")?.asString.orEmpty().trim(),
                confidence = item.get("confidence")?.let {
                    runCatching { it.asFloat }.getOrNull()?.coerceIn(0f, 1f)
                } ?: 0f,
            )
        }.orEmpty()
            .filter { it.content.isNotBlank() && it.confidence >= MIN_CONFIDENCE }
            .distinctBy { it.chapterTitle.trim() + "|" + it.content.trim() }

        val now = System.currentTimeMillis()
        val contentHash = MD5Utils.md5Encode(bookUrl)
        val promptHash =
            MD5Utils.md5Encode(prompt + AiToolAwareGenerationUseCase.CACHE_PROMPT_VERSION)
        aiArtifactGateway.upsertArtifact(
            AiArtifact(
                id = "${contentHash}_${AiTaskType.IDENTIFY_EVENTS}_${promptHash}_${preset.model.id}",
                taskType = AiTaskType.IDENTIFY_EVENTS,
                bookUrl = bookUrl,
                contentHash = contentHash,
                promptHash = promptHash,
                modelProfileId = preset.model.id,
                status = AiArtifact.STATUS_SUCCESS,
                output = GSON.toJson(candidates),
                createdAt = now,
                updatedAt = now,
            )
        )
        emit(Progress.Done(candidates))
    }

    /**
     * 保存选中事件：角色名映射到现有角色池（找不到时不新建人物，避免污染人物页），
     * 按「章节标题 + 内容」与已有事件去重。
     */
    suspend fun save(bookUrl: String, candidates: List<Candidate>) {
        if (candidates.isEmpty()) return
        val profiles = bookKnowledgeGateway.getCharacterProfiles(bookUrl, 500)
        val profileByName = buildMap {
            profiles.forEach { profile ->
                put(profile.name.trim(), profile)
                runCatching {
                    GSON.fromJsonArray<String>(profile.aliasesJson.orEmpty()).getOrNull().orEmpty()
                }.getOrDefault(emptyList()).forEach { alias ->
                    putIfAbsent(alias.trim(), profile)
                }
            }
        }
        val chapters = runCatching { bookRepository.getChapters(bookUrl) }.getOrDefault(emptyList())
        val chapterIndexByTitle = chapters.associate { it.title.trim() to it.index }
        val existing = bookKnowledgeGateway.getCharacterEvents(
            bookUrl = bookUrl,
            characterId = null,
            maxChapterIndex = null,
            limit = 80,
        )
        val existingKeys = existing.map { it.chapterTitle.trim() + "|" + it.content.trim() }.toMutableSet()
        val now = System.currentTimeMillis()
        candidates.forEach { candidate ->
            val content = candidate.content.trim()
            val chapterTitle = candidate.chapterTitle.trim()
            if (content.isBlank()) return@forEach
            val key = chapterTitle + "|" + content
            if (!existingKeys.add(key)) return@forEach
            val characterIds = candidate.characters.orEmpty()
                .mapNotNull { name -> profileByName[name.trim()]?.id }
                .distinct()
            val chapterIndex = chapterIndexByTitle[chapterTitle]
            bookKnowledgeGateway.upsertCharacterEvent(
                BookCharacterEvent(
                    id = Uuid.random().toString(),
                    bookUrl = bookUrl,
                    characterId = characterIds.firstOrNull().orEmpty(),
                    characterIdsJson = GSON.toJson(characterIds),
                    chapterIndex = chapterIndex,
                    chapterTitle = chapterTitle,
                    eventTimeText = candidate.eventTimeText.trim(),
                    content = content,
                    importance = candidate.importance.coerceIn(0, 5),
                    evidenceJson = GSON.toJson(listOf(candidate.evidence.trim()).filter(String::isNotBlank)),
                    source = BookCharacterProfile.SOURCE_AI,
                    confidence = candidate.confidence.takeIf { it > 0f } ?: 0.8f,
                    schemaVersion = 1,
                    createdAt = now,
                    updatedAt = now,
                )
            )
        }
    }

    companion object {
        private const val MIN_CONFIDENCE = 0.6f

        private fun com.google.gson.JsonElement.asStringOrNull(): String? = runCatching {
            if (isJsonPrimitive) asString else null
        }.getOrNull()

        private fun extractJsonPayload(raw: String): String? {
            val sanitized = raw.replace(Regex("```(?:json)?", RegexOption.IGNORE_CASE), "")
            val objectStart = sanitized.indexOf('{')
            val objectEnd = sanitized.lastIndexOf('}')
            if (objectStart >= 0 && objectEnd > objectStart) {
                return sanitized.substring(objectStart, objectEnd + 1)
            }
            val arrayStart = sanitized.indexOf('[')
            val arrayEnd = sanitized.lastIndexOf(']')
            if (arrayStart >= 0 && arrayEnd > arrayStart) {
                return "{\"events\":" + sanitized.substring(arrayStart, arrayEnd + 1) + "}"
            }
            return null
        }

        fun defaultPrompt(): String =
            "You identify major plot events from downloaded local chapters. Use read-only tools to list and read cached chapters and inspect existing characters. Return JSON only: {\"events\":[{\"chapterTitle\":string,\"characters\":[string],\"eventTimeText\":string,\"content\":string,\"importance\":1-5,\"evidence\":string,\"confidence\":number}]}. Focus on events that change the story or relationships; characters must appear in the event and should reuse existing character names; do not invent facts."
    }
}