package com.gimas.todo

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.ServiceCompat

/** Memutar nada dering berulang + getar sampai pengguna menanggapi atau waktu habis. */
class AlarmService : Service() {
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var currentId = -1L
    private var timedOut = false
    private var volume = 0.2f

    private val rise = object : Runnable {
        override fun run() {
            volume = (volume + 0.1f).coerceAtMost(1f)
            player?.setVolume(volume, volume)
            if (volume < 1f) handler.postDelayed(this, 2000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra(Scheduler.EXTRA_ID, -1L) ?: -1L
        val t = TaskStore.get(this, id) ?: Task(id, "Alarm", "", System.currentTimeMillis())

        Notifier.ensureChannels(this)
        if (currentId != -1L && currentId != id) {
            TaskStore.get(this, currentId)?.let { Notifier.showMissed(this, it) }
        }
        currentId = id

        ServiceCompat.startForeground(
            this, Notifier.ALARM_NOTIF_ID, Notifier.buildAlarm(this, t),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )

        handler.removeCallbacksAndMessages(null)
        timedOut = false
        startSound(t)
        startVibration()
        handler.postDelayed({ timedOut = true; stopSelf() }, Prefs.durationMin(this) * 60_000L)
        return START_NOT_STICKY
    }

    private fun startSound(t: Task) {
        stopSound()
        val candidates = listOf(
            Prefs.resolveRingtone(this, t),
            Prefs.defaultAlarmUri(this),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        )
        for (uri in candidates) {
            var mp: MediaPlayer? = null
            try {
                mp = MediaPlayer()
                mp.setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
                )
                mp.setDataSource(applicationContext, uri)
                mp.isLooping = true
                mp.prepare()
                if (Prefs.rising(this)) {
                    volume = 0.2f
                    mp.setVolume(volume, volume)
                    handler.postDelayed(rise, 1500)
                } else {
                    mp.setVolume(1f, 1f)
                }
                mp.start()
                player = mp
                return
            } catch (e: Exception) {
                try { mp?.release() } catch (_: Exception) {}
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun startVibration() {
        if (!Prefs.vibrate(this)) return
        try {
            val v = getSystemService(Vibrator::class.java) ?: return
            vibrator = v
            val effect = VibrationEffect.createWaveform(longArrayOf(0, 700, 500, 700, 900), 0)
            v.vibrate(
                effect,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            )
        } catch (_: Exception) {}
    }

    private fun stopSound() {
        player?.let {
            try { it.stop() } catch (_: Exception) {}
            try { it.release() } catch (_: Exception) {}
        }
        player = null
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopSound()
        try { vibrator?.cancel() } catch (_: Exception) {}
        if (timedOut && currentId != -1L) {
            TaskStore.get(this, currentId)?.let { Notifier.showMissed(this, it) }
        }
        super.onDestroy()
    }
}
