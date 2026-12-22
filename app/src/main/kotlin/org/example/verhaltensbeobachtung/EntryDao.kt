package org.example.verhaltensbeobachtung

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface EntryDao {
    @Insert
    suspend fun insert(entry: BehaviorEntry): Long

    @Delete
    suspend fun delete(entry: BehaviorEntry)

    @Update
    suspend fun update(entry: BehaviorEntry)

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun getById(id: Long): BehaviorEntry?

    @Query("SELECT * FROM entries ORDER BY startTimestamp DESC")
    suspend fun getAll(): List<BehaviorEntry>
}
