package org.example.verhaltensbeobachtung

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [BehaviorEntry::class, CategoryValue::class, CustomField::class, FieldOption::class],
    version = 3,
    exportSchema = false
)
abstract class EntriesDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao
    abstract fun categoryValueDao(): CategoryValueDao
    abstract fun customFieldDao(): CustomFieldDao

    companion object {
        @Volatile
        private var instance: EntriesDatabase? = null

        fun getInstance(context: Context): EntriesDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    EntriesDatabase::class.java,
                    "entries.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
