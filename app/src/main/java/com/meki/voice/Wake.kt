package com.meki.voice

/**
 * Bhasha layer — Devanagari/Bengali ko Latin me badalta hai (inherent "a" ke saath),
 * phir normalize karke wake word dhoondhta hai.
 *
 * Pure Kotlin: Android ka koi import nahi, isliye JVM unit test me chalta hai.
 */
object Wake {

    private const val DEV_VIRAMA = '\u094D'   // ्
    private const val BEN_HASANT = '\u09CD'   // ্

    private val devVowels = mapOf(
        '\u0905' to "a", '\u0906' to "aa", '\u0907' to "i", '\u0908' to "ii",
        '\u0909' to "u", '\u090A' to "uu", '\u090B' to "ri", '\u090F' to "e",
        '\u0910' to "ai", '\u0913' to "o", '\u0914' to "au", '\u090D' to "e", '\u0911' to "o"
    )

    private val benVowels = mapOf(
        '\u0985' to "o", '\u0986' to "aa", '\u0987' to "i", '\u0988' to "ii",
        '\u0989' to "u", '\u098A' to "uu", '\u098B' to "ri", '\u098F' to "e",
        '\u0990' to "oi", '\u0993' to "o", '\u0994' to "ou"
    )

    private val devCons = mapOf(
        '\u0915' to "k", '\u0916' to "kh", '\u0917' to "g", '\u0918' to "gh", '\u0919' to "ng",
        '\u091A' to "ch", '\u091B' to "chh", '\u091C' to "j", '\u091D' to "jh", '\u091E' to "n",
        '\u091F' to "t", '\u0920' to "th", '\u0921' to "d", '\u0922' to "dh", '\u0923' to "n",
        '\u0924' to "t", '\u0925' to "th", '\u0926' to "d", '\u0927' to "dh", '\u0928' to "n",
        '\u092A' to "p", '\u092B' to "ph", '\u092C' to "b", '\u092D' to "bh", '\u092E' to "m",
        '\u092F' to "y", '\u0930' to "r", '\u0932' to "l", '\u0935' to "v",
        '\u0936' to "sh", '\u0937' to "sh", '\u0938' to "s", '\u0939' to "h",
        '\u0933' to "l", '\u0958' to "q", '\u0959' to "kh", '\u095A' to "g",
        '\u095B' to "z", '\u095C' to "r", '\u095D' to "rh", '\u095E' to "f"
    )

    private val benCons = mapOf(
        '\u0995' to "k", '\u0996' to "kh", '\u0997' to "g", '\u0998' to "gh", '\u0999' to "ng",
        '\u099A' to "ch", '\u099B' to "chh", '\u099C' to "j", '\u099D' to "jh", '\u099E' to "n",
        '\u099F' to "t", '\u09A0' to "th", '\u09A1' to "d", '\u09A2' to "dh", '\u09A3' to "n",
        '\u09A4' to "t", '\u09A5' to "th", '\u09A6' to "d", '\u09A7' to "dh", '\u09A8' to "n",
        '\u09AA' to "p", '\u09AB' to "ph", '\u09AC' to "b", '\u09AD' to "bh", '\u09AE' to "m",
        '\u09AF' to "j", '\u09B0' to "r", '\u09B2' to "l",
        '\u09B6' to "sh", '\u09B7' to "sh", '\u09B8' to "s", '\u09B9' to "h",
        '\u09DC' to "r", '\u09DD' to "rh", '\u09DF' to "y", '\u09CE' to "t",
        '\u0982' to "ng", '\u0981' to "n"
    )

    private val devMatra = mapOf(
        '\u093E' to "a", '\u093F' to "i", '\u0940' to "ii", '\u0941' to "u",
        '\u0942' to "uu", '\u0943' to "ri", '\u0947' to "e", '\u0948' to "ai",
        '\u094B' to "o", '\u094C' to "au", '\u0945' to "e", '\u0949' to "o",
        '\u0901' to "n", '\u0902' to "n", '\u0903' to "h"
    )

    private val benMatra = mapOf(
        '\u09BE' to "a", '\u09BF' to "i", '\u09C0' to "ii", '\u09C1' to "u",
        '\u09C2' to "uu", '\u09C3' to "ri", '\u09C7' to "e", '\u09C8' to "oi",
        '\u09CB' to "o", '\u09CC' to "ou"
    )

