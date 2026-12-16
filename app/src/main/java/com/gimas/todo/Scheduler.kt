package com.gimas.todo

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object Scheduler {
    const val EXTRA_ID = "task_id"
    const val EXTRA_SNOOZE = "snooze"

    private fun pi(c: Context, id: Long, snooze: Boolean): PendingIntent {
        val i = Intent(c, AlarmReceiver::class.java)
            .putExtra(EXTRA_ID, id).putExtra(EXTRA_SNOOZE, snooze)
        val code = if (snooze) id.hashCode() xor 0x5A5A5A else id.hashCode()
        return PendingIntent.getBroadcast(
            c, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    fun schedule(c: Context, t: Task) {
        cancel(c, t.id)
        if (t.done || t.timeMillis <= System.currentTimeMillis()) return
        setAt(c, t.id, t.timeMillis, false)
    }

    fun setAt(c: Context, id: Long, time: Long, snooze: Boolean) {
        val am = c.getSystemService(AlarmManager::class.java)
        val show = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        am.setAlarmClock(AlarmManager.AlarmClockInfo(time, show), pi(c, id, snooze))
    }

    fun cancel(c: Context, id: Long) {
        val am = c.getSystemService(AlarmManager::class.java)
        am.cancel(pi(c, id, false))
        am.cancel(pi(c, id, true))
    }

    /** Waktu berikutnya (setelah [after]) untuk tugas berulang. */
    fun nextOccurrence(t: Task, after: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = t.timeMillis }
        val field = if (t.repeat == 2) Calendar.WEEK_OF_YEAR else Calendar.DAY_OF_YEAR
        while (cal.timeInMillis <= after) cal.add(field, 1)
        return cal.timeInMillis
    }

    fun rescheduleAll(c: Context) {
        val list = TaskStore.all(c)
        val now = System.currentTimeMillis()
        var changed = false
        list.forEach { t ->
            if (!t.done && t.repeat != 0 && t.timeMillis <= now) {
                t.timeMillis = nextOccurrence(t, now); changed = true
            }
            schedule(c, t)
        }
        if (changed) TaskStore.saveAll(c, list)
    }
}
