package com.mindtrace.app.ui.home

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.google.firebase.auth.FirebaseAuth
import com.mindtrace.app.R
import com.mindtrace.app.data.AppUsageEntity
import com.mindtrace.app.utils.UsageStatsHelper

class HomeFragment : Fragment() {

    private val viewModel: HomeViewModel by viewModels()
    private var rootView: View? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        rootView = inflater.inflate(R.layout.fragment_home, container, false)
        return rootView!!
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Set greeting
        val user = FirebaseAuth.getInstance().currentUser
        val name = user?.displayName?.split(" ")?.firstOrNull() ?: "User"
        view.findViewById<TextView>(R.id.tvGreeting)?.text = "Hey, $name 👋"

        // View All click
        view.findViewById<TextView>(R.id.tvViewAll)?.setOnClickListener {
            startActivity(Intent(requireContext(), AllAppsActivity::class.java))
        }

        // Check permission
        viewModel.checkPermission(requireContext())

        // Observe permission
        viewModel.hasPermission.observe(viewLifecycleOwner) { hasPermission ->
            if (!hasPermission) {
                showPermissionDialog()
            } else {
                viewModel.loadTodayStats(requireContext())
            }
        }

        // Observe loading
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            val noDataView = view.findViewById<TextView>(R.id.tvNoData)
            if (loading) {
                noDataView?.visibility = View.VISIBLE
                noDataView?.text = "Loading usage data..."
            } else {
                noDataView?.visibility = View.GONE
            }
        }

        // Observe all home stats
        viewModel.homeStats.observe(viewLifecycleOwner) { stats ->
            updateUI(view, stats)
            view.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(
                R.id.swipeRefresh
            )?.isRefreshing = false
        }

        // Pull to refresh
        view.findViewById<androidx.swiperefreshlayout.widget.SwipeRefreshLayout>(
            R.id.swipeRefresh
        )?.apply {
            setColorSchemeResources(R.color.accent_cyan)
            setOnRefreshListener {
                if (UsageStatsHelper.hasUsagePermission(requireContext())) {
                    viewModel.loadTodayStats(requireContext())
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
            viewModel.loadTodayStats(requireContext())
        }
    }

    private fun updateUI(view: View, stats: HomeStats) {
        // Screen time
        view.findViewById<TextView>(R.id.tvScreenTime)?.text =
            UsageStatsHelper.formatDuration(stats.totalScreenTimeMillis)

        // Screen time change
        view.findViewById<TextView>(R.id.tvScreenTimeChange)?.apply {
            text = stats.screenTimeChange
            setTextColor(
                if (stats.screenTimeChange.startsWith("↑"))
                    Color.parseColor("#EF4444") // red if increased
                else
                    Color.parseColor("#10B981") // green if decreased
            )
        }

        // Unlock count
        view.findViewById<TextView>(R.id.tvUnlockCount)?.text =
            stats.unlockCount.toString()

        // Addiction score
        val score = stats.addictionScore
        view.findViewById<TextView>(R.id.tvAddictionScore)?.text = score.toString()
        view.findViewById<ProgressBar>(R.id.pbAddictionScore)?.progress = score

        // Score label with color
        view.findViewById<TextView>(R.id.tvScoreLabel)?.apply {
            text = stats.scoreLabel
            try {
                setTextColor(Color.parseColor(stats.scoreColor))
            } catch (e: Exception) { }
        }

        // Score change text
        view.findViewById<TextView>(R.id.tvScoreChange)?.text = when {
            score <= 30 -> "✓ Your digital habits look healthy"
            score <= 60 -> "⚠ Moderate usage detected"
            else -> "⚠ High risk — reduce screen time"
        }

        // Update top apps
        updateTopApps(view, stats.topApps)
    }

    private fun updateTopApps(view: View, apps: List<AppUsageEntity>) {
        val container = view.findViewById<LinearLayout>(R.id.llAppsList) ?: return
        container.removeAllViews()

        val noData = view.findViewById<TextView>(R.id.tvNoData)

        if (apps.isEmpty()) {
            noData?.visibility = View.VISIBLE
            noData?.text = "No app usage data yet.\nUse your phone and reopen MindTrace."
            return
        }

        noData?.visibility = View.GONE
        val maxTime = apps.first().usageTimeMillis.toFloat()

        // Show top 5 apps
        val topApps = apps.take(5)
        val barColors = listOf("#EC4899", "#3B82F6", "#60A5FA", "#8B5CF6", "#10B981")

        topApps.forEachIndexed { index, app ->
            val rowView = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_app_usage, container, false)

            rowView.findViewById<TextView>(R.id.tvAppName)?.text = app.appName
            rowView.findViewById<TextView>(R.id.tvAppTime)?.text =
                UsageStatsHelper.formatDuration(app.usageTimeMillis)

            val progress = ((app.usageTimeMillis / maxTime) * 100).toInt()
            val pb = rowView.findViewById<ProgressBar>(R.id.pbAppUsage)
            pb?.progress = progress
            try {
                pb?.progressTintList = android.content.res.ColorStateList.valueOf(
                    Color.parseColor(barColors[index % barColors.size])
                )
            } catch (e: Exception) { }

            // Load app icon
            try {
                val icon = requireContext().packageManager.getApplicationIcon(app.packageName)
                rowView.findViewById<android.widget.ImageView>(R.id.ivAppIcon)?.setImageDrawable(icon)
            } catch (e: Exception) { }

            container.addView(rowView)
        }
    }

    private fun showPermissionDialog() {
        if (!isAdded) return
        AlertDialog.Builder(requireContext())
            .setTitle("Permission Required")
            .setMessage("MindTrace needs Usage Access permission to track your screen time.\n\nPlease find MindTrace in the list and enable it.")
            .setPositiveButton("Open Settings") { _, _ ->
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            .setNegativeButton("Cancel", null)
            .setCancelable(false)
            .show()
    }
}