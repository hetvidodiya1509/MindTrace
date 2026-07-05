package com.mindtrace.app.utils

import android.content.Context

class PrefsManager(context: Context) {

    private val prefs = context.getSharedPreferences("mindtrace_prefs", Context.MODE_PRIVATE)

    fun setOnboardingComplete(done: Boolean) {
        prefs.edit().putBoolean("onboarding_done", done).apply()
    }

    fun isOnboardingComplete(): Boolean {
        return prefs.getBoolean("onboarding_done", false)
    }

    fun saveUserName(name: String) {
        prefs.edit().putString("user_name", name).apply()
    }

    fun getUserName(): String {
        return prefs.getString("user_name", "User") ?: "User"
    }

    fun setDailyGoalMinutes(minutes: Int) {
        prefs.edit().putInt("daily_goal_minutes", minutes).apply()
    }

    fun getDailyGoalMinutes(): Int {
        return prefs.getInt("daily_goal_minutes", 120) // default 2 hours
    }

    // Save today's unlock count so tomorrow we can compare "vs yesterday"
    fun saveUnlockCount(date: String, count: Int) {
        prefs.edit().putInt("unlocks_$date", count).apply()
    }

    // Returns -1 if no data exists for that date
    fun getUnlockCount(date: String): Int {
        return prefs.getInt("unlocks_$date", -1)
    }

    // Tracks whether the one-time 7-day heatmap backfill has run
    fun isHeatmapBackfilled(): Boolean {
        return prefs.getBoolean("heatmap_backfilled_v1", false)
    }

    fun setHeatmapBackfilled(done: Boolean) {
        prefs.edit().putBoolean("heatmap_backfilled_v1", done).apply()
    }
}