    /** Devanagari/Bengali -> Latin. Har consonant ke baad inherent "a" aata hai, jab tak matra/virama na aaye. */
    fun toLatin(input: String): String {
        val sb = StringBuilder()
        var pendingCons = false
        var pendingBengali = false

        fun flush(inherent: Boolean) {
            if (pendingCons && inherent) sb.append('a')
            pendingCons = false
            pendingBengali = false
        }

        for (ch in input) {
            val dc = devCons[ch]
            val bc = if (dc == null) benCons[ch] else null
            if (dc != null || bc != null) {
                if (pendingCons) sb.append('a')
                sb.append(dc ?: bc)
                pendingCons = true
                pendingBengali = dc == null
                continue
            }
            if (ch == DEV_VIRAMA || ch == BEN_HASANT) {
                pendingCons = false
                pendingBengali = false
                continue
            }
            val dv = devMatra[ch]
            val bv = if (dv == null) benMatra[ch] else null
            if (dv != null || bv != null) {
                sb.append(dv ?: bv)
                pendingCons = false
                pendingBengali = false
                continue
            }
            val iv = devVowels[ch] ?: benVowels[ch]
            if (iv != null) {
                if (pendingCons) sb.append('a')
                sb.append(iv)
                pendingCons = false
                pendingBengali = false
                continue
            }
            if (ch.isWhitespace() || ch.isDigit() || ch in ".,!?;:-'\"()") {
                // Bengali me word-final inherent vowel nahi bolte (ওপেন -> "open", "opena" nahi)
                flush(inherent = !pendingBengali)
                sb.append(if (ch.isWhitespace()) ' ' else ch)
                continue
            }
            flush(inherent = true)
            sb.append(ch)
        }
        flush(inherent = !pendingBengali)
        return sb.toString()
    }

    /** Bade/half vowels ek kar deta hai: "mekii" -> "meki", "bhaat" -> "bhat". */
    fun simplify(s: String): String = s
        .replace("aa", "a")
        .replace("ii", "i")
        .replace("uu", "u")
        .replace("ee", "i")
        .replace("oo", "u")

    /** Latin, lowercase, sirf letters/digits/space. */
    fun normalize(input: String): String {
        val latin = toLatin(input).lowercase()
        val sb = StringBuilder()
        for (c in latin) sb.append(if (c.isLetterOrDigit() || c == ' ') c else ' ')
        val spaced = sb.toString().replace(Regex("\\s+"), " ").trim()
        return simplify(spaced)
    }

    /** normalize + saare space hata do (wake match ke liye). */
    fun flatten(input: String): String = normalize(input).filter { it.isLetterOrDigit() }

    /** Consonant skeleton: vowels hatao, double letters ek karo. "battery"/"baitari" -> "btr". */
    fun skel(s: String): String {
        val sb = StringBuilder()
        for (c in s.lowercase()) {
            if (c in "aeiouy") continue
            if (!c.isLetterOrDigit()) continue
            if (sb.isNotEmpty() && sb.last() == c) continue
            sb.append(c)
        }
        return sb.toString()
    }

    private fun lev(a: String, b: String): Int {
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            val t = prev
            prev = cur
            cur = t
        }
        return prev[b.length]
    }
    /** Do shabdon ke beech edit distance (shortcut naam match karne ke liye). */
    fun distance(a: String, b: String): Int = lev(a, b)
    /**
     * Ek shabd keyword se match karta hai? exact -> skeleton -> chhoti edit distance.
     * Edit-distance wala rasta sirf 6+ akshar ke keyword par — warna "ko"~"kol" ya
     * "main"~"mail" jaisi galat match hoti thi.
     */
    fun fuzzy(word: String, kw: String): Boolean {
        if (word == kw) return true
        if (word.length < 2 || kw.length < 2) return false
        if (word.first() != kw.first()) return false
        val a = skel(word)
        val b = skel(kw)
        if (a.isNotEmpty() && a == b) return true
        if (kw.length < 6) return false
        if (kotlin.math.abs(a.length - b.length) > 2) return false
        return lev(word, kw) <= maxOf(1, kw.length / 3)
    }

    /**
     * Utterance se wake word ke baad ka hissa nikalta hai.
     * Wake nahi mila to null. Wake akele bola to "" (service 20s window kholta hai).
     */
    fun cutAfterWake(text: String, wake: String): String? {
        val w = flatten(wake)
        if (w.isEmpty()) return null
        val norm = normalize(text)
        if (norm.isEmpty()) return null
        val words = norm.split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return null

        var acc = ""
        for (i in words.indices) {
            acc += words[i]
            if (acc.contains(w)) return words.drop(i + 1).joinToString(" ")
        }
        for (i in words.indices) {
            if (fuzzy(words[i], w)) return words.drop(i + 1).joinToString(" ")
        }
        return null
    }
}
