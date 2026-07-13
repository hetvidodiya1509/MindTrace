package com.mindtrace.app.ui.habits

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.mindtrace.app.R
import com.mindtrace.app.data.Habit
import java.text.SimpleDateFormat
import java.util.*

class HabitsFragment : Fragment() {

    private val viewModel: HabitsViewModel by viewModels()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_habits, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Add New
        view.findViewById<TextView>(R.id.btnAddNew).setOnClickListener {
            startActivity(Intent(requireContext(), AddHabitActivity::class.java))
        }

        // Pull to refresh — just re-observes (Firestore is real-time anyway)
        view.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(
            R.id.swipeRefresh
        )?.apply {
            setColorSchemeResources(R.color.accent_cyan)
            setOnRefreshListener { isRefreshing = false }
        }

        // Observe streaks
        viewModel.overallStreak.observe(viewLifecycleOwner) { streak ->
            view.findViewById<TextView>(R.id.tvCurrentStreak)?.text = streak.toString()
        }
        viewModel.longestStreak.observe(viewLifecycleOwner) { longest ->
            view.findViewById<TextView>(R.id.tvLongestStreak)?.text = longest.toString()
        }

        // Observe habits list
        viewModel.habits.observe(viewLifecycleOwner) { habits ->
            renderWeekDots(view, habits)
            renderHabits(view, habits)
        }

        // Error toast
        viewModel.errorMsg.observe(viewLifecycleOwner) { msg ->
            if (!msg.isNullOrEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }
    }

    // ── Weekly dots row ──────────────────────────────────────────────────────

    private fun renderWeekDots(view: View, habits: List<Habit>) {
        val container = view.findViewById<LinearLayout>(R.id.llWeekDots) ?: return
        container.removeAllViews()
        val today = viewModel.today
        val weekDates = viewModel.weekDates // Mon..Sun

        // A date is "completed" if ANY active habit was completed that day
        val allCompletedDates = habits.flatMap { it.completedDates }.toSet()

        weekDates.forEachIndexed { i, date ->
            val col = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            // Dot
            val dot = View(requireContext()).apply {
                val size = 28
                layoutParams = LinearLayout.LayoutParams(
                    (size * resources.displayMetrics.density).toInt(),
                    (size * resources.displayMetrics.density).toInt()
                ).also { it.bottomMargin = 6 }

                background = when {
                    date == today -> {
                        // Today — cyan outline
                        resources.getDrawable(R.drawable.bg_dot_today, null)
                    }
                    date > today -> {
                        // Future — dim
                        resources.getDrawable(R.drawable.bg_dot_future, null)
                    }
                    allCompletedDates.contains(date) -> {
                        // Completed — orange/gold filled
                        resources.getDrawable(R.drawable.bg_dot_completed, null)
                    }
                    else -> {
                        // Missed — dim
                        resources.getDrawable(R.drawable.bg_dot_future, null)
                    }
                }
            }

            // Day letter label
            val label = TextView(requireContext()).apply {
                text = dayLetters[i]
                textSize = 12f
                setTextColor(
                    if (date == today) Color.parseColor("#00D4FF")
                    else Color.parseColor("#F59E0B")
                )
                gravity = android.view.Gravity.CENTER
            }

            col.addView(dot)
            col.addView(label)
            container.addView(col)
        }
    }

    // ── Habits list ──────────────────────────────────────────────────────────

    private fun renderHabits(view: View, habits: List<Habit>) {
        val container = view.findViewById<LinearLayout>(R.id.llHabitsContainer) ?: return
        val emptyState = view.findViewById<LinearLayout>(R.id.llEmptyState)

        container.removeAllViews()

        val activeHabits = habits.filter { it.status == "Active" }

        if (activeHabits.isEmpty()) {
            emptyState?.visibility = View.VISIBLE
        } else {
            emptyState?.visibility = View.GONE
            activeHabits.forEach { habit ->
                val cardView = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_habit, container, false)
                bindHabitCard(cardView, habit)
                container.addView(cardView)
            }
        }
    }

    private fun bindHabitCard(cardView: View, habit: Habit) {
        val isCompleted = viewModel.isCompletedToday(habit)
        val progress = viewModel.getProgress(habit)

        // Title & description
        cardView.findViewById<TextView>(R.id.tvHabitTitle)?.text = habit.title
        cardView.findViewById<TextView>(R.id.tvHabitDesc)?.text = habit.description

        // Progress bar & label
        cardView.findViewById<ProgressBar>(R.id.pbHabit)?.apply {
            this.progress = progress
            // Color by category
            val tint = when (habit.category) {
                "Digital"  -> "#7C3AED"
                "Fitness"  -> "#10B981"
                "Wellness" -> "#00D4FF"
                else       -> "#00D4FF"
            }
            progressTintList = android.content.res.ColorStateList.valueOf(
                Color.parseColor(tint)
            )
        }
        cardView.findViewById<TextView>(R.id.tvProgress)?.text =
            "${habit.completedDays}/${habit.targetDays} days"
        cardView.findViewById<TextView>(R.id.tvStreak)?.text =
            "🔥 ${habit.currentStreak}"

        // Done button state
        val btnDone = cardView.findViewById<TextView>(R.id.btnDone)
        if (isCompleted) {
            btnDone?.text = "Completed ✓"
            btnDone?.setTextColor(Color.parseColor("#10B981"))
            btnDone?.setBackgroundColor(Color.parseColor("#1A10B981"))
            btnDone?.isEnabled = false
        } else {
            btnDone?.text = "Done"
            btnDone?.setTextColor(Color.parseColor("#10B981"))
            btnDone?.setBackgroundColor(Color.parseColor("#1A10B981"))
            btnDone?.isEnabled = true
            btnDone?.setOnClickListener {
                viewModel.markDone(habit)
                btnDone.text = "Completed ✓"
                btnDone.isEnabled = false
            }
        }

        // Tap card → detail/edit
        cardView.setOnClickListener {
            val intent = Intent(requireContext(), AddHabitActivity::class.java).apply {
                putExtra(AddHabitActivity.EXTRA_HABIT_ID, habit.id)
                putExtra(AddHabitActivity.EXTRA_HABIT_TITLE, habit.title)
                putExtra(AddHabitActivity.EXTRA_HABIT_DESC, habit.description)
                putExtra(AddHabitActivity.EXTRA_HABIT_CATEGORY, habit.category)
                putExtra(AddHabitActivity.EXTRA_HABIT_TARGET, habit.targetDays)
                putExtra(AddHabitActivity.EXTRA_HABIT_REMINDER, habit.reminderTime)
                putExtra(AddHabitActivity.EXTRA_COMPLETED_DAYS, habit.completedDays)
                putExtra(AddHabitActivity.EXTRA_CURRENT_STREAK, habit.currentStreak)
                putExtra(AddHabitActivity.EXTRA_LONGEST_STREAK, habit.longestStreak)
            }
            startActivity(intent)
        }
    }
}
