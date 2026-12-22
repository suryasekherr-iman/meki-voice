package com.meki.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Bolkar jawab — default OFF (Prefs.ttsOn). Log hamesha screen par jaata hai. */
object Tts {

    private var engine: TextToSpeech? = null
    private var ready = false

    fun init(ctx: Context) {
        if (engine != null) return
        try {
            engine = TextToSpeech(ctx.applicationContext) { status ->
                ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    try {
                        engine?.language = Locale("en", "IN")
                    } catch (ignored: Exception) {
                    }
                }
            }
        } catch (e: Exception) {
            engine = null
            ready = false
        }
    }

    fun speak(ctx: Context, text: String) {
        if (!Prefs.ttsOn(ctx)) return
        init(ctx)
        val e = engine ?: return
        if (!ready) return
        try {
            e.speak(text, TextToSpeech.QUEUE_FLUSH, null, "meki")
        } catch (ignored: Exception) {
        }
    }

    fun isSpeaking(): Boolean = try {
        engine?.isSpeaking == true
    } catch (e: Exception) {
        false
    }

    fun shutdown() {
        try {
            engine?.stop()
            engine?.shutdown()
        } catch (ignored: Exception) {
        }
        engine = null
        ready = false
    }
}
