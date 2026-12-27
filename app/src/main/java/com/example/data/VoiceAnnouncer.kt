package com.example.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceAnnouncer"

/**
 * On-device Bengali-first Text-To-Speech announcer so the AI Bot speaks every signal,
 * betting step, countdown readiness cue, WIN/LOSS explanation, and chat reply aloud.
 */
class VoiceAnnouncer(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingText: String? = null
    private var pendingLang: String = "bn"
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isReady = true
                    tts?.setSpeechRate(0.96f)
                    tts?.setPitch(1.03f)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                        }
                    })
                    val queued = pendingText
                    if (!queued.isNullOrBlank()) {
                        pendingText = null
                        speakNow(queued, pendingLang, flush = true)
                    }
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status $status")
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Could not create TextToSpeech engine", err)
        }
    }

    fun speak(text: String, enabled: Boolean, language: String = "bn", flush: Boolean = true) {
        if (!enabled) return
        val cleaned = sanitizeForSpeech(text)
        if (cleaned.isEmpty()) return
        if (!isReady) {
            pendingText = cleaned
            pendingLang = language
            return
        }
        speakNow(cleaned, language, flush)
    }

    fun stop() {
        pendingText = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun release() {
        pendingText = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
        _isSpeaking.value = false
    }

    private fun speakNow(text: String, language: String, flush: Boolean) {
        val engine = tts ?: return
        val targetLocale = pickBestLocale(engine, language)
        runCatching {
            engine.language = targetLocale
            val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(text, queueMode, null, UUID.randomUUID().toString())
        }.onFailure { err ->
            Log.w(TAG, "Speech playback failed", err)
        }
    }

    private fun pickBestLocale(engine: TextToSpeech, language: String): Locale {
        if (language == "en") return Locale.US
        val bnBd = Locale("bn", "BD")
        val bdSupport = engine.isLanguageAvailable(bnBd)
        if (bdSupport >= TextToSpeech.LANG_AVAILABLE) return bnBd
        val bnIn = Locale("bn", "IN")
        val inSupport = engine.isLanguageAvailable(bnIn)
        if (inSupport >= TextToSpeech.LANG_AVAILABLE) return bnIn
        return Locale.US
    }

    private fun sanitizeForSpeech(raw: String): String =
        raw.replace(Regex("[*#`~_>•]+"), " ")
            .replace("৳", "টাকা ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(320)
}
