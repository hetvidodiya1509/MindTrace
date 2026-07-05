package com.mindtrace.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Stores total usage (in minutes) for a specific hour of a specific date.
 * Used to build the weekly Distraction Heatmap.
 *
 * date format: "yyyy-MM-dd"
 * hour: 0-23 (24-hour format)
 * dayOfWeek: 1=Sunday ... 7=Saturday (Calendar.DAY_OF_WEEK convention)
 */
@Entity(
    tableName = "hourly_usage",
    indices = [Index(value = ["date", "hour"], unique = true)]
)
data class HourlyUsageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: String,
    val hour: Int,
    val dayOfWeek: Int,
    val usageMinutes: Int
)
