package org.example.verhaltensbeobachtung

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {
    fun build(
        entries: List<BehaviorEntry>,
        fieldNames: Map<Long, String> = emptyMap()
    ): String {
        val header = "Datum;Uhrzeit;DauerSek;Dauer;Intensitaet;Stimmung;Verhalten;Massnahme;Ausloeser;Kontext;Ort;Notizen;EigeneFelder"
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
        val timeFmt = SimpleDateFormat("HH:mm", Locale.GERMANY)
        val rows = entries.joinToString("\n") { s ->
            val customFields = s.customAnswers.split("|")
                .filter { it.isNotBlank() }
                .mapNotNull { part ->
                    val idx = part.indexOf('=')
                    if (idx <= 0) return@mapNotNull null
                    val fieldId = part.substring(0, idx).toLongOrNull()
                        ?: return@mapNotNull null
                    val name = fieldNames[fieldId] ?: return@mapNotNull null
                    "$name: ${part.substring(idx + 1)}"
                }
                .joinToString(" | ")
            listOf(
                dateFmt.format(Date(s.startTimestamp)),
                timeFmt.format(Date(s.startTimestamp)),
                s.durationSeconds.toString(),
                Utils.fmtDuration(s.durationSeconds),
                s.intensity.toString(),
                s.mood.toString(),
                s.behavior,
                s.measure,
                s.triggers,
                s.activity,
                s.location,
                s.notes,
                customFields
            ).joinToString(";") { it.replace(";", " ").replace("\n", " ") }
        }
        return "\uFEFF$header\n$rows"
    }
}
