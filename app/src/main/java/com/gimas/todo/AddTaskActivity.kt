package com.gimas.todo

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTaskActivity : AppCompatActivity() {
    private var editing: Task? = null
    private val cal = Calendar.getInstance()
    private var pkg: String? = null
    private var ringtoneUri: String? = null
    private val loc = Locale("id", "ID")

    private lateinit var etTitle: EditText
    private lateinit var etNote: EditText
    private lateinit var etUrl: EditText
    private lateinit var actCategory: MaterialAutoCompleteTextView
    private lateinit var swImportant: SwitchMaterial
    private lateinit var btnDate: Button
    private lateinit var btnTime: Button
    private lateinit var spRepeat: Spinner
    private lateinit var tvApp: TextView
    private lateinit var tvRingtone: TextView

    private val ringtone = RingtoneHelper(this) { uri -> ringtoneUri = uri; updateTexts() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add)

        etTitle = findViewById(R.id.etTitle)
        etNote = findViewById(R.id.etNote)
        etUrl = findViewById(R.id.etUrl)
        actCategory = findViewById(R.id.actCategory)
        swImportant = findViewById(R.id.swImportant)
        btnDate = findViewById(R.id.btnDate)
        btnTime = findViewById(R.id.btnTime)
        spRepeat = findViewById(R.id.spRepeat)
        tvApp = findViewById(R.id.tvApp)
        tvRingtone = findViewById(R.id.tvRingtone)

        spRepeat.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            resources.getStringArray(R.array.repeat_options)
        )

        val cats = (Task.PRESETS + TaskStore.all(this).map { it.category })
            .filter { it.isNotBlank() && it != Task.TEST }.distinct()
        actCategory.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, cats))
        actCategory.setText("Umum", false)

        val id = intent.getLongExtra("id", -1L)
        if (id != -1L) editing = TaskStore.get(this, id)

        val e = editing
        if (e != null) {
            findViewById<TextView>(R.id.tvHeader).text = "Ubah tugas"
            etTitle.setText(e.title); etNote.setText(e.note)
            etUrl.setText(e.linkUrl ?: "")
            actCategory.setText(e.category, false)
            swImportant.isChecked = e.priority == 1
            cal.timeInMillis = e.timeMillis
            spRepeat.setSelection(e.repeat)
            pkg = e.linkPackage
            ringtoneUri = e.ringtone
            findViewById<Button>(R.id.btnDelete).apply {
                visibility = View.VISIBLE
                setOnClickListener {
                    AlertDialog.Builder(this@AddTaskActivity)
                        .setMessage("Hapus tugas ini?")
                        .setPositiveButton("Hapus") { _, _ ->
                            Scheduler.cancel(this@AddTaskActivity, e.id)
                            Notifier.cancel(this@AddTaskActivity, e.id)
                            TaskStore.delete(this@AddTaskActivity, e.id)
                            finish()
                        }
                        .setNegativeButton("Batal", null).show()
                }
            }
        } else {
            cal.add(Calendar.HOUR_OF_DAY, 1); cal.set(Calendar.MINUTE, 0)
        }
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        updateTexts()

        btnDate.setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                cal.set(y, m, d); updateTexts()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }
        btnTime.setOnClickListener {
            TimePickerDialog(this, { _, h, mi ->
                cal.set(Calendar.HOUR_OF_DAY, h); cal.set(Calendar.MINUTE, mi); updateTexts()
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }

        findViewById<View>(R.id.chipQ15).setOnClickListener { quick { it.add(Calendar.MINUTE, 15) } }
        findViewById<View>(R.id.chipQ1h).setOnClickListener { quick { it.add(Calendar.HOUR_OF_DAY, 1) } }
        findViewById<View>(R.id.chipQTonight).setOnClickListener {
            quick {
                it.set(Calendar.HOUR_OF_DAY, 20); it.set(Calendar.MINUTE, 0)
                if (it.timeInMillis <= System.currentTimeMillis()) it.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        findViewById<View>(R.id.chipQMidnight).setOnClickListener {
            quick {
                it.add(Calendar.DAY_OF_YEAR, 1); it.set(Calendar.HOUR_OF_DAY, 0); it.set(Calendar.MINUTE, 0)
            }
        }
        findViewById<View>(R.id.chipQTomorrow).setOnClickListener {
            quick {
                it.add(Calendar.DAY_OF_YEAR, 1); it.set(Calendar.HOUR_OF_DAY, 7); it.set(Calendar.MINUTE, 0)
            }
        }

        findViewById<Button>(R.id.btnPickApp).setOnClickListener { pickApp() }
        findViewById<Button>(R.id.btnClearApp).setOnClickListener { pkg = null; etUrl.setText(""); updateTexts() }
        findViewById<Button>(R.id.btnRingtone).setOnClickListener { ringtone.show(ringtoneUri, true) }
        findViewById<Button>(R.id.btnSave).setOnClickListener { save() }
    }

    private fun quick(change: (Calendar) -> Unit) {
        val c = Calendar.getInstance()
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        change(c)
        cal.timeInMillis = c.timeInMillis
        updateTexts()
    }

    private fun updateTexts() {
        btnDate.text = SimpleDateFormat("EEE, d MMM yyyy", loc).format(cal.time)
        btnTime.text = SimpleDateFormat("HH:mm", loc).format(cal.time)
        tvApp.text = if (pkg.isNullOrBlank()) "Belum ada aplikasi dipilih"
        else "Aplikasi: " + Links.appLabel(this, pkg!!)
        tvRingtone.text = if (ringtoneUri.isNullOrBlank()) "Ikuti pengaturan umum (" +
                RingtoneHelper.title(this, Prefs.ringtone(this), "nada alarm bawaan HP") + ")"
        else RingtoneHelper.title(this, ringtoneUri, "Nada pilihan")
    }

    private fun pickApp() {
        val pm = packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(q, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
        AlertDialog.Builder(this)
            .setTitle("Pilih aplikasi")
            .setItems(apps.map { it.first }.toTypedArray()) { _, i ->
                pkg = apps[i].second; updateTexts()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun save() {
        val title = etTitle.text.toString().trim()
        if (title.isEmpty()) { etTitle.error = "Isi judul tugas"; return }
        val repeat = spRepeat.selectedItemPosition
        if (cal.timeInMillis <= System.currentTimeMillis() && repeat == 0 && editing?.done != true) {
            Toast.makeText(this, "Waktu sudah lewat, pilih waktu yang akan datang", Toast.LENGTH_LONG).show()
            return
        }
        var url = etUrl.text.toString().trim()
        if (url.isNotEmpty() && !url.contains("://")) url = "https://$url"

        val t = editing ?: Task(System.currentTimeMillis(), "", "", 0L)
        t.title = title
        t.note = etNote.text.toString().trim()
        t.category = actCategory.text.toString().trim().ifEmpty { "Umum" }
        t.priority = if (swImportant.isChecked) 1 else 0
        t.timeMillis = cal.timeInMillis
        t.repeat = repeat
        t.linkPackage = pkg
        t.linkUrl = url.ifEmpty { null }
        t.ringtone = ringtoneUri
        if (t.repeat != 0 && t.timeMillis <= System.currentTimeMillis()) {
            t.timeMillis = Scheduler.nextOccurrence(t, System.currentTimeMillis())
        }
        TaskStore.upsert(this, t)
        Scheduler.schedule(this, t)
        Toast.makeText(this, "Tersimpan. Alarm diatur ⏰", Toast.LENGTH_SHORT).show()
        finish()
    }
}
