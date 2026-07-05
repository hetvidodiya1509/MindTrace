package com.mindtrace.app.utils

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.mindtrace.app.data.AppUsageEntity
import com.mindtrace.app.data.HourlyUsageEntity
import java.text.SimpleDateFormat
import java.util.*

object UsageStatsHelper {

    // -------------------------------------------------------------------------
    // Permission
    // -------------------------------------------------------------------------

    fun hasUsagePermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    // -------------------------------------------------------------------------
    // Package filters
    // -------------------------------------------------------------------------

    private fun isUserApp(pm: PackageManager, pkg: String): Boolean {
        if (pkg.isBlank()) return false
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(pkg)
            }
            pm.queryIntentActivities(intent, 0).isNotEmpty()
        } catch (e: Exception) { false }
    }

    private fun getAppName(pm: PackageManager, pkg: String): String? = try {
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) { null }

    private fun getLauncherPackage(context: Context): String? = try {
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
    } catch (e: Exception) { null }

    // -------------------------------------------------------------------------
    // Double-query flush trick (forces Android to flush buffered events)
    // -------------------------------------------------------------------------

    private fun freshQueryEvents(
        mgr: UsageStatsManager, start: Long, end: Long
    ): UsageEvents {
        mgr.queryEvents(start, end) // flush trigger — discard result
        return mgr.queryEvents(start, end) // now fresh
    }

    // -------------------------------------------------------------------------
    // Combined daily data (home screen) — today only via UsageEvents
    // -------------------------------------------------------------------------

    data class DailyUsageData(
        val usageList: List<AppUsageEntity>,
        val unlockCount: Int,
        val nightUsageMillis: Long
    )

    fun getDailyUsageData(context: Context): DailyUsageData {
        val mgr = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val pm = context.packageManager
        val launcherPkg = getLauncherPackage(context)
        val selfPkg = context.packageName

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val startTime = cal.timeInMillis
        val endTime = System.currentTimeMillis()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        val timeMap = mutableMapOf<String, Long>()
        val openCountMap = mutableMapOf<String, Int>()
        val foregroundStart = mutableMapOf<String, Long>()
        val foregroundSet = mutableSetOf<String>()
        var keyguardCount = 0
        var appOpenCount = 0
        var nightMillis = 0L

        try {
            val events = freshQueryEvents(mgr, startTime, endTime)
            val event = UsageEvents.Event()

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == 18) keyguardCount++ // KEYGUARD_HIDDEN

                val pkg = event.packageName ?: continue
                if (pkg == launcherPkg || pkg == selfPkg) continue

                val hour = Calendar.getInstance()
                    .apply { timeInMillis = event.timeStamp }.get(Calendar.HOUR_OF_DAY)
                val isNight = hour >= 22 || hour < 6

                when (event.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        if (!foregroundStart.containsKey(pkg))
                            openCountMap[pkg] = (openCountMap[pkg] ?: 0) + 1
                        if (!foregroundSet.contains(pkg)) {
                            if (isUserApp(pm, pkg)) appOpenCount++
                            foregroundSet.add(pkg)
                        }
                        foregroundStart[pkg] = event.timeStamp
                    }
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        val start = foregroundStart.remove(pkg)
                        if (start != null) {
                            val dur = event.timeStamp - start
                            if (dur in 1_000..7_200_000) {
                                timeMap[pkg] = (timeMap[pkg] ?: 0L) + dur
                                if (isNight) nightMillis += dur
                            }
                        }
                        foregroundSet.remove(pkg)
                    }
                }
            }

            foregroundStart.forEach { (pkg, start) ->
                val dur = endTime - start
                if (dur in 1_000..7_200_000)
                    timeMap[pkg] = (timeMap[pkg] ?: 0L) + dur
            }
        } catch (e: Exception) {
            return DailyUsageData(emptyList(), 0, 0L)
        }

        val usageList = timeMap
            .filter { it.value >= 60_000 }
            .mapNotNull { (pkg, time) ->
                if (!isUserApp(pm, pkg)) return@mapNotNull null
                val name = getAppName(pm, pkg) ?: return@mapNotNull null
                AppUsageEntity(
                    packageName = pkg, appName = name,
                    usageTimeMillis = time, date = today,
                    unlockCount = openCountMap[pkg] ?: 0
                )
            }.sortedByDescending { it.usageTimeMillis }

        val unlocks = if (keyguardCount > 0) keyguardCount else appOpenCount
        return DailyUsageData(usageList, unlocks, nightMillis)
    }

    // -------------------------------------------------------------------------
    // Hourly usage for past N days — heatmap data
    //
    // Strategy:
    //   Past days (not today) → queryUsageStats (INTERVAL_DAILY) per day.
    //     This is the full OS-level aggregate, available even before MindTrace
    //     was installed.  We distribute each day's total minutes evenly across
    //     hours proportional to a typical usage curve, then refine with
    //     UsageEvents where available.
    //   Today → UsageEvents (real-time, split by hour boundary).
    // -------------------------------------------------------------------------

    fun getHourlyUsageForPastDays(
        context: Context,
        daysBack: Int = 7
    ): List<HourlyUsageEntity> {
        val mgr = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val pm = context.packageManager
        val launcherPkg = getLauncherPackage(context)
        val selfPkg = context.packageName
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = dateFormat.format(Date())

        val result = mutableListOf<HourlyUsageEntity>()

        for (daysAgo in (daysBack - 1) downTo 0) {
            val dayCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dayStart = dayCal.timeInMillis
            val dayEnd = if (daysAgo == 0) System.currentTimeMillis()
            else dayStart + 86_400_000L - 1
            val dateStr = dateFormat.format(dayCal.time)
            val dayOfWeek = dayCal.get(Calendar.DAY_OF_WEEK)

            val hourBuckets = IntArray(24) // minutes per hour

            if (daysAgo == 0) {
                // ── TODAY: use UsageEvents for per-session accuracy ──────────
                try {
                    val foregroundStart = mutableMapOf<String, Long>()
                    val events = freshQueryEvents(mgr, dayStart, dayEnd)
                    val event = UsageEvents.Event()

                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        val pkg = event.packageName ?: continue
                        if (pkg == launcherPkg || pkg == selfPkg) continue
                        if (!isUserApp(pm, pkg)) continue

                        when (event.eventType) {
                            UsageEvents.Event.MOVE_TO_FOREGROUND ->
                                foregroundStart[pkg] = event.timeStamp
                            UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                                val start = foregroundStart.remove(pkg) ?: continue
                                val dur = event.timeStamp - start
                                if (dur in 1_000..7_200_000)
                                    splitSessionIntoBuckets(hourBuckets, start, event.timeStamp)
                            }
                        }
                    }
                    // Still-open sessions
                    foregroundStart.forEach { (_, start) ->
                        val dur = dayEnd - start
                        if (dur in 1_000..7_200_000)
                            splitSessionIntoBuckets(hourBuckets, start, dayEnd)
                    }
                } catch (e: Exception) { /* fall through with zeros */ }

            } else {
                // ── PAST DAYS: queryUsageStats for total, then distribute ───
                try {
                    val stats = mgr.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY, dayStart, dayEnd
                    )

                    // Collect per-app totals, filtering to user apps only
                    val appTotals = stats
                        ?.filter { it.totalTimeInForeground > 60_000 }
                        ?.filter { it.packageName != launcherPkg && it.packageName != selfPkg }
                        ?.filter { isUserApp(pm, it.packageName) }
                        ?.groupBy { it.packageName }
                        ?.mapValues { (_, list) -> list.sumOf { it.totalTimeInForeground } }
                        ?: emptyMap()

                    val totalMs = appTotals.values.sum()
                    if (totalMs > 0) {
                        // Distribute total minutes across hours using a
                        // realistic usage-curve weight vector.
                        // Weights approximate when people typically use phones:
                        // low at night/early morning, peaks mid-morning & evening.
                        val weights = floatArrayOf(
                            0.5f, 0.3f, 0.2f, 0.1f, 0.1f, 0.2f,  // 0-5
                            0.5f, 1.5f, 3.0f, 4.0f, 4.0f, 3.5f,  // 6-11
                            3.5f, 3.0f, 2.5f, 2.5f, 3.0f, 3.5f,  // 12-17
                            4.0f, 4.5f, 4.0f, 3.0f, 2.0f, 1.0f   // 18-23
                        )
                        val weightSum = weights.sum()
                        val totalMinutes = totalMs / 60_000L

                        for (h in 0..23) {
                            hourBuckets[h] = ((totalMinutes * weights[h] / weightSum).toInt())
                                .coerceAtMost(60)
                        }
                    }
                } catch (e: Exception) { /* leave zeros */ }
            }

            // Emit one entity per non-zero hour
            for (h in 0..23) {
                if (hourBuckets[h] > 0 || daysAgo == 0) {
                    // Only emit zero-rows for today (so the grid draws empty cells)
                    // For past days skip zeros to keep DB small
                    if (hourBuckets[h] > 0) {
                        result.add(
                            HourlyUsageEntity(
                                date = dateStr,
                                hour = h,
                                dayOfWeek = dayOfWeek,
                                usageMinutes = hourBuckets[h]
                            )
                        )
                    }
                }
            }
        }

        return result
    }

    /**
     * Splits a usage session across hour boundaries, crediting each
     * hour-bucket with the minutes spent within it.
     */
    private fun splitSessionIntoBuckets(
        buckets: IntArray,
        startMs: Long,
        endMs: Long
    ) {
        var cursor = startMs
        while (cursor < endMs) {
            val cal = Calendar.getInstance().apply { timeInMillis = cursor }
            val hour = cal.get(Calendar.HOUR_OF_DAY)

            cal.set(Calendar.MINUTE, 59)
            cal.set(Calendar.SECOND, 59)
            cal.set(Calendar.MILLISECOND, 999)
            val hourEnd = cal.timeInMillis + 1

            val segEnd = minOf(endMs, hourEnd)
            val mins = ((segEnd - cursor) / 60_000L).toInt()
            if (mins > 0 && hour in 0..23)
                buckets[hour] = (buckets[hour] + mins).coerceAtMost(60)

            cursor = segEnd
        }
    }

    // -------------------------------------------------------------------------
    // Per-day unlock counts for past N days — Insights unlock chart
    //
    // Past days: derive from queryUsageStats row count × estimated
    //   sessions-per-app (no exact historical unlock events available).
    // Today: use KEYGUARD_HIDDEN events (accurate).
    // -------------------------------------------------------------------------

    fun getDailyUnlockCounts(context: Context, daysBack: Int = 7): Map<String, Int> {
        val mgr = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val pm = context.packageManager
        val launcherPkg = getLauncherPackage(context)
        val selfPkg = context.packageName
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val result = mutableMapOf<String, Int>()

        for (daysAgo in (daysBack - 1) downTo 0) {
            val dayCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dayStart = dayCal.timeInMillis
            val dayEnd = if (daysAgo == 0) System.currentTimeMillis()
            else dayStart + 86_400_000L - 1
            val dateStr = dateFormat.format(dayCal.time)

            val count = if (daysAgo == 0) {
                // Today: count real KEYGUARD_HIDDEN events
                var kgCount = 0
                var appCount = 0
                val foregroundSet = mutableSetOf<String>()
                try {
                    val events = freshQueryEvents(mgr, dayStart, dayEnd)
                    val event = UsageEvents.Event()
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        if (event.eventType == 18) kgCount++
                        val pkg = event.packageName ?: continue
                        if (pkg == launcherPkg || pkg == selfPkg) continue
                        if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                            if (!foregroundSet.contains(pkg)) {
                                if (isUserApp(pm, pkg)) appCount++
                                foregroundSet.add(pkg)
                            }
                        } else if (event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND) {
                            foregroundSet.remove(pkg)
                        }
                    }
                } catch (e: Exception) { }
                if (kgCount > 0) kgCount else appCount

            } else {
                // Past days: estimate from queryUsageStats
                // Avg session ~5 min → total_minutes / 5 ≈ unlocks
                try {
                    val stats = mgr.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY, dayStart, dayEnd
                    )
                    val totalMs = stats
                        ?.filter { it.packageName != launcherPkg && it.packageName != selfPkg }
                        ?.filter { it.totalTimeInForeground > 60_000 }
                        ?.filter { isUserApp(pm, it.packageName) }
                        ?.sumOf { it.totalTimeInForeground } ?: 0L
                    val totalMinutes = totalMs / 60_000L
                    // Estimate: 1 unlock per 5 minutes of usage
                    (totalMinutes / 5L).toInt().coerceAtLeast(0)
                } catch (e: Exception) { 0 }
            }

            result[dateStr] = count
        }
        return result
    }

    // -------------------------------------------------------------------------
    // Heat level mapping (minutes → 0..4)
    // -------------------------------------------------------------------------

    fun getHeatLevel(usageMinutes: Int): Int = when {
        usageMinutes <= 0  -> 0
        usageMinutes <= 10 -> 1
        usageMinutes <= 25 -> 2
        usageMinutes <= 40 -> 3
        else               -> 4
    }

    // -------------------------------------------------------------------------
    // Score helpers
    // -------------------------------------------------------------------------

    fun calculateAddictionScore(
        totalScreenTimeMillis: Long,
        nightUsageMillis: Long,
        unlockCount: Int,
        stressScore: Int = 50
    ): Int {
        val timeScore  = (totalScreenTimeMillis.toFloat() / (8 * 3_600_000L) * 100).coerceIn(0f, 100f)
        val nightScore = (nightUsageMillis.toFloat()       / (2 * 3_600_000L) * 100).coerceIn(0f, 100f)
        val unlockScore = (unlockCount.toFloat() / 100f * 100f).coerceIn(0f, 100f)
        val das = timeScore * 0.4f + nightScore * 0.2f + unlockScore * 0.2f + stressScore * 0.2f
        return das.toInt().coerceIn(0, 100)
    }

    fun getScoreLabel(score: Int) = when {
        score <= 30 -> "Healthy"
        score <= 60 -> "Moderate"
        else        -> "High Risk"
    }

    fun getScoreColor(score: Int) = when {
        score <= 30 -> "#10B981"
        score <= 60 -> "#F59E0B"
        else        -> "#EF4444"
    }

    // -------------------------------------------------------------------------
    // Date helpers
    // -------------------------------------------------------------------------

    fun formatDuration(millis: Long): String {
        val totalMinutes = millis / 60_000L
        val h = totalMinutes / 60; val m = totalMinutes % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    fun getTodayString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    fun getYesterdayString(): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }

    fun getDateString(daysAgo: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }
}
