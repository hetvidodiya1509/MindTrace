package com.mindtrace.app.ui.home

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.mindtrace.app.R
import com.mindtrace.app.data.AppUsageEntity
import com.mindtrace.app.utils.UsageStatsHelper

class AllAppsAdapter(private val apps: List<AppUsageEntity>) :
    RecyclerView.Adapter<AllAppsAdapter.ViewHolder>() {

    private val barColors = listOf(
        "#EC4899", "#3B82F6", "#60A5FA", "#8B5CF6",
        "#10B981", "#F59E0B", "#EF4444", "#00D4FF"
    )

    private val maxTime = if (apps.isNotEmpty()) apps.first().usageTimeMillis.toFloat() else 1f

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivAppIcon)
        val tvName: TextView = view.findViewById(R.id.tvAppName)
        val tvTime: TextView = view.findViewById(R.id.tvAppTime)
        val pb: ProgressBar = view.findViewById(R.id.pbAppUsage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app_usage, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val app = apps[position]
        holder.tvName.text = app.appName
        holder.tvTime.text = UsageStatsHelper.formatDuration(app.usageTimeMillis)

        val progress = ((app.usageTimeMillis / maxTime) * 100).toInt()
        holder.pb.progress = progress

        try {
            holder.pb.progressTintList = android.content.res.ColorStateList.valueOf(
                Color.parseColor(barColors[position % barColors.size])
            )
        } catch (e: Exception) { }

        try {
            val icon = holder.itemView.context.packageManager
                .getApplicationIcon(app.packageName)
            holder.ivIcon.setImageDrawable(icon)
        } catch (e: Exception) { }
    }

    override fun getItemCount() = apps.size
}