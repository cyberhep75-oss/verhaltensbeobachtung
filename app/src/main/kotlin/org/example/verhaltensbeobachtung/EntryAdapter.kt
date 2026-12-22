package org.example.verhaltensbeobachtung

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EntryAdapter(
    private val onLongPress: (BehaviorEntry) -> Unit,
    private val onOpen: (BehaviorEntry) -> Unit = {}
) : RecyclerView.Adapter<EntryAdapter.ViewHolder>() {

    private val items = mutableListOf<BehaviorEntry>()

    private val intensityColors = listOf(
        R.color.intensity_0, R.color.intensity_1, R.color.intensity_2, R.color.intensity_3, R.color.intensity_4
    )

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val dot: View = view.findViewById(R.id.intensity_dot)
        val title: TextView = view.findViewById(R.id.item_title)
        val sub: TextView = view.findViewById(R.id.item_sub)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_entry, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = items[position]
        val context = holder.itemView.context

        val fmt = SimpleDateFormat("EEEE, dd. MMM yyyy, HH:mm", Locale.getDefault())
        holder.title.text = fmt.format(Date(entry.startTimestamp)) +
            "  -  " + Utils.fmtDuration(entry.durationSeconds)

        val details = listOf(entry.behavior, entry.measure, entry.triggers)
            .filter { it.isNotBlank() }
            .joinToString(" - ")
        holder.sub.text = details.ifEmpty { context.getString(R.string.behavior_unknown) }

        val color = ContextCompat.getColor(
            context, intensityColors[entry.intensity.coerceIn(0, 4)]
        )
        holder.dot.backgroundTintList = ColorStateList.valueOf(color)

        holder.itemView.setOnClickListener { onOpen(entry) }
        holder.itemView.setOnLongClickListener { onLongPress(entry); true }
    }

    fun submit(list: List<BehaviorEntry>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }
}
