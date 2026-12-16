package com.gimas.todo

import android.content.Context
import org.json.JSONArray

object TaskStore {
    private fun prefs(c: Context) = c.getSharedPreferences("todo", Context.MODE_PRIVATE)

    @Synchronized
    fun all(c: Context): MutableList<Task> {
        val arr = JSONArray(prefs(c).getString("tasks", "[]"))
        return MutableList(arr.length()) { Task.fromJson(arr.getJSONObject(it)) }
    }

    @Synchronized
    fun saveAll(c: Context, list: List<Task>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs(c).edit().putString("tasks", arr.toString()).commit()
    }

    fun get(c: Context, id: Long): Task? = all(c).firstOrNull { it.id == id }

    fun upsert(c: Context, t: Task) {
        val l = all(c)
        val i = l.indexOfFirst { it.id == t.id }
        if (i >= 0) l[i] = t else l.add(t)
        saveAll(c, l)
    }

    fun delete(c: Context, id: Long) = saveAll(c, all(c).filter { it.id != id })
}
