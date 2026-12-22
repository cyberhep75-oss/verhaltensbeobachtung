package org.example.verhaltensbeobachtung

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "category_values")
data class CategoryValue(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    var category: String = "",
    var value: String = ""
)

@Entity(tableName = "custom_fields")
data class CustomField(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    var name: String = "",
    var answerType: Int = 0,
    var position: Int = 0
)

@Entity(tableName = "field_options")
data class FieldOption(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    var fieldId: Long = 0,
    var value: String = ""
)

@Dao
interface CategoryValueDao {
    @Insert
    suspend fun insert(value: CategoryValue): Long

    @Delete
    suspend fun delete(value: CategoryValue)

    @Query("SELECT * FROM category_values WHERE category = :category ORDER BY value")
    suspend fun getForCategory(category: String): List<CategoryValue>
}

@Dao
interface CustomFieldDao {
    @Insert
    suspend fun insertField(field: CustomField): Long

    @Delete
    suspend fun deleteField(field: CustomField)

    @Query("SELECT * FROM custom_fields ORDER BY position, id")
    suspend fun getFields(): List<CustomField>

    @Insert
    suspend fun insertOption(option: FieldOption): Long

    @Query("DELETE FROM field_options WHERE fieldId = :fieldId")
    suspend fun deleteOptions(fieldId: Long)

    @Query("SELECT * FROM field_options WHERE fieldId = :fieldId ORDER BY id")
    suspend fun getOptions(fieldId: Long): List<FieldOption>
}
