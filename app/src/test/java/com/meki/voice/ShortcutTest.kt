package com.meki.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v2.5 shortcuts ke 10 test. */
class ShortcutTest {

    private val office = Shortcut(
        "office mode",
        listOf("youtube kholo", "volume kam karo")
    )

    @Test
    fun encodeDecodeRoundTrip() {
        val list = listOf(office, Shortcut("ghar", listOf("torch on karo")))
        assertEquals(list, ShortcutStore.decode(ShortcutStore.encode(list)))
    }

    @Test
    fun decodeEmptyIsEmpty() {
        assertTrue(ShortcutStore.decode("").isEmpty())
    }

    @Test
    fun stepsBacheRehteHain() {
        val back = ShortcutStore.decode(ShortcutStore.encode(listOf(office)))
        assertEquals(2, back[0].steps.size)
        assertEquals("youtube kholo", back[0].steps[0])
        assertEquals("volume kam karo", back[0].steps[1])
    }

    @Test
    fun teachNameBasic() {
        assertEquals("office mode", ShortcutStore.teachName("shortcut banao office mode"))
    }

    @Test
    fun teachNameNaya() {
        assertEquals("ghar", ShortcutStore.teachName("naya shortcut banao ghar"))
    }

    @Test
    fun teachNameNotACommand() {
        assertNull(ShortcutStore.teachName("whatsapp kholo"))
    }

    @Test
    fun deleteNameBasic() {
        assertEquals("office mode", ShortcutStore.deleteName("shortcut hatao office mode"))
    }

    @Test
    fun findExact() {
        assertEquals(office, ShortcutStore.find(listOf(office), "office mode"))
    }

    @Test
    fun findFuzzy() {
        assertEquals(office, ShortcutStore.find(listOf(office), "ofice mode"))
    }

    @Test
    fun stopAndCancelDetect() {
        assertTrue(ShortcutStore.isStop("bas"))
        assertTrue(ShortcutStore.isStop("bas karo"))
        assertTrue(ShortcutStore.isCancel("cancel"))
    }
}
