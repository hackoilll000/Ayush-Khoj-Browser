package com.example.core.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Optional on-device Text-to-Speech (TTS) Voice Guide.
 * Strictly OFF by default: never initializes audio speech or speaks unless the user
 * explicitly turns TTS Voice Guide ON.
 */
class VoiceGuideManager(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var pendingText: String? = null

    @Volatile
    private var enabled: Boolean = false

    fun setEnabled(enable: Boolean) {
        enabled = enable
        if (!enable) {
            stop()
            return
        }
        ensureInitialized()
    }

    fun speak(text: String, flush: Boolean = true) {
        if (!enabled || text.isBlank()) return
        ensureInitialized()
        if (!isReady) {
            pendingText = text
            return
        }
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        runCatching { tts?.speak(text, mode, null, "ayush_khoj_tts_${System.nanoTime()}") }
    }

    fun stop() {
        pendingText = null
        runCatching { tts?.stop() }
    }

    fun release() {
        enabled = false
        pendingText = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }

    private fun ensureInitialized() {
        if (tts != null) return
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val chosenLocale = Locale.getDefault()
                    val res = tts?.setLanguage(chosenLocale)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.language = Locale.US
                    }
                    tts?.setSpeechRate(1.0f)
                    tts?.setPitch(1.0f)
                    isReady = true
                    val queued = pendingText
                    pendingText = null
                    if (enabled && !queued.isNullOrBlank()) {
                        speak(queued, flush = true)
                    }
                }
            }
        }
    }
}
