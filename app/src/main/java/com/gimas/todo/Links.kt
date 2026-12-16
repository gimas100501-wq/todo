package com.gimas.todo

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object Links {
    fun appLabel(c: Context, pkg: String): String = try {
        val pm = c.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    fun open(c: Context, t: Task): Boolean {
        try {
            if (!t.linkPackage.isNullOrBlank()) {
                val i = c.packageManager.getLaunchIntentForPackage(t.linkPackage!!)
                if (i != null) {
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    c.startActivity(i); return true
                }
                Toast.makeText(c, "Aplikasi tidak ditemukan", Toast.LENGTH_SHORT).show()
            }
            if (!t.linkUrl.isNullOrBlank()) {
                c.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(t.linkUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                return true
            }
        } catch (e: Exception) {
            Toast.makeText(c, "Tidak bisa membuka tautan", Toast.LENGTH_SHORT).show()
        }
        return false
    }
}
