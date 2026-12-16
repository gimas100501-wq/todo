package com.gimas.todo

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Notifier {
    const val ALARM_NOTIF_ID = 1001
    private const val CH_ALARM = "todo_alarm_v2"
    private const val CH_FALLBACK = "todo_alarm_fallback"
    private const val CH_MISSED = "todo_missed"
    private const val ACCENT = 0xFF7B5546.toInt()

    fun ensureChannels(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.deleteNotificationChannel("todo_alarm_v1")

        if (nm.getNotificationChannel(CH_ALARM) == null) {
            val ch = NotificationChannel(CH_ALARM, "Alarm sedang berbunyi", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Notifikasi saat alarm tugas berbunyi (suara diatur di dalam aplikasi)"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
        if (nm.getNotificationChannel(CH_FALLBACK) == null) {
            val ch = NotificationChannel(CH_FALLBACK, "Alarm cadangan", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                )
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 400, 600, 400, 600)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
        if (nm.getNotificationChannel(CH_MISSED) == null) {
            val ch = NotificationChannel(CH_MISSED, "Tugas terlewat", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Pemberitahuan tugas yang alarmnya tidak sempat kamu tanggapi"
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun openPi(c: Context, t: Task): PendingIntent {
        val open = Intent(c, AlarmActivity::class.java)
            .putExtra(Scheduler.EXTRA_ID, t.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            c, t.id.hashCode(), open,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun actionPi(c: Context, t: Task, action: String, salt: Int): PendingIntent {
        val i = Intent(c, AlarmActionReceiver::class.java).setAction(action)
            .putExtra(Scheduler.EXTRA_ID, t.id)
        return PendingIntent.getBroadcast(
            c, t.id.hashCode() * 7 + salt, i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun base(c: Context, t: Task, channel: String): NotificationCompat.Builder {
        val pi = openPi(c, t)
        return NotificationCompat.Builder(c, channel)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setColor(ACCENT)
            .setContentTitle(t.title)
            .setContentText(if (t.note.isBlank()) "Waktunya! Ketuk untuk membuka" else t.note)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .addAction(0, "Selesai", actionPi(c, t, AlarmActions.ACTION_DONE, 1))
            .addAction(0, "Tunda ${Prefs.snoozeMin(c)} mnt", actionPi(c, t, AlarmActions.ACTION_SNOOZE, 2))
    }

    /** Notifikasi untuk foreground service alarm (suara diputar oleh service). */
    fun buildAlarm(c: Context, t: Task): Notification =
        base(c, t, CH_ALARM).setOngoing(true).build()

    /** Cadangan jika service tidak bisa dimulai: bunyi lewat channel notifikasi. */
    @SuppressLint("MissingPermission")
    fun showFallback(c: Context, t: Task) {
        ensureChannels(c)
        val n = base(c, t, CH_FALLBACK).setAutoCancel(true).setTimeoutAfter(120_000).build()
        n.flags = n.flags or Notification.FLAG_INSISTENT
        NotificationManagerCompat.from(c).notify(t.id.hashCode(), n)
    }

    @SuppressLint("MissingPermission")
    fun showMissed(c: Context, t: Task) {
        ensureChannels(c)
        val open = PendingIntent.getActivity(
            c, 1, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val time = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date())
        val n = NotificationCompat.Builder(c, CH_MISSED)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setColor(ACCENT)
            .setContentTitle("Terlewat: ${t.title}")
            .setContentText("Alarm pukul $time belum ditanggapi")
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(c).notify(t.id.hashCode(), n)
    }

    fun cancel(c: Context, id: Long) {
        NotificationManagerCompat.from(c).cancel(id.hashCode())
    }
}
