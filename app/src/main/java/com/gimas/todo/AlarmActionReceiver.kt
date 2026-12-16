package com.gimas.todo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getLongExtra(Scheduler.EXTRA_ID, -1L)
        val t = TaskStore.get(c, id)
        if (t == null) { AlarmActions.stopRinging(c, id); return }
        when (i.action) {
            AlarmActions.ACTION_DONE -> AlarmActions.done(c, t)
            AlarmActions.ACTION_SNOOZE -> AlarmActions.snooze(c, t)
        }
    }
}
