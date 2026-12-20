package com.example.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.core.config.SoundPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Distinct micro-audio cues across Ayush Khoj Browser.
 */
enum class BrowserSound {
    TAP,
    TOGGLE_ON,
    TOGGLE_OFF,
    MODE_NORMAL,
    MODE_GHOST,
    SEARCH_LAUNCH,
    TAB_OPEN,
    TAB_CLOSE,
    SHIELD_LOCK,
    BURN_SWEEP,
    INTRO_CHIME,
    TUTORIAL_STEP
}

/**
 * Zero-dependency procedural PCM synthesizer for ultra-crisp, tactile browser sound effects.
 * All audio buffers are synthesized mathematically in memory and played asynchronously on a
 * background dispatcher so UI frames stay pinned at 60/90/120Hz.
 */
object BrowserSoundEngine {

    const val SAMPLE_RATE = 22_050

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = ConcurrentHashMap<Pair<SoundPack, BrowserSound>, ShortArray>()

    @Volatile
    private var lastTapAtMs: Long = 0L

    fun play(
        sound: BrowserSound,
        pack: SoundPack,
        enabled: Boolean,
        volume: Float = 0.55f
    ) {
        if (!enabled || pack == SoundPack.OFF || volume <= 0.01f) return
        val now = System.currentTimeMillis()
        if (sound == BrowserSound.TAP && now - lastTapAtMs < 40L) return
        if (sound == BrowserSound.TAP) lastTapAtMs = now

        val clampedVol = volume.coerceIn(0.05f, 1.0f)
        scope.launch {
            runCatching {
                val pcm = cache.getOrPut(pack to sound) { synthesize(sound, pack) }
                playPcm(pcm, clampedVol)
            }
        }
    }

    /**
     * Generates normalized 16-bit mono PCM samples for a given [sound] and [pack].
     * Public for deterministic unit testing.
     */
    fun synthesize(sound: BrowserSound, pack: SoundPack): ShortArray {
        if (pack == SoundPack.OFF) return ShortArray(0)
        val pitchShift = when (pack) {
            SoundPack.CRYSTAL -> 1.08
            SoundPack.MECHANICAL -> 0.86
            SoundPack.SOFT_ZEN -> 0.78
            SoundPack.OFF -> 1.0
        }
        val decayScale = when (pack) {
            SoundPack.CRYSTAL -> 1.0
            SoundPack.MECHANICAL -> 1.75
            SoundPack.SOFT_ZEN -> 0.72
            SoundPack.OFF -> 1.0
        }
        return when (sound) {
            BrowserSound.TAP ->
                if (pack == SoundPack.MECHANICAL) tone(420.0 * pitchShift, 22, 0.34, 24.0 * decayScale, addClick = true)
                else tone(880.0 * pitchShift, 28, 0.24, 22.0 * decayScale)
            BrowserSound.TOGGLE_ON ->
                sweep(520.0 * pitchShift, 880.0 * pitchShift, 75, 0.32, 9.0 * decayScale)
            BrowserSound.TOGGLE_OFF ->
                sweep(700.0 * pitchShift, 410.0 * pitchShift, 70, 0.28, 10.0 * decayScale)
            BrowserSound.MODE_NORMAL ->
                chord(listOf(523.25 * pitchShift, 659.25 * pitchShift, 783.99 * pitchShift), 180, 0.36, 6.5 * decayScale)
            BrowserSound.MODE_GHOST ->
                chord(listOf(196.0 * pitchShift, 233.08 * pitchShift, 293.66 * pitchShift), 240, 0.42, 4.8 * decayScale)
            BrowserSound.SEARCH_LAUNCH ->
                sweep(390.0 * pitchShift, 1040.0 * pitchShift, 110, 0.32, 7.5 * decayScale)
            BrowserSound.TAB_OPEN ->
                sweep(460.0 * pitchShift, 780.0 * pitchShift, 80, 0.28, 11.0 * decayScale)
            BrowserSound.TAB_CLOSE ->
                sweep(620.0 * pitchShift, 290.0 * pitchShift, 85, 0.28, 10.0 * decayScale)
            BrowserSound.SHIELD_LOCK ->
                sequence(
                    listOf(
                        Triple(587.33 * pitchShift, 55, 0.30),
                        Triple(880.0 * pitchShift, 95, 0.36)
                    ),
                    decayScale
                )
            BrowserSound.BURN_SWEEP ->
                noiseSweep(280, 0.34)
            BrowserSound.INTRO_CHIME ->
                arpeggio(
                    notes = listOf(
                        261.63 * pitchShift,
                        329.63 * pitchShift,
                        392.00 * pitchShift,
                        523.25 * pitchShift,
                        659.25 * pitchShift
                    ),
                    totalMs = 950,
                    amp = 0.42,
                    decay = 3.2
                )
            BrowserSound.TUTORIAL_STEP ->
                sequence(
                    listOf(
                        Triple(659.25 * pitchShift, 60, 0.26),
                        Triple(987.77 * pitchShift, 110, 0.30)
                    ),
                    decayScale
                )
        }
    }

