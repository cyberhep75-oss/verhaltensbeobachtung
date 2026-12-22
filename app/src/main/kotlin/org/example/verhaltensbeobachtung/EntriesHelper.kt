package org.example.verhaltensbeobachtung

import android.content.Context

object EntriesHelper {
    private fun db(context: Context) = EntriesDatabase.getInstance(context)

    suspend fun insert(context: Context, entry: BehaviorEntry) =
        db(context).entryDao().insert(entry)

    suspend fun delete(context: Context, entry: BehaviorEntry) =
        db(context).entryDao().delete(entry)

    suspend fun update(context: Context, entry: BehaviorEntry) =
        db(context).entryDao().update(entry)

    suspend fun getById(context: Context, id: Long): BehaviorEntry? =
        db(context).entryDao().getById(id)

    suspend fun getAll(context: Context): List<BehaviorEntry> = db(context).entryDao().getAll()

    suspend fun categoryValues(context: Context, category: String) =
        db(context).categoryValueDao().getForCategory(category)

    suspend fun addCategoryValue(context: Context, category: String, value: String) {
        db(context).categoryValueDao().insert(CategoryValue(category = category, value = value))
    }

    suspend fun deleteCategoryValue(context: Context, value: CategoryValue) =
        db(context).categoryValueDao().delete(value)

    suspend fun customFields(context: Context): List<CustomField> =
        db(context).customFieldDao().getFields()

    suspend fun fieldOptions(context: Context, fieldId: Long): List<FieldOption> =
        db(context).customFieldDao().getOptions(fieldId)

    suspend fun addCustomField(context: Context, field: CustomField, options: List<String>) {
        val dao = db(context).customFieldDao()
        val id = dao.insertField(field)
        options.forEach { dao.insertOption(FieldOption(fieldId = id, value = it)) }
    }

    suspend fun deleteCustomField(context: Context, field: CustomField) {
        val dao = db(context).customFieldDao()
        dao.deleteOptions(field.id)
        dao.deleteField(field)
    }
}
