package com.meki.voice

import android.content.Context
import android.media.AudioManager
import android.os.BatteryManager
import android.view.KeyEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Volume, media keys, battery, time, date. */
object Device {

    private fun am(ctx: Context): AudioManager =
        ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun volumeUp(ctx: Context): Boolean = try {
        am(ctx).adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
        true
    } catch (e: Exception) {
        false
    }

    fun volumeDown(ctx: Context): Boolean = try {
        am(ctx).adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
        true
    } catch (e: Exception) {
        false
    }

    fun mute(ctx: Context): Boolean = try {
        am(ctx).adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
        true
    } catch (e: Exception) {
        false
    }

    fun unmute(ctx: Context): Boolean = try {
        am(ctx).adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI)
        true
    } catch (e: Exception) {
        false
    }

    private fun key(ctx: Context, code: Int): Boolean = try {
        val a = am(ctx)
        a.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        a.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        true
    } catch (e: Exception) {
        false
    }

    fun playPause(ctx: Context): Boolean = key(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun next(ctx: Context): Boolean = key(ctx, KeyEvent.KEYCODE_MEDIA_NEXT)
    fun prev(ctx: Context): Boolean = key(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    fun battery(ctx: Context): Int = try {
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    } catch (e: Exception) {
        -1
    }

    fun time(): String = SimpleDateFormat("hh:mm a", Locale.US).format(Date())

    fun date(): String = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date())
}
