package com.mindtrace.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface HourlyUsageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<HourlyUsageEntity>)

    // All hourly entries within a date range (inclusive), used to build the weekly grid
    @Query("SELECT * FROM hourly_usage WHERE date BETWEEN :startDate AND :endDate")
    suspend fun getUsageForRange(startDate: String, endDate: String): List<HourlyUsageEntity>

    // Remove old entries for a date before re-inserting fresh data
    @Query("DELETE FROM hourly_usage WHERE date = :date")
    suspend fun deleteForDate(date: String)

    // Cleanup data older than a cutoff date (keep DB small)
    @Query("DELETE FROM hourly_usage WHERE date < :cutoffDate")
    suspend fun deleteOlderThan(cutoffDate: String)
}
