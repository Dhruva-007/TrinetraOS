package com.example.trinetraos

import android.accessibilityservice.AccessibilityService
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityEvent
import java.util.*

class TrinetraAccessibilityService : AccessibilityService() {

    private var tts: TextToSpeech? = null

    // Prevent repeated speaking
    private var lastSpokenTime = 0L
    private val COOLDOWN_TIME = 10_000 // 10 seconds

    override fun onServiceConnected() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                speakOnce("Trinetra OS is active")
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val currentTime = System.currentTimeMillis()

        if (
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            currentTime - lastSpokenTime > COOLDOWN_TIME
        ) {
            speakOnce("Trinetra OS is active")
        }
    }

    private fun speakOnce(text: String) {
        lastSpokenTime = System.currentTimeMillis()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "TRINETRA_TTS")
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
