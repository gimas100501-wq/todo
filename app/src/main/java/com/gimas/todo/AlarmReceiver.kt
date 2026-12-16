package com.gimas.todo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getLongExtra(Scheduler.EXTRA_ID, -1L)
        val snooze = i.getBooleanExtra(Scheduler.EXTRA_SNOOZE, false)
        val t = TaskStore.get(c, id) ?: return
        if (t.done) return

        Notifier.ensureChannels(c)
        try {
            ContextCompat.startForegroundService(
                c, Intent(c, AlarmService::class.java).putExtra(Scheduler.EXTRA_ID, id)
            )
        } catch (e: Exception) {
            Notifier.showFallback(c, t)
        }

        if (t.category == Task.TEST) {
            t.done = true
            TaskStore.upsert(c, t)
        } else if (!snooze && t.repeat != 0) {
            t.timeMillis = Scheduler.nextOccurrence(t, System.currentTimeMillis())
            TaskStore.upsert(c, t)
            Scheduler.schedule(c, t)
        }
    }
}
