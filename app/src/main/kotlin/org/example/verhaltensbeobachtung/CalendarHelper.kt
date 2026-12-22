package org.example.verhaltensbeobachtung

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import android.util.Base64
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone

data class CalendarInfo(val id: Long, val name: String, val account: String)
data class SyncResult(val imported: Int, val updated: Int, val removed: Int)

object CalendarHelper {

    private const val PREFS = "settings"
    private const val KEY_CALENDAR_ID = "calendar_id"
    private const val MARKER = "[verhaltensbeobachtung]"
    private const val SEP = "\u001F"

    fun getWritableCalendars(context: Context): List<CalendarInfo> {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME
        )
        val selection = CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL + " >= " +
            CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR
        val result = mutableListOf<CalendarInfo>()
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI, projection, selection, null, null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    CalendarInfo(
                        cursor.getLong(0),
                        cursor.getString(1) ?: "",
                        cursor.getString(2) ?: ""
                    )
                )
            }
        }
        return result
    }

    fun getSelectedCalendarId(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_CALENDAR_ID, -1L)

    fun setSelectedCalendarId(context: Context, id: Long) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(KEY_CALENDAR_ID, id).apply()
    }

    private fun resolveCalendarId(context: Context): Long {
        val calendars = getWritableCalendars(context)
        val stored = getSelectedCalendarId(context)
        return calendars.firstOrNull { it.id == stored }?.id
            ?: calendars.firstOrNull()?.id
            ?: -1L
    }

    private fun encodePayload(entry: BehaviorEntry): String {
        val raw = listOf(
            entry.startTimestamp.toString(),
            entry.durationSeconds.toString(),
            entry.intensity.toString(),
            entry.mood.toString(),
            entry.behavior,
            entry.measure,
            entry.triggers,
            entry.activity,
            entry.location,
            entry.notes,
            entry.customAnswers
        ).joinToString(SEP)
        return Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    private fun decodePayload(description: String?): BehaviorEntry? {
        if (description == null) return null
        val line = description.lineSequence()
            .firstOrNull { it.startsWith(MARKER) } ?: return null
        return try {
            val raw = String(
                Base64.decode(line.substring(MARKER.length).trim(), Base64.NO_WRAP),
                Charsets.UTF_8
            )
            val p = raw.split(SEP)
            if (p.size < 11) return null
            BehaviorEntry(
                startTimestamp = p[0].toLongOrNull() ?: 0L,
                durationSeconds = p[1].toIntOrNull() ?: 0,
                intensity = p[2].toIntOrNull() ?: 2,
                mood = p[3].toIntOrNull() ?: 2,
                behavior = p[4],
                measure = p[5],
                triggers = p[6],
                activity = p[7],
                location = p[8],
                notes = p[9],
                customAnswers = p[10]
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun toast(context: Context, resId: Int) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            Toast.makeText(context, resId, Toast.LENGTH_LONG).show()
        }
    }

    private suspend fun buildValues(
        context: Context,
        entry: BehaviorEntry,
        calendarId: Long
    ): ContentValues {
        val behaviorName = entry.behavior.ifBlank { context.getString(R.string.behavior_unknown) }
        val title = context.getString(R.string.calendar_event_title, behaviorName)

        val fieldsById = EntriesHelper.customFields(context).associateBy { it.id }
        val customLines = entry.customAnswers.split("|")
            .filter { it.isNotBlank() }
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val fieldId = part.substring(0, idx).toLongOrNull()
                    ?: return@mapNotNull null
                val fieldName = fieldsById[fieldId]?.name ?: return@mapNotNull null
                "$fieldName: ${part.substring(idx + 1)}"
            }

        fun labeled(labelRes: Int, value: String): String? =
            if (value.isBlank()) null
            else "${context.getString(labelRes)}: $value"

        val humanLines = (
            listOfNotNull(
                context.getString(
                    R.string.duration_auto,
                    entry.durationSeconds / 60,
                    entry.durationSeconds % 60
                ),
                labeled(R.string.measure, entry.measure),
                labeled(R.string.triggers, entry.triggers),
                labeled(R.string.activity, entry.activity),
                labeled(R.string.location, entry.location),
                labeled(R.string.notes, entry.notes)
            ) + customLines
            ).joinToString("\n")

        val description = humanLines + "\n" + MARKER + " " + encodePayload(entry)

        return ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.DTSTART, entry.startTimestamp)
            put(
                CalendarContract.Events.DTEND,
                entry.startTimestamp + entry.durationSeconds * 1000L
            )
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }
    }

    suspend fun insertEvent(context: Context, entry: BehaviorEntry): Long =
        withContext(Dispatchers.IO) {
            val calendarId = resolveCalendarId(context)
            if (calendarId == -1L) {
                toast(context, R.string.no_calendar)
                return@withContext -1L
            }
            val uri = context.contentResolver.insert(
                CalendarContract.Events.CONTENT_URI,
                buildValues(context, entry, calendarId)
            )
            val id = uri?.lastPathSegment?.toLongOrNull() ?: -1L
            toast(context, if (id > 0) R.string.calendar_saved else R.string.no_calendar)
            id
        }

    suspend fun updateEvent(context: Context, entry: BehaviorEntry): Long =
        withContext(Dispatchers.IO) {
            if (entry.calendarEventId <= 0) return@withContext insertEvent(context, entry)
            val calendarId = resolveCalendarId(context)
            if (calendarId == -1L) return@withContext -1L
            val uri = ContentUris.withAppendedId(
                CalendarContract.Events.CONTENT_URI, entry.calendarEventId
            )
            val rows = context.contentResolver.update(
                uri, buildValues(context, entry, calendarId), null, null
            )
            if (rows > 0) entry.calendarEventId else insertEvent(context, entry)
        }

    suspend fun deleteEvent(context: Context, eventId: Long): Boolean =
        withContext(Dispatchers.IO) {
            if (eventId <= 0) return@withContext false
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            context.contentResolver.delete(uri, null, null) > 0
        }

    suspend fun sync(context: Context): SyncResult = withContext(Dispatchers.IO) {
        val calendarId = resolveCalendarId(context)
        if (calendarId == -1L) return@withContext SyncResult(0, 0, 0)

        val prefix = context.getString(R.string.calendar_event_title, "")
        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.DESCRIPTION
        )
        val cursor = context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            CalendarContract.Events.CALENDAR_ID + " = ? AND " +
                CalendarContract.Events.TITLE + " LIKE ?",
            arrayOf(calendarId.toString(), "$prefix%"),
            null
        ) ?: return@withContext SyncResult(0, 0, 0)

        val eventDescriptions = mutableMapOf<Long, String?>()
        cursor.use {
            while (it.moveToNext()) {
                eventDescriptions[it.getLong(0)] = it.getString(1)
            }
        }

        val local = EntriesHelper.getAll(context)
        val byEventId = local.filter { it.calendarEventId > 0 }
            .associateBy { it.calendarEventId }

        var imported = 0
        var updated = 0
        for ((eventId, description) in eventDescriptions) {
            val parsed = decodePayload(description) ?: continue
            parsed.calendarEventId = eventId
            val existing = byEventId[eventId]
            if (existing == null) {
                val duplicate = local.any {
                    it.startTimestamp == parsed.startTimestamp &&
                        it.durationSeconds == parsed.durationSeconds
                }
                if (!duplicate) {
                    EntriesHelper.insert(context, parsed)
                    imported++
                }
            } else if (existing.startTimestamp != parsed.startTimestamp ||
                existing.durationSeconds != parsed.durationSeconds ||
                existing.intensity != parsed.intensity ||
                existing.mood != parsed.mood ||
                existing.behavior != parsed.behavior ||
                existing.measure != parsed.measure ||
                existing.triggers != parsed.triggers ||
                existing.activity != parsed.activity ||
                existing.location != parsed.location ||
                existing.notes != parsed.notes ||
                existing.customAnswers != parsed.customAnswers
            ) {
                parsed.id = existing.id
                EntriesHelper.update(context, parsed)
                updated++
            }
        }

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastCalendar = prefs.getLong("sync_calendar_id", -1L)
        val calendarChanged = lastCalendar != -1L && lastCalendar != calendarId

        var removed = 0
        if (!calendarChanged) {
            for (s in local) {
                if (s.calendarEventId > 0 &&
                    !eventDescriptions.containsKey(s.calendarEventId)
                ) {
                    EntriesHelper.delete(context, s)
                    removed++
                }
            }
        }
        prefs.edit().putLong("sync_calendar_id", calendarId).apply()
        SyncResult(imported, updated, removed)
    }
}
