package com.meki.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mixed-language + transliteration ke 8 test. */
class MixedLangTest {

    @Test
    fun devanagariWakeToLatin() {
        assertEquals("meki", Wake.normalize("\u092E\u0947\u0915\u0940"))
    }

    @Test
    fun bengaliWakeToLatin() {
        assertEquals("meki", Wake.normalize("\u09AE\u09C7\u0995\u09BF"))
    }

    @Test
    fun bengaliOpenWord() {
        // inherent "a" word ke aakhir me nahi aata
        assertEquals("open", Wake.normalize("\u0993\u09AA\u09C7\u09A8"))
    }

    @Test
    fun fuzzySkeletonMatch() {
        assertTrue(Wake.fuzzy("opana", "open"))
    }

    @Test
    fun wakeCutLatin() {
        assertEquals("whatsapp kholo", Wake.cutAfterWake("meki whatsapp kholo", "meki"))
    }

    @Test
    fun wakeCutDevanagari() {
        val rest = Wake.cutAfterWake("\u092E\u0947\u0915\u0940 \u0935\u094D\u0939\u093E\u091F\u094D\u0938\u090F\u092A \u0916\u094B\u0932\u094B", "\u092E\u0947\u0915\u0940")
        assertNotNull(rest)
        assertTrue(rest!!.endsWith("kholo"))
    }

    @Test
    fun noWakeReturnsNull() {
        assertNull(Wake.cutAfterWake("whatsapp kholo", "meki"))
    }

    @Test
    fun mixedSentenceParses() {
        assertEquals(Cmd.Torch(true), CommandParser.parse("meki torch on karo"))
    }
}
