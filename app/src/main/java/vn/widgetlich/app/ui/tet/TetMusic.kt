package vn.widgetlich.app.ui.tet

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Giai điệu xuân ngũ cung (tự sáng tác, tổng hợp trực tiếp bằng AudioTrack,
 * không dùng file nhạc có bản quyền). Âm sắc gần giống đàn tranh: gảy rồi tắt dần.
 */
object TetMusic {
    private const val RATE = 22_050

    // (nốt MIDI, số phách). 0 = nghỉ.
    private val MELODY = listOf(
        76 to 1, 79 to 1, 81 to 2, 79 to 1, 76 to 1, 74 to 2,
        72 to 1, 74 to 1, 76 to 1, 79 to 1, 76 to 4,
        74 to 1, 76 to 1, 79 to 2, 81 to 1, 84 to 1, 81 to 2,
        79 to 1, 76 to 1, 74 to 1, 72 to 1, 74 to 4,
        76 to 1, 79 to 1, 81 to 1, 84 to 1, 86 to 2, 84 to 2,
        81 to 1, 79 to 1, 81 to 1, 79 to 1, 76 to 2, 74 to 2,
        72 to 1, 74 to 1, 76 to 1, 74 to 1, 72 to 1, 69 to 1, 72 to 2,
        67 to 1, 69 to 1, 72 to 1, 74 to 1, 72 to 4, 0 to 2,
    )
    private const val BEAT_SEC = 0.28

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private var job: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    fun toggle() = if (_playing.value) stop() else start()

    fun start() {
        if (job?.isActive == true) return
        _playing.value = true
        job = scope.launch {
            val pcm = render()
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(RATE)
                .build()
            try {
                track.play()
                while (isActive && _playing.value) {
                    var offset = 0
                    while (offset < pcm.size && isActive && _playing.value) {
                        val n = minOf(2048, pcm.size - offset)
                        track.write(pcm, offset, n)
                        offset += n
                    }
                }
            } finally {
                runCatching { track.stop() }
                track.release()
                _playing.value = false
            }
        }
    }

    fun stop() {
        _playing.value = false
        job?.cancel()
        job = null
    }

    private fun render(): ShortArray {
        val total = MELODY.sumOf { it.second } * BEAT_SEC
        val out = FloatArray((total * RATE).toInt() + RATE)
        var t0 = 0.0
        for ((note, beats) in MELODY) {
            if (note > 0) {
                val freq = 440.0 * 2.0.pow((note - 69) / 12.0)
                val len = (beats * BEAT_SEC + 0.6) * RATE
                val start = (t0 * RATE).toInt()
                for (i in 0 until len.toInt()) {
                    val idx = start + i
                    if (idx >= out.size) break
                    val t = i.toDouble() / RATE
                    val env = (1 - exp(-t * 300)) * exp(-t * 3.2)
                    val v = sin(2 * PI * freq * t) + 0.35 * sin(4 * PI * freq * t) + 0.12 * sin(6 * PI * freq * t)
                    out[idx] += (v * env * 0.22).toFloat()
                }
            }
            t0 += beats * BEAT_SEC
        }
        return ShortArray(out.size) { (out[it].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort() }
    }
}
