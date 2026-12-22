package org.example.verhaltensbeobachtung

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "entries")
data class BehaviorEntry(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    var startTimestamp: Long = 0L,
    var durationSeconds: Int = 0,
    var intensity: Int = 2,
    var mood: Int = 2,
    var behavior: String = "",
    var measure: String = "",
    var triggers: String = "",
    var activity: String = "",
    var location: String = "",
    var notes: String = "",
    var customAnswers: String = "",
    var calendarEventId: Long = -1L
)
