package io.legado.app.help.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import io.legado.app.R
import splitties.init.appCtx
import java.util.concurrent.ConcurrentHashMap

/**
 * 翻页音效播放器。
 *
 * **为什么不用 MediaPlayer / SoundPool**：这几个 WAV 是 AI 生成的，带了 `AIGC`、
 * `C2PA` 等非标准 chunk。Android 的 MediaExtractor 对它们建不出 extractor
 * （`GenericSource: initFromDataSource, cannot create extractor!`），
 * MediaPlayer 与 SoundPool 都会直接失败、报 `MEDIA_ERROR_SYSTEM` 而不发出任何声音；
 * 把文件原样拷到缓存再按路径播也一样失败。同一份素材转成 mp3/ogg 则完全正常，
 * 说明问题在容器解析而不是音频内容。
 *
 * **现在的做法**：自己把 WAV 解成 16-bit PCM，再用 [AudioTrack] 直接播。
 * - 不依赖平台的容器/解码器，任何 Android 版本都出声；
 * - 用 MODE_STATIC：数据提前写进轨道，翻页时只要 `play()`，没有 MediaPlayer 那种
 *   几百毫秒的起播延迟；
 * - 轨道复用要走 `stop() -> reloadStaticData() -> write() -> play()`：静态轨道在
 *   还在播的时候 `reloadStaticData()` 会返回 `ERROR_INVALID_OPERATION`；
 * - 新建好的静态轨道状态是 `STATE_NO_STATIC_DATA`（"还没写数据"），写完 PCM 才变
 *   `STATE_INITIALIZED`，判定就绪只能看 `STATE_INITIALIZED`。
 *
 * **线程**：建一条静态轨道 + 把 PCM 写进去要十几毫秒，四条就是几十毫秒，压在主线程上
 * 会卡住进阅读页的第一帧，所以解析与建轨道全在后台线程完成；主线程只负责起播。
 *
 * 只用 applicationContext，不持有 Activity。
 */
object PageTurnSoundPlayer {
    const val SOUND_MUTE = 0
    const val SOUND_LIGHT_PAPER = 1
    const val SOUND_THIN_PAPER = 2
    const val SOUND_THICK_PAPER = 3
    const val SOUND_SOFT = 4

    private val effectResIds = mapOf(
        SOUND_LIGHT_PAPER to R.raw.page_turn_single_light,
        SOUND_THIN_PAPER to R.raw.page_turn_single_thin,
        SOUND_THICK_PAPER to R.raw.page_turn_thick_paper,
        SOUND_SOFT to R.raw.page_turn_soft_deluxe,
    )

    private val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val mainHandler = Handler(Looper.getMainLooper())

    private data class PcmSample(
        val sampleRate: Int,
        val channels: Int,
        val pcm: ByteArray,
    )

    /** 已解析的 PCM。后台线程写、主线程读。 */
    @Volatile
    private var samples: Map<Int, PcmSample> = emptyMap()

    /** 每个音色一条常驻静态轨道：建轨与写数据都在后台线程完成，主线程只负责起播。 */
    private val tracks = ConcurrentHashMap<Int, AudioTrack>()

    /** 建轨互斥：同一个音色不允许两处同时建。 */
    private val trackLock = Any()

    /**
     * 进入阅读页或打开翻页设置时调用：后台把 4 个 WAV 解析成 PCM 并建好静态轨道，
     * 翻页时只要起播。
     */
    fun preload() {
        Thread {
            val parsed = parseAllSamples()
            parsed.forEach { (effect, sample) -> obtainTrack(effect, sample) }
        }.start()
    }

    /**
     * 为一次翻页播放一次音效。
     *
     * @param effect 设置里保存的音效编号（0 静音，1..4 对应四个 `page_turn_*` 资源）
     * @param volume 0f..1f 的播放增益
     */
    fun play(effect: Int, volume: Float) {
        if (effect == SOUND_MUTE || effectResIds[effect] == null) return
        val gain = volume.coerceIn(0f, 1f)
        if (gain <= 0f) return
        runOnMain { playOnMain(effect, gain) }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }

    private fun playOnMain(effect: Int, gain: Float) {
        val sample = samples[effect]
        val track = tracks[effect]
        if (sample == null || track == null) {
            // 预加载还没就绪：后台补解这个音色并建轨道，就绪后立刻起播。
            // 主线程不做解析和建轨，别让翻页这一帧卡住。
            Thread {
                val parsed = parseEffect(effect) ?: return@Thread
                val ready = obtainTrack(effect, parsed) ?: return@Thread
                runOnMain { startTrack(effect, ready, parsed, gain) }
            }.start()
            return
        }
        startTrack(effect, track, sample, gain)
    }

