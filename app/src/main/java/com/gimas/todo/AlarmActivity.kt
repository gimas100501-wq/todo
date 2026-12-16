package com.gimas.todo

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Popup kotak besar yang muncul di atas layar home / aplikasi lain. */
class AlarmActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alarm)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val id = intent.getLongExtra(Scheduler.EXTRA_ID, -1L)
                AlarmActions.stopRinging(this@AlarmActivity, id)
                finish()
            }
        })
        bind(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        bind(intent)
    }

    private fun bind(i: Intent) {
        val id = i.getLongExtra(Scheduler.EXTRA_ID, -1L)
        val t = TaskStore.get(this, id)
        if (t == null) { AlarmActions.stopRinging(this, id); finish(); return }

        findViewById<TextView>(R.id.tvCategory).text =
            (if (t.priority == 1) "★ " else "") + t.category
        findViewById<TextView>(R.id.tvTime).text =
            SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date())
        findViewById<TextView>(R.id.tvTitle).text = t.title
        findViewById<TextView>(R.id.tvNote).apply {
            text = t.note
            visibility = if (t.note.isBlank()) View.GONE else View.VISIBLE
        }

        val btnOpen = findViewById<Button>(R.id.btnOpen)
        if (t.hasLink()) {
            btnOpen.visibility = View.VISIBLE
            btnOpen.text = "Buka " + if (!t.linkPackage.isNullOrBlank())
                Links.appLabel(this, t.linkPackage!!) else "tautan"
            btnOpen.setOnClickListener {
                AlarmActions.stopRinging(this, t.id)
                Links.open(this, t)
                finish()
            }
        } else btnOpen.visibility = View.GONE

        findViewById<Button>(R.id.btnDone).setOnClickListener {
            AlarmActions.done(this, t); finish()
        }
        findViewById<Button>(R.id.btnSnooze).apply {
            text = "Tunda ${Prefs.snoozeMin(this@AlarmActivity)} mnt"
            setOnClickListener { AlarmActions.snooze(this@AlarmActivity, t); finish() }
        }
        findViewById<Button>(R.id.btnClose).setOnClickListener {
            AlarmActions.stopRinging(this, t.id); finish()
        }
    }
}
