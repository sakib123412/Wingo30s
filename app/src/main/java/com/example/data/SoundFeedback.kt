package com.example.data

import android.media.AudioManager
import android.media.ToneGenerator

class SoundFeedback {
    private var toneGenerator: ToneGenerator? = null

    private fun ensureGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 35)
            }.getOrNull()
        }
        return toneGenerator
    }

    fun playWin(enabled: Boolean) {
        if (!enabled) return
        runCatching { ensureGenerator()?.startTone(ToneGenerator.TONE_PROP_ACK, 120) }
    }

    fun playLoss(enabled: Boolean) {
        if (!enabled) return
        runCatching { ensureGenerator()?.startTone(ToneGenerator.TONE_PROP_NACK, 140) }
    }

    fun playTick(enabled: Boolean) {
        if (!enabled) return
        runCatching { ensureGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 50) }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
