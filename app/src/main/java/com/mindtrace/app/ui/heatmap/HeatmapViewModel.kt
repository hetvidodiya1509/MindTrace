package com.mindtrace.app.ui.heatmap

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.mindtrace.app.data.AppDatabase
import com.mindtrace.app.data.HourlyUsageEntity
import com.mindtrace.app.utils.PrefsManager
import com.mindtrace.app.utils.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.*

data class HeatmapUiState(
    val heatGrid: Array<IntArray> = Array(7) { IntArray(24) },
    val peakInsightTitle: String = "Peak Distraction Hours",
    val peakInsightBody: String = "Gathering your usage data...",
    val displayDateLabel: String = "",
    val isLoading: Boolean = true
)

class HeatmapViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val hourlyDao = db.hourlyUsageDao()

    private val _uiState = MutableLiveData(HeatmapUiState())
    val uiState: LiveData<HeatmapUiState> = _uiState

    private val _hasPermission = MutableLiveData<Boolean>()
    val hasPermission: LiveData<Boolean> = _hasPermission

    private val loadMutex = Mutex()
    private val daysBack = 7

    fun checkPermission(context: Context) {
        _hasPermission.value = UsageStatsHelper.hasUsagePermission(context)
    }

    fun loadWeeklyHeatmap(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val today = UsageStatsHelper.getTodayString()
            val rangeStart = UsageStatsHelper.getDateString(daysBack - 1)
            val dateLabel = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date())

            // Step 1: Show cached data instantly
            try {
                val cached = hourlyDao.getUsageForRange(rangeStart, today)
                if (cached.isNotEmpty()) {
                    val grid = buildWeekGrid(cached)
                    val (title, body) = generateInsight(cached)
                    _uiState.postValue(
                        HeatmapUiState(
                            heatGrid = grid,
                            peakInsightTitle = title,
                            peakInsightBody = body,
                            displayDateLabel = dateLabel,
                            isLoading = false
                        )
                    )
                }
            } catch (e: Exception) { e.printStackTrace() }

            // Step 2: Always refresh all 7 days in background
            // queryUsageStats (past days) is fast — only UsageEvents (today) is slow
            loadMutex.withLock {
                try {
                    val freshData = UsageStatsHelper.getHourlyUsageForPastDays(context, daysBack)

                    // Replace all 7 days in DB
                    for (i in 0 until daysBack) {
                        hourlyDao.deleteForDate(UsageStatsHelper.getDateString(i))
                    }
                    if (freshData.isNotEmpty()) {
                        hourlyDao.insertAll(freshData)
                    }

                    // Cleanup old data
                    hourlyDao.deleteOlderThan(UsageStatsHelper.getDateString(30))

                    // Read back and render
                    val weekData = hourlyDao.getUsageForRange(rangeStart, today)
                    val grid = buildWeekGrid(weekData)
                    val (title, body) = generateInsight(weekData)

                    _uiState.postValue(
                        HeatmapUiState(
                            heatGrid = grid,
                            peakInsightTitle = title,
                            peakInsightBody = body,
                            displayDateLabel = dateLabel,
                            isLoading = false
                        )
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                    _uiState.postValue(_uiState.value?.copy(isLoading = false))
                }
            }
        }
    }

    // Mon=0 … Sun=6  (matches UI header order)
    private fun dayOfWeekToColumn(dayOfWeek: Int): Int = when (dayOfWeek) {
        Calendar.MONDAY    -> 0
        Calendar.TUESDAY   -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY  -> 3
        Calendar.FRIDAY    -> 4
        Calendar.SATURDAY  -> 5
        Calendar.SUNDAY    -> 6
        else               -> -1
    }

    private fun buildWeekGrid(entries: List<HourlyUsageEntity>): Array<IntArray> {
        val grid = Array(7) { IntArray(24) }
        for (entry in entries) {
            val col = dayOfWeekToColumn(entry.dayOfWeek)
            if (col in 0..6 && entry.hour in 0..23) {
                grid[col][entry.hour] = UsageStatsHelper.getHeatLevel(entry.usageMinutes)
            }
        }
        return grid
    }

    private fun generateInsight(entries: List<HourlyUsageEntity>): Pair<String, String> {
        if (entries.isEmpty()) {
            return "Peak Distraction Hours" to
                    "Not enough data yet. Keep using your phone and check back tomorrow."
        }

        val weekdayHours = IntArray(24)
        val weekendHours = IntArray(24)

        for (e in entries) {
            if (e.dayOfWeek == Calendar.SATURDAY || e.dayOfWeek == Calendar.SUNDAY)
                weekendHours[e.hour] += e.usageMinutes
            else
                weekdayHours[e.hour] += e.usageMinutes
        }

        val weekdayPeak = findPeakStartHour(weekdayHours)
        val weekendPeak = findPeakStartHour(weekendHours)

        val body = buildString {
            append("Your highest usage is ")
            if (weekdayPeak != null) {
                append("between ${formatHourRange(weekdayPeak)} on weekdays")
                if (weekendPeak != null)
                    append(" and ${formatHourRange(weekendPeak)} on weekends")
            } else if (weekendPeak != null) {
                append("between ${formatHourRange(weekendPeak)} on weekends")
            } else {
                append("evenly spread throughout the day")
            }
            append(".")
        }

        return "Peak Distraction Hours" to body
    }

    private fun findPeakStartHour(hourTotals: IntArray): Int? {
        if (hourTotals.sum() == 0) return null
        var best = 0; var bestSum = -1
        for (h in 0..22) {
            val s = hourTotals[h] + hourTotals[h + 1]
            if (s > bestSum) { bestSum = s; best = h }
        }
        return if (bestSum > 0) best else null
    }

    private fun formatHourRange(startHour: Int): String {
        val endHour = (startHour + 2) % 24
        val (sn, ss) = hour12(startHour)
        val (en, es) = hour12(endHour)
        return if (ss == es) "$sn-$en $es" else "$sn $ss-$en $es"
    }

    private fun hour12(h: Int): Pair<Int, String> {
        val n = when { h == 0 -> 12; h > 12 -> h - 12; else -> h }
        return n to if (h < 12) "AM" else "PM"
    }
}
