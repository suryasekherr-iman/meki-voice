package com.meki.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Listening engine.
 * - Watchdog: mic atka to restart.
 * - Error-wise restart: har error ka apna delay.
 * - TTS bol raha ho to mic band (apni hi awaaz na sune).
 */
class VoiceService : Service() {

    companion object {
        const val NOTIF_ID = 101
        const val CHANNEL = "meki_voice"
        private const val WATCHDOG_MS = 15000L
        private const val STALE_MS = 40000L

        fun start(ctx: Context) {
            val i = Intent(ctx, VoiceService::class.java)
            ctx.startForegroundService(i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, VoiceService::class.java))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var lastEventAt = 0L
    private var awaitingUntil = 0L

    private val restartRunnable = Runnable { startListening() }

    private val watchdog = object : Runnable {
        override fun run() {
            if (!Prefs.isRunning(this@VoiceService)) {
                stopSelf()
                return
            }
            val inWindow = Prefs.inWindow(this@VoiceService)
            if (!inWindow) {
                if (listening) {
                    destroyRecognizer()
                    updateNotif("Time window ke bahar — mic band")
                }
            } else {
                if (!listening) {
                    startListening()
                } else if (System.currentTimeMillis() - lastEventAt > STALE_MS) {
                    LogBus.add("Watchdog: mic atka tha, restart")
                    destroyRecognizer()
                    startListening()
                }
            }
            handler.postDelayed(this, WATCHDOG_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification("Sun raha hoon..."))
        Tts.init(this)
        LogBus.add("Meki chalu — wake word: " + Prefs.wakeName(this))
        handler.postDelayed(restartRunnable, 600)
        handler.postDelayed(watchdog, WATCHDOG_MS)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        destroyRecognizer()
        Tts.shutdown()
        LogBus.add("Meki band")
        super.onDestroy()
    }

    private fun createChannel() {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(CHANNEL, "Meki", NotificationManager.IMPORTANCE_LOW)
            ch.setShowBadge(false)
            nm.createNotificationChannel(ch)
        } catch (ignored: Exception) {
        }
    }

    private fun buildNotification(text: String): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, CHANNEL)
            .setContentTitle("Meki")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    private fun updateNotif(text: String) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, buildNotification(text))
        } catch (ignored: Exception) {
        }
    }

    private fun destroyRecognizer() {
        listening = false
        try {
            recognizer?.destroy()
        } catch (ignored: Exception) {
        }
        recognizer = null
    }

    private fun startListening() {
        if (!Prefs.isRunning(this)) return
        if (!Prefs.inWindow(this)) return

        // TTS bol raha hai — mic band rakho
        if (Tts.isSpeaking()) {
            handler.postDelayed(restartRunnable, 400)
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            LogBus.add("Speech recognition available nahi hai")
            updateNotif("Speech recognition nahi mila")
            return
        }

        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer?.setRecognitionListener(listener)
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Prefs.lang(this))
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)

        try {
            recognizer?.startListening(intent)
            listening = true
            lastEventAt = System.currentTimeMillis()
        } catch (e: Exception) {
            listening = false
            handler.postDelayed(restartRunnable, 1200)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            lastEventAt = System.currentTimeMillis()
        }

        override fun onBeginningOfSpeech() {
            lastEventAt = System.currentTimeMillis()
        }

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            lastEventAt = System.currentTimeMillis()
        }

        override fun onError(error: Int) {
            listening = false
            lastEventAt = System.currentTimeMillis()
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    LogBus.add("Mic permission nahi hai — band")
                    Prefs.setRunning(this@VoiceService, false)
                    updateNotif("Mic permission chahiye")
                    stopSelf()
                    return
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> handler.postDelayed(restartRunnable, 300)
                SpeechRecognizer.ERROR_CLIENT -> handler.postDelayed(restartRunnable, 200)
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> handler.postDelayed(restartRunnable, 1500)
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> handler.postDelayed(restartRunnable, 3000)
                SpeechRecognizer.ERROR_SERVER -> handler.postDelayed(restartRunnable, 2000)
                else -> handler.postDelayed(restartRunnable, 800)
            }
        }

        override fun onResults(results: Bundle?) {
            listening = false
            lastEventAt = System.currentTimeMillis()
            val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = list?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) handle(text)
            handler.postDelayed(restartRunnable, 400)
        }

        override fun onPartialResults(partialResults: Bundle?) {}

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun handle(text: String) {
        val wake = Prefs.wakeName(this)
        val command = Wake.cutAfterWake(text, wake)

        if (command != null) {
            if (command.isNotBlank()) {
                run(command)
            } else {
                awaitingUntil = System.currentTimeMillis() + 20000
                updateNotif("Haan, boliye...")
                LogBus.add("Wake suna — 20 sec tak command ka intezaar")
            }
            return
        }

        if (System.currentTimeMillis() < awaitingUntil) {
            awaitingUntil = 0
            run(text)
        }
    }

    private fun run(raw: String) {
        val parsed = CommandParser.parse(raw)
        // Match na ho to Google search (project ka faisla)
        val cmd = if (parsed is Cmd.None) Cmd.Search(raw) else parsed
        val reply = Executor.execute(this, cmd)
        LogBus.add(reply)
        updateNotif(reply)
        Tts.speak(this, reply)
    }
}
