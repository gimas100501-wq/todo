package com.gimas.todo

import org.json.JSONObject

data class Task(
    val id: Long,
    var title: String,
    var note: String,
    var timeMillis: Long,
    var repeat: Int = 0, // 0 = tidak, 1 = harian, 2 = mingguan
    var linkPackage: String? = null,
    var linkUrl: String? = null,
    var done: Boolean = false,
    var category: String = "Umum",
    var priority: Int = 0, // 0 biasa, 1 penting
    var ringtone: String? = null // null = ikuti pengaturan
) {
    fun hasLink() = !linkPackage.isNullOrBlank() || !linkUrl.isNullOrBlank()

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("title", title); put("note", note)
        put("time", timeMillis); put("repeat", repeat)
        put("pkg", linkPackage ?: ""); put("url", linkUrl ?: "")
        put("done", done); put("category", category)
        put("priority", priority); put("ringtone", ringtone ?: "")
    }

    companion object {
        const val TEST = "Tes"
        val PRESETS = listOf("Umum", "Pekerjaan", "Ibadah", "Belajar", "Kesehatan", "Rumah", "Keuangan")

        fun fromJson(o: JSONObject) = Task(
            id = o.getLong("id"),
            title = o.getString("title"),
            note = o.optString("note"),
            timeMillis = o.getLong("time"),
            repeat = o.optInt("repeat"),
            linkPackage = o.optString("pkg").ifBlank { null },
            linkUrl = o.optString("url").ifBlank { null },
            done = o.optBoolean("done"),
            category = o.optString("category", "Umum").ifBlank { "Umum" },
            priority = o.optInt("priority"),
            ringtone = o.optString("ringtone").ifBlank { null }
        )
    }
}
