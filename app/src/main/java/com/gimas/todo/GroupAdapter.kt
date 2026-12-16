package com.gimas.todo

import android.annotation.SuppressLint
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Group(val category: String, val tasks: List<Task>)

class GroupAdapter(
    private val onClick: (Task) -> Unit,
    private val onToggle: (Task, Boolean) -> Unit,
    private val onLink: (Task) -> Unit,
    private val onLong: (Task) -> Unit
) : RecyclerView.Adapter<GroupAdapter.VH>() {

    private var groups: List<Group> = emptyList()
    private val fmt = SimpleDateFormat("EEE, d MMM • HH:mm", Locale("id", "ID"))

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<Group>) { groups = list; notifyDataSetChanged() }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.tvGroup)
        val rows: LinearLayout = v.findViewById(R.id.rows)
    }

    override fun onCreateViewHolder(p: ViewGroup, v: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_group, p, false))

    override fun getItemCount() = groups.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val g = groups[pos]
        h.title.text = g.category
        h.rows.removeAllViews()
        val inf = LayoutInflater.from(h.itemView.context)
        val ctx = h.itemView.context
        val now = System.currentTimeMillis()

        for (t in g.tasks) {
            val row = inf.inflate(R.layout.item_task, h.rows, false)
            val cb = row.findViewById<CheckBox>(R.id.cbDone)
            val title = row.findViewById<TextView>(R.id.tvTitle)
            val sub = row.findViewById<TextView>(R.id.tvSub)
            val link = row.findViewById<Button>(R.id.btnLink)

            title.text = (if (t.priority == 1) "★ " else "") + t.title
            title.paintFlags = if (t.done) title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            else title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            title.alpha = if (t.done) 0.55f else 1f

            val rep = when (t.repeat) { 1 -> " • harian"; 2 -> " • mingguan"; else -> "" }
            val late = !t.done && t.repeat == 0 && t.timeMillis < now
            sub.text = fmt.format(Date(t.timeMillis)) + rep + if (late) " • terlewat" else ""
            sub.setTextColor(ContextCompat.getColor(ctx, if (late) R.color.danger else R.color.text2))

            cb.setOnCheckedChangeListener(null)
            cb.isChecked = t.done
            cb.setOnCheckedChangeListener { _, checked -> onToggle(t, checked) }

            if (t.hasLink()) {
                link.visibility = View.VISIBLE
                link.text = "▸ Buka " + if (!t.linkPackage.isNullOrBlank())
                    Links.appLabel(ctx, t.linkPackage!!) else "tautan"
                link.setOnClickListener { onLink(t) }
            } else link.visibility = View.GONE

            row.setOnClickListener { onClick(t) }
            row.setOnLongClickListener { onLong(t); true }
            h.rows.addView(row)
        }
    }
}
