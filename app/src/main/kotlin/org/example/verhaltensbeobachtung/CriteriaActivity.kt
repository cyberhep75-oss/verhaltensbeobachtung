package org.example.verhaltensbeobachtung

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class CriteriaActivity : AppCompatActivity() {

    private val categories = listOf(
        "behavior" to R.string.behavior,
        "measure" to R.string.measure,
        "trigger" to R.string.triggers,
        "activity" to R.string.activity,
        "location" to R.string.location
    )

    private lateinit var container: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_criteria)
        findViewById<TextView>(R.id.back_btn).setOnClickListener { finish() }
        container = findViewById(R.id.criteria_container)
        refresh()
    }

    private fun refresh() {
        lifecycleScope.launch {
            container.removeAllViews()

            addSectionTitle(getString(R.string.categories_title))

            for ((key, labelRes) in categories) {
                addSubTitle(getString(labelRes))
                val values = EntriesHelper.categoryValues(this@CriteriaActivity, key)
                if (values.isEmpty()) {
                    addInfoText(getString(R.string.no_values))
                } else {
                    values.forEach { item ->
                        addValueRow(item.value) { confirmDeleteValue(item) }
                    }
                }
                addPlainButton("+ " + getString(R.string.add_value)) {
                    showAddValueDialog(key)
                }
            }

            addSectionTitle(getString(R.string.custom_fields_title))
            val fields = EntriesHelper.customFields(this@CriteriaActivity)
            fields.forEach { field ->
                val options = EntriesHelper.fieldOptions(this@CriteriaActivity, field.id)
                    .joinToString(", ") { it.value }
                addFieldRow(field, options) { confirmDeleteField(field) }
            }
            addPlainButton("+ " + getString(R.string.add_field)) { showAddFieldDialog() }
        }
    }

    private fun addSectionTitle(text: String) {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 18f
        tv.setTypeface(tv.typeface, Typeface.BOLD)
        tv.setPadding(0, dp(24), 0, 0)
        container.addView(tv)
    }

    private fun addSubTitle(text: String) {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 12f
        tv.setTypeface(tv.typeface, Typeface.BOLD)
        tv.setTextColor(ContextCompat.getColor(this, R.color.gray_text))
        tv.setPadding(0, dp(16), 0, 0)
        container.addView(tv)
    }

    private fun addInfoText(text: String) {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 13f
        tv.setTextColor(ContextCompat.getColor(this, R.color.gray_text))
        container.addView(tv)
    }

    private fun addValueRow(text: String, onDelete: () -> Unit) {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL

        val label = TextView(this)
        label.text = text
        label.textSize = 15f
        label.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        row.addView(label)

        val button = Button(this)
        button.text = "X"
        button.setOnClickListener { onDelete() }
        row.addView(button)

        container.addView(row)
    }

    private fun addFieldRow(field: CustomField, options: String, onDelete: () -> Unit) {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
        row.setPadding(0, dp(12), 0, 0)

        val title = TextView(this)
        title.text = "${field.name}  -  ${answerTypeLabel(field.answerType)}"
        title.textSize = 15f
        title.setTypeface(title.typeface, Typeface.BOLD)
        row.addView(title)

        if (options.isNotBlank()) {
            val sub = TextView(this)
            sub.text = options
            sub.textSize = 13f
            sub.setTextColor(ContextCompat.getColor(this, R.color.gray_text))
            row.addView(sub)
        }

        val hint = TextView(this)
        hint.text = getString(R.string.longpress_to_delete)
        hint.textSize = 11f
        hint.setTextColor(ContextCompat.getColor(this, R.color.gray_text))
        row.addView(hint)

        row.setOnLongClickListener { onDelete(); true }
        container.addView(row)
    }

    private fun addPlainButton(text: String, onClick: () -> Unit) {
        val button = Button(this)
        button.text = text
        button.textSize = 13f
        button.setOnClickListener { onClick() }
        container.addView(button)
    }

    private fun answerTypeLabel(type: Int): String = when (type) {
        0 -> getString(R.string.type_single)
        1 -> getString(R.string.type_multi)
        2 -> getString(R.string.type_text)
        else -> getString(R.string.type_number)
    }

    private fun showAddValueDialog(category: String) {
        val input = EditText(this)
        input.hint = getString(R.string.value_hint)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.add_value))
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ ->
                val value = input.text.toString().trim()
                if (value.isEmpty()) {
                    Toast.makeText(this, R.string.name_empty_error, Toast.LENGTH_SHORT).show()
                } else {
                    lifecycleScope.launch {
                        EntriesHelper.addCategoryValue(this@CriteriaActivity, category, value)
                        refresh()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showAddFieldDialog() {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(dp(16), dp(8), dp(16), 0)

        val nameInput = EditText(this)
        nameInput.hint = getString(R.string.field_name_hint)
        layout.addView(nameInput)

        val typeSpinner = Spinner(this)
        val typeLabels = listOf(
            getString(R.string.type_single),
            getString(R.string.type_multi),
            getString(R.string.type_text),
            getString(R.string.type_number)
        )
        typeSpinner.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, typeLabels)
        layout.addView(typeSpinner)

        val optionsInput = EditText(this)
        optionsInput.hint = getString(R.string.options_hint)
        layout.addView(optionsInput)

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.add_field))
            .setView(layout)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = nameInput.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(this, R.string.name_empty_error, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val options = optionsInput.text.toString()
                    .split(",").map { it.trim() }.filter { it.isNotEmpty() }
                lifecycleScope.launch {
                    val position = (EntriesHelper.customFields(this@CriteriaActivity)
                        .maxOfOrNull { it.position } ?: -1) + 1
                    EntriesHelper.addCustomField(
                        this@CriteriaActivity,
                        CustomField(
                            name = name,
                            answerType = typeSpinner.selectedItemPosition,
                            position = position
                        ),
                        options
                    )
                    refresh()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmDeleteValue(item: CategoryValue) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_value_title)
            .setPositiveButton(R.string.yes) { _, _ ->
                lifecycleScope.launch {
                    EntriesHelper.deleteCategoryValue(this@CriteriaActivity, item)
                    refresh()
                }
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun confirmDeleteField(field: CustomField) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_field_title)
            .setPositiveButton(R.string.yes) { _, _ ->
                lifecycleScope.launch {
                    EntriesHelper.deleteCustomField(this@CriteriaActivity, field)
                    refresh()
                }
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
