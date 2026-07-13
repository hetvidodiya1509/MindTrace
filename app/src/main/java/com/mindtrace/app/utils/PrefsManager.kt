package com.mindtrace.app.utils

import android.content.Context

class PrefsManager(context: Context) {

    private val prefs = context.getSharedPreferences("mindtrace_prefs", Context.MODE_PRIVATE)

    // ── Onboarding ───────────────────────────────────────────────────────────

    fun setOnboardingComplete(done: Boolean) {
        prefs.edit().putBoolean("onboarding_done", done).apply()
    }

    fun isOnboardingComplete(): Boolean =
        prefs.getBoolean("onboarding_done", false)

    // ── User preferences ─────────────────────────────────────────────────────

    fun saveUserName(name: String) {
        prefs.edit().putString("user_name", name).apply()
    }

    fun getUserName(): String =
        prefs.getString("user_name", "User") ?: "User"

    fun setDailyGoalMinutes(minutes: Int) {
        prefs.edit().putInt("daily_goal_minutes", minutes).apply()
    }

    fun getDailyGoalMinutes(): Int =
        prefs.getInt("daily_goal_minutes", 120)

    // ── Unlock count (for vs-yesterday comparison) ───────────────────────────

    fun saveUnlockCount(date: String, count: Int) {
        prefs.edit().putInt("unlocks_$date", count).apply()
    }

    fun getUnlockCount(date: String): Int =
        prefs.getInt("unlocks_$date", -1)

    // ── Heatmap backfill flag ────────────────────────────────────────────────

    fun isHeatmapBackfilled(): Boolean =
        prefs.getBoolean("heatmap_backfilled_v1", false)

    fun setHeatmapBackfilled(done: Boolean) {
        prefs.edit().putBoolean("heatmap_backfilled_v1", done).apply()
    }

    // ── Addiction score (shared between Home and Profile screens) ────────────

    fun saveLastAddictionScore(score: Int) {
        prefs.edit().putInt("last_addiction_score", score).apply()
    }

    fun getLastAddictionScore(): Int =
        prefs.getInt("last_addiction_score", 0)
}
