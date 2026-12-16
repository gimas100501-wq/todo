package com.gimas.todo

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat

/** Memilih nada dering: nada bawaan HP, atau file musik sendiri. */
class RingtoneHelper(
    private val act: AppCompatActivity,
    private val onPicked: (String?) -> Unit
) {
    private var existing: String? = null

    private val sysLauncher = act.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            val u = r.data?.let {
                IntentCompat.getParcelableExtra(it, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            }
            onPicked(u?.toString())
        }
    }

    private val fileLauncher = act.registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                act.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            onPicked(uri.toString())
        }
    }

    fun show(current: String?, allowFollowSettings: Boolean) {
        existing = current
        val labels = mutableListOf("Nada alarm bawaan HP", "File musik / MP3 dari penyimpanan")
        if (allowFollowSettings) labels.add("Ikuti pengaturan umum")
        else labels.add("Kembali ke nada bawaan HP")
        AlertDialog.Builder(act)
            .setTitle("Pilih nada dering")
            .setItems(labels.toTypedArray()) { _, which ->
                when (which) {
                    0 -> {
                        val i = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Nada alarm")
                        if (!existing.isNullOrBlank()) {
                            i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(existing))
                        }
                        sysLauncher.launch(i)
                    }
                    1 -> fileLauncher.launch(arrayOf("audio/*"))
                    else -> onPicked(null)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    companion object {
        fun title(c: Context, uriStr: String?, fallback: String): String {
            if (uriStr.isNullOrBlank()) return fallback
            val uri = Uri.parse(uriStr)
            try {
                c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) {
                        val n = it.getString(0)
                        if (!n.isNullOrBlank()) return n
                    }
                }
            } catch (_: Exception) {}
            try {
                val t = RingtoneManager.getRingtone(c, uri)?.getTitle(c)
                if (!t.isNullOrBlank()) return t
            } catch (_: Exception) {}
            return uri.lastPathSegment ?: "Nada pilihan"
        }
    }
}
