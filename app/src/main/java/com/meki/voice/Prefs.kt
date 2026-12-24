package com.meki.voice

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar

/** Settings — v2.4: time window optional hai (default 24x7), TTS default OFF. */
object Prefs {

    private const val FILE = "meki_prefs"

    private fun sp(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun wakeName(c: Context): String = sp(c).getString("wake", "meki") ?: "meki"

    fun setWakeName(c: Context, v: String) {
        sp(c).edit().putString("wake", v.lowercase().trim().ifBlank { "meki" }).apply()
    }
 
    /** en-IN primary (Latin output), hi-IN / bn-IN switch allowed. */
    fun lang(c: Context): String = sp(c).getString("lang", "en-IN") ?: "en-IN"

    fun setLang(c: Context, v: String) {
        sp(c).edit().putString("lang", v).apply()
    }

    fun ttsOn(c: Context): Boolean = sp(c).getBoolean("tts", false)

    fun setTtsOn(c: Context, v: Boolean) {
        sp(c).edit().putBoolean("tts", v).apply()
    }

    fun windowOn(c: Context): Boolean = sp(c).getBoolean("window_on", false)

    fun setWindowOn(c: Context, v: Boolean) {
        sp(c).edit().putBoolean("window_on", v).apply()
    }

    fun startTime(c: Context): String = sp(c).getString("start", "00:00") ?: "00:00"

    fun endTime(c: Context): String = sp(c).getString("end", "23:59") ?: "23:59"

    fun setWindow(c: Context, start: String, end: String) {
        sp(c).edit().putString("start", start.trim()).putString("end", end.trim()).apply()
    }

    fun isRunning(c: Context): Boolean = sp(c).getBoolean("running", false)

    fun setRunning(c: Context, v: Boolean) {
        sp(c).edit().putBoolean("running", v).apply()
    }

    /** v2.5 — bolkar sikhaye gaye shortcuts. */
    fun shortcuts(c: Context): List<Shortcut> =
        ShortcutStore.decode(sp(c).getString("shortcuts", "") ?: "")

    fun setShortcuts(c: Context, list: List<Shortcut>) {
        sp(c).edit().putString("shortcuts", ShortcutStore.encode(list)).apply()
    }

    private fun minutes(t: String): Int? {
        val parts = t.split(":")
        if (parts.size != 2) return null
        val h = parts[0].trim().toIntOrNull() ?: return null
        val m = parts[1].trim().toIntOrNull() ?: return null
        if (h < 0 || h > 23 || m < 0 || m > 59) return null
        return h * 60 + m
    }

    /** Window off ho to hamesha true (24x7). */
    fun inWindow(c: Context): Boolean {
        if (!windowOn(c)) return true
        val s = minutes(startTime(c)) ?: return true
        val e = minutes(endTime(c)) ?: return true
        val now = Calendar.getInstance()
        val cur = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return if (s <= e) cur in s..e else (cur >= s || cur <= e)
    }
}
