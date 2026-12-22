package org.example.verhaltensbeobachtung

import android.content.Context

object SeedHelper {

    private val DEFAULTS = mapOf(
        "behavior" to listOf(
            "Aggressives Verhalten", "Selbstverletzendes Verhalten",
            "Wutanfall/Tantrum", "Rückzug/Verweigerung",
            "Stereotypes Verhalten", "Unruhe/Hyperaktivität",
            "Angst/Vermeidungsverhalten", "Sonstiges"
        ),
        "measure" to listOf(
            "Keine Maßnahme", "Beruhigend zugeredet", "Ablenkung angeboten",
            "Rückzugsmöglichkeit gegeben", "Hilfe geholt", "Sonstiges"
        ),
        "trigger" to listOf(
            "Übergang/Wechsel", "Lärm", "Konflikt mit anderen",
            "Forderung/Aufgabe", "Müdigkeit", "Hunger", "Reizüberflutung",
            "Unvorhergesehene Änderung", "Schmerz/Unwohlsein", "Sonstiges"
        ),
        "activity" to listOf(
            "Unterricht", "Pause", "Therapie", "Freizeit",
            "Essen", "Zuhause/Routine", "Unterwegs"
        ),
        "location" to listOf(
            "Zuhause", "Schule", "Kita", "Therapieeinrichtung",
            "Unterwegs", "Draußen"
        )
    )

    suspend fun seedIfEmpty(context: Context) {
        for ((category, values) in DEFAULTS) {
            val existing = EntriesHelper.categoryValues(context, category)
            if (existing.isEmpty()) {
                values.forEach { EntriesHelper.addCategoryValue(context, category, it) }
            }
        }
    }
}
