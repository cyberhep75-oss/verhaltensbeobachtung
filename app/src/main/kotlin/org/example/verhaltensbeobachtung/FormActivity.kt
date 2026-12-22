package org.example.verhaltensbeobachtung

import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FormActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_START_TS = "start_ts"
        const val EXTRA_DURATION = "duration"
        const val EXTRA_ENTRY_ID = "entry_id"
    }

    private var intensity = 2
    private var mood = 2
    private lateinit var entry: BehaviorEntry
    private var isEdit = false
    private var fields: List<CustomField> = emptyList()
    private val singleViews = mutableMapOf<Long, Spinner>()
    private val multiChecks = mutableMapOf<Long, List<CheckBox>>()
    private val textViews = mutableMapOf<Long, EditText>()
    private var triggerChecks = listOf<CheckBox>()
    private val spinnerValues = mutableMapOf<Int, List<String>>()
    private val placeholderSpinners = mutableSetOf<Int>()

    private val calendarPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                insertCalendarEvent()
            } else {
                Toast.makeText(
                    applicationContext,
                    R.string.calendar_permission_needed,
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val intensityIds = listOf(R.id.intensity_0, R.id.intensity_1, R.id.intensity_2, R.id.intensity_3, R.id.intensity_4)
    private val moodIds = listOf(R.id.mood_0, R.id.mood_1, R.id.mood_2, R.id.mood_3, R.id.mood_4)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_form)
        isEdit = intent.hasExtra(EXTRA_ENTRY_ID)

        findViewById<CheckBox>(R.id.cb_calendar).isChecked = if (isEdit) {
            false
        } else {
            getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
                .getBoolean("calendar_sync", true)
        }

        intensityIds.forEachIndexed { index, id ->
            findViewById<Button>(id).setOnClickListener {
                intensity = index
                highlightIntensity()
            }
        }

        moodIds.forEachIndexed { index, id ->
            findViewById<TextView>(id).setOnClickListener {
                mood = index
                highlightMood()
            }
        }

        findViewById<TextView>(R.id.back_btn).setOnClickListener { finish() }
        findViewById<TextView>(R.id.cancel_btn).setOnClickListener { finish() }
        findViewById<TextView>(R.id.save_btn).setOnClickListener { save() }

        lifecycleScope.launch {
            if (isEdit) {
                entry = EntriesHelper.getById(
                    this@FormActivity, intent.getLongExtra(EXTRA_ENTRY_ID, -1L)
                ) ?: BehaviorEntry()
            } else {
                entry = BehaviorEntry()
                entry.startTimestamp =
                    intent.getLongExtra(EXTRA_START_TS, System.currentTimeMillis())
                entry.durationSeconds = intent.getIntExtra(EXTRA_DURATION, 0)
            }
            intensity = entry.intensity
            mood = entry.mood
            setupHeader()
            setupValueLists()
            setupCustomFields()
            fillExistingValues()
        }
    }

    private fun setupHeader() {
        findViewById<TextView>(R.id.form_title_tv).text = getString(
            if (isEdit) R.string.form_title_edit else R.string.form_title_new
        )
        findViewById<TextView>(R.id.date_tv).text = SimpleDateFormat(
            "EEEE, dd. MMM yyyy, HH:mm", Locale.getDefault()
        ).format(Date(entry.startTimestamp))
        findViewById<TextView>(R.id.duration_tv).text = getString(
            R.string.duration_auto, entry.durationSeconds / 60, entry.durationSeconds % 60
        )
        highlightIntensity()
        highlightMood()
    }

    private fun highlightIntensity() {
        intensityIds.forEachIndexed { i, id ->
            findViewById<Button>(id).alpha = if (i == intensity) 1f else 0.35f
        }
    }

    private fun highlightMood() {
        moodIds.forEachIndexed { i, id ->
            findViewById<TextView>(id).alpha = if (i == mood) 1f else 0.35f
        }
    }

    private suspend fun setupValueLists() {
        val spinners = listOf(
            "behavior" to R.id.behavior_spinner,
            "measure" to R.id.measure_spinner,
            "activity" to R.id.activity_spinner,
            "location" to R.id.location_spinner
        )
        spinners.forEach { (category, spinnerId) ->
            val values = EntriesHelper.categoryValues(this, category).map { it.value }
            val withPlaceholder = category != "behavior"
            if (withPlaceholder) placeholderSpinners.add(spinnerId)
            val displayValues =
                if (withPlaceholder) listOf(getString(R.string.please_select)) + values
                else values
            spinnerValues[spinnerId] = displayValues
            findViewById<Spinner>(spinnerId).adapter = ArrayAdapter(
                this, android.R.layout.simple_spinner_dropdown_item, displayValues
            )
        }

        val triggerContainer = findViewById<LinearLayout>(R.id.trigger_container)
        triggerContainer.removeAllViews()
        triggerChecks = EntriesHelper.categoryValues(this, "trigger").map { item ->
            CheckBox(this).apply {
                text = item.value
                textSize = 14f
                triggerContainer.addView(this)
            }
        }
    }

    private suspend fun setupCustomFields() {
        fields = EntriesHelper.customFields(this)
        val container = findViewById<LinearLayout>(R.id.custom_fields_container)
        container.removeAllViews()

        fields.forEach { field ->
            addSectionLabel(container, field.name)
            when (field.answerType) {
                0 -> {
                    val options = EntriesHelper.fieldOptions(this, field.id).map { it.value }
                    val spinner = Spinner(this)
                    spinner.adapter = ArrayAdapter(
                        this, android.R.layout.simple_spinner_dropdown_item, options
                    )
                    singleViews[field.id] = spinner
                    container.addView(spinner)
                }
                1 -> {
                    val checks = EntriesHelper.fieldOptions(this, field.id).map { option ->
                        CheckBox(this).apply { text = option.value; textSize = 14f }
                    }
                    multiChecks[field.id] = checks
                    checks.forEach { container.addView(it) }
                }
                2 -> {
                    val edit = EditText(this)
                    edit.inputType = InputType.TYPE_CLASS_TEXT
                    textViews[field.id] = edit
                    container.addView(edit)
                }
                else -> {
                    val edit = EditText(this)
                    edit.inputType = InputType.TYPE_CLASS_NUMBER or
                        InputType.TYPE_NUMBER_FLAG_DECIMAL
                    textViews[field.id] = edit
                    container.addView(edit)
                }
            }
        }
    }

    private fun fillExistingValues() {
        if (!isEdit) return

        mapOf(
            R.id.behavior_spinner to entry.behavior,
            R.id.measure_spinner to entry.measure,
            R.id.activity_spinner to entry.activity,
            R.id.location_spinner to entry.location
        ).forEach { (spinnerId, value) ->
            val values = spinnerValues[spinnerId] ?: return@forEach
            var index = values.indexOf(value)
            if (index < 0 && value.isBlank() && spinnerId in placeholderSpinners) index = 0
            if (index >= 0) findViewById<Spinner>(spinnerId).setSelection(index)
        }

        val selectedTriggers = entry.triggers.split(",").map { it.trim() }
        triggerChecks.forEach {
            it.isChecked = selectedTriggers.contains(it.text.toString())
        }

        findViewById<EditText>(R.id.notes_et).setText(entry.notes)

        val answers = entry.customAnswers.split("|").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val fieldId = part.substring(0, idx).toLongOrNull() ?: return@mapNotNull null
            fieldId to part.substring(idx + 1)
        }.toMap()

        fields.forEach { field ->
            val answer = answers[field.id] ?: return@forEach
            when (field.answerType) {
                0 -> {
                    val spinner = singleViews[field.id] ?: return@forEach
                    val count = spinner.adapter?.count ?: 0
                    for (i in 0 until count) {
                        if (spinner.adapter.getItem(i).toString() == answer) {
                            spinner.setSelection(i)
                            break
                        }
                    }
                }
                1 -> {
                    val selected = answer.split(",").map { it.trim() }
                    multiChecks[field.id].orEmpty().forEach {
                        it.isChecked = selected.contains(it.text.toString())
                    }
                }
                else -> textViews[field.id]?.setText(answer)
            }
        }
    }

    private fun addSectionLabel(container: LinearLayout, text: String) {
        val label = TextView(this)
        label.text = text
        label.textSize = 12f
        label.setTypeface(label.typeface, Typeface.BOLD)
        label.setTextColor(ContextCompat.getColor(this, R.color.gray_text))
        label.setPadding(0, dp(20), 0, 0)
        container.addView(label)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun spinnerValue(spinnerId: Int): String {
        val spinner = findViewById<Spinner>(spinnerId)
        if (spinnerId in placeholderSpinners && spinner.selectedItemPosition == 0) return ""
        return spinner.selectedItem?.toString() ?: ""
    }

    private fun save() {
        entry.intensity = intensity
        entry.mood = mood
        entry.notes = findViewById<EditText>(R.id.notes_et).text.toString()
        entry.behavior = spinnerValue(R.id.behavior_spinner)
        entry.measure = spinnerValue(R.id.measure_spinner)
        entry.activity = spinnerValue(R.id.activity_spinner)
        entry.location = spinnerValue(R.id.location_spinner)
        entry.triggers = triggerChecks
            .filter { it.isChecked }
            .joinToString(", ") { it.text.toString() }

        entry.customAnswers = fields.mapNotNull { field ->
            val answer = when (field.answerType) {
                0 -> singleViews[field.id]?.selectedItem?.toString() ?: ""
                1 -> multiChecks[field.id].orEmpty()
                    .filter { it.isChecked }
                    .joinToString(", ") { it.text.toString() }
                else -> textViews[field.id]?.text?.toString() ?: ""
            }
            if (answer.isBlank()) null else "${field.id}=$answer"
        }.joinToString("|")

        lifecycleScope.launch {
            if (isEdit) {
                EntriesHelper.update(this@FormActivity, entry)
            } else {
                entry.id = EntriesHelper.insert(this@FormActivity, entry)
            }
            val useCalendar = findViewById<CheckBox>(R.id.cb_calendar).isChecked
            getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
                .edit().putBoolean("calendar_sync", useCalendar).apply()
            if (useCalendar) {
                ensureCalendarPermission()
            }
            Toast.makeText(this@FormActivity, R.string.saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun ensureCalendarPermission() {
        if (ActivityCompat.checkSelfPermission(
                this, android.Manifest.permission.WRITE_CALENDAR
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            insertCalendarEvent()
        } else {
            calendarPermissionLauncher.launch(android.Manifest.permission.WRITE_CALENDAR)
        }
    }

    private fun insertCalendarEvent() {
        val context = applicationContext
        val current = entry
        @Suppress("DEPRECATION")
        kotlinx.coroutines.GlobalScope.launch {
            val id = if (current.calendarEventId > 0) {
                CalendarHelper.updateEvent(context, current)
            } else {
                CalendarHelper.insertEvent(context, current)
            }
            if (id > 0 && id != current.calendarEventId) {
                current.calendarEventId = id
                EntriesHelper.update(context, current)
            }
        }
    }
}
