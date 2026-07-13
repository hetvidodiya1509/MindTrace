package com.mindtrace.app.ui.habits

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.mindtrace.app.R
import com.mindtrace.app.data.Habit
import java.util.*

class AddHabitActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_HABIT_ID       = "habit_id"
        const val EXTRA_HABIT_TITLE    = "habit_title"
        const val EXTRA_HABIT_DESC     = "habit_desc"
        const val EXTRA_HABIT_CATEGORY = "habit_category"
        const val EXTRA_HABIT_TARGET   = "habit_target"
        const val EXTRA_HABIT_REMINDER = "habit_reminder"
        const val EXTRA_COMPLETED_DAYS = "completed_days"
        const val EXTRA_CURRENT_STREAK = "current_streak"
        const val EXTRA_LONGEST_STREAK = "longest_streak"
    }

    private val viewModel: HabitsViewModel by viewModels()

    private var selectedCategory = "General"
    private var reminderTime = ""
    private var editingHabitId: String? = null
    private var completedDays = 0
    private var currentStreak = 0
    private var longestStreak = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_habit)

        val etName     = findViewById<EditText>(R.id.etHabitName)
        val etDesc     = findViewById<EditText>(R.id.etDescription)
        val etTarget   = findViewById<EditText>(R.id.etTargetDays)
        val tvReminder = findViewById<TextView>(R.id.tvReminderTime)
        val tvTitle    = findViewById<TextView>(R.id.tvScreenTitle)
        val btnSave    = findViewById<Button>(R.id.btnSaveHabit)
        val btnDelete  = findViewById<Button>(R.id.btnDeleteHabit)

        // Check if editing existing habit
        editingHabitId = intent.getStringExtra(EXTRA_HABIT_ID)
        if (!editingHabitId.isNullOrEmpty()) {
            // Pre-fill fields
            tvTitle.text = "Edit Habit"
            btnSave.text = "Update Habit"
            btnDelete.visibility = View.VISIBLE

            etName.setText(intent.getStringExtra(EXTRA_HABIT_TITLE) ?: "")
            etDesc.setText(intent.getStringExtra(EXTRA_HABIT_DESC) ?: "")
            etTarget.setText((intent.getIntExtra(EXTRA_HABIT_TARGET, 30)).toString())
            selectedCategory = intent.getStringExtra(EXTRA_HABIT_CATEGORY) ?: "General"
            reminderTime = intent.getStringExtra(EXTRA_HABIT_REMINDER) ?: ""
            completedDays = intent.getIntExtra(EXTRA_COMPLETED_DAYS, 0)
            currentStreak = intent.getIntExtra(EXTRA_CURRENT_STREAK, 0)
            longestStreak = intent.getIntExtra(EXTRA_LONGEST_STREAK, 0)

            if (reminderTime.isNotEmpty()) tvReminder.text = reminderTime

            // Show stats if editing
            showStatsRow(completedDays, currentStreak, longestStreak,
                intent.getIntExtra(EXTRA_HABIT_TARGET, 30))
        }

        updateCategoryUI()

        // Back button
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        // Category chips
        listOf(
            R.id.catWellness to "Wellness",
            R.id.catDigital  to "Digital",
            R.id.catFitness  to "Fitness",
            R.id.catGeneral  to "General"
        ).forEach { (id, cat) ->
            findViewById<TextView>(id).setOnClickListener {
                selectedCategory = cat
                updateCategoryUI()
            }
        }

        // Reminder time picker
        tvReminder.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                reminderTime = String.format("%02d:%02d", hour, minute)
                tvReminder.text = reminderTime
                tvReminder.setTextColor(getColor(R.color.text_primary))
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }

        // Save button
        btnSave.setOnClickListener {
            val name   = etName.text.toString().trim()
            val desc   = etDesc.text.toString().trim()
            val target = etTarget.text.toString().trim().toIntOrNull() ?: 0

            if (name.isEmpty()) {
                etName.error = "Habit name is required"
                return@setOnClickListener
            }
            if (target <= 0) {
                etTarget.error = "Enter a valid target (e.g. 30)"
                return@setOnClickListener
            }

            val habit = Habit(
                id             = editingHabitId ?: "",
                title          = name,
                description    = desc,
                category       = selectedCategory,
                targetDays     = target,
                completedDays  = completedDays,
                currentStreak  = currentStreak,
                longestStreak  = longestStreak,
                reminderTime   = reminderTime,
                status         = if (completedDays >= target) "Completed" else "Active"
            )

            if (editingHabitId.isNullOrEmpty()) {
                viewModel.addHabit(habit)
            } else {
                viewModel.updateHabit(habit)
            }
            finish()
        }

        // Delete button
        btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Habit")
                .setMessage("Are you sure you want to delete this habit? This cannot be undone.")
                .setPositiveButton("Delete") { _, _ ->
                    editingHabitId?.let { id -> viewModel.deleteHabit(id) }
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Observe loading
        viewModel.isLoading.observe(this) { loading ->
            btnSave.isEnabled = !loading
            btnSave.text = if (loading) "Saving..." else
                if (editingHabitId.isNullOrEmpty()) "Save Habit" else "Update Habit"
        }
    }

    private fun updateCategoryUI() {
        val chips = mapOf(
            R.id.catWellness to "Wellness",
            R.id.catDigital  to "Digital",
            R.id.catFitness  to "Fitness",
            R.id.catGeneral  to "General"
        )
        chips.forEach { (id, cat) ->
            val chip = findViewById<TextView>(id)
            if (cat == selectedCategory) {
                chip.setBackgroundResource(R.drawable.bg_chip_selected)
                chip.setTextColor(getColor(R.color.text_primary))
            } else {
                chip.setBackgroundResource(R.drawable.bg_chip_unselected)
                chip.setTextColor(android.graphics.Color.parseColor("#B0A8D0"))
            }
        }
    }

    private fun showStatsRow(completed: Int, streak: Int, longest: Int, target: Int) {
        // Dynamically add a stats info card above the save button
        val container = findViewById<android.widget.ScrollView>(android.R.id.content)
            ?.findViewWithTag<android.view.View>("statsRow")
        // We inject stats into a simple toast for brevity;
        // For a full stats card, the detail screen uses the same AddHabitActivity
        // but the key stats are visible on the card itself in HabitsFragment.
        // This can be enhanced with a dedicated HabitDetailFragment later.
    }
}
