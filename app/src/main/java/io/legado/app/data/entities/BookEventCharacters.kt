package io.legado.app.data.entities

import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray

/**
 * 取出事件关联的全部角色 id：优先多选列表，再并入主角色，兼容旧数据与旧备份。
 */
fun BookCharacterEvent.resolvedCharacterIds(): List<String> {
    val parsed = runCatching {
        GSON.fromJsonArray<String>(characterIdsJson.orEmpty()).getOrNull().orEmpty()
    }.getOrDefault(emptyList())
    return (parsed + characterId)
        .map(String::trim)
        .filter(String::isNotBlank)
        .distinct()
}