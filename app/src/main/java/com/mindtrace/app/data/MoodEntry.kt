package com.mindtrace.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores a single mood log entry.
 * moodScore : 1–5  (1 = very bad … 5 = very good)
 * triggerApp: package name of the app used just before logging (nullable)
 * screenTimeBeforeMillis: total screen time in the 30 min before logging
 * hourOfDay : 0–23, used to build the hourly Mood-vs-Usage chart
 * date      : "yyyy-MM-dd"
 */
@Entity(tableName = "mood_entries")
data class MoodEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val moodScore: Int,
    val triggerApp: String? = null,
    val screenTimeBeforeMillis: Long = 0L,
    val hourOfDay: Int = 0,
    val date: String = ""
)
