package com.meki.voice

import org.junit.Assert.assertEquals
import org.junit.Test

/** Parser ke 14 test. */
class ParserTest {

    @Test
    fun openAppExact() {
        assertEquals(Cmd.OpenApp("whatsapp"), CommandParser.parse("whatsapp kholo"))
    }

    @Test
    fun openAppFuzzy() {
        // "opana" vowel-skeleton se "open" ban jata hai
        assertEquals(Cmd.OpenApp("whatsapp"), CommandParser.parse("whatsapp opana"))
    }

    @Test
    fun torchOnDevanagari() {
        assertEquals(Cmd.Torch(true), CommandParser.parse("\u091F\u0949\u0930\u094D\u091A \u091A\u093E\u0932\u0942 \u0915\u0930\u094B"))
    }

    @Test
    fun callContact() {
        assertEquals(Cmd.Call("ramesh"), CommandParser.parse("ramesh ko call karo"))
    }

    @Test
    fun whatsappMessage() {
        assertEquals(
            Cmd.Message("ramesh", "main aa raha hoon"),
            CommandParser.parse("ramesh ko message bhejo main aa raha hoon")
        )
    }

    @Test
    fun youtubeSearch() {
        assertEquals(Cmd.YouTube("cricket"), CommandParser.parse("youtube pe cricket search karo"))
    }

    @Test
    fun typeText() {
        assertEquals(Cmd.Type("1234"), CommandParser.parse("type karo 1234"))
    }

    @Test
    fun scrollDown() {
        assertEquals(Cmd.Scroll(true), CommandParser.parse("neeche scroll karo"))
    }

    @Test
    fun backCommand() {
        assertEquals(Cmd.Back, CommandParser.parse("back jao"))
    }

    @Test
    fun batteryStatus() {
        assertEquals(Cmd.Battery, CommandParser.parse("battery kitni hai"))
    }

    @Test
    fun volumeUp() {
        assertEquals(Cmd.VolumeUp, CommandParser.parse("volume badhao"))
    }

    @Test
    fun lockPhone() {
        assertEquals(Cmd.Lock, CommandParser.parse("phone lock karo"))
    }

    @Test
    fun alarmAtSix() {
        assertEquals(Cmd.Alarm(6, 0), CommandParser.parse("alarm lagao 6 baje"))
    }

    @Test
    fun timerFiveMinutes() {
        assertEquals(Cmd.Timer(300), CommandParser.parse("5 minute ka timer lagao"))
    }
}
