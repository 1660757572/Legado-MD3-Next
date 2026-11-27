package io.legado.app.help.ambience

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

/**
 * 沉浸音景的多轨播放器：每条勾选的音景各一条 [MediaPlayer]，同时循环、各自音量。
 *
 * 结构照搬 [io.legado.app.help.readaloud.playback.ReadAloudBgmPlayer] 的三条经验：
 * 1. **不抢 AUDIOFOCUS_GAIN** —— 朗读服务已经持有它，这里再要一次会把 TTS 挤停；
 *    焦点由 [AmbienceController] 用 GAIN_TRANSIENT_MAY_DUCK 申请（只压低别人，不打断）。
 * 2. **淡出必须从「此刻真实音量」起跳** —— 拿目标音量当起点会把已经淡到一半的音轨
 *    先顶响再淡，听起来就是「突然响一下」。
 * 3. **release 要收掉整个作用域** —— 只 cancel 淡入淡出不够，正在 prepare 的那条回来后
 *    会凭空起一条没人能停的循环音。
 *
 * 本类只在主线程调用（[Dispatchers.Main.immediate]），解码/prepare 丢到 IO。
 */
class AmbiencePlayer(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private class Playing(
        val media: MediaPlayer,
        var target: Float,
        var applied: Float,
        var rampJob: Job? = null,
    )

    private val playing = linkedMapOf<String, Playing>()
    private val addJobs = mutableMapOf<String, Job>()

    /** 期望在播的 sceneId → 有效音量（已含总音量与朗读避让系数）。 */
    private var desired: Map<String, Float> = emptyMap()

    private var paused = false

    @Volatile
    private var released = false

    /**
     * 把播放器对齐到期望的混音：少的淡出释放，多的淡入起播，已有的只改音量。
     *
     * 拖滑杆每帧都会进来，所以已在播的那条绝不重新 prepare。
     */
    fun sync(entries: List<Pair<String, Float>>) {
        if (released) return
        desired = entries.toMap()
        playing.keys.toList().filter { it !in desired }.forEach { remove(it) }
        addJobs.keys.toList().filter { it !in desired }.forEach { id ->
            addJobs.remove(id)?.cancel()
        }
        desired.forEach { (id, volume) ->
            val current = playing[id]
            if (current != null) {
                setVolume(current, volume)
            } else if (addJobs[id]?.isActive != true) {
                add(id)
            }
        }
    }

    /** 暂停：全部淡到静音再 pause，保住播放器，恢复时不重新 prepare。 */
    fun pause() {
        if (released || paused) return
        paused = true
        playing.values.forEach { p ->
            p.rampJob?.cancel()
            val from = p.applied
            p.rampJob = scope.launch {
                try {
                    ramp(p, FADE_OUT_MS, from) { 0f }
                } finally {
                    // 只有仍处于暂停态才真的 pause：淡出途中用户点了继续，resume 会 cancel
                    // 掉本任务，但 finally 仍会跑一次——不加这道判断就会把刚 start 的播放器又按停。
                    if (paused) runCatching { p.media.pause() }
                }
            }
        }
    }

    /** 恢复：接着播暂停时那几条，重新缓入。 */
    fun resume() {
        if (released || !paused) return
        paused = false
        playing.values.forEach { p ->
            p.rampJob?.cancel()
            runCatching { p.media.start() }
            p.applied = 0f
            runCatching { p.media.setVolume(0f, 0f) }
            p.rampJob = scope.launch { ramp(p, FADE_IN_MS, 0f) { p.target } }
        }
    }

    /** 停止并清空：定时到点、用户点停止、退出沉浸模式都走这里。 */
    fun stop() {
        if (released) return
        desired = emptyMap()
        paused = false
        addJobs.values.forEach { it.cancel() }
        addJobs.clear()
        playing.keys.toList().forEach { remove(it) }
    }

    fun release() {
        released = true
        desired = emptyMap()
        scope.cancel()
        playing.values.forEach { releaseQuietly(it.media) }
        playing.clear()
        addJobs.clear()
    }

    private fun setVolume(p: Playing, volume: Float) {
        p.target = volume.coerceIn(0f, 1f)
        // 正在渐变时只改目标：渐变的每一步都重新读 target，拖滑杆不会被硬切
        if (p.rampJob?.isActive != true && !paused) {
            p.applied = p.target
            runCatching { p.media.setVolume(p.target, p.target) }
        }
    }

    private fun add(id: String) {
        val scene = AmbienceCatalog.scene(id) ?: return
        addJobs[id] = scope.launch {
            val media = withContext(Dispatchers.IO) { create(scene) }
            addJobs.remove(id)
            // prepare 期间用户可能已经取消勾选/停止：这里不拦就会起一条没人管的循环音
            if (released || media == null || id !in desired) {
                releaseQuietly(media)
                return@launch
            }
            val p = Playing(media, desired.getValue(id).coerceIn(0f, 1f), 0f)
            playing[id] = p
            runCatching { media.setVolume(0f, 0f) }
            if (paused) return@launch
            runCatching { media.start() }
            p.rampJob = scope.launch { ramp(p, FADE_IN_MS, 0f) { p.target } }
        }
    }

    private fun remove(id: String) {
        val p = playing.remove(id) ?: return
        p.rampJob?.cancel()
        val from = p.applied
        scope.launch {
            try {
                if (runCatching { p.media.isPlaying }.getOrDefault(false)) {
                    ramp(p, FADE_OUT_MS, from) { 0f }
                }
            } finally {
                // finally：淡出被取消（连续取消勾选、停止、释放）也必须把这条放掉，
                // 否则它带着 isLooping 一直放下去
                releaseQuietly(p.media)
            }
        }
    }

    private suspend fun ramp(p: Playing, durationMs: Long, from: Float, to: () -> Float) {
        val steps = max(1, (durationMs / 50).toInt())
        for (step in 0..steps) {
            val value = (from + (to() - from) * step / steps).coerceIn(0f, 1f)
            p.applied = value
            runCatching { p.media.setVolume(value, value) }
            if (step < steps) delay(50)
        }
    }

    /**
     * 建一条循环播放器。
     *
     * `res/raw` 的 .ogg 默认不被 aapt 压缩，可以直接拿 AssetFileDescriptor 播；
     * 万一被打包压缩（改了 noCompress 配置）fd 会取不到，这时退回「拷进缓存再按路径播」，
     * 不让用户遇到「勾了没声音」。
     */
    private fun create(scene: AmbienceCatalog.Scene): MediaPlayer? = runCatching {
        MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            val afd = runCatching { appContext.resources.openRawResourceFd(scene.rawRes) }.getOrNull()
            if (afd != null) {
                afd.use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            } else {
                setDataSource(cacheCopy(scene).absolutePath)
            }
            isLooping = true
            prepare()
        }
    }.getOrNull()

    private fun cacheCopy(scene: AmbienceCatalog.Scene): File {
        val dir = File(appContext.cacheDir, "ambience").apply { mkdirs() }
        val target = File(dir, "${scene.id}.ogg")
        if (!target.exists() || target.length() == 0L) {
            appContext.resources.openRawResource(scene.rawRes).use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        }
        return target
    }

    private fun releaseQuietly(media: MediaPlayer?) {
        media ?: return
        runCatching { media.stop() }
        runCatching { media.release() }
    }

    private companion object {
        /** 起播缓入 1.2 秒：环境音是「铺开」而不是「响起」。 */
        const val FADE_IN_MS = 1200L

        /** 取消勾选/停止缓出 0.9 秒，与朗读配乐同一口径。 */
        const val FADE_OUT_MS = 900L
    }
}