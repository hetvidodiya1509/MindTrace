package com.mindtrace.app.ui.insights

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.mindtrace.app.R
import com.mindtrace.app.utils.UsageStatsHelper

class InsightsFragment : Fragment() {

    private val viewModel: InsightsViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_insights, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (UsageStatsHelper.hasUsagePermission(requireContext())) {
            viewModel.loadInsights(requireContext())
        } else {
            showPermissionDialog()
        }

        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            updateUI(view, state)
        }

        setupMoodButtons(view)

        // Pull to refresh
        view.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(
            R.id.swipeRefresh
        )?.apply {
            setColorSchemeResources(R.color.accent_cyan)
            setOnRefreshListener {
                if (UsageStatsHelper.hasUsagePermission(requireContext())) {
                    viewModel.loadInsights(requireContext())
                } else {
                    isRefreshing = false
                }
            }
        }

        view.findViewById<View>(R.id.btnInfo)?.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("About Behavioral Insights")
                .setMessage(
                    "Unlock Frequency shows how many times you unlock your phone each day, " +
                            "built from real Android usage data.\n\n" +
                            "Mood vs Usage compares your logged mood with your screen time throughout " +
                            "the day. Log your mood a few times daily to build this chart over time."
                )
                .setPositiveButton("Got it", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (UsageStatsHelper.hasUsagePermission(requireContext())) {
            viewModel.loadInsights(requireContext())
        }
    }

    private fun setupMoodButtons(view: View) {
        val moodIds = listOf(
            R.id.moodEmoji1, R.id.moodEmoji2, R.id.moodEmoji3,
            R.id.moodEmoji4, R.id.moodEmoji5
        )
        moodIds.forEachIndexed { index, id ->
            view.findViewById<TextView>(id)?.setOnClickListener {
                val score = index + 1 // 1..5
                viewModel.saveMoodEntry(requireContext(), score)

                val confirmView = view.findViewById<TextView>(R.id.tvMoodLogged)
                confirmView?.visibility = View.VISIBLE
                confirmView?.text = "Mood logged ✓"
                confirmView?.postDelayed({
                    confirmView.visibility = View.GONE
                }, 2000)
            }
        }
    }

    private fun updateUI(view: View, state: InsightsUiState) {
        // Unlock chart
        view.findViewById<UnlockBarChartView>(R.id.unlockBarChart)?.setData(state.unlockPoints)

        if (state.weeklyAvgUnlocks > 0) {
            view.findViewById<TextView>(R.id.tvUnlockSummary)?.text =
                "Average ${state.weeklyAvgUnlocks} unlocks per day this week"

            val trendText = when {
                state.peakUnlockDay.isNotEmpty() && state.lowestUnlockDay.isNotEmpty() ->
                    "Most active: ${state.peakUnlockDay} · Least active: ${state.lowestUnlockDay}"
                else -> ""
            }
            view.findViewById<TextView>(R.id.tvUnlockTrend)?.text = trendText
        } else {
            view.findViewById<TextView>(R.id.tvUnlockSummary)?.text =
                "Not enough unlock data yet. Check back after using your phone today."
            view.findViewById<TextView>(R.id.tvUnlockTrend)?.text = ""
        }

        // Mood chart
        view.findViewById<MoodUsageLineChartView>(R.id.moodLineChart)?.setData(state.moodUsagePoints)

        val statusView = view.findViewById<TextView>(R.id.tvInsightsStatus)
        statusView?.visibility = if (state.isLoading) View.VISIBLE else View.GONE
        if (state.isLoading) statusView?.text = "Loading insights..."

        view.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(
            R.id.swipeRefresh
        )?.isRefreshing = false
    }

    private fun showPermissionDialog() {
        if (!isAdded) return
        AlertDialog.Builder(requireContext())
            .setTitle("Permission Required")
            .setMessage("MindTrace needs Usage Access permission to generate behavioral insights.")
            .setPositiveButton("Open Settings") { _, _ ->
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            .setNegativeButton("Cancel", null)
            .setCancelable(false)
            .show()
    }
}
