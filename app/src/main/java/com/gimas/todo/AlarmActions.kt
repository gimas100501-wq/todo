package com.gimas.todo

import android.content.Context
import android.content.Intent

object AlarmActions {
    const val ACTION_DONE = "com.gimas.todo.ACTION_DONE"
    const val ACTION_SNOOZE = "com.gimas.todo.ACTION_SNOOZE"

    /** Hentikan suara/getar dan tutup notifikasi alarm. */
    fun stopRinging(c: Context, id: Long) {
        c.stopService(Intent(c, AlarmService::class.java))
        Notifier.cancel(c, id)
    }

    fun done(c: Context, t: Task) {
        if (t.repeat == 0) {
            t.done = true
            TaskStore.upsert(c, t)
            Scheduler.cancel(c, t.id)
        }
        stopRinging(c, t.id)
    }

    fun snooze(c: Context, t: Task) {
        Scheduler.setAt(c, t.id, System.currentTimeMillis() + Prefs.snoozeMin(c) * 60_000L, true)
        stopRinging(c, t.id)
    }
}
