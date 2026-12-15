package io.legado.app.domain.usecase

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.legado.app.data.entities.AiArtifact
import io.legado.app.data.entities.BookCharacterProfile
import io.legado.app.data.entities.BookCharacterRelation
import io.legado.app.domain.gateway.AiArtifactGateway
import io.legado.app.domain.gateway.AiProfileGateway
import io.legado.app.domain.gateway.BookKnowledgeGateway
import io.legado.app.domain.model.AiGenerateRequest
import io.legado.app.domain.model.AiMessage
import io.legado.app.domain.model.AiMessageRole
import io.legado.app.domain.model.AiReasoningLevel
import io.legado.app.domain.model.AiTaskType
import io.legado.app.domain.model.AiToolContext
import io.legado.app.help.readaloud.cast.VoicePoolStore
import io.legado.app.utils.GSON
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.genericType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlin.uuid.Uuid

class IdentifyBookCharactersUseCase(
    private val aiProfileGateway: AiProfileGateway,
    private val aiToolAwareGenerationUseCase: AiToolAwareGenerationUseCase,
    private val aiArtifactGateway: AiArtifactGateway,
    private val aiTaskManager: AiTaskManager,
    private val bookKnowledgeGateway: BookKnowledgeGateway,
) {
    data class Candidate(
        val name: String,
        val aliases: List<String>,
        val voiceGender: String,
        val voiceAgeBand: String,
        val role: String,
        val personality: String,
        val summary: String,
        val evidence: String,
        val confidence: Float,
        /**
         * 人物标签：身份、阵营、性格、标志性特征等短词，落库到 BookCharacterProfile.tagsJson。
         * 声明成可空：3.27.60 及以前缓存的 AI 产物里没有这两个字段，Gson 走 Unsafe 分配时
         * 不会填默认值，读出来就是 null（早期版本因此在这里 NPE）。
         */
        val tags: List<String>? = emptyList(),
        /** 这个人物对其他人物的关系，落库到 book_character_relations；同样可能为 null */
        val relationships: List<RelationCandidate>? = emptyList(),
    )

    /** AI 识别出的一条人物关系，from/to 用姓名或别名，保存时再解析成人物 id */
    data class RelationCandidate(
        val from: String,
        val to: String,
        val relationType: String,
        val attitude: String = "",
        val summary: String = "",
        val confidence: Float = 0f,
    )

    sealed interface Progress {
        data class Reasoning(val text: String) : Progress
        data class ToolCall(val name: String) : Progress
        data class Done(val candidates: List<Candidate>) : Progress
    }

    suspend fun identify(bookUrl: String): List<Candidate> {
        var candidates = emptyList<Candidate>()
        identifyStream(bookUrl).collect { progress ->
            if (progress is Progress.Done) candidates = progress.candidates
        }
        return candidates
    }

    suspend fun loadLatest(bookUrl: String): List<Candidate> {
        val artifact =
            aiArtifactGateway.observeBookArtifacts(bookUrl, AiTaskType.IDENTIFY_CHARACTERS)
                .first()
                .firstOrNull { it.status == AiArtifact.STATUS_SUCCESS && !it.output.isNullOrBlank() }
                ?: return emptyList()
        return decodeCandidates(artifact.output)
    }

    fun observeTask(bookUrl: String) = aiTaskManager.observeBookTask(
        bookUrl = bookUrl,
        taskType = AiTaskType.IDENTIFY_CHARACTERS,
    )

    suspend fun start(
        bookUrl: String,
        reasoningLevel: AiReasoningLevel = AiReasoningLevel.AUTO,
    ): String {
        val identifyPreset = aiProfileGateway.getTaskPreset(AiTaskType.IDENTIFY_CHARACTERS)
        val preset = identifyPreset
            ?: aiProfileGateway.getTaskPreset(AiTaskType.CHAT)
            ?: error("No AI model configured for character identification")
        val prompt = buildPrompt(
            identifyPreset?.promptTemplate?.takeIf(String::isNotBlank)
                ?: defaultPrompt(VoicePoolStore.enabledPoolNames())
        )
        val now = System.currentTimeMillis()
        val contentHash = MD5Utils.md5Encode(bookUrl)
        val promptHash =
            MD5Utils.md5Encode(prompt + AiToolAwareGenerationUseCase.CACHE_PROMPT_VERSION)
        val artifact = AiArtifact(
            id = "${contentHash}_${AiTaskType.IDENTIFY_CHARACTERS}_${promptHash}_${preset.model.id}",
            taskType = AiTaskType.IDENTIFY_CHARACTERS,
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

    /**
     * 反序列化缓存的识别结果。
     *
     * 这里必须用 [genericType]（TypeToken<List<Candidate>>）而不是 `fromJsonArray<Candidate>`：
     * 后者只传 `Candidate::class.java`，Candidate 里 `relationships: List<RelationCandidate>`
     * 的元素类型会丢失，Gson 把每个关系读成 LinkedTreeMap，之后一取元素就抛
     * 「LinkedTreeMap cannot be cast to RelationCandidate」——AI 识别人物保存时整轮失败，
     * 人物关系因此一行都没写进去。
     */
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
        val identifyPreset = aiProfileGateway.getTaskPreset(AiTaskType.IDENTIFY_CHARACTERS)
        val preset = identifyPreset
            ?: aiProfileGateway.getTaskPreset(AiTaskType.CHAT)
            ?: error("No AI model configured for character identification")
        val prompt = buildPrompt(
            identifyPreset?.promptTemplate?.takeIf(String::isNotBlank)
                ?: defaultPrompt(VoicePoolStore.enabledPoolNames())
        )
        val response = StringBuilder()
        // 部分模型把最终答案放在 reasoning 通道；两路都留一份，解析时按内容兜底。
        val reasoning = StringBuilder()
        aiToolAwareGenerationUseCase.generateStream(
            AiGenerateRequest(
                model = preset.model,
                messages = listOf(
                    AiMessage(AiMessageRole.SYSTEM, prompt),
                    AiMessage(
                        AiMessageRole.USER,
                        "识别本书已下载章节中的人物。请先用工具读取已缓存章节，再只返回要求的 JSON。"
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
                "Character identification did not return a JSON object. " +
                    "Raw tail: " + raw.takeLast(300)
            )
        val root = JsonParser.parseString(json).let { element ->
            // 模型偶尔直接返回数组：补一层 {"characters": [...]} 兼容。
            if (element.isJsonArray) {
                JsonObject().apply { add("characters", element.asJsonArray) }
            } else {
                element.asJsonObject
            }
        }
        val candidates = root.getAsJsonArray("characters")?.map { element ->
            val item = if (element.isJsonObject) element.asJsonObject else JsonObject()
            Candidate(
                name = item.get("name")?.asString?.trim().orEmpty(),
                aliases = item.getAsJsonArray("aliases")?.map { it.asString.trim() }.orEmpty(),
                voiceGender = item.get("voiceGender")?.asString ?: "unknown",
                voiceAgeBand = VoicePoolStore.poolNameOrEmpty(item.get("voiceAgeBand")?.asString),
                role = item.get("role")?.asString.orEmpty(),
                personality = item.get("personality")?.asString.orEmpty(),
                summary = item.get("summary")?.asString.orEmpty(),
                evidence = item.get("evidence")?.asString.orEmpty(),
                confidence = item.get("confidence")?.asFloat?.coerceIn(0f, 1f) ?: 0f,
                tags = item.getAsJsonArray("tags")
                    ?.mapNotNull { it.asStringOrNull()?.trim() }
                    ?.filter(String::isNotBlank)
                    ?.distinct()
                    .orEmpty(),
                relationships = parseRelations(item.getAsJsonArray("relationships")),
            )
        }.orEmpty().filter { it.name.isNotBlank() && it.confidence >= MIN_CONFIDENCE }
            .distinctBy { it.name }
        // 有的模型把关系放在顶层 characters 之外，按 from 归到对应人物身上
        val rootRelations = parseRelations(root.getAsJsonArray("relationships"))
        val candidatesWithRelations = if (rootRelations.isEmpty()) {
            candidates
        } else {
            candidates.map { candidate ->
                val mine = rootRelations.filter { relation ->
                    relation.from.trim() == candidate.name ||
                        candidate.aliases.any { it == relation.from.trim() }
                }
                if (mine.isEmpty()) candidate else candidate.copy(
                    relationships = (candidate.relationships.orEmpty() + mine).distinct(),
                )
            }
        }
        val now = System.currentTimeMillis()
        val contentHash = MD5Utils.md5Encode(bookUrl)
        val promptHash =
            MD5Utils.md5Encode(prompt + AiToolAwareGenerationUseCase.CACHE_PROMPT_VERSION)
        aiArtifactGateway.upsertArtifact(
            AiArtifact(
                id = "${contentHash}_${AiTaskType.IDENTIFY_CHARACTERS}_${promptHash}_${preset.model.id}",
                taskType = AiTaskType.IDENTIFY_CHARACTERS,
                bookUrl = bookUrl,
                contentHash = contentHash,
                promptHash = promptHash,
                modelProfileId = preset.model.id,
                status = AiArtifact.STATUS_SUCCESS,
                output = GSON.toJson(candidatesWithRelations),
                createdAt = now,
                updatedAt = now,
            )
        )
        emit(Progress.Done(candidatesWithRelations))
    }

    /**
     * 保存识别人物：档案里补上标签，再把人物关系（来自所有候选人物的 relationships）落库。
     * 关系按「起点 id + 终点 id + 关系类型」去重，已有关系只补空字段，不会重复堆行。
     */
    suspend fun save(bookUrl: String, candidates: List<Candidate>) {
        val now = System.currentTimeMillis()
        // 名称 / 别名 -> 人物 id，保存当轮就能互相引用
        val resolved = mutableMapOf<String, String>()
        candidates.forEach { candidate ->
            val existing = bookKnowledgeGateway.getCharacterProfile(bookUrl, candidate.name)
            val id = existing?.id ?: Uuid.random().toString()
            val existingTags = GSON.fromJsonArray<String>(existing?.tagsJson.orEmpty()).getOrNull().orEmpty()
            bookKnowledgeGateway.upsertCharacterProfile(
                BookCharacterProfile(
                    id = id,
                    bookUrl = bookUrl,
                    name = candidate.name,
                    aliasesJson = GSON.toJson(
                        (GSON.fromJsonArray<String>(existing?.aliasesJson.orEmpty()).getOrNull()
                            .orEmpty()
                                + candidate.aliases)
                            .map(String::trim)
                            .filter(String::isNotBlank)
                            .distinct(),
                    ),
                    tagsJson = GSON.toJson(
                        (existingTags + candidate.tags.orEmpty())
                            .map(String::trim)
                            .filter(String::isNotBlank)
                            .distinct()
                            .take(MAX_TAGS),
                    ),
                    role = candidate.role.ifBlank { existing?.role.orEmpty() },
                    voiceGender = candidate.voiceGender,
                    voiceAgeBand = candidate.voiceAgeBand,
                    personality = candidate.personality.ifBlank { existing?.personality.orEmpty() },
                    summary = candidate.summary.ifBlank { existing?.summary.orEmpty() },
                    source = BookCharacterProfile.SOURCE_AI,
                    confidence = candidate.confidence,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                )
            )
            resolved[candidate.name] = id
            candidate.aliases.forEach { alias -> resolved.putIfAbsent(alias, id) }
        }

        // 用 Any? 逐个安全转型：旧缓存里元素可能已被读成 Map，直接 flatMap 会在取元素时抛 ClassCastException
        val relations = candidates.flatMap { candidate ->
            val items: List<Any?> = candidate.relationships.orEmpty()
            items.mapNotNull { item ->
                when (item) {
                    is RelationCandidate -> item
                    // 旧缓存 / 非泛型反序列化会把关系读成 Map，这里再转一次而不是直接丢掉，
                    // 否则 UI 显示「人物关系 9」但一行都写不进库。
                    is Map<*, *> -> runCatching {
                        GSON.fromJson(GSON.toJson(item), RelationCandidate::class.java)
                    }.getOrNull()
                    else -> null
                }
            }
        }.distinct()
        if (relations.isEmpty()) return

        suspend fun resolveId(name: String): String? {
            val raw = name.trim()
            if (raw.isBlank()) return null
            resolved[raw]?.let { return it }
            // 模型常常把名字写成「任燚（主角）」或带引号/全角括号，按归一化名字再匹配一次，
            // 否则 save() 时这一步返回 null，关系被静默跳过——表现就是关系网里一条都没有。
            val key = raw.trim('「', '」', '"', '“', '”', ' ', '　')
                .substringBefore('（')
                .substringBefore('(')
                .trim()
            resolved[key]?.let { return it }
            resolved.entries.firstOrNull { (k, _) ->
                k.isNotBlank() && key.isNotBlank() && (k.contains(key) || key.contains(k))
            }?.let { return it.value }
            val profile = bookKnowledgeGateway.getCharacterProfile(bookUrl, key)
                ?: bookKnowledgeGateway.getCharacterProfile(bookUrl, raw)
                ?: return null
            resolved[raw] = profile.id
            resolved[key] = profile.id
            return profile.id
        }

        val existingRelations = bookKnowledgeGateway.getBookCharacterRelations(bookUrl, limit = 200)
            .associateBy { relationKey(it.fromCharacterId, it.toCharacterId, it.relationType) }
        relations.forEach { relation ->
            // 缓存被旧版本写坏时元素可能不是 RelationCandidate（或被 Gson 填成 null 字符串），
            // 单条坏数据不能把整轮保存带崩，跳过它继续写别的。
            runCatching {
                val fromId = resolveId(relation.from) ?: return@runCatching
                val toId = resolveId(relation.to) ?: return@runCatching
                if (fromId == toId) return@runCatching
                val type = relation.relationType.trim()
                if (type.isBlank()) return@runCatching
                val existing = existingRelations[relationKey(fromId, toId, type)]
                bookKnowledgeGateway.upsertCharacterRelation(
                    BookCharacterRelation(
                        id = existing?.id ?: Uuid.random().toString(),
                        bookUrl = bookUrl,
                        fromCharacterId = fromId,
                        toCharacterId = toId,
                        relationType = type,
                        summary = relation.summary.trim().ifBlank { existing?.summary.orEmpty() },
                        attitude = relation.attitude.trim().ifBlank { existing?.attitude.orEmpty() },
                        evidenceJson = existing?.evidenceJson ?: "[]",
                        status = BookCharacterProfile.STATUS_ACTIVE,
                        source = BookCharacterProfile.SOURCE_AI,
                        confidence = relation.confidence.takeIf { it > 0f } ?: 0.8f,
                        createdAt = existing?.createdAt ?: now,
                        updatedAt = now,
                    )
                )
            }
        }
    }

    private fun relationKey(fromId: String, toId: String, type: String): String =
        "$fromId|$toId|${type.trim().lowercase()}"

    companion object {
        private const val MIN_CONFIDENCE = 0.65f
        private const val MAX_TAGS = 8

        /** 模型偶尔把数组元素写成对象/数字，读成字符串失败时按 null 跳过，不让整轮识别失败 */
        private fun com.google.gson.JsonElement.asStringOrNull(): String? = runCatching {
            if (isJsonPrimitive) asString else null
        }.getOrNull()

        /** 解析人物关系数组：字段名容错（from/fromName、type/relationType），缺起点/终点/类型就丢弃 */
        private fun parseRelations(array: com.google.gson.JsonArray?): List<RelationCandidate> {
            if (array == null) return emptyList()
            return array.mapNotNull { element ->
                val item = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
                val from = (item.get("from") ?: item.get("fromName"))?.asString?.trim().orEmpty()
                val to = (item.get("to") ?: item.get("toName"))?.asString?.trim().orEmpty()
                val type = (item.get("relationType") ?: item.get("type"))?.asString?.trim().orEmpty()
                if (from.isBlank() || to.isBlank() || type.isBlank()) return@mapNotNull null
                RelationCandidate(
                    from = from,
                    to = to,
                    relationType = type,
                    attitude = item.get("attitude")?.asString.orEmpty(),
                    summary = item.get("summary")?.asString.orEmpty(),
                    confidence = item.get("confidence")?.asFloat?.coerceIn(0f, 1f) ?: 0f,
                )
            }.distinct()
        }

        /**
         * 在用户自定义提示词（或内置默认提示词）后面追加「标签 + 关系」的要求。
         * 已有的提示词只写了原来的 JSON 结构，不追加的话模型不会返回新字段。
         */
        private fun buildPrompt(base: String): String =
            if (base.contains("\"relationships\"")) base else base + EXTRA_FIELDS_PROMPT

        private val EXTRA_FIELDS_PROMPT = buildString {
            append("\n\nAdditionally, for every character also return two extra fields")
            append(" inside the same character object:")
            append(" \"tags\": [string] — 3-6 short labels for identity, faction, temperament,")
            append(" signature look or role in the story (e.g. \"主角\",\"宗门弟子\",\"冷静\",\"白衣\").")
            append(" \"relationships\": [{\"from\":string,\"to\":string,\"relationType\":string,")
            append("\"attitude\":string,\"summary\":string,\"confidence\":number}]")
            append(" — from/to must be names or aliases that appear in this same characters array")
            append(" (from is the character this object describes). Prefer relationType from this list:")
            append(" 恋人,夫妻,师徒,同门,兄弟,姐妹,主仆,盟友,敌对,上下级,知己,情敌,仇人,亲属,朋友;")
            append(" otherwise use another short Chinese label. attitude is that character's feeling")
            append(" toward the other one, summary is one short sentence of textual evidence.")
            append(" Only include relationships the chapters actually support; skip uncertain pairs;")
            append(" do not repeat the same pair/type twice. You may also return the same relationships")
            append(" in a top-level \"relationships\" array.")
        }

        /**
         * 从模型输出里抽 JSON：去掉代码围栏，优先取最外层对象；
         * 只有数组时补成 {"characters": [...]}，让模型格式波动不再直接把任务判失败。
         */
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
                return "{\"characters\":" + sanitized.substring(arrayStart, arrayEnd + 1) + "}"
            }
            return null
        }

        /**
         * 内置默认提示词。`voiceAgeBand` 一栏列的是用户的声音池名，
         * 人物档案里那一列存的就是池名，模型只能从这里选。
         */
        fun defaultPrompt(poolNames: List<String>): String {
            val pools = poolNames.filter(String::isNotBlank).distinct().joinToString("|")
                .ifEmpty { "unknown" }
            return "You identify stable fictional characters from downloaded local chapters. Use read-only tools to list and read cached chapters and inspect existing characters. Return JSON only: {\"characters\":[{\"name\":string,\"aliases\":[string],\"voiceGender\":\"male|female|unknown\",\"voiceAgeBand\":\"$pools\",\"role\":\"male_lead|female_lead|male_supporting|female_supporting|\",\"personality\":string,\"summary\":string,\"evidence\":string,\"confidence\":number}]}. voiceAgeBand is the character's voice pool: copy one of the listed names exactly. Do not include pronouns, generic titles, or one-off passers-by. Use unknown instead of guessing gender. Do not create duplicates of existing names or aliases."
        }
    }
}
