package org.example.verhaltensbeobachtung

object Utils {
    fun fmtDuration(secs: Int): String {
        val m = secs / 60
        val s = secs % 60
        return if (m >= 60) "${m / 60}h ${m % 60}m ${s}s" else String.format("%02d:%02d", m, s)
    }

    fun fmtGapDays(ms: Long): String {
        val days = ms / 86400000L
        return if (days == 1L) "1 Tag" else "$days Tage"
    }
}
