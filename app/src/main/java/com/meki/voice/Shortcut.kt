package com.meki.voice

/**
 * v2.5 — custom shortcut: user bolkar sikhata hai.
 * Ek shortcut = naam + steps. Ek step bhi ho sakta hai (alias), kai bhi (macro).
 *
 * Pure Kotlin: Android import nahi, isliye JVM test me chalta hai.
 */
data class Shortcut(val name: String, val steps: List<String>)

object ShortcutStore {

    private const val RS = "\u001E"   // do shortcuts ke beech
    private const val US = "\u001F"   // naam aur steps ke beech

    private val teachTrigger = listOf("banao", "bana", "banado", "sikhao", "sikha", "create", "naya", "add", "jodo")
    private val deleteTrigger = listOf("hatao", "hata", "delete", "mita", "remove")
    private val stopWords = listOf("bas", "save", "done", "khatam", "pura", "theek")
    private val cancelWords = listOf("cancel", "radd", "chhodo", "chodo", "band")

    // ---------- storage ----------

    fun encode(list: List<Shortcut>): String =
        list.filter { it.name.isNotBlank() && it.steps.isNotEmpty() }
            .joinToString(RS) { sc ->
                (listOf(sc.name) + sc.steps).joinToString(US) {
                    it.replace(RS, " ").replace(US, " ").trim()
                }
            }

    fun decode(raw: String): List<Shortcut> {
        if (raw.isBlank()) return emptyList()
        val out = mutableListOf<Shortcut>()
        for (rec in raw.split(RS)) {
            val parts = rec.split(US).filter { it.isNotBlank() }
            if (parts.size >= 2) out.add(Shortcut(parts[0], parts.drop(1)))
        }
        return out
    }

    fun upsert(list: List<Shortcut>, sc: Shortcut): List<Shortcut> {
        val kept = list.filterNot { Wake.normalize(it.name) == Wake.normalize(sc.name) }
        return kept + sc
    }

    fun remove(list: List<Shortcut>, name: String): List<Shortcut> {
        val q = Wake.normalize(name)
        return list.filterNot { Wake.normalize(it.name) == q }
    }

    // ---------- matching ----------

    private fun sameName(a: String, b: String): Boolean {
        val x = Wake.normalize(a).replace(" ", "")
        val y = Wake.normalize(b).replace(" ", "")
        if (x.isEmpty() || y.isEmpty()) return false
        if (x == y) return true
        if (Wake.skel(x) == Wake.skel(y)) return true
        val maxLen = maxOf(x.length, y.length)
        return Wake.distance(x, y) <= maxOf(1, maxLen / 3)
    }

    /** Bola hua command kisi shortcut ka naam hai? */
    fun find(list: List<Shortcut>, spoken: String): Shortcut? {
        val q = Wake.normalize(spoken)
        if (q.isBlank() || list.isEmpty()) return null
        list.firstOrNull { sameName(it.name, spoken) }?.let { return it }
        // "office mode chalao" / "office mode karo" jaisa bol de to bhi chal jaye
        val trimmed = q.split(' ').filterNot { w ->
            listOf("chalao", "karo", "kar", "do", "start", "run").any { Wake.fuzzy(w, it) }
        }.joinToString(" ")
        if (trimmed.isNotBlank() && trimmed != q) {
            list.firstOrNull { sameName(it.name, trimmed) }?.let { return it }
        }
        return null
    }

    // ---------- bolkar sikhana ----------

    private fun shortcutIndex(words: List<String>): Int =
        words.indexOfFirst { Wake.fuzzy(it, "shortcut") }

    /** "shortcut banao office mode" -> "office mode", warna null */
    fun teachName(spoken: String): String? {
        val words = Wake.normalize(spoken).split(' ').filter { it.isNotBlank() }
        val idx = shortcutIndex(words)
        if (idx < 0) return null
        val rest = words.drop(idx + 1)
        if (rest.isEmpty()) return null
        if (!rest.any { w -> teachTrigger.any { Wake.fuzzy(w, it) } }) return null
        val name = rest.filterNot { w -> teachTrigger.any { Wake.fuzzy(w, it) } }.joinToString(" ").trim()
        return name.ifBlank { null }
    }

    /** "shortcut hatao office mode" -> "office mode", warna null */
    fun deleteName(spoken: String): String? {
        val words = Wake.normalize(spoken).split(' ').filter { it.isNotBlank() }
        val idx = shortcutIndex(words)
        if (idx < 0) return null
        val rest = words.drop(idx + 1)
        if (rest.isEmpty()) return null
        if (!rest.any { w -> deleteTrigger.any { Wake.fuzzy(w, it) } }) return null
        val name = rest.filterNot { w -> deleteTrigger.any { Wake.fuzzy(w, it) } }.joinToString(" ").trim()
        return name.ifBlank { null }
    }

    /** Teaching ke waqt "bas" bola? */
    fun isStop(text: String): Boolean {
        val words = Wake.normalize(text).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty() || words.size > 3) return false
        return words.any { w -> stopWords.any { Wake.fuzzy(w, it) } }
    }

    fun isCancel(text: String): Boolean {
        val words = Wake.normalize(text).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty() || words.size > 3) return false
        return words.any { w -> cancelWords.any { Wake.fuzzy(w, it) } }
    }
}
