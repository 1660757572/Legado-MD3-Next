package io.legado.app.help.ambience

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.media.AudioAttributesCompat
import androidx.media.AudioFocusRequestCompat
import androidx.media.AudioManagerCompat
import io.legado.app.service.BaseReadAloudService
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * 沉浸音景的唯一状态持有者（面板只渲染它的 [state]、只往这里发动作）。
 *
 * 做成进程级单例而不是 ViewModel 的一部分：音景要在「关掉面板继续读」「翻章」「切到别的
 * 页面」时都接着播，生命周期比阅读页的一个弹层长得多。与 [AmbienceStore] 一样从 Koin
 * 全局取 Context，不额外接 DI 图。
 *
 * 三件事在这里收口：
 * - **混音**：有效音量 = 总音量 × 单轨音量 × 朗读避让系数，任何一层变了都只重算一次。
 * - **定时**：到点自动淡出停止，剩余时间每秒回写状态供界面显示。
 * - **朗读避让**：TTS 在播时把环境音压到 25%，而不是停掉（用户要的是「垫在下面」）。
 */
object AmbienceController {

    data class State(
        /** 用户意图上「正在出声」。暂停/停止都是 false。 */
        val playing: Boolean = false,
        val tracks: ImmutableList<AmbienceTrack> = persistentListOf(),
        val masterVolume: Float = AmbienceCatalog.DEFAULT_MASTER_VOLUME,
        val timerMinutes: Int = 0,
        val timerRemainingMs: Long = 0L,
        val presets: ImmutableList<AmbiencePreset> = persistentListOf(),
        /** 当前完全等于哪份组合（改过任何一项就置空，界面不再高亮它）。 */
        val activePresetId: String? = null,
        val ducked: Boolean = false,
        val autoStart: Boolean = true,
    ) {
        val canPlay: Boolean get() = tracks.isNotEmpty()
        val trackCount: Int get() = tracks.size
        fun volumeOf(sceneId: String): Float? = tracks.firstOrNull { it.sceneId == sceneId }?.volume
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val appContext: Context by lazy { GlobalContext.get().get<Context>().applicationContext }
    private val player: AmbiencePlayer by lazy { AmbiencePlayer(appContext) }
    private val audioManager: AudioManager by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    /** 播放器已经建起来过（暂停中也为 true）：决定 sync 是「改音量」还是「清空」。 */
    private var engineActive = false
    private var loaded = false
    private var timerJob: Job? = null
    private var duckJob: Job? = null
    private var duckFactor = 1f
    private var focusHeld = false
    private var resumeOnFocusGain = false
    private var noisyRegistered = false

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        scope.launch {
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> if (resumeOnFocusGain) {
                    resumeOnFocusGain = false
                    resume()
                }

                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> if (_state.value.playing) {
                    resumeOnFocusGain = true
                    pause()
                }

                AudioManager.AUDIOFOCUS_LOSS -> {
                    // 自家朗读服务拿的是 GAIN，会把我们要走的焦点判成永久丢失。
                    // 这种情况只是「人声上来了」，交给避让压低，不能把音景停掉。
                    if (!BaseReadAloudService.isRun) stop()
                }
            }
        }
    }

    private val focusRequest: AudioFocusRequestCompat by lazy {
        AudioFocusRequestCompat.Builder(AudioManagerCompat.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributesCompat.Builder()
                    .setUsage(AudioAttributesCompat.USAGE_MEDIA)
                    .setContentType(AudioAttributesCompat.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setOnAudioFocusChangeListener(focusListener)
            .build()
    }

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) pause()
        }
    }

    /** 面板打开时调：把上次的组合与自存组合读进来（只读一次）。 */
    fun ensureLoaded() {
        if (loaded) {
            refreshPresets()
            return
        }
        loaded = true
        val last = AmbienceStore.lastPreset()
        _state.update {
            it.copy(
                tracks = last?.tracks.orEmpty().toImmutableList(),
                masterVolume = last?.masterVolume ?: AmbienceCatalog.DEFAULT_MASTER_VOLUME,
                timerMinutes = last?.timerMinutes ?: 0,
                presets = (AmbienceCatalog.builtInPresets + AmbienceStore.userPresets()).toImmutableList(),
                autoStart = AmbienceStore.autoStart(),
            )
        }
        // 「打开即接着播」只在真的还没在播时生效，避免把用户刚暂停的状态又推翻
        if (_state.value.autoStart && _state.value.canPlay && !engineActive) start()
    }

    fun refreshPresets() {
        _state.update {
            it.copy(
                presets = (AmbienceCatalog.builtInPresets + AmbienceStore.userPresets()).toImmutableList(),
            )
        }
    }

    /**
     * 勾/取消一条音景。已满 [AmbienceCatalog.MAX_TRACKS] 条时返回 false，
     * 由界面提示「最多叠加几条」，不静默丢掉用户的点击。
     */
    fun toggleScene(sceneId: String): Boolean {
        if (AmbienceCatalog.scene(sceneId) == null) return false
        val current = _state.value.tracks
        val exists = current.any { it.sceneId == sceneId }
        if (!exists && current.size >= AmbienceCatalog.MAX_TRACKS) return false
        val next = if (exists) {
            current.filterNot { it.sceneId == sceneId }
        } else {
            current + AmbienceTrack(sceneId)
        }
        _state.update { it.copy(tracks = next.toImmutableList(), activePresetId = null) }
        afterMixChanged()
        return true
    }

    fun setTrackVolume(sceneId: String, volume: Float) {
        val next = _state.value.tracks.map {
            if (it.sceneId == sceneId) it.copy(volume = volume.coerceIn(0f, 1f)) else it
        }
        _state.update { it.copy(tracks = next.toImmutableList(), activePresetId = null) }
        afterMixChanged()
    }

    fun setMasterVolume(volume: Float) {
        _state.update {
            it.copy(masterVolume = volume.coerceIn(0f, 1f), activePresetId = null)
        }
        afterMixChanged()
    }

    /** 应用一份组合（内置或自存）：整份替换并立即起播。 */
    fun applyPreset(preset: AmbiencePreset) {
        val tracks = preset.tracks
            .filter { AmbienceCatalog.scene(it.sceneId) != null }
            .take(AmbienceCatalog.MAX_TRACKS)
        _state.update {
            it.copy(
                tracks = tracks.toImmutableList(),
                masterVolume = preset.masterVolume.coerceIn(0f, 1f),
                timerMinutes = preset.timerMinutes,
                timerRemainingMs = 0L,
                activePresetId = preset.id,
            )
        }
        persist()
        if (tracks.isEmpty()) {
            stop()
        } else {
            restart()
        }
    }

    /** 播放/暂停按钮。没有勾选任何音景时不动作。 */
    fun togglePlay() {
        when {
            _state.value.playing -> pause()
            !_state.value.canPlay -> Unit
            engineActive -> resume()
            else -> start()
        }
    }

    fun start() {
        if (!_state.value.canPlay) return
        engineActive = true
        _state.update { it.copy(playing = true) }
        requestFocus()
        registerNoisy()
        pushMix()
        startDuckWatch()
        startTimer()
    }

    fun pause() {
        if (!_state.value.playing) return
        player.pause()
        _state.update { it.copy(playing = false) }
        timerJob?.cancel()
        duckJob?.cancel()
        duckFactor = 1f
        // 暂停就把焦点还回去，别让别的 App 一直被我们压着；剩余时间保留，继续时接着倒。
        abandonFocus()
        _state.update { it.copy(ducked = false) }
    }

    fun resume() {
        if (!_state.value.canPlay) return
        engineActive = true
        _state.update { it.copy(playing = true) }
        requestFocus()
        registerNoisy()
        pushMix()
        player.resume()
        startDuckWatch()
        startTimer()
    }

    /** 停止：清空播放器与定时，勾选保留（用户再点播放就还是这套）。 */
    fun stop() {
        player.stop()
        engineActive = false
        timerJob?.cancel()
        duckJob?.cancel()
        duckFactor = 1f
        resumeOnFocusGain = false
        abandonFocus()
        unregisterNoisy()
        _state.update { it.copy(playing = false, ducked = false, timerRemainingMs = 0L) }
    }

    /** 换组合时重起：先把旧的淡出释放，再按新勾选淡入，避免两套音景叠在一起。 */
    private fun restart() {
        player.stop()
        engineActive = false
        timerJob?.cancel()
        start()
    }

    fun setTimer(minutes: Int) {
        val m = minutes.coerceIn(0, 600)
        _state.update { it.copy(timerMinutes = m, timerRemainingMs = 0L, activePresetId = null) }
        persist()
        timerJob?.cancel()
        if (_state.value.playing) startTimer() else _state.update { it.copy(timerRemainingMs = 0L) }
    }

    fun setAutoStart(enabled: Boolean) {
        AmbienceStore.setAutoStart(enabled)
        _state.update { it.copy(autoStart = enabled) }
    }

    /** 存成自定义组合；名字非法/重名超限返回 null。 */
    fun saveCurrent(name: String): AmbiencePreset? {
        val s = _state.value
        val saved = AmbienceStore.savePreset(
            name,
            AmbiencePreset(
                id = "",
                tracks = s.tracks.toList(),
                masterVolume = s.masterVolume,
                timerMinutes = s.timerMinutes,
            ),
        ) ?: return null
        refreshPresets()
        _state.update { it.copy(activePresetId = saved.id) }
        return saved
    }

    fun renamePreset(id: String, name: String): Boolean {
        val ok = AmbienceStore.renamePreset(id, name)
        if (ok) refreshPresets()
        return ok
    }

    fun deletePreset(id: String) {
        AmbienceStore.deletePreset(id)
        refreshPresets()
        _state.update { if (it.activePresetId == id) it.copy(activePresetId = null) else it }
    }

    // ---------- 内部 ----------

    /** 勾选/音量变了：落盘 + 对齐播放器。没有在播就只落盘，不擅自起播。 */
    private fun afterMixChanged() {
        persist()
        if (!_state.value.canPlay) {
            stop()
            return
        }
        if (!engineActive) {
            // 从「一条都没勾」变成「勾了第一条」：直接起播，省掉再点一次播放
            start()
            return
        }
        pushMix()
    }

    private fun pushMix() {
        val s = _state.value
        val entries = s.tracks.map { it.sceneId to (s.masterVolume * it.volume * duckFactor).coerceIn(0f, 1f) }
        player.sync(if (engineActive) entries else emptyList())
    }

    private fun persist() {
        val s = _state.value
        AmbienceStore.saveLast(
            AmbiencePreset(
                id = "last",
                tracks = s.tracks.toList(),
                masterVolume = s.masterVolume,
                timerMinutes = s.timerMinutes,
            ),
        )
    }

    private fun startTimer() {
        timerJob?.cancel()
        val minutes = _state.value.timerMinutes
        if (minutes <= 0) {
            _state.update { it.copy(timerRemainingMs = 0L) }
            return
        }
        timerJob = scope.launch {
            // 暂停后继续时接着上次的剩余时间倒，而不是每次都从头计一遍
            var remaining = _state.value.timerRemainingMs.takeIf { it > 0 } ?: (minutes * 60_000L)
            while (remaining > 0 && _state.value.playing) {
                _state.update { it.copy(timerRemainingMs = remaining) }
                delay(1000)
                remaining -= 1000
            }
            if (_state.value.playing) stop()
        }
    }

    /**
     * 朗读避让：TTS 在播时压到 25%。
     *
     * 朗读服务的运行态是进程内的 volatile 标志（没有可订阅的流），所以这里用 400ms 轮询；
     * 只在音景出声期间跑，暂停/停止即取消，不留常驻协程。
     */
    private fun startDuckWatch() {
        duckJob?.cancel()
        duckJob = scope.launch {
            while (_state.value.playing) {
                val speaking = BaseReadAloudService.isRun && !BaseReadAloudService.pause
                val factor = if (speaking) DUCK_FACTOR else 1f
                if (factor != duckFactor) {
                    duckFactor = factor
                    _state.update { it.copy(ducked = speaking) }
                    pushMix()
                }
                delay(400)
            }
        }
    }

    private fun requestFocus() {
        if (focusHeld) return
        focusHeld = AudioManagerCompat.requestAudioFocus(audioManager, focusRequest) ==
            AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonFocus() {
        if (!focusHeld) return
        focusHeld = false
        runCatching { AudioManagerCompat.abandonAudioFocusRequest(audioManager, focusRequest) }
    }

    private fun registerNoisy() {
        if (noisyRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            noisyRegistered = true
        }
    }

    private fun unregisterNoisy() {
        if (!noisyRegistered) return
        noisyRegistered = false
        runCatching { appContext.unregisterReceiver(noisyReceiver) }
    }

    /** 朗读避让后剩下的音量比例：压到四分之一，人声清楚、环境音不断。 */
    private const val DUCK_FACTOR = 0.25f
}