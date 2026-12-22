package com.meki.voice

/**
 * v2.4 command set — 41 command types.
 * Parser pure Kotlin hai (Android import nahi), isliye JVM test me chalta hai.
 *
 * Do list saath chalti hain:
 *  - `w`    = normalize kiya hua shabd (match karne ke liye)
 *  - `rawW` = user ka asli shabd (bhejne/type karne ke liye)
 * Isse "main aa raha hoon" jaisa message bhejte waqt "a raha hun" nahi ban jata.
 */
sealed class Cmd {
    data class OpenApp(val name: String) : Cmd()
    data class Torch(val on: Boolean) : Cmd()
    object Back : Cmd()
    object Home : Cmd()
    object Recents : Cmd()
    data class Type(val text: String) : Cmd()
    data class Click(val text: String) : Cmd()
    data class Scroll(val forward: Boolean) : Cmd()
    data class Call(val name: String) : Cmd()
    data class Dial(val number: String) : Cmd()
    data class Message(val name: String, val body: String) : Cmd()
    data class Sms(val name: String, val body: String) : Cmd()
    data class Search(val query: String) : Cmd()
    data class YouTube(val query: String) : Cmd()
    object VolumeUp : Cmd()
    object VolumeDown : Cmd()
    object Mute : Cmd()
    object Unmute : Cmd()
    object PlayPause : Cmd()
    object NextTrack : Cmd()
    object PrevTrack : Cmd()
    object Battery : Cmd()
    object TimeNow : Cmd()
    object DateNow : Cmd()
    object WifiPanel : Cmd()
    object BluetoothPanel : Cmd()
    object DataPanel : Cmd()
    object AirplanePanel : Cmd()
    data class Dnd(val on: Boolean) : Cmd()
    object ShadeOpen : Cmd()
    object ShadeClose : Cmd()
    object Lock : Cmd()
    object Screenshot : Cmd()
    data class Alarm(val hour: Int, val minute: Int) : Cmd()
    data class Timer(val seconds: Int) : Cmd()
    object BrightnessPanel : Cmd()
    data class Navigate(val place: String) : Cmd()
    data class WhatsAppChat(val name: String) : Cmd()
    data class WhatsAppCall(val name: String) : Cmd()
    data class Email(val to: String, val subject: String) : Cmd()
    object SettingsPanel : Cmd()
    object None : Cmd()
}

object CommandParser {

    private val kwTorch = listOf("torch", "flash", "light", "batti", "flashlight", "torcha")
    private val kwOff = listOf("off", "band", "bnd", "bujhao", "bujha", "stop")

    private val kwShot = listOf("screenshot", "skrinshot", "skrinashota", "shot", "screen")
    private val kwLock = listOf("lock", "lok", "talaband")
    private val kwDnd = listOf("dnd", "disturb", "silent", "sailent")
    private val kwNotif = listOf("notification", "notifikeshan", "shade", "shaid")
    private val kwWifi = listOf("wifi")
    private val kwBt = listOf("bluetooth", "blutooth")
    private val kwData = listOf("data", "internet", "intarnet")
    private val kwAir = listOf("airplane", "aeroplane", "flight")

    private val kwVol = listOf("volume", "volyum", "bolyum", "awaz", "sound", "saund")
    private val kwUp = listOf("up", "badhao", "badha", "jyada", "zyada", "increase", "tez")
    private val kwDown = listOf("down", "kam", "ghatao", "ghata", "decrease", "dheere")
    private val kwMute = listOf("mute", "myut")

    private val kwPlay = listOf("play", "pause", "paus", "roko", "chalao")
    private val kwNext = listOf("next", "agla", "agli")
    private val kwPrev = listOf("previous", "pichla", "pichhla")

    private val kwBatt = listOf("battery", "baitari", "bateri", "charge")
    private val kwTime = listOf("time", "samay", "baje")
    private val kwDate = listOf("date", "tarikh", "tareekh")

    private val kwAlarm = listOf("alarm", "ilarm")
    private val kwTimer = listOf("timer", "taimer")

    private val kwYt = listOf("youtube", "yutub", "youtub")
    private val kwSearch = listOf("search", "khojo", "dhundo", "google")
    private val kwNav = listOf("navigate", "raasta", "rasta", "maps", "map")