    /**
     * 起播一次。
     *
     * 静态轨道复用必须先停再重载数据：还在播的时候 `reloadStaticData()` 会返回
     * `ERROR_INVALID_OPERATION`。
     */
    private fun startTrack(effect: Int, track: AudioTrack, sample: PcmSample, gain: Float) {
        val started = runCatching {
            track.stop()
            track.reloadStaticData()
            track.write(sample.pcm, 0, sample.pcm.size, AudioTrack.WRITE_BLOCKING)
            track.setVolume(gain)
            track.play()
        }.isSuccess
        if (!started) {
            // 轨道状态异常就丢掉重建，下一次翻页还能响。
            tracks.remove(effect, track)
            runCatching { track.release() }
        }
    }

    /** 取出（或建好）该音色的静态轨道，并把 PCM 写进去。 */
    private fun obtainTrack(effect: Int, sample: PcmSample): AudioTrack? {
        tracks[effect]?.let { return it }
        synchronized(trackLock) {
            tracks[effect]?.let { return it }
            val track = createStaticTrack(sample) ?: return null
            val armed = runCatching {
                track.write(sample.pcm, 0, sample.pcm.size, AudioTrack.WRITE_BLOCKING)
            }.getOrDefault(-1) > 0
            if (!armed) {
                runCatching { track.release() }
                return null
            }
            tracks[effect] = track
            return track
        }
    }

    private fun createStaticTrack(sample: PcmSample): AudioTrack? {
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sample.sampleRate)
            .setChannelMask(
                when (sample.channels) {
                    1 -> AudioFormat.CHANNEL_OUT_MONO
                    2 -> AudioFormat.CHANNEL_OUT_STEREO
                    else -> return null
                }
            )
            .build()
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(sample.pcm.size)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return null
        if (track.state == AudioTrack.STATE_UNINITIALIZED) {
            runCatching { track.release() }
            return null
        }
        return track
    }

    /**
     * 解析全部音色的 PCM。后台线程调用。
     *
     * 直接读 `res/raw` 的字节自己解，不经过平台的 extractor——平台解不了这些 WAV。
     */
    @Synchronized
    private fun parseAllSamples(): Map<Int, PcmSample> {
        effectResIds.keys.forEach { parseEffect(it) }
        return samples
    }

    /**
     * 解析单个音色的 PCM。跟批量解析共用同一把锁，避免同一个音色解析两遍。
     */
    @Synchronized
    private fun parseEffect(effect: Int): PcmSample? {
        samples[effect]?.let { return it }
        val resId = effectResIds[effect] ?: return null
        val bytes = runCatching {
            appCtx.applicationContext.resources.openRawResource(resId).use { it.readBytes() }
        }.getOrNull() ?: return null
        val parsed = parseWav(bytes) ?: return null
        samples = samples + (effect to parsed)
        return parsed
    }

    /** 解析 16-bit PCM WAV，返回原始 PCM 数据。 */
    private fun parseWav(bytes: ByteArray): PcmSample? {
        if (bytes.size < 44) return null
        if (bytes[0] != 'R'.code.toByte() || bytes[1] != 'I'.code.toByte() ||
            bytes[2] != 'F'.code.toByte() || bytes[3] != 'F'.code.toByte()
        ) return null
        var pos = 12
        var channels = 0
        var sampleRate = 0
        var bitsPerSample = 0
        var audioFormat = 0
        var dataStart = -1
        var dataLength = 0
        while (pos + 8 <= bytes.size) {
            val id = String(
                charArrayOf(
                    bytes[pos].toInt().toChar(),
                    bytes[pos + 1].toInt().toChar(),
                    bytes[pos + 2].toInt().toChar(),
                    bytes[pos + 3].toInt().toChar(),
                )
            )
            val chunkSize = readIntLE(bytes, pos + 4)
            val chunkDataStart = pos + 8
            if (chunkSize < 0) return null
            when (id) {
                "fmt " -> {
                    if (chunkDataStart + 16 > bytes.size) return null
                    audioFormat = readShortLE(bytes, chunkDataStart)
                    channels = readShortLE(bytes, chunkDataStart + 2)
                    sampleRate = readIntLE(bytes, chunkDataStart + 4)
                    bitsPerSample = readShortLE(bytes, chunkDataStart + 14)
                }
                "data" -> {
                    dataStart = chunkDataStart
                    dataLength = minOf(chunkSize, bytes.size - chunkDataStart).coerceAtLeast(0)
                }
            }
            // 未知 chunk（AIGC / C2PA / LIST 之类）跳过即可，PCM 只认 data 段。
            val paddedSize = chunkSize + (chunkSize and 1)
            if (paddedSize < 0) break
            pos = chunkDataStart + paddedSize
        }
        if (audioFormat != 1 || bitsPerSample != 16 || channels !in 1..2 ||
            sampleRate <= 0 || dataStart < 0 || dataLength <= 0
        ) return null
        val frameSize = channels * 2
        val alignedLength = dataLength - (dataLength % frameSize)
        if (alignedLength <= 0) return null
        return PcmSample(
            sampleRate = sampleRate,
            channels = channels,
            pcm = bytes.copyOfRange(dataStart, dataStart + alignedLength),
        )
    }

    private fun readIntLE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)

    private fun readShortLE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8)
}
