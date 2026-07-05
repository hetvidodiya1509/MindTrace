package com.mindtrace.app.ui.home

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mindtrace.app.R
import com.mindtrace.app.data.AppDatabase
import com.mindtrace.app.utils.UsageStatsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AllAppsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_apps)

        findViewById<android.widget.ImageButton>(R.id.btnBack)?.setOnClickListener {
            finish()
        }

        val rv = findViewById<RecyclerView>(R.id.rvAllApps)
        rv.layoutManager = LinearLayoutManager(this)

        CoroutineScope(Dispatchers.IO).launch {
            val today = UsageStatsHelper.getTodayString()
            val dao = AppDatabase.getDatabase(applicationContext).appUsageDao()
            val apps = dao.getUsageForDate(today)
            val totalTime = dao.getTotalUsageForDate(today) ?: 0L

            withContext(Dispatchers.Main) {
                findViewById<TextView>(R.id.tvTotalTime)?.text =
                    UsageStatsHelper.formatDuration(totalTime)
                findViewById<TextView>(R.id.tvAppCount)?.text =
                    "${apps.size} apps"

                rv.adapter = AllAppsAdapter(apps)
            }
        }
    }
}