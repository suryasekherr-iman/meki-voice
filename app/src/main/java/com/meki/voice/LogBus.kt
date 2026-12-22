package com.meki.voice

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Screen ka live log — sab jawab Latin me, yahi app ka output hai (TTS default OFF). */
object LogBus {

    private const val MAX = 200
    private val lines = ArrayDeque<String>()
    private val listeners = mutableListOf<(String) -> Unit>()
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun add(line: String) {
        val full = fmt.format(Date()) + "  " + line
        synchronized(lines) {
            lines.addLast(full)
            while (lines.size > MAX) lines.removeFirst()
        }
        val copy = synchronized(listeners) { listeners.toList() }
        for (l in copy) {
            try {
                l(full)
            } catch (ignored: Exception) {
            }
        }
    }

    fun all(): List<String> = synchronized(lines) { lines.toList() }

    fun clear() {
        synchronized(lines) { lines.clear() }
    }

    fun listen(l: (String) -> Unit) {
        synchronized(listeners) { listeners.add(l) }
    }

    fun unlisten(l: (String) -> Unit) {
        synchronized(listeners) { listeners.remove(l) }
    }
}
