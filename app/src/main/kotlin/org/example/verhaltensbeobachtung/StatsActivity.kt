package org.example.verhaltensbeobachtung

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class StatsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stats)
        findViewById<TextView>(R.id.back_btn).setOnClickListener { finish() }
        lifecycleScope.launch {
            showStats(EntriesHelper.getAll(this@StatsActivity))
        }
    }

    private fun showStats(entries: List<BehaviorEntry>) {
        if (entries.isEmpty()) {
            findViewById<TextView>(R.id.last_entry_tv).text =
                getString(R.string.no_entries_yet)
            return
        }

        val last = entries.maxByOrNull { it.startTimestamp }
            ?: return
        val days = ((System.currentTimeMillis() - last.startTimestamp) / 86400000L).toInt()
        findViewById<TextView>(R.id.last_entry_tv).text = when (days) {
            0 -> getString(R.string.last_entry_today)
            1 -> getString(R.string.last_entry_yesterday)
            else -> getString(R.string.last_entry_days, days)
        }

        val fmt = SimpleDateFormat("MMM", Locale.getDefault())
        val monthLabels = mutableListOf<String>()
        val monthCounts = mutableListOf<Int>()
        for (offset in 11 downTo 0) {
            val c = Calendar.getInstance()
            c.add(Calendar.MONTH, -offset)
            val count = entries.count {
                val sc = Calendar.getInstance()
                sc.timeInMillis = it.startTimestamp
                sc.get(Calendar.MONTH) == c.get(Calendar.MONTH) &&
                    sc.get(Calendar.YEAR) == c.get(Calendar.YEAR)
            }
            monthLabels.add(fmt.format(c.time))
            monthCounts.add(count)
        }
        findViewById<BarChartView>(R.id.month_chart).setData(monthLabels, monthCounts)

        val weekdayNames = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
        val weekdayCounts = IntArray(7) { 0 }
        entries.forEach { entry ->
            val sc = Calendar.getInstance()
            sc.timeInMillis = entry.startTimestamp
            val index = (sc.get(Calendar.DAY_OF_WEEK) + 5) % 7
            weekdayCounts[index]++
        }
        findViewById<BarChartView>(R.id.weekday_chart)
            .setData(weekdayNames, weekdayCounts.toList())

        val lastYear = entries.count {
            System.currentTimeMillis() - it.startTimestamp < 365L * 24 * 3600 * 1000
        }
        val avg = String.format(Locale.getDefault(), "%.1f", lastYear / 12.0)

        val sorted = entries.sortedBy { it.startTimestamp }
        var longestGap = 0L
        for (i in 1 until sorted.size) {
            longestGap = maxOf(
                longestGap, sorted[i].startTimestamp - sorted[i - 1].startTimestamp
            )
        }
        longestGap = maxOf(
            longestGap, System.currentTimeMillis() - sorted.last().startTimestamp
        )

        val lines = mutableListOf(
            getString(R.string.avg_per_month, avg),
            getString(R.string.longest_free, Utils.fmtGapDays(longestGap))
        )
        topTrigger(entries)?.let { lines.add(it) }
        findViewById<TextView>(R.id.detail_stats_tv).text = lines.joinToString("\n")
    }

    private fun topTrigger(entries: List<BehaviorEntry>): String? {
        val counts = entries
            .flatMap { entry -> entry.triggers.split(",").map { it.trim() } }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
        val top = counts.maxByOrNull { it.value } ?: return null
        return getString(R.string.top_trigger, top.key, top.value)
    }
}
