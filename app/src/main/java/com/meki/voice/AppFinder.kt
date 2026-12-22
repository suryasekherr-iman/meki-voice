package com.meki.voice

import android.content.Context
import android.content.Intent

/** App dhoondhna: pehle alias, phir label ka fuzzy match. */
object AppFinder {

    private val alias = mapOf(
        "whatsapp" to "com.whatsapp",
        "watsapp" to "com.whatsapp",
        "vatsapp" to "com.whatsapp",
        "youtube" to "com.google.android.youtube",
        "yutub" to "com.google.android.youtube",
        "chrome" to "com.android.chrome",
        "krom" to "com.android.chrome",
        "camera" to "com.android.camera",
        "kamera" to "com.android.camera",
        "gallery" to "com.google.android.apps.photos",
        "photos" to "com.google.android.apps.photos",
        "settings" to "com.android.settings",
        "setings" to "com.android.settings",
        "phone" to "com.google.android.dialer",
        "dialer" to "com.google.android.dialer",
        "contacts" to "com.google.android.contacts",
        "gmail" to "com.google.android.gm",
        "maps" to "com.google.android.apps.maps",
        "map" to "com.google.android.apps.maps",
        "instagram" to "com.instagram.android",
        "insta" to "com.instagram.android",
        "facebook" to "com.facebook.katana",
        "telegram" to "org.telegram.messenger",
        "paytm" to "net.one97.paytm",
        "phonepe" to "com.phonepe.app",
        "gpay" to "com.google.android.apps.nbu.paisa.user",
        "spotify" to "com.spotify.music",
        "calculator" to "com.google.android.calculator",
        "clock" to "com.google.android.deskclock",
        "calendar" to "com.google.android.calendar",
        "files" to "com.google.android.documentsui",
        "messages" to "com.google.android.apps.messaging",
        "sms" to "com.google.android.apps.messaging",
        "playstore" to "com.android.vending",
        "play" to "com.android.vending"
    )

    fun find(ctx: Context, spoken: String): String? {
        val q = Wake.normalize(spoken).replace(" ", "")
        if (q.isBlank()) return null

        alias[q]?.let { return it }

        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = try {
            pm.queryIntentActivities(intent, 0)
        } catch (e: Exception) {
            emptyList()
        }

        var bestPkg: String? = null
        var bestScore = 0.0

        for (ri in apps) {
            val pkg = ri.activityInfo.packageName
            val label = try {
                ri.loadLabel(pm).toString()
            } catch (e: Exception) {
                continue
            }
            val ln = Wake.normalize(label).replace(" ", "")
            if (ln.isBlank()) continue

            if (ln == q) return pkg

            var score = 0.0
            if (ln.startsWith(q)) score = 0.9 - (ln.length - q.length) * 0.01
            else if (ln.contains(q)) score = 0.75 - (ln.length - q.length) * 0.01
            else if (q.contains(ln)) score = 0.7
            else if (Wake.fuzzy(ln, q)) score = 0.6

            if (score > bestScore) {
                bestScore = score
                bestPkg = pkg
            }
        }
        return if (bestScore >= 0.6) bestPkg else null
    }

    fun launch(ctx: Context, pkg: String): Boolean {
        return try {
            val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            true
        } catch (e: Exception) {
            false
        }
    }
}
