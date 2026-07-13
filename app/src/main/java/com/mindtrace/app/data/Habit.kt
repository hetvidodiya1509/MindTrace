package com.mindtrace.app.data

data class Habit(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "General",
    val targetDays: Int = 30,
    val completedDays: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastCompletedDate: String = "",   // "yyyy-MM-dd"
    val reminderTime: String = "",        // "HH:mm" or ""
    val status: String = "Active",        // "Active" or "Completed"
    val completedDates: List<String> = emptyList(), // list of "yyyy-MM-dd"
    val createdAt: Long = System.currentTimeMillis()
)
