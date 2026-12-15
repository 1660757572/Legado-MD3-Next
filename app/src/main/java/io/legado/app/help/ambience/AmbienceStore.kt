package io.legado.app.help.ambience

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.JsonParser
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import org.koin.core.context.GlobalContext
import java.util.UUID

/**
 * 沉浸音景的持久化出口（上次在播的组合 + 用户自存组合）。
 *
 * 走 SharedPreferences 原生 API 而不是 AppConfig/旧偏好封装：这份数据是音景自己的
 * 私有状态，不进阅读设置体系，与 [io.legado.app.help.readaloud.cast.BgmPoolStore]
 * 同一做法。组合条目量很小（上限 [AmbienceCatalog.MAX_PRESETS] 条），JSON 存一条键即可，
 * 不必为它开 Room 表。
 */
object AmbienceStore {

    private const val PREFS = "reading_ambience"
    private const val KEY_LAST = "lastPreset"
    private const val KEY_PRESETS = "userPresets"
    private const val KEY_AUTO_START = "autoStart"

    private fun prefs(): SharedPreferences =
        GlobalContext.get().get<Context>().getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 上次的组合（含总音量与定时）；没有或读坏了就回 null，界面按「未选择」呈现。 */
    fun lastPreset(): AmbiencePreset? {
        val json = prefs().getString(KEY_LAST, null) ?: return null
        return runCatching { parsePreset(json) }.getOrNull()?.let { sanitize(it) }
    }

    fun saveLast(preset: AmbiencePreset) {
        prefs().edit().putString(KEY_LAST, GSON.toJson(preset.copy(id = "last", name = "", nameRes = 0))).apply()
    }

    /**
     * 打开面板即恢复上次的勾选并接着播：默认开。
     *
     * 关掉之后每次进来都是「未选择」，适合只想临时听一会儿的人。
     */
    fun autoStart(): Boolean = prefs().getBoolean(KEY_AUTO_START, true)

    fun setAutoStart(enabled: Boolean) {
        prefs().edit().putBoolean(KEY_AUTO_START, enabled).apply()
    }

    /** 用户自存组合，按保存时间倒序（最新存的排最前）。 */
    fun userPresets(): List<AmbiencePreset> {
        val json = prefs().getString(KEY_PRESETS, null) ?: return emptyList()
        val array = runCatching { JsonParser.parseString(json).asJsonArray }.getOrNull()
            ?: return emptyList()
        return array.mapNotNull { element ->
            runCatching { parsePreset(element.toString()) }.getOrNull()
        }.mapNotNull { sanitize(it) }.filter { !it.builtIn && it.id.isNotBlank() }
    }

    /**
     * 显式拆出 `tracks` 再按 `List<AmbienceTrack>` 反序列化。
     *
     * R8 全量混淆下，`AmbiencePreset.tracks` 的泛型签名可能保不住，Gson 会把数组
     * 反序列化成 `List<LinkedTreeMap>`；随后 `sanitize()` 读 `it.sceneId` 时就会
     * 抛 `ClassCastException`（打开环境音效面板即崩）。这里不依赖字段泛型。
     */
    private fun parsePreset(json: String): AmbiencePreset? {
        val obj = runCatching { JsonParser.parseString(json).asJsonObject }.getOrNull()
            ?: return null
        val tracks = runCatching {
            GSON.fromJsonArray<AmbienceTrack>(obj.get("tracks")?.toString() ?: "[]")
                .getOrNull()
                .orEmpty()
        }.getOrDefault(emptyList())
        return AmbiencePreset(
            id = obj.get("id")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty(),
            name = obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty(),
            nameRes = obj.get("nameRes")?.takeIf { it.isJsonPrimitive }?.asInt ?: 0,
            builtIn = obj.get("builtIn")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false,
            tracks = tracks,
            masterVolume = obj.get("masterVolume")
                ?.takeIf { it.isJsonPrimitive }
                ?.asFloat
                ?: AmbienceCatalog.DEFAULT_MASTER_VOLUME,
            timerMinutes = obj.get("timerMinutes")
                ?.takeIf { it.isJsonPrimitive }
                ?.asInt
                ?: 0,
        )
    }

    private fun write(list: List<AmbiencePreset>) {
        prefs().edit().putString(KEY_PRESETS, GSON.toJson(list)).apply()
    }

    /**
     * 存一份自定义组合。重名直接覆盖同名那条（用户改完音量再存一次是常见动作，
     * 不该逼他先删再存）；名字非法或超出条数上限返回 null，由界面提示。
     */
    fun savePreset(name: String, preset: AmbiencePreset): AmbiencePreset? {
        val n = name.trim()
        if (n.isEmpty() || n.length > AmbienceCatalog.MAX_NAME) return null
        val tracks = sanitize(preset)?.tracks.orEmpty()
        if (tracks.isEmpty()) return null
        val current = userPresets()
        val existing = current.firstOrNull { it.name == n }
        if (existing == null && current.size >= AmbienceCatalog.MAX_PRESETS) return null
        val saved = AmbiencePreset(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = n,
            builtIn = false,
            tracks = tracks,
            masterVolume = preset.masterVolume.coerceIn(0f, 1f),
            timerMinutes = preset.timerMinutes.coerceIn(0, 600),
        )
        write(listOf(saved) + current.filter { it.id != saved.id })
        return saved
    }

    /** 改名：空名/超长/撞上别的组合都判非法。 */
    fun renamePreset(id: String, name: String): Boolean {
        val n = name.trim()
        if (n.isEmpty() || n.length > AmbienceCatalog.MAX_NAME) return false
        val current = userPresets()
        if (current.any { it.id != id && it.name == n }) return false
        val target = current.firstOrNull { it.id == id } ?: return false
        write(current.map { if (it.id == id) target.copy(name = n) else it })
        return true
    }

    fun deletePreset(id: String) {
        write(userPresets().filter { it.id != id })
    }

    /**
     * 读盘后的清洗：素材可能随版本增删，存下来的 id 在新版本里可能已经不存在；
     * 直接播会撞空资源，所以在这里就把失效轨剔掉，并把条数/音量收进合法区间。
     */
    private fun sanitize(preset: AmbiencePreset?): AmbiencePreset? {
        preset ?: return null
        val tracks = preset.tracks
            .filter { AmbienceCatalog.scene(it.sceneId) != null }
            .distinctBy { it.sceneId }
            .take(AmbienceCatalog.MAX_TRACKS)
            .map { it.copy(volume = it.volume.coerceIn(0f, 1f)) }
        return preset.copy(
            tracks = tracks,
            masterVolume = preset.masterVolume.coerceIn(0f, 1f),
            timerMinutes = preset.timerMinutes.coerceIn(0, 600),
        )
    }
}