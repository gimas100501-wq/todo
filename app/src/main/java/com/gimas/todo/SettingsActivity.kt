package com.gimas.todo

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationManagerCompat
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsActivity : AppCompatActivity() {
    private lateinit var tvRingtone: TextView
    private val snoozeOptions = listOf(5, 10, 15, 30)
    private val durationOptions = listOf(1, 2, 5, 10)

    private val ringtone = RingtoneHelper(this) { uri ->
        Prefs.setRingtone(this, uri); updateRingtone()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        // ---- tema ----
        val toggle = findViewById<MaterialButtonToggleGroup>(R.id.toggleTheme)
        toggle.check(
            when (Prefs.theme(this)) {
                AppCompatDelegate.MODE_NIGHT_NO -> R.id.btnThemeLight
                AppCompatDelegate.MODE_NIGHT_YES -> R.id.btnThemeDark
                else -> R.id.btnThemeSystem
            }
        )
        toggle.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            val mode = when (id) {
                R.id.btnThemeLight -> AppCompatDelegate.MODE_NIGHT_NO
                R.id.btnThemeDark -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            if (mode != Prefs.theme(this)) {
                Prefs.setTheme(this, mode)
                AppCompatDelegate.setDefaultNightMode(mode)
            }
        }

        // ---- alarm ----
        tvRingtone = findViewById(R.id.tvRingtone)
        findViewById<Button>(R.id.btnRingtone).setOnClickListener {
            ringtone.show(Prefs.ringtone(this), false)
        }
        updateRingtone()

        setupSpinner(R.id.spSnooze, snoozeOptions, Prefs.snoozeMin(this)) { Prefs.setSnoozeMin(this, it) }
        setupSpinner(R.id.spDuration, durationOptions, Prefs.durationMin(this)) { Prefs.setDurationMin(this, it) }

        findViewById<SwitchMaterial>(R.id.swVibrate).apply {
            isChecked = Prefs.vibrate(this@SettingsActivity)
            setOnCheckedChangeListener { _, v -> Prefs.setVibrate(this@SettingsActivity, v) }
        }
        findViewById<SwitchMaterial>(R.id.swRising).apply {
            isChecked = Prefs.rising(this@SettingsActivity)
            setOnCheckedChangeListener { _, v -> Prefs.setRising(this@SettingsActivity, v) }
        }

        findViewById<Button>(R.id.btnTest).setOnClickListener {
            val t = Task(
                id = System.currentTimeMillis(),
                title = "Tes alarm",
                note = "Jika kamu mendengar ini, alarm berfungsi 🎉",
                timeMillis = System.currentTimeMillis() + 10_000L,
                category = Task.TEST
            )
            TaskStore.upsert(this, t)
            Scheduler.schedule(this, t)
            Toast.makeText(
                this,
                "Alarm tes berbunyi 10 detik lagi. Coba kunci layar atau tekan Home.",
                Toast.LENGTH_LONG
            ).show()
        }

        // ---- izin ----
        findViewById<Button>(R.id.btnNotif).setOnClickListener {
            open(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            )
        }
        findViewById<Button>(R.id.btnFsi).setOnClickListener {
            if (Build.VERSION.SDK_INT >= 34) {
                open(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
            } else appInfo()
        }
        findViewById<Button>(R.id.btnExact).setOnClickListener {
            if (Build.VERSION.SDK_INT >= 31) {
                open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            } else appInfo()
        }
        findViewById<Button>(R.id.btnBattery).setOnClickListener {
            open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
        findViewById<Button>(R.id.btnAppInfo).setOnClickListener { appInfo() }
    }

    override fun onResume() {
        super.onResume()
        updateStatuses()
    }

    private fun updateRingtone() {
        tvRingtone.text = RingtoneHelper.title(this, Prefs.ringtone(this), "Nada alarm bawaan HP")
    }

    private fun setupSpinner(id: Int, options: List<Int>, current: Int, onSet: (Int) -> Unit) {
        val sp = findViewById<Spinner>(id)
        sp.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, options.map { "$it menit" }
        )
        sp.setSelection(options.indexOf(current).coerceAtLeast(0))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, i: Long) { onSet(options[pos]) }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
    }

    private fun updateStatuses() {
        val notifOk = NotificationManagerCompat.from(this).areNotificationsEnabled()
        findViewById<TextView>(R.id.tvNotif).text =
            if (notifOk) "✅ Notifikasi aktif" else "⚠️ Notifikasi dimatikan — alarm tidak akan tampil"

        val fsiOk = if (Build.VERSION.SDK_INT >= 34)
            getSystemService(NotificationManager::class.java).canUseFullScreenIntent() else true
        findViewById<TextView>(R.id.tvFsi).text =
            if (fsiOk) "✅ Popup layar penuh diizinkan" else "⚠️ Popup layar penuh belum diizinkan"

        val exactOk = if (Build.VERSION.SDK_INT >= 31)
            getSystemService(AlarmManager::class.java).canScheduleExactAlarms() else true
        findViewById<TextView>(R.id.tvExact).text =
            if (exactOk) "✅ Alarm tepat waktu diizinkan" else "⚠️ Izin alarm & pengingat belum aktif"

        val battOk = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        findViewById<TextView>(R.id.tvBattery).text =
            if (battOk) "✅ Tidak dibatasi hemat baterai"
            else "ℹ️ Dibatasi hemat baterai (disarankan: Tanpa batasan)"
    }

    private fun appInfo() =
        open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))

    private fun open(i: Intent) {
        try { startActivity(i) } catch (e: Exception) {
            try {
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                )
            } catch (_: Exception) {}
        }
    }
}
