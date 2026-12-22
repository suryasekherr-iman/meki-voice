package com.meki.voice

import android.content.Context
import android.provider.ContactsContract

object Contacts {

    data class Hit(val name: String, val number: String)

    fun find(ctx: Context, query: String): Hit? {
        val q = Wake.normalize(query)
        if (q.isBlank()) return null

        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val proj = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        var loose: Hit? = null
        try {
            ctx.contentResolver.query(uri, proj, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(0) ?: continue
                    val number = c.getString(1) ?: continue
                    if (number.isBlank()) continue
                    val nn = Wake.normalize(name)
                    if (nn.isBlank()) continue

                    if (nn == q) return Hit(name, number)

                    val firstWord = nn.split(' ').firstOrNull() ?: nn
                    if (loose == null && Wake.fuzzy(firstWord, q)) loose = Hit(name, number)
                    if (loose == null && nn.contains(q)) loose = Hit(name, number)
                }
            }
        } catch (e: Exception) {
            return null
        }
        return loose
    }
}