    private val kwWa = listOf("whatsapp", "vatsapp", "watsapp", "whatsap")
    private val kwChat = listOf("chat", "chating")
    private val kwCall = listOf("call", "kol", "phone", "fon")
    private val kwMsg = listOf("message", "msg", "masij", "sandesh", "sms")
    private val kwSms = listOf("sms", "esemmes")
    private val kwEmail = listOf("email", "imeel")

    private val kwType = listOf("type", "taip", "likho", "likh", "likha")
    private val kwClick = listOf("click", "klik", "dabao", "daba", "tap")
    private val kwScroll = listOf("scroll", "skrol", "neeche", "niche", "upar", "uper")
    private val kwBack = listOf("back", "wapas", "vapas", "peeche", "piche")
    private val kwHome = listOf("home", "homa")
    private val kwRecents = listOf("recents", "recent")
    private val kwOpen = listOf("kholo", "khol", "khole", "open", "chalu", "kholiye")
    private val kwSettings = listOf("settings", "setting", "seting")

    private val conn = listOf(
        "ko", "ka", "ki", "ke", "se", "me", "mein", "pe", "par",
        "bhejo", "bhej", "send", "do", "karo", "kar", "de", "dijiye", "dijo",
        "please", "zara", "abhi", "jaldi", "the"
    )

    private val numWords = mapOf(
        "ek" to 1, "do" to 2, "teen" to 3, "char" to 4, "panch" to 5,
        "chhah" to 6, "chah" to 6, "che" to 6, "saat" to 7, "aath" to 8,
        "nau" to 9, "das" to 10, "gyarah" to 11, "barah" to 12,
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
        "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10
    )

    private fun match(word: String, kw: String): Boolean = Wake.fuzzy(word, kw)

    private fun isConn(word: String): Boolean = conn.any { it == word }

