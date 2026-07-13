package com.mindtrace.app.ui.home

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.mindtrace.app.data.AppDatabase
import com.mindtrace.app.data.AppUsageEntity
import com.mindtrace.app.utils.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.mindtrace.app.utils.PrefsManager

data class HomeStats(
    val totalScreenTimeMillis: Long = 0L,
    val unlockCount: Int = 0,
    val addictionScore: Int = 0,
    val scoreLabel: String = "--",
    val scoreColor: String = "#10B981",
    val screenTimeChange: String = "",
    val unlockChange: String = "",
    val topApps: List<AppUsageEntity> = emptyList()
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val dao = db.appUsageDao()

    private val _homeStats = MutableLiveData<HomeStats>()
    val homeStats: LiveData<HomeStats> = _homeStats

    private val _hasPermission = MutableLiveData<Boolean>()
    val hasPermission: LiveData<Boolean> = _hasPermission

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val loadMutex = Mutex()

    fun checkPermission(context: Context) {
        _hasPermission.value = UsageStatsHelper.hasUsagePermission(context)
    }

    fun loadTodayStats(context: Context) {
        _isLoading.postValue(true)
        viewModelScope.launch(Dispatchers.IO) {
            loadMutex.withLock {
                try {
                    val today = UsageStatsHelper.getTodayString()
                    val yesterday = UsageStatsHelper.getYesterdayString()

                    // Fetch fresh usage data — ONE combined query instead of 3 separate ones
                    val dailyData = UsageStatsHelper.getDailyUsageData(context)
                    val usageList = dailyData.usageList

                    // Save to Room
                    dao.deleteForDate(today)
                    if (usageList.isNotEmpty()) {
                        dao.insertAll(usageList)
                    }

                    // Get data from DB
                    val topApps = dao.getTopAppsForDate(today)
                    val totalTime = dao.getTotalUsageForDate(today) ?: 0L
                    val unlocks = dailyData.unlockCount
                    val nightUsage = dailyData.nightUsageMillis

                    // Get yesterday data for comparison
                    val yesterdayTime = dao.getTotalUsageForDate(yesterday) ?: 0L

                    // Calculate % change vs yesterday
                    val screenTimeChange = if (yesterdayTime > 0) {
                        val change = ((totalTime - yesterdayTime).toFloat() / yesterdayTime * 100).toInt()
                        when {
                            change > 0 -> "↑ +${change}% vs yesterday"
                            change < 0 -> "↓ ${change}% vs yesterday"
                            else -> "Same as yesterday"
                        }
                    } else "First day tracking"

                    // Calculate addiction score
                    val score = UsageStatsHelper.calculateAddictionScore(
                        totalScreenTimeMillis = totalTime,
                        nightUsageMillis = nightUsage,
                        unlockCount = unlocks
                    )
                    PrefsManager(getApplication()).saveLastAddictionScore(score)

                    val stats = HomeStats(
                        totalScreenTimeMillis = totalTime,
                        unlockCount = unlocks,
                        addictionScore = score,
                        scoreLabel = UsageStatsHelper.getScoreLabel(score),
                        scoreColor = UsageStatsHelper.getScoreColor(score),
                        screenTimeChange = screenTimeChange,
                        unlockChange = "",
                        topApps = topApps
                    )

                    _homeStats.postValue(stats)
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    _isLoading.postValue(false)
                }
            }
        }
    }
}