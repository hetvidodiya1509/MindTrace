package com.mindtrace.app.ui.insights

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.mindtrace.app.data.AppDatabase
import com.mindtrace.app.data.MoodEntry
import com.mindtrace.app.utils.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class DailyUnlockPoint(
    val dayLabel: String,
    val unlockCount: Int,
    val isToday: Boolean = false
)

data class HourlyChartPoint(
    val hourLabel: String,
    val moodScore: Float,
    val usageMinutes: Float
)

data class InsightsUiState(
    val unlockPoints: List<DailyUnlockPoint> = emptyList(),
    val weeklyAvgUnlocks: Int = 0,
    val peakUnlockDay: String = "",
    val lowestUnlockDay: String = "",
    val moodUsagePoints: List<HourlyChartPoint> = emptyList(),
    val todayAvgMood: Float = 0f,
    val moodEntryCountToday: Int = 0,
    val isLoading: Boolean = true
)

class InsightsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val hourlyDao = db.hourlyUsageDao()
    private val moodDao = db.moodEntryDao()

    private val _uiState = MutableLiveData(InsightsUiState())
    val uiState: LiveData<InsightsUiState> = _uiState

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val daysBack = 7

    fun loadInsights(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.postValue(InsightsUiState(isLoading = true))
            try {
                val today = dateFormat.format(Date())
                val todayCal = Calendar.getInstance()

                // --- Unlock frequency: real data for all 7 days ---
                val unlockMap = UsageStatsHelper.getDailyUnlockCounts(context, daysBack)
                val weekDates = buildWeekDates(todayCal)
                val unlockPoints = weekDates.map { (dateStr, label, isToday) ->
                    DailyUnlockPoint(
                        dayLabel = label,
                        unlockCount = unlockMap[dateStr] ?: 0,
                        isToday = isToday
                    )
                }

                val counts = unlockPoints.map { it.unlockCount }.filter { it > 0 }
                val weeklyAvg = if (counts.isNotEmpty()) counts.average().toInt() else 0
                val peak = unlockPoints.maxByOrNull { it.unlockCount }
                    ?.takeIf { it.unlockCount > 0 }?.dayLabel ?: ""
                val lowest = unlockPoints.filter { it.unlockCount > 0 }
                    .minByOrNull { it.unlockCount }?.dayLabel ?: ""

                // --- Mood vs Usage for today ---
                val moodUsagePoints = buildMoodUsagePoints(today)
                val avgMood = moodDao.getAverageMoodForDate(today) ?: 0f
                val moodCount = moodDao.getCountForDate(today)

                _uiState.postValue(
                    InsightsUiState(
                        unlockPoints = unlockPoints,
                        weeklyAvgUnlocks = weeklyAvg,
                        peakUnlockDay = peak,
                        lowestUnlockDay = lowest,
                        moodUsagePoints = moodUsagePoints,
                        todayAvgMood = avgMood,
                        moodEntryCountToday = moodCount,
                        isLoading = false
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.postValue(InsightsUiState(isLoading = false))
            }
        }
    }

    fun saveMoodEntry(context: Context, moodScore: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = Calendar.getInstance()
            val hour = now.get(Calendar.HOUR_OF_DAY)
            val today = dateFormat.format(now.time)
            val screenTimeBefore = UsageStatsHelper.getDailyUsageData(context)
                .usageList.sumOf { it.usageTimeMillis }

            moodDao.insert(
                MoodEntry(
                    moodScore = moodScore,
                    hourOfDay = hour,
                    date = today,
                    screenTimeBeforeMillis = screenTimeBefore
                )
            )
            loadInsights(context)
        }
    }

    // Returns (dateStr, dayLabel, isToday) for Mon..Sun of current week
    private fun buildWeekDates(todayCal: Calendar): List<Triple<String, String, Boolean>> {
        val todayStr = dateFormat.format(todayCal.time)
        val mondayOffset = when (todayCal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY    -> -6
            Calendar.MONDAY    -> 0
            Calendar.TUESDAY   -> -1
            Calendar.WEDNESDAY -> -2
            Calendar.THURSDAY  -> -3
            Calendar.FRIDAY    -> -4
            Calendar.SATURDAY  -> -5
            else -> 0
        }
        return (0..6).map { i ->
            val cal = todayCal.clone() as Calendar
            cal.add(Calendar.DAY_OF_YEAR, mondayOffset + i)
            val dateStr = dateFormat.format(cal.time)
            Triple(dateStr, dayLabels[i], dateStr == todayStr)
        }
    }

    private suspend fun buildMoodUsagePoints(today: String): List<HourlyChartPoint> {
        val hourlyUsage = hourlyDao.getUsageForRange(today, today)
        val moodEntries = moodDao.getEntriesForDate(today)
        val moodByHour = moodEntries.groupBy { it.hourOfDay }
            .mapValues { (_, list) -> list.map { it.moodScore }.average().toFloat() }
        val usageByHour = hourlyUsage.associateBy { it.hour }
        val displayHours = listOf(8, 10, 12, 14, 16, 18, 20, 22)

        return displayHours.map { hour ->
            HourlyChartPoint(
                hourLabel = formatHourLabel(hour),
                moodScore = moodByHour[hour] ?: moodByHour[hour - 1]
                ?: moodByHour[hour + 1] ?: 0f,
                usageMinutes = usageByHour[hour]?.usageMinutes?.toFloat() ?: 0f
            )
        }
    }

    private fun formatHourLabel(hour: Int) = when {
        hour == 0  -> "12am"
        hour < 12  -> "${hour}am"
        hour == 12 -> "12pm"
        else       -> "${hour - 12}pm"
    }
}