    private fun tone(freq: Double, durationMs: Int, amp: Double, decay: Double, addClick: Boolean = false): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-decay * t) * attack(i, count)
            var sample = sin(2.0 * PI * freq * t)
            if (addClick && i < 60) {
                sample = (sample * 0.55) + (sin(2.0 * PI * 1900.0 * t) * 0.45)
            }
            out[i] = toPcm(sample * amp * env)
        }
        return out
    }

    private fun sweep(startHz: Double, endHz: Double, durationMs: Int, amp: Double, decay: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val frac = i.toDouble() / count.coerceAtLeast(1)
            val freq = startHz + (endHz - startHz) * frac
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-decay * t) * attack(i, count)
            val sample = sin(phase) * 0.8 + sin(phase * 2.0) * 0.2
            out[i] = toPcm(sample * amp * env)
        }
        return out
    }

    private fun chord(freqs: List<Double>, durationMs: Int, amp: Double, decay: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val norm = 1.0 / freqs.size.coerceAtLeast(1)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-decay * t) * attack(i, count)
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t)
            }
            out[i] = toPcm(sum * norm * amp * env)
        }
        return out
    }

    private fun sequence(parts: List<Triple<Double, Int, Double>>, decayScale: Double): ShortArray {
        val chunks = parts.map { (hz, ms, amp) -> tone(hz, ms, amp, 9.0 * decayScale) }
        val total = chunks.sumOf { it.size }
        val out = ShortArray(total)
        var offset = 0
        for (c in chunks) {
            c.copyInto(out, offset)
            offset += c.size
        }
        return out
    }

    private fun arpeggio(notes: List<Double>, totalMs: Int, amp: Double, decay: Double): ShortArray {
        val count = (SAMPLE_RATE * totalMs) / 1000
        val out = ShortArray(count)
        val step = count / (notes.size + 1).coerceAtLeast(1)
        for (i in 0 until count) {
            var sum = 0.0
            for ((idx, hz) in notes.withIndex()) {
                val start = idx * (step / 2)
                if (i >= start) {
                    val localT = (i - start).toDouble() / SAMPLE_RATE
                    val env = exp(-decay * localT) * attack(i - start, count)
                    sum += (sin(2.0 * PI * hz * localT) + 0.18 * sin(2.0 * PI * hz * 2.0 * localT)) * env
                }
            }
            val normalized = (sum / notes.size.coerceAtLeast(1)).coerceIn(-1.0, 1.0)
            out[i] = toPcm(normalized * amp)
        }
        return out
    }

    private fun noiseSweep(durationMs: Int, amp: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var seed = 1337L
        var lp = 0.0
        for (i in 0 until count) {
            val frac = i.toDouble() / count.coerceAtLeast(1)
            seed = (seed * 1103515245L + 12345L) and 0x7fffffffL
            val white = (seed.toDouble() / 0x3fffffffL) - 1.0
            val cutoff = 0.04 + 0.25 * (1.0 - frac)
            lp += cutoff * (white - lp)
            val env = sin(PI * frac) * (1.0 - frac * 0.35)
            out[i] = toPcm(lp * amp * env)
        }
        return out
    }

    private fun attack(i: Int, total: Int): Double {
        val ramp = minOf(80, total / 8).coerceAtLeast(1)
        return if (i < ramp) i.toDouble() / ramp else 1.0
    }

    private fun toPcm(value: Double): Short =
        (value.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()

    private fun playPcm(pcm: ShortArray, volume: Float) {
        if (pcm.isEmpty()) return
        val byteSize = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(byteSize)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.setVolume(volume)
            track.write(pcm, 0, pcm.size)
            track.play()
            val waitMs = (pcm.size * 1000L / SAMPLE_RATE) + 40L
            Thread.sleep(waitMs.coerceAtMost(1500L))
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
