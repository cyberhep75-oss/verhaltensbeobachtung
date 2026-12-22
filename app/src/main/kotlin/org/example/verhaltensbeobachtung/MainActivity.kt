package org.example.verhaltensbeobachtung

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: EntryAdapter
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawerLayout = findViewById(R.id.drawer_layout)
        bottomNav = findViewById(R.id.bottom_nav)

        adapter = EntryAdapter(
            onLongPress = { entry -> confirmDelete(entry) },
            onOpen = { entry ->
                startActivity(Intent(this, FormActivity::class.java).apply {
                    putExtra(FormActivity.EXTRA_ENTRY_ID, entry.id)
                })
            }
        )
        findViewById<RecyclerView>(R.id.recycler).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }

        findViewById<TextView>(R.id.menu_btn).setOnClickListener {
            drawerLayout.openDrawer(Gravity.START)
        }

        findViewById<Button>(R.id.start_btn).setOnClickListener {
            val intent = Intent(this, BehaviorTimerService::class.java)
            intent.putExtra(BehaviorTimerService.EXTRA_START_TS, System.currentTimeMillis())
            ContextCompat.startForegroundService(this, intent)
            startActivity(Intent(this, TimerActivity::class.java))
        }

        findViewById<Button>(R.id.add_btn).setOnClickListener {
            startActivity(Intent(this, FormActivity::class.java).apply {
                putExtra(FormActivity.EXTRA_START_TS, System.currentTimeMillis())
                putExtra(FormActivity.EXTRA_DURATION, 0)
            })
        }

        findViewById<TextView>(R.id.calendar_info_tv).setOnClickListener {
            requestCalendarPicker()
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_start -> {
                    showPage(R.id.page_start)
                    true
                }
                R.id.nav_list -> {
                    showPage(R.id.page_list)
                    true
                }
                R.id.nav_stats -> {
                    startActivity(Intent(this, StatsActivity::class.java))
                    false
                }
                else -> false
            }
        }

        findViewById<NavigationView>(R.id.nav_view)
            .setNavigationItemSelectedListener { item ->
                drawerLayout.closeDrawer(Gravity.START)
                when (item.itemId) {
                    R.id.nav_drawer_start -> {
                        bottomNav.selectedItemId = R.id.nav_start
                        true
                    }
                    R.id.nav_drawer_list -> {
                        bottomNav.selectedItemId = R.id.nav_list
                        true
                    }
                    R.id.nav_drawer_stats -> {
                        startActivity(Intent(this, StatsActivity::class.java))
                        true
                    }
                    R.id.nav_drawer_criteria -> {
                        startActivity(Intent(this, CriteriaActivity::class.java))
                        true
                    }
                    R.id.nav_drawer_calendar -> {
                        requestCalendarPicker()
                        true
                    }
                    R.id.nav_drawer_export -> {
                        exportCsv()
                        true
                    }
                    else -> false
                }
            }

        lifecycleScope.launch {
            SeedHelper.seedIfEmpty(this@MainActivity)
        }

        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            ActivityCompat.checkSelfPermission(
                this, android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1
            )
        }
    }

    private fun showPage(pageId: Int) {
        findViewById<View>(R.id.page_start).isVisible = pageId == R.id.page_start
        findViewById<View>(R.id.page_list).isVisible = pageId == R.id.page_list
    }

    private fun requestCalendarPicker() {
        if (ActivityCompat.checkSelfPermission(
                this, android.Manifest.permission.READ_CALENDAR
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            showCalendarPicker()
        } else {
            calendarPermissionLauncher.launch(android.Manifest.permission.READ_CALENDAR)
        }
    }

    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(Gravity.START)) {
            drawerLayout.closeDrawer(Gravity.START)
        } else {
            super.onBackPressed()
        }
    }

    private val calendarPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) showCalendarPicker()
        }

    private fun showCalendarPicker() {
        lifecycleScope.launch {
            val calendars = CalendarHelper.getWritableCalendars(this@MainActivity)
            if (calendars.isEmpty()) {
                Toast.makeText(
                    this@MainActivity, R.string.no_calendar, Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            val labels = calendars
                .map { "${it.name} (${it.account})" }
                .toTypedArray()
            val storedId = CalendarHelper.getSelectedCalendarId(this@MainActivity)
            val effectiveId = if (calendars.any { it.id == storedId }) {
                storedId
            } else {
                calendars.firstOrNull()?.id ?: -1L
            }
            val checkedIndex = calendars.indexOfFirst { it.id == effectiveId }
            AlertDialog.Builder(this@MainActivity)
                .setTitle(R.string.choose_calendar)
                .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                    CalendarHelper.setSelectedCalendarId(
                        this@MainActivity, calendars[which].id
                    )
                    dialog.dismiss()
                    Toast.makeText(
                        this@MainActivity, R.string.calendar_selected, Toast.LENGTH_SHORT
                    ).show()
                    refresh()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            if (ActivityCompat.checkSelfPermission(
                    this@MainActivity, android.Manifest.permission.READ_CALENDAR
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                val result = CalendarHelper.sync(this@MainActivity)
                if (result.imported + result.updated + result.removed > 0) {
                    Toast.makeText(
                        this@MainActivity,
                        getString(
                            R.string.sync_done,
                            result.imported, result.updated, result.removed
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            refresh()
        }
    }

    private fun refresh() {
        lifecycleScope.launch {
            val list = EntriesHelper.getAll(this@MainActivity)
            adapter.submit(list)

            val now = Calendar.getInstance()
            val monthCount = list.count {
                val c = Calendar.getInstance()
                c.timeInMillis = it.startTimestamp
                c.get(Calendar.MONTH) == now.get(Calendar.MONTH) &&
                    c.get(Calendar.YEAR) == now.get(Calendar.YEAR)
            }

            findViewById<TextView>(R.id.stats_tv).text =
                getString(R.string.stats_format, list.size, monthCount)

            val last = list.firstOrNull()
            val lastCard = findViewById<View>(R.id.dash_last_card)
            if (last == null) {
                findViewById<TextView>(R.id.free_tv).text = "–"
                findViewById<TextView>(R.id.free_label_tv).text =
                    getString(R.string.no_entries_yet)
                lastCard.isVisible = false
            } else {
                val days =
                    ((System.currentTimeMillis() - last.startTimestamp) / 86400000L).toInt()
                findViewById<TextView>(R.id.free_tv).text = days.toString()
                findViewById<TextView>(R.id.free_label_tv).text =
                    if (days == 1) getString(R.string.free_day_label)
                    else getString(R.string.free_days_label)
                lastCard.isVisible = true
                val fmt = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault())
                findViewById<TextView>(R.id.dash_last_tv).text = getString(
                    R.string.dash_last_format,
                    fmt.format(Date(last.startTimestamp)),
                    last.behavior.ifBlank { getString(R.string.behavior_unknown) },
                    Utils.fmtDuration(last.durationSeconds)
                )
                findViewById<TextView>(R.id.dash_relative_tv).text = when (days) {
                    0 -> getString(R.string.relative_today)
                    1 -> getString(R.string.relative_yesterday)
                    else -> getString(R.string.relative_days, days)
                }
            }

            findViewById<TextView>(R.id.empty_tv).isVisible = list.isEmpty()

            val infoView = findViewById<TextView>(R.id.calendar_info_tv)
            if (ActivityCompat.checkSelfPermission(
                    this@MainActivity, android.Manifest.permission.READ_CALENDAR
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                val calendars = CalendarHelper.getWritableCalendars(this@MainActivity)
                val storedId = CalendarHelper.getSelectedCalendarId(this@MainActivity)
                val effective = calendars.firstOrNull { it.id == storedId }
                    ?: calendars.firstOrNull()
                infoView.text = if (effective != null) {
                    getString(
                        R.string.sync_calendar_current,
                        effective.name, effective.account
                    )
                } else {
                    getString(R.string.sync_calendar_none)
                }
            } else {
                infoView.text = getString(R.string.sync_calendar_none)
            }
        }
    }

    private fun confirmDelete(entry: BehaviorEntry) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_title)
            .setPositiveButton(R.string.yes) { _, _ ->
                lifecycleScope.launch {
                    if (entry.calendarEventId > 0) {
                        CalendarHelper.deleteEvent(
                            this@MainActivity, entry.calendarEventId
                        )
                    }
                    EntriesHelper.delete(this@MainActivity, entry)
                    refresh()
                }
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun exportCsv() {
        lifecycleScope.launch {
            val list = EntriesHelper.getAll(this@MainActivity)
            if (list.isEmpty()) {
                Toast.makeText(this@MainActivity, R.string.no_entries_csv, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val fieldNames = EntriesHelper.customFields(this@MainActivity)
                .associate { it.id to it.name }
            val csv = CsvExporter.build(list, fieldNames)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
                putExtra(Intent.EXTRA_TEXT, csv)
            }
            startActivity(Intent.createChooser(send, getString(R.string.export_csv)))
        }
    }
}
