package com.meki.voice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Phone on hone par Meki khud chalu — agar user ne Start dabaya hua tha. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != "android.intent.action.QUICKBOOT_POWERON") return
        if (!Prefs.isRunning(context)) return
        try {
            VoiceService.start(context)
            LogBus.add("Boot par Meki chalu")
        } catch (e: Exception) {
            LogBus.add("Boot par chalu nahi hua: " + (e.message ?: ""))
        }
    }
}