    fun parse(raw: String): Cmd {
        val rawW = raw.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (rawW.isEmpty()) return Cmd.None
        val w = rawW.map { Wake.normalize(it) }
        if (w.all { it.isBlank() }) return Cmd.None

        fun hasAny(kws: List<String>): Boolean = w.any { word -> kws.any { match(word, it) } }

        fun firstIdx(kws: List<String>): Int =
            w.indexOfFirst { word -> kws.any { match(word, it) } }

        /** Keyword aur connector hata kar bacha hua asli text. */
        fun payload(kws: List<String>): String {
            val out = mutableListOf<String>()
            for (i in w.indices) {
                val word = w[i]
                if (word.isBlank()) continue
                if (kws.any { match(word, it) }) continue
                if (isConn(word)) continue
                out.add(rawW[i])
            }
            return out.joinToString(" ").trim()
        }

        fun before(idx: Int): String {
            val out = mutableListOf<String>()
            for (i in 0 until idx) {
                if (w[i].isBlank()) continue
                if (isConn(w[i])) continue
                out.add(rawW[i])
            }
            return out.joinToString(" ").trim()
        }

        fun after(idx: Int, dropLeadingConn: Boolean = true): String {
            val out = mutableListOf<String>()
            var skipping = dropLeadingConn
            for (i in idx + 1 until w.size) {
                val word = w[i]
                if (word.isBlank()) continue
                if (skipping && isConn(word)) continue
                skipping = false
                out.add(rawW[i])
            }
            return out.joinToString(" ").trim()
        }

        fun numbersIn(): List<Int> = w.mapNotNull { word -> word.toIntOrNull() ?: numWords[word] }

        // 1. Alarm / Timer
        if (hasAny(kwAlarm)) {
            val n = numbersIn()
            if (n.isNotEmpty()) return Cmd.Alarm(n[0], n.getOrNull(1) ?: 0)
        }
        if (hasAny(kwTimer)) {
            val n = numbersIn().firstOrNull()
            if (n != null) {
                val unit = when {
                    hasAny(listOf("ghanta", "ghante", "hour", "hours")) -> 3600
                    hasAny(listOf("second", "seconds", "sekand")) -> 1
                    else -> 60
                }
                return Cmd.Timer(n * unit)
            }
        }

        // 2. Torch
        if (hasAny(kwTorch)) return Cmd.Torch(!hasAny(kwOff))

        // 3. Screenshot / Lock
        if (hasAny(kwShot)) return Cmd.Screenshot
        if (hasAny(kwLock)) return Cmd.Lock

        // 4. DND
        if (hasAny(kwDnd)) return Cmd.Dnd(!hasAny(kwOff))

        // 5. Notification shade
        if (hasAny(kwNotif)) {
            return if (hasAny(listOf("close", "band", "hatao", "hata", "clear"))) Cmd.ShadeClose
            else Cmd.ShadeOpen
        }

        // 6. Panels (Android seedha toggle nahi deta — panel khulta hai)
        if (hasAny(kwWifi)) return Cmd.WifiPanel
        if (hasAny(kwBt)) return Cmd.BluetoothPanel
        if (hasAny(kwAir)) return Cmd.AirplanePanel
        if (hasAny(kwData)) return Cmd.DataPanel

        // 7. Volume
        if (hasAny(kwVol)) {
            return when {
                hasAny(kwUp) -> Cmd.VolumeUp
                hasAny(kwDown) -> Cmd.VolumeDown
                hasAny(kwMute) -> Cmd.Mute
                else -> Cmd.VolumeUp
            }
        }
        if (hasAny(kwMute)) return Cmd.Mute

        // 8. Playback
        if (hasAny(kwNext)) return Cmd.NextTrack
        if (hasAny(kwPrev)) return Cmd.PrevTrack
        if (hasAny(kwPlay)) return Cmd.PlayPause

        // 9. Device info
        if (hasAny(kwBatt)) return Cmd.Battery
        if (hasAny(kwDate)) return Cmd.DateNow
        if (hasAny(kwTime)) return Cmd.TimeNow

        // 10. YouTube
        if (hasAny(kwYt)) {
            val q = payload(kwYt + kwSearch)
            if (q.isNotBlank()) return Cmd.YouTube(q)
        }

        // 11. Email
        if (hasAny(kwEmail)) {
            return Cmd.Email(payload(kwEmail), "")
        }

        // 12. WhatsApp — chat / call
        if (hasAny(kwWa)) {
            val idx = firstIdx(kwWa)
            val name = (before(idx) + " " + after(idx)).trim()
            if (hasAny(kwCall) && name.isNotBlank()) return Cmd.WhatsAppCall(name)
            if (hasAny(kwChat) && name.isNotBlank()) return Cmd.WhatsAppChat(name)
        }

        // 13. Message / SMS
        val mi = firstIdx(kwMsg)
        if (mi >= 0) {
            val name = before(mi)
            val body = after(mi)
            if (name.isNotBlank()) {
                return if (hasAny(kwSms)) Cmd.Sms(name, body) else Cmd.Message(name, body)
            }
        }

        // 14. Call / Dial
        val ci = firstIdx(kwCall)
        if (ci >= 0) {
            val name = (before(ci) + " " + after(ci)).trim()
            if (name.isNotBlank()) {
                val digits = name.filter { it.isDigit() }
                return if (digits.length >= 5 && digits.length >= name.replace(" ", "").length - 1)
                    Cmd.Dial(digits) else Cmd.Call(name)
            }
        }

        // 15. Navigate
        if (hasAny(kwNav)) {
            val place = payload(kwNav)
            if (place.isNotBlank()) return Cmd.Navigate(place)
        }

        // 16. Type
        val ti = firstIdx(kwType)
        if (ti >= 0) {
            val body = after(ti)
            if (body.isNotBlank()) return Cmd.Type(body)
        }

        // 17. Click
        val ki = firstIdx(kwClick)
        if (ki >= 0) {
            val target = (before(ki) + " " + after(ki)).trim()
            if (target.isNotBlank()) return Cmd.Click(target)
        }

        // 18. Scroll
        if (hasAny(kwScroll)) {
            val up = hasAny(listOf("upar", "uper", "up"))
            return Cmd.Scroll(!up)
        }

        // 19. Navigation keys
        if (hasAny(kwBack)) return Cmd.Back
        if (hasAny(kwHome)) return Cmd.Home
        if (hasAny(kwRecents)) return Cmd.Recents

        // 20. Settings panel
        if (hasAny(kwSettings)) return Cmd.SettingsPanel

        // 21. App kholna (fuzzy — "opana" = "open"). Search se pehle, kyunki "kholo" aam hai.
        if (hasAny(kwOpen)) {
            val name = payload(kwOpen)
            if (name.isNotBlank()) return Cmd.OpenApp(name)
        }

        // 22. Google search
        if (hasAny(kwSearch)) {
            val q = payload(kwSearch)
            if (q.isNotBlank()) return Cmd.Search(q)
        }

        return Cmd.None
    }
}
