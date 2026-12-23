package com.meki.voice

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings

/** Har command ka implementation. Jawab Latin string me — wahi screen ke log me jaata hai. */
object Executor {

    fun execute(ctx: Context, cmd: Cmd): String {
        return try {
            when (cmd) {

                is Cmd.OpenApp -> {
                    val pkg = AppFinder.find(ctx, cmd.name)
                    when {
                        pkg == null -> "App nahi mila: " + cmd.name
                        AppFinder.launch(ctx, pkg) -> "Khol diya: " + cmd.name
                        else -> "Khol nahi paya: " + cmd.name
                    }
                }

                is Cmd.Torch ->
                    if (Torch.set(ctx, cmd.on)) (if (cmd.on) "Torch on" else "Torch off")
                    else "Torch nahi chala"

                Cmd.Back -> if (acc()?.back() == true) "Back" else noAcc()
                Cmd.Home -> if (acc()?.home() == true) "Home" else noAcc()
                Cmd.Recents -> if (acc()?.recents() == true) "Recents" else noAcc()

                is Cmd.Type -> {
                    val s = acc() ?: return noAcc()
                    if (s.typeText(cmd.text)) "Type kar diya" else "Type nahi hua"
                }

                is Cmd.Click -> {
                    val s = acc() ?: return noAcc()
                    if (s.clickText(cmd.text)) "Click: " + cmd.text else "Screen par nahi mila: " + cmd.text
                }

                is Cmd.Scroll -> {
                    val s = acc() ?: return noAcc()
                    if (s.scroll(cmd.forward)) (if (cmd.forward) "Scroll neeche" else "Scroll upar")
                    else "Scroll nahi hua"
                }

                is Cmd.Call -> {
                    val hit = Contacts.find(ctx, cmd.name)
                    if (hit == null) {
                        "Contact nahi mila: " + cmd.name
                    } else {
                        val uri = Uri.parse("tel:" + hit.number.replace(" ", ""))
                        val i = Intent(Intent.ACTION_CALL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            ctx.startActivity(i)
                            "Call: " + hit.name
                        } catch (e: SecurityException) {
                            val d = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(d)
                            "Dial: " + hit.name
                        }
                    }
                }

                is Cmd.Dial -> {
                    val i = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + cmd.number))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(i)
                    "Dial: " + cmd.number
                }

                is Cmd.Message -> {
                    val hit = Contacts.find(ctx, cmd.name)
                    if (hit == null) {
                        "Contact nahi mila: " + cmd.name
                    } else {
                        val last10 = hit.number.filter { it.isDigit() }.takeLast(10)
                        val uri = Uri.parse(
                            "https://wa.me/91" + last10 + "?text=" + Uri.encode(cmd.body)
                        )
                        val wa = Intent(Intent.ACTION_VIEW, uri)
                        wa.setPackage("com.whatsapp")
                        wa.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            ctx.startActivity(wa)
                            "WhatsApp message: " + hit.name
                        } catch (e: Exception) {
                            val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + hit.number))
                            sms.putExtra("sms_body", cmd.body)
                            sms.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            try {
                                ctx.startActivity(sms)
                                "SMS: " + hit.name
                            } catch (e2: Exception) {
                                "Message nahi bhej paya"
                            }
                        }
                    }
                }

                is Cmd.Sms -> {
                    val hit = Contacts.find(ctx, cmd.name)
                    if (hit == null) {
                        "Contact nahi mila: " + cmd.name
                    } else {
                        val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + hit.number))
                        sms.putExtra("sms_body", cmd.body)
                        sms.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(sms)
                        "SMS: " + hit.name
                    }
                }

                is Cmd.Search -> {
                    val uri = Uri.parse("https://www.google.com/search?q=" + Uri.encode(cmd.query))
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    "Search: " + cmd.query
                }

                is Cmd.YouTube -> {
                    val uri = Uri.parse(
                        "https://www.youtube.com/results?search_query=" + Uri.encode(cmd.query)
                    )
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    "YouTube: " + cmd.query
                }

                Cmd.VolumeUp -> if (Device.volumeUp(ctx)) "Volume up" else "Volume nahi badha"
                Cmd.VolumeDown -> if (Device.volumeDown(ctx)) "Volume down" else "Volume nahi ghata"
                Cmd.Mute -> if (Device.mute(ctx)) "Mute" else "Mute nahi hua"
                Cmd.Unmute -> if (Device.unmute(ctx)) "Unmute" else "Unmute nahi hua"
                Cmd.PlayPause -> if (Device.playPause(ctx)) "Play/Pause" else "Media key nahi chali"
                Cmd.NextTrack -> if (Device.next(ctx)) "Next track" else "Next nahi hua"
                Cmd.PrevTrack -> if (Device.prev(ctx)) "Previous track" else "Previous nahi hua"

                Cmd.Battery -> {
                    val b = Device.battery(ctx)
                    if (b < 0) "Battery padh nahi paya" else "Battery: " + b + "%"
                }

                Cmd.TimeNow -> "Time: " + Device.time()
                Cmd.DateNow -> "Date: " + Device.date()

                Cmd.WifiPanel -> panel(ctx, Settings.ACTION_WIFI_SETTINGS, "WiFi panel")
                Cmd.BluetoothPanel -> panel(ctx, Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth panel")
                Cmd.DataPanel -> panel(ctx, Settings.ACTION_DATA_ROAMING_SETTINGS, "Data panel")
                Cmd.AirplanePanel -> panel(ctx, Settings.ACTION_AIRPLANE_MODE_SETTINGS, "Airplane panel")
                Cmd.BrightnessPanel -> panel(ctx, Settings.ACTION_DISPLAY_SETTINGS, "Brightness panel")
                Cmd.SettingsPanel -> panel(ctx, Settings.ACTION_SETTINGS, "Settings")

                is Cmd.Dnd -> {
                    val s = acc() ?: return noAcc()
                    if (s.setDnd(cmd.on)) (if (cmd.on) "DND on" else "DND off")
                    else {
                        s.shadeOpen()
                        "DND permission nahi hai — panel khol diya"
                    }
                }

                Cmd.ShadeOpen -> if (acc()?.shadeOpen() == true) "Notification shade" else noAcc()
                Cmd.ShadeClose -> if (acc()?.shadeClose() == true) "Shade band" else noAcc()
                Cmd.Lock -> if (acc()?.lockScreen() == true) "Screen lock" else "Lock nahi hua (Android 9+)"
                Cmd.Screenshot -> if (acc()?.screenshot() == true) "Screenshot liya" else "Screenshot nahi hua"

                is Cmd.Alarm -> {
                    val i = Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, cmd.hour)
                        .putExtra(AlarmClock.EXTRA_MINUTES, cmd.minute)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(i)
                    "Alarm: " + cmd.hour + ":" + String.format("%02d", cmd.minute)
                }

                is Cmd.Timer -> {
                    val i = Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, cmd.seconds)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(i)
                    "Timer: " + cmd.seconds + " sec"
                }

                is Cmd.Navigate -> {
                    val uri = Uri.parse("geo:0,0?q=" + Uri.encode(cmd.place))
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    "Navigate: " + cmd.place
                }

                is Cmd.WhatsAppChat -> {
                    val hit = Contacts.find(ctx, cmd.name)
                    if (hit == null) {
                        "Contact nahi mila: " + cmd.name
                    } else {
                        val last10 = hit.number.filter { it.isDigit() }.takeLast(10)
                        val wa = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/91" + last10))
                        wa.setPackage("com.whatsapp")
                        wa.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(wa)
                        "WhatsApp chat: " + hit.name
                    }
                }

                is Cmd.WhatsAppCall -> {
                    val hit = Contacts.find(ctx, cmd.name)
                    if (hit == null) {
                        "Contact nahi mila: " + cmd.name
                    } else {
                        val last10 = hit.number.filter { it.isDigit() }.takeLast(10)
                        val wa = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://wa.me/91" + last10 + "?call=1")
                        )
                        wa.setPackage("com.whatsapp")
                        wa.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            ctx.startActivity(wa)
                            "WhatsApp call: " + hit.name
                        } catch (e: Exception) {
                            val uri = Uri.parse("tel:" + hit.number.replace(" ", ""))
                            ctx.startActivity(
                                Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                            "Dial: " + hit.name
                        }
                    }
                }

                is Cmd.Email -> {
                    val to = if (cmd.to.contains("@")) cmd.to else ""
                    val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + to))
                    if (cmd.subject.isNotBlank()) i.putExtra(Intent.EXTRA_SUBJECT, cmd.subject)
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(i)
                    "Email khol diya"
                }

                Cmd.None -> "Samajh nahi aaya"
            }
        } catch (e: Exception) {
            "Error: " + (e.message ?: "unknown")
        }
    }

    private fun acc(): MekiAccessibilityService? = MekiAccessibilityService.instance

    private fun noAcc(): String = "Accessibility on nahi hai"

    private fun panel(ctx: Context, action: String, label: String): String {
        return try {
            ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            label
        } catch (e: Exception) {
            label + " nahi khula"
        }
    }
}
