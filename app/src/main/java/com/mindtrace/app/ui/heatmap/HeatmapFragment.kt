package com.mindtrace.app.ui.heatmap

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

class HeatmapFragment : Fragment() {

    private val viewModel: HeatmapViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_heatmap, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.checkPermission(requireContext())

        viewModel.hasPermission.observe(viewLifecycleOwner) { hasPermission ->
            if (!hasPermission) {
                showPermissionDialog()
            } else {
                viewModel.loadWeeklyHeatmap(requireContext())
            }
        }

        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            updateUI(view, state)
        }

        // Pull to refresh
        view.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(
            R.id.swipeRefresh
        )?.apply {
            setColorSchemeResources(R.color.accent_cyan)
            setOnRefreshListener {
                if (UsageStatsHelper.hasUsagePermission(requireContext())) {
                    viewModel.loadWeeklyHeatmap(requireContext())
                } else {
                    isRefreshing = false
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkPermission(requireContext())
        if (UsageStatsHelper.hasUsagePermission(requireContext())) {
            viewModel.loadWeeklyHeatmap(requireContext())
        }
    }

    private fun updateUI(view: View, state: HeatmapUiState) {
        view.findViewById<HeatmapView>(R.id.heatmapView)?.setData(state.heatGrid)
        view.findViewById<TextView>(R.id.tvPeakTitle)?.text = state.peakInsightTitle
        view.findViewById<TextView>(R.id.tvPeakBody)?.text = state.peakInsightBody
        view.findViewById<TextView>(R.id.tvDateLabel)?.text = state.displayDateLabel

        val statusView = view.findViewById<TextView>(R.id.tvHeatmapStatus)
        if (state.isLoading) {
            statusView?.visibility = View.VISIBLE
            statusView?.text = "Loading your weekly activity..."
        } else {
            val hasAnyData = state.heatGrid.any { row -> row.any { it > 0 } }
            if (!hasAnyData) {
                statusView?.visibility = View.VISIBLE
                statusView?.text = "No activity recorded yet. Use your phone normally and pull down to refresh."
            } else {
                statusView?.visibility = View.GONE
            }
        }

        view.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(
            R.id.swipeRefresh
        )?.isRefreshing = false
    }

    private fun showPermissionDialog() {
        if (!isAdded) return
        AlertDialog.Builder(requireContext())
            .setTitle("Permission Required")
            .setMessage("MindTrace needs Usage Access permission to build your distraction heatmap.\n\nPlease find MindTrace in the list and enable it.")
            .setPositiveButton("Open Settings") { _, _ ->
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            .setNegativeButton("Cancel", null)
            .setCancelable(false)
            .show()
    }
}
