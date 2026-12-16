package com.gimas.todo

import android.Manifest
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private enum class Mode { ALL, TODAY, TOMORROW, NEXT_WEEK, DATE }

    private var mode = Mode.TODAY
    private var customDay = 0L
    private var query = ""
    private lateinit var adapter: GroupAdapter
    private lateinit var emptyView: View
    private lateinit var chipDate: Chip
    private lateinit var tvHeader: TextView
    private lateinit var tvBanner: TextView
    private lateinit var etSearch: EditText
    private val loc = Locale("id", "ID")

    private val tips = listOf(
        "Mulai hari dengan satu tugas kecil — momentum itu menular 🌱",
        "Tugas yang jelas jamnya jauh lebih mudah dikerjakan.",
        "Beri tautan aplikasi pada tugas agar tinggal ketuk saat alarm berbunyi.",
        "Kelompokkan tugas dengan kategori supaya daftar tetap rapi.",
        "Tahan lama pada tugas untuk menghapusnya."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        emptyView = findViewById(R.id.emptyView)
        chipDate = findViewById(R.id.chipDate)
        tvHeader = findViewById(R.id.tvHeader)
        tvBanner = findViewById(R.id.tvBanner)
        etSearch = findViewById(R.id.etSearch)

        findViewById<TextView>(R.id.tvDate).text =
            SimpleDateFormat("EEEE, d MMMM yyyy", loc).format(Date())

        adapter = GroupAdapter(
            onClick = { t -> startActivity(Intent(this, AddTaskActivity::class.java).putExtra("id", t.id)) },
            onToggle = { t, checked ->
                t.done = checked
                TaskStore.upsert(this, t)
                if (checked) { Scheduler.cancel(this, t.id); Notifier.cancel(this, t.id) }
                else Scheduler.schedule(this, t)
                refresh()
            },
            onLink = { t -> Links.open(this, t) },
            onLong = { t ->
                AlertDialog.Builder(this)
                    .setMessage("Hapus “${t.title}”?")
                    .setPositiveButton("Hapus") { _, _ ->
                        Scheduler.cancel(this, t.id)
                        Notifier.cancel(this, t.id)
                        TaskStore.delete(this, t.id)
                        refresh()
                    }
                    .setNegativeButton("Batal", null).show()
            }
        )
        findViewById<RecyclerView>(R.id.recycler).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }

        // default: tab "Hari ini"
        findViewById<Chip>(R.id.chipToday).isChecked = true

        findViewById<ChipGroup>(R.id.chips).setOnCheckedStateChangeListener { _, ids ->
            if (ids.isEmpty()) return@setOnCheckedStateChangeListener
            when (ids[0]) {
                R.id.chipAll -> mode = Mode.ALL
                R.id.chipToday -> mode = Mode.TODAY
                R.id.chipTomorrow -> mode = Mode.TOMORROW
                R.id.chipNextWeek -> mode = Mode.NEXT_WEEK
                R.id.chipDate -> return@setOnCheckedStateChangeListener
            }
            refresh()
        }
        chipDate.setOnClickListener { pickDate() }

        findViewById<View>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btnSearch).setOnClickListener {
            if (etSearch.visibility == View.VISIBLE) {
                etSearch.setText(""); etSearch.visibility = View.GONE
            } else {
                etSearch.visibility = View.VISIBLE; etSearch.requestFocus()
            }
        }
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) { query = s?.toString()?.trim() ?: ""; refresh() }
        })

        findViewById<ExtendedFloatingActionButton>(R.id.fab).setOnClickListener {
            startActivity(Intent(this, AddTaskActivity::class.java))
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    override fun onResume() {
        super.onResume()
        refresh()
        askFullScreenPermission()
    }

    private fun askFullScreenPermission() {
        if (Build.VERSION.SDK_INT < 34) return
        val sp = getSharedPreferences("todo", MODE_PRIVATE)
        if (sp.getBoolean("asked_fsi", false)) return
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.canUseFullScreenIntent()) return
        sp.edit().putBoolean("asked_fsi", true).apply()
        AlertDialog.Builder(this)
            .setTitle("Izinkan alarm layar penuh")
            .setMessage("Agar popup alarm muncul otomatis di layar (termasuk saat terkunci), aktifkan izin \"Notifikasi layar penuh\" untuk aplikasi ini.")
            .setPositiveButton("Buka pengaturan") { _, _ ->
                try {
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName"))
                    )
                } catch (_: Exception) {}
            }
            .setNegativeButton("Nanti", null)
            .show()
    }

    private fun pickDate() {
        val c = Calendar.getInstance()
        val d = DatePickerDialog(this, { _, y, m, day ->
            val cal = Calendar.getInstance().apply { set(y, m, day, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
            customDay = cal.timeInMillis
            mode = Mode.DATE
            chipDate.text = SimpleDateFormat("d MMM yyyy", loc).format(cal.time)
            refresh()
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
        d.setOnCancelListener {
            if (customDay == 0L) findViewById<Chip>(R.id.chipToday).isChecked = true
        }
        d.show()
    }

    private fun startOfToday() = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    private fun range(): Pair<Long, Long>? {
        val c = startOfToday()
        return when (mode) {
            Mode.ALL -> null
            Mode.TODAY -> { val s = c.timeInMillis; c.add(Calendar.DAY_OF_YEAR, 1); s to c.timeInMillis }
            Mode.TOMORROW -> {
                c.add(Calendar.DAY_OF_YEAR, 1); val s = c.timeInMillis
                c.add(Calendar.DAY_OF_YEAR, 1); s to c.timeInMillis
            }
            Mode.NEXT_WEEK -> {
                c.firstDayOfWeek = Calendar.MONDAY
                c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                c.add(Calendar.DAY_OF_YEAR, 7)
                val s = c.timeInMillis; c.add(Calendar.DAY_OF_YEAR, 7); s to c.timeInMillis
            }
            Mode.DATE -> {
                val s = customDay; c.timeInMillis = s; c.add(Calendar.DAY_OF_YEAR, 1); s to c.timeInMillis
            }
        }
    }

    private fun headerText() = when (mode) {
        Mode.ALL -> "Semua tugas"
        Mode.TODAY -> "Hari ini"
        Mode.TOMORROW -> "Besok"
        Mode.NEXT_WEEK -> "Minggu depan"
        Mode.DATE -> SimpleDateFormat("d MMMM", loc).format(Date(customDay))
    }

    private fun refresh() {
        tvHeader.text = headerText()
        val r = range()
        var list = TaskStore.all(this)
            .filter { r == null || (it.timeMillis >= r.first && it.timeMillis < r.second) }
        if (query.isNotEmpty()) {
            list = list.filter {
                it.title.contains(query, true) || it.note.contains(query, true) || it.category.contains(query, true)
            }
        }
        val groups = list
            .groupBy { it.category.ifBlank { "Umum" } }
            .map { (k, v) -> Group(k, v.sortedWith(compareBy<Task> { it.done }.thenBy { it.timeMillis })) }
            .sortedBy { g -> g.tasks.firstOrNull { !it.done }?.timeMillis ?: Long.MAX_VALUE }
        adapter.submit(groups)
        emptyView.visibility = if (groups.isEmpty()) View.VISIBLE else View.GONE
        updateBanner(list)
    }

    private fun updateBanner(list: List<Task>) {
        val now = System.currentTimeMillis()
        val pending = list.filter { !it.done }
        val overdue = pending.count { it.repeat == 0 && it.timeMillis < now }
        val next = pending.filter { it.timeMillis >= now }.minByOrNull { it.timeMillis }
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val sdf = SimpleDateFormat("EEE HH:mm", loc)
        tvBanner.text = when {
            list.isEmpty() -> "💡 " + tips[day % tips.size]
            pending.isEmpty() -> "🎉 Hebat! Semua ${list.size} tugas sudah selesai."
            next != null -> "⏰ ${pending.size} tugas menunggu · berikutnya ${sdf.format(Date(next.timeMillis))} — ${next.title}" +
                if (overdue > 0) " · $overdue terlewat" else ""
            else -> "⚠️ $overdue tugas terlewat. Atur ulang waktunya atau tandai selesai."
        }
    }
}
