package com.gimas.todo

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun theme(c: Context) = sp(c).getInt("theme", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    fun setTheme(c: Context, v: Int) = sp(c).edit().putInt("theme", v).apply()

    fun ringtone(c: Context): String? = sp(c).getString("ringtone", null)
    fun setRingtone(c: Context, v: String?) = sp(c).edit().putString("ringtone", v).apply()

    fun snoozeMin(c: Context) = sp(c).getInt("snooze", 10)
    fun setSnoozeMin(c: Context, v: Int) = sp(c).edit().putInt("snooze", v).apply()

    fun durationMin(c: Context) = sp(c).getInt("duration", 2)
    fun setDurationMin(c: Context, v: Int) = sp(c).edit().putInt("duration", v).apply()

    fun vibrate(c: Context) = sp(c).getBoolean("vibrate", true)
    fun setVibrate(c: Context, v: Boolean) = sp(c).edit().putBoolean("vibrate", v).apply()

    fun rising(c: Context) = sp(c).getBoolean("rising", true)
    fun setRising(c: Context, v: Boolean) = sp(c).edit().putBoolean("rising", v).apply()

    fun defaultAlarmUri(c: Context): Uri = try {
        RingtoneManager.getActualDefaultRingtoneUri(c, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    } catch (e: Exception) {
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    }

    fun resolveRingtone(c: Context, t: Task?): Uri {
        val s = t?.ringtone ?: ringtone(c)
        return if (!s.isNullOrBlank()) Uri.parse(s) else defaultAlarmUri(c)
    }
}